package pt.guimagua.cliente.domain.requests

import java.time.Instant

/** O que o cliente preencheu em "Novo pedido". */
data class RequestForm(
    val type: RequestType = RequestType.BREAKDOWN,
    val poolId: String? = null,
    /** Só nas avarias, e opcional. */
    val equipment: Equipment? = null,
    val description: String = "",
    val urgent: Boolean = false,
    /** Fotografias ainda neste dispositivo (caminhos locais). */
    val photos: List<String> = emptyList(),
) {
    val priority: TicketPriority
        get() = if (urgent) TicketPriority.HIGH else TicketPriority.NORMAL

    val canAddPhoto: Boolean
        get() = photos.size < RequestRules.MAX_PHOTOS
}

enum class RequestError {
    POOL_REQUIRED,
    DESCRIPTION_TOO_SHORT,
    DESCRIPTION_TOO_LONG,
    TOO_MANY_PHOTOS,
}

data class RequestErrors(
    val pool: RequestError? = null,
    val description: RequestError? = null,
    val photos: RequestError? = null,
) {
    val isValid: Boolean
        get() = pool == null && description == null && photos == null
}

/** Estado do pedido como o cliente o vê na lista (sem preços nem termos internos do backoffice). */
enum class ClientProgress {
    RECEIVED,
    IN_ANALYSIS,
    RESPONDED,
    DIAGNOSIS_PENDING,
    DIAGNOSIS_SCHEDULED,
    NOT_CONFIRMED,
    QUOTE_IN_PREPARATION,
    QUOTE_SENT,
    QUOTE_ACCEPTED,
    QUOTE_REJECTED,
    PAID,
    REPAIR_SCHEDULED,
}

/**
 * Regras dos pedidos do cliente (RF-CLI02): validação, caminhos das fotografias e o agrupamento das avarias
 * num só pedido por piscina (D-20). O agrupamento, o resumo e a prioridade são os mesmos da App Guimágua
 * (`AnomalyRules`), para os dois lados escreverem os tickets da mesma forma.
 */
object RequestRules {
    /** Igual à validação dos pedidos do backoffice (`ticketValidation.js`). */
    const val MIN_DESCRIPTION = 10
    const val MAX_DESCRIPTION = 1000
    const val MAX_PHOTOS = 3

    fun validate(form: RequestForm, poolIds: Set<String>): RequestErrors {
        val length = form.description.trim().length
        return RequestErrors(
            pool = RequestError.POOL_REQUIRED.takeIf { form.poolId == null || form.poolId !in poolIds },
            description = when {
                length < MIN_DESCRIPTION -> RequestError.DESCRIPTION_TOO_SHORT
                length > MAX_DESCRIPTION -> RequestError.DESCRIPTION_TOO_LONG
                else -> null
            },
            photos = RequestError.TOO_MANY_PHOTOS.takeIf { form.photos.size > MAX_PHOTOS },
        )
    }

    fun folder(ticketId: String): String = "tickets/$ticketId"

    /**
     * Caminho de cada fotografia (D-09): `tickets/{id}/anomaly_<epoch>.jpg` nas avarias (D-20) e
     * `tickets/{id}/photo_<epoch>.jpg` nos outros pedidos.
     */
    fun photoPath(ticketId: String, type: RequestType, epochMillis: Long): String {
        val prefix = if (type == RequestType.BREAKDOWN) "anomaly_" else "photo_"
        return "${folder(ticketId)}/$prefix$epochMillis.jpg"
    }

    /** Epochs distintos para as fotografias do mesmo envio. */
    fun photoEpochs(nowMillis: Long, count: Int): List<Long> = List(count) { index -> nowMillis + index }

    /**
     * O pedido ainda recebe avarias enquanto espera pelo diagnóstico e não foi respondido.
     * Sem `quote_status` (pedidos antigos) conta como `awaiting_diagnosis`; um valor desconhecido não.
     */
    fun acceptsAnomalies(ticket: ClientTicket): Boolean {
        val awaiting = ticket.quoteStatus == QuoteStatus.AWAITING_DIAGNOSIS ||
            (ticket.quoteStatus == null && ticket.rawQuoteStatus == null)
        return ticket.type == RequestType.BREAKDOWN && awaiting && ticket.status != TicketStatus.RESPONDED
    }

    /** Pedido de avaria aberto da piscina: o mais antigo que ainda aceita avarias. */
    fun openTicket(tickets: List<ClientTicket>): ClientTicket? =
        tickets.filter(::acceptsAnomalies).minByOrNull { it.createdAt ?: Instant.MAX }

    /**
     * Pedido antigo, sem `anomalies` (criado antes do agrupamento): o texto passa a ser a primeira avaria,
     * para não se perder quando o resumo for reescrito.
     */
    fun legacyAnomaly(ticket: ClientTicket): Anomaly? {
        if (ticket.anomalies.isNotEmpty() || ticket.description.isBlank()) return null
        return Anomaly(
            equipment = null,
            description = ticket.description.trim(),
            priority = ticket.priority ?: TicketPriority.NORMAL,
            reportedBy = null,
            reporterRole = ReporterRole.CLIENT,
            appointmentId = null,
            photoPaths = emptyList(),
            reportedAt = ticket.createdAt,
        )
    }

    /** Resumo para `tickets.description`: uma linha por avaria ("Equipamento: descrição"). */
    fun summary(anomalies: List<Anomaly>): String = anomalies.joinToString("\n") { anomaly ->
        val text = anomaly.description.trim()
        anomaly.equipment?.let { "${it.summaryLabel}: $text" } ?: text
    }

    /** A prioridade do pedido é a mais alta das avarias. */
    fun highestPriority(anomalies: List<Anomaly>): TicketPriority =
        anomalies.maxOfOrNull { it.priority } ?: TicketPriority.NORMAL

    /**
     * Monta a escrita do pedido. Nas avarias, junta-se ao pedido aberto da piscina quando existe (D-20);
     * nos outros tipos, cria sempre um pedido novo.
     */
    fun buildWrite(
        form: RequestForm,
        clientId: String,
        userId: String,
        openTicket: ClientTicket?,
        newTicketId: String,
        now: Instant,
    ): TicketWrite {
        val poolId = requireNotNull(form.poolId)
        val target = openTicket?.takeIf { form.type == RequestType.BREAKDOWN && acceptsAnomalies(it) }
        val ticketId = target?.id ?: newTicketId
        val photoPaths = photoEpochs(now.toEpochMilli(), form.photos.size)
            .map { photoPath(ticketId, form.type, it) }
        val description = form.description.trim()

        if (form.type != RequestType.BREAKDOWN) {
            return TicketWrite.Create(
                ticketId = ticketId,
                clientId = clientId,
                poolId = poolId,
                type = form.type,
                priority = form.priority,
                description = description,
                photoPaths = photoPaths,
                anomalies = emptyList(),
            )
        }

        val anomaly = Anomaly(
            equipment = form.equipment,
            description = description,
            priority = form.priority,
            reportedBy = userId,
            reporterRole = ReporterRole.CLIENT,
            appointmentId = null,
            photoPaths = photoPaths,
            reportedAt = now,
        )
        if (target == null) {
            return TicketWrite.Create(
                ticketId = ticketId,
                clientId = clientId,
                poolId = poolId,
                type = RequestType.BREAKDOWN,
                priority = anomaly.priority,
                description = summary(listOf(anomaly)),
                photoPaths = photoPaths,
                anomalies = listOf(anomaly),
            )
        }
        // O texto de um pedido antigo entra como primeira avaria, para o resumo não o perder.
        val added = listOfNotNull(legacyAnomaly(target)) + anomaly
        val all = target.anomalies + added
        return TicketWrite.AppendAnomalies(
            ticketId = ticketId,
            anomalies = added,
            description = summary(all),
            priority = highestPriority(all),
            photoPaths = photoPaths,
        )
    }

    /** Estado mostrado ao cliente. Nas avarias segue o progresso da D-20; nos outros pedidos, o estado base. */
    fun progress(ticket: ClientTicket): ClientProgress {
        val base = when (ticket.status) {
            TicketStatus.IN_ANALYSIS -> ClientProgress.IN_ANALYSIS
            TicketStatus.RESPONDED -> ClientProgress.RESPONDED
            TicketStatus.PENDING, null -> ClientProgress.RECEIVED
        }
        if (ticket.type != RequestType.BREAKDOWN) return base
        if (ticket.quoteStatus == null && ticket.rawQuoteStatus != null) return base
        return when (ticket.quoteStatus) {
            QuoteStatus.AWAITING_DIAGNOSIS, null -> when {
                ticket.status == TicketStatus.RESPONDED -> ClientProgress.RESPONDED
                ticket.appointmentId != null -> ClientProgress.DIAGNOSIS_SCHEDULED
                else -> ClientProgress.DIAGNOSIS_PENDING
            }
            QuoteStatus.NOT_CONFIRMED -> ClientProgress.NOT_CONFIRMED
            QuoteStatus.AWAITING_SUPPLIER_PRICES, QuoteStatus.READY -> ClientProgress.QUOTE_IN_PREPARATION
            QuoteStatus.SENT_TO_CLIENT -> ClientProgress.QUOTE_SENT
            QuoteStatus.ACCEPTED -> ClientProgress.QUOTE_ACCEPTED
            QuoteStatus.REJECTED -> ClientProgress.QUOTE_REJECTED
            QuoteStatus.PAID -> ClientProgress.PAID
            QuoteStatus.REPAIR_SCHEDULED -> ClientProgress.REPAIR_SCHEDULED
        }
    }
}
