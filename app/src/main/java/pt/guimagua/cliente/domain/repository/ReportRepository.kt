package pt.guimagua.cliente.domain.repository

import pt.guimagua.cliente.domain.reports.Reading
import pt.guimagua.cliente.domain.reports.ReportDocument
import pt.guimagua.cliente.domain.reports.TicketQuote
import pt.guimagua.cliente.domain.reports.VisitPage
import java.time.Instant

/** Intervenções concluídas e o que o relatório de cada uma precisa (RF-CLI03). */
interface ReportRepository {
    /** Visitas concluídas da piscina, da mais recente para a mais antiga, [limit] de cada vez. */
    suspend fun completedVisits(clientId: String, poolId: String, after: Instant?, limit: Int): Result<VisitPage>

    suspend fun readings(poolId: String, appointmentId: String): Result<List<Reading>>

    /** Orçamento do pedido de origem; `null` quando o pedido não existe. */
    suspend fun ticketQuote(ticketId: String): Result<TicketQuote?>

    /** Fotografia da intervenção no Storage (`appointments/{id}/photos/…`). */
    suspend fun photo(path: String): Result<ByteArray>
}

/** Gera o PDF do relatório no dispositivo. */
interface ReportExporter {
    /** Grava o PDF no ficheiro que o cliente escolheu (seletor do sistema). */
    suspend fun save(document: ReportDocument, targetUri: String): Result<Unit>

    /** Gera o PDF para partilhar e devolve o `content://` do ficheiro. */
    suspend fun share(document: ReportDocument): Result<String>

    fun fileName(document: ReportDocument): String
}
