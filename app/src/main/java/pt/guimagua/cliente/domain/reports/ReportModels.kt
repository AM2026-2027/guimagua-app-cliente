package pt.guimagua.cliente.domain.reports

import java.time.Instant

/** Tarefa da checklist e se foi feita (`appointments.checklist_results`). */
data class ChecklistItem(val task: String, val done: Boolean)

/**
 * Produto gasto na intervenção (`appointments.consumables_used[]`). O nome, a unidade e o preço são os do
 * momento do fecho (campos novos gravados pela App Guimágua); as visitas antigas não os têm.
 */
data class UsedProduct(val name: String?, val unit: String?, val quantity: Double, val unitPrice: Double?)

/** Intervenção concluída (`appointments` com `status: 'completed'`). */
data class CompletedVisit(
    val id: String,
    val poolId: String,
    val date: Instant,
    val checkinAt: Instant?,
    val checkoutAt: Instant?,
    /** Gravados pela agenda do backoffice ao marcar a visita; as visitas antigas não os têm. */
    val serviceName: String?,
    /** Euros, com IVA incluído (D-20). */
    val servicePrice: Double?,
    val techName: String?,
    val techNotes: String?,
    val checklist: List<ChecklistItem>,
    val products: List<UsedProduct>,
    val photoPaths: List<String>,
    val signaturePath: String?,
    /** Pedido de onde a visita nasceu (diagnóstico ou reparação de uma avaria, D-20). */
    val ticketId: String?,
    /** Vistoria comercial (D-21): não entra no histórico de manutenções. */
    val isSurvey: Boolean,
)

data class VisitPage(val visits: List<CompletedVisit>, val nextAfter: Instant?)

/** Leitura físico-química registada pelo técnico (`pool_readings`). */
data class Reading(
    val timestamp: Instant?,
    val ph: Double?,
    val chlorine: Double?,
    val temperature: Double?,
    val salinity: Double?,
)

/** Linha do orçamento técnico (`tickets.quote_items[]`, D-20), em euros com IVA. */
data class QuoteLine(val description: String, val quantity: Double, val unitPrice: Double?)

/** O que o relatório precisa do pedido de origem: o orçamento aceite e a visita de diagnóstico. */
data class TicketQuote(
    val quoteStatus: String?,
    /** `tickets.diagnosis.appointment_id`: essa visita é o diagnóstico, não a reparação. */
    val diagnosisAppointmentId: String?,
    val lines: List<QuoteLine>,
)

enum class PhotoKind { BEFORE, AFTER, EXTRA, SIGNATURE }

/** Fotografia da intervenção, já descarregada (bytes JPEG/PNG). */
data class ReportPhoto(val path: String, val kind: PhotoKind, val bytes: ByteArray) {
    override fun equals(other: Any?): Boolean = other is ReportPhoto && other.path == path && other.kind == kind
    override fun hashCode(): Int = path.hashCode() * 31 + kind.hashCode()
}

enum class PriceSource {
    /** Serviço e produtos gravados na visita. */
    VISIT,

    /** Orçamento técnico aceite (reparação de uma avaria, D-20). */
    QUOTE,
}

/** Linha da tabela de preços: [total] é `null` quando o valor não foi registado. */
data class PriceLine(
    val description: String?,
    val quantity: Double,
    val unit: String?,
    val unitPrice: Double?,
) {
    val total: Double?
        get() = unitPrice?.let { it * quantity }
}

data class PriceTable(val source: PriceSource, val lines: List<PriceLine>) {
    /** Há linhas sem preço registado (visitas antigas): o total não se mostra, para não induzir em erro. */
    val hasMissingPrices: Boolean
        get() = lines.any { it.unitPrice == null }

    val total: Double?
        get() = if (lines.isEmpty() || hasMissingPrices) null else lines.sumOf { it.total ?: 0.0 }
}

/** Relatório completo de uma intervenção (RF-CLI03): o que o ecrã e o PDF mostram. */
data class VisitReport(
    val visit: CompletedVisit,
    val readings: List<Reading>,
    val prices: PriceTable,
    val photos: List<ReportPhoto>,
    /** Fotografias que não foi possível descarregar (o relatório abre na mesma). */
    val missingPhotos: Int,
)

/** Dados para o PDF além do relatório: a quem e a que piscina se refere. */
data class ReportDocument(
    val report: VisitReport,
    val clientName: String,
    val poolLabel: String,
    val poolAddress: String,
)
