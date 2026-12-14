package pt.guimagua.cliente.domain.reports

/** Regras do arquivo de relatórios (RF-CLI03): o que entra no histórico, as fotografias e os preços. */
object ReportRules {
    /** Estados do orçamento em que a reparação já foi aceite e paga (D-20, passos 6 a 8). */
    private val AGREED_QUOTE = setOf("accepted", "paid", "repair_scheduled")

    /** As vistorias comerciais (D-21) não são manutenções: ficam fora do histórico do cliente. */
    fun history(visits: List<CompletedVisit>): List<CompletedVisit> = visits.filterNot { it.isSurvey }

    /** Checklist pela ordem alfabética das tarefas (o Firestore não guarda a ordem do mapa). */
    fun checklist(results: Map<String, Boolean>): List<ChecklistItem> = results
        .filterKeys { it.isNotBlank() }
        .map { (task, done) -> ChecklistItem(task.trim(), done) }
        .sortedBy { it.task.lowercase() }

    /** Tipo da fotografia pelo nome do ficheiro, como na App Guimágua (`before.jpg`, `after.jpg`, `extra_<epoch>.jpg`). */
    fun photoKind(path: String): PhotoKind? {
        val name = path.substringAfterLast('/')
        return when {
            name == "before.jpg" -> PhotoKind.BEFORE
            name == "after.jpg" -> PhotoKind.AFTER
            name == "signature.png" -> PhotoKind.SIGNATURE
            name.startsWith("extra_") && name.endsWith(".jpg") -> PhotoKind.EXTRA
            else -> null
        }
    }

    /** Fotografias do relatório: antes, depois, extra e, no fim, a assinatura do cliente. Sem repetidos. */
    fun photoPaths(visit: CompletedVisit): List<Pair<String, PhotoKind>> {
        val photos = visit.photoPaths.distinct().mapNotNull { path -> photoKind(path)?.let { path to it } }
            .filter { it.second != PhotoKind.SIGNATURE }
            .sortedBy { it.second.ordinal }
        val signature = visit.signaturePath?.takeIf { it.isNotBlank() }?.let { it to PhotoKind.SIGNATURE }
        return photos + listOfNotNull(signature)
    }

    /**
     * O orçamento conta para esta visita quando ela é a reparação de uma avaria com o orçamento aceite: tem o
     * pedido de origem e não é a visita de diagnóstico.
     */
    fun quoteApplies(visit: CompletedVisit, quote: TicketQuote?): Boolean =
        quote != null && visit.ticketId != null && quote.quoteStatus in AGREED_QUOTE &&
            quote.diagnosisAppointmentId != visit.id && quote.lines.isNotEmpty()

    /**
     * Preços discriminados, com IVA incluído. Numa reparação com orçamento aceite valem as linhas do orçamento
     * (já incluem peças, serviços e mão de obra); nas outras visitas, o serviço e os produtos aplicados.
     */
    fun prices(visit: CompletedVisit, quote: TicketQuote?): PriceTable {
        if (quote != null && quoteApplies(visit, quote)) {
            return PriceTable(
                PriceSource.QUOTE,
                quote.lines.map { PriceLine(it.description, it.quantity, unit = null, unitPrice = it.unitPrice) },
            )
        }
        val service = visit.serviceName?.let { PriceLine(it, 1.0, unit = null, unitPrice = visit.servicePrice) }
            ?: visit.servicePrice?.let { PriceLine(null, 1.0, unit = null, unitPrice = it) }
        val products = visit.products.filter { it.quantity > 0 }.map { PriceLine(it.name, it.quantity, it.unit, it.unitPrice) }
        return PriceTable(PriceSource.VISIT, listOfNotNull(service) + products)
    }
}
