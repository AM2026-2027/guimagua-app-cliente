package pt.guimagua.cliente.domain.reports

import pt.guimagua.cliente.domain.repository.ReportRepository
import java.time.Instant

internal fun visit(
    id: String = "a1",
    serviceName: String? = "Manutenção preventiva",
    servicePrice: Double? = 45.0,
    products: List<UsedProduct> = emptyList(),
    photoPaths: List<String> = emptyList(),
    signaturePath: String? = null,
    ticketId: String? = null,
    isSurvey: Boolean = false,
) = CompletedVisit(
    id = id, poolId = "pool-1", date = Instant.parse("2026-12-10T10:00:00Z"), checkinAt = null, checkoutAt = null,
    serviceName = serviceName, servicePrice = servicePrice, techName = "Tiago Rocha", techNotes = null,
    checklist = emptyList(), products = products, photoPaths = photoPaths, signaturePath = signaturePath,
    ticketId = ticketId, isSurvey = isSurvey,
)

internal class FakeReportRepository : ReportRepository {
    var readings: Result<List<Reading>> = Result.success(emptyList())
    var quote: Result<TicketQuote?> = Result.success(null)
    val photos = mutableMapOf<String, ByteArray>()
    val readingCalls = mutableListOf<Pair<String, String>>()
    val quoteCalls = mutableListOf<String>()

    override suspend fun completedVisits(clientId: String, poolId: String, after: Instant?, limit: Int): Result<VisitPage> =
        Result.success(VisitPage(emptyList(), null))

    override suspend fun readings(poolId: String, appointmentId: String): Result<List<Reading>> {
        readingCalls += poolId to appointmentId
        return readings
    }

    override suspend fun ticketQuote(ticketId: String): Result<TicketQuote?> {
        quoteCalls += ticketId
        return quote
    }

    override suspend fun photo(path: String): Result<ByteArray> =
        photos[path]?.let { Result.success(it) } ?: Result.failure(IllegalStateException("sem fotografia"))
}
