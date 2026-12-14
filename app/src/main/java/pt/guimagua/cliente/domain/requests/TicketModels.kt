package pt.guimagua.cliente.domain.requests

import java.time.Instant

/** Tipo de pedido do cliente (`tickets.category`, RF-CLI02). */
enum class RequestType(val firestoreValue: String) {
    /** Avaria: segue o fluxo técnico da D-20 (diagnóstico, orçamento, reparação). */
    BREAKDOWN("breakdown"),

    /** Orçamento de remodelação (comercial). */
    QUOTE("quote"),

    /** Visita técnica. */
    MAINTENANCE("maintenance");

    companion object {
        fun fromFirestore(value: String?): RequestType? = entries.firstOrNull { it.firestoreValue == value }
    }
}

/**
 * Equipamento com avaria (`anomalies[].equipment`, D-20). Os rótulos do resumo são os mesmos da App Guimágua,
 * para o `tickets.description` ter o mesmo formato venha a avaria de quem vier.
 */
enum class Equipment(val firestoreValue: String, val summaryLabel: String) {
    FILTRATION_PUMP("filtration_pump", "Bomba de filtração"),
    FILTER("filter", "Filtro"),
    SALT_CHLORINATOR("salt_chlorinator", "Eletrólise de sal"),
    HEATING("heating", "Aquecimento"),
    LIGHTING("lighting", "Iluminação"),
    ELECTRICAL_PANEL("electrical_panel", "Quadro elétrico"),
    CLEANING_ROBOT("cleaning_robot", "Robot de limpeza"),
    STRUCTURE("structure", "Estrutura/revestimento"),
    OTHER("other", "Outro");

    companion object {
        fun fromFirestore(value: String?): Equipment? = entries.firstOrNull { it.firestoreValue == value }
    }
}

/** Prioridade do pedido e de cada avaria (`low`, `normal`, `high`). */
enum class TicketPriority(val firestoreValue: String) {
    LOW("low"),
    NORMAL("normal"),
    HIGH("high");

    companion object {
        fun fromFirestore(value: String?): TicketPriority? = entries.firstOrNull { it.firestoreValue == value }
    }
}

/** Quem reportou a avaria (`anomalies[].reported_by_role`). */
enum class ReporterRole(val firestoreValue: String) {
    TECHNICIAN("technician"),
    CLIENT("client");

    companion object {
        fun fromFirestore(value: String?): ReporterRole? = entries.firstOrNull { it.firestoreValue == value }
    }
}

/** Estado base do pedido (`tickets.status`). */
enum class TicketStatus(val firestoreValue: String) {
    PENDING("pending"),
    IN_ANALYSIS("in_analysis"),
    RESPONDED("responded");

    companion object {
        fun fromFirestore(value: String?): TicketStatus? = entries.firstOrNull { it.firestoreValue == value }
    }
}

/** Progresso do orçamento técnico de uma avaria (`tickets.quote_status`, D-20). */
enum class QuoteStatus(val firestoreValue: String) {
    AWAITING_DIAGNOSIS("awaiting_diagnosis"),
    NOT_CONFIRMED("not_confirmed"),
    AWAITING_SUPPLIER_PRICES("awaiting_supplier_prices"),
    READY("ready"),
    SENT_TO_CLIENT("sent_to_client"),
    ACCEPTED("accepted"),
    REJECTED("rejected"),
    PAID("paid"),
    REPAIR_SCHEDULED("repair_scheduled");

    companion object {
        fun fromFirestore(value: String?): QuoteStatus? = entries.firstOrNull { it.firestoreValue == value }
    }
}

/** Uma avaria dentro do pedido (`tickets.anomalies[]`). */
data class Anomaly(
    /** Opcional nos pedidos do cliente. */
    val equipment: Equipment?,
    val description: String,
    val priority: TicketPriority,
    /** `uid` de quem reportou; `null` nos pedidos antigos, anteriores ao agrupamento. */
    val reportedBy: String?,
    val reporterRole: ReporterRole?,
    /** Visita onde o técnico encontrou a avaria (vazio nos pedidos do cliente). */
    val appointmentId: String?,
    /** Caminhos no Storage (`tickets/{id}/anomaly_<epoch>.jpg`). */
    val photoPaths: List<String>,
    val reportedAt: Instant?,
)

/**
 * Pedido do cliente (`tickets/{id}`). Não inclui os preços do orçamento técnico: o cliente não os vê
 * na app (D-20).
 */
data class ClientTicket(
    val id: String,
    val poolId: String,
    /** `null` quando a categoria guardada não é conhecida. */
    val type: RequestType?,
    val status: TicketStatus?,
    /** `null` sem valor (pedidos antigos) ou com um valor desconhecido. */
    val quoteStatus: QuoteStatus?,
    /** Texto guardado no Firestore, mesmo que o valor não seja conhecido. */
    val rawQuoteStatus: String?,
    val priority: TicketPriority?,
    val description: String,
    val anomalies: List<Anomaly>,
    val photoPaths: List<String>,
    val createdAt: Instant?,
    /** Resposta da Guimágua (backoffice ou notas do diagnóstico). */
    val responseMessage: String?,
    /** Visita mais recente marcada a partir do pedido. */
    val appointmentId: String?,
)

/** Página de "Os meus pedidos": `nextAfter` é o `created_at` do último, ou `null` se não houver mais. */
data class TicketPage(val tickets: List<ClientTicket>, val nextAfter: Instant?)

/** Escrita de um pedido, montada no domínio e gravada tal e qual pela camada data. */
sealed interface TicketWrite {
    val ticketId: String

    /** Pedido novo, com `status: 'pending'` (e `quote_status: 'awaiting_diagnosis'` nas avarias). */
    data class Create(
        override val ticketId: String,
        val clientId: String,
        val poolId: String,
        val type: RequestType,
        val priority: TicketPriority,
        val description: String,
        val photoPaths: List<String>,
        /** Só nas avarias. */
        val anomalies: List<Anomaly>,
    ) : TicketWrite

    /** Avaria acrescentada ao pedido aberto da piscina (agrupamento da D-20). */
    data class AppendAnomalies(
        override val ticketId: String,
        val anomalies: List<Anomaly>,
        /** Resumo de todas as avarias, uma por linha. */
        val description: String,
        val priority: TicketPriority,
        val photoPaths: List<String>,
    ) : TicketWrite
}
