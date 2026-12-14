package pt.guimagua.cliente.domain.reports

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class LoadReportUseCaseTest {

    private val repository = FakeReportRepository()
    private val useCase = LoadReportUseCase(repository)

    @Test
    fun `builds the report with readings, prices and the photos that download`() = runBlocking {
        repository.readings = Result.success(
            listOf(
                Reading(Instant.parse("2026-12-10T11:00:00Z"), 7.4, 1.2, 26.0, null),
                Reading(Instant.parse("2026-12-10T10:00:00Z"), 7.0, 1.0, 25.0, null),
            ),
        )
        repository.photos["appointments/a1/photos/before.jpg"] = byteArrayOf(1)
        val visit = visit(
            photoPaths = listOf("appointments/a1/photos/before.jpg", "appointments/a1/photos/after.jpg"),
        )

        val report = useCase(visit).getOrThrow()

        assertEquals(listOf("pool-1" to "a1"), repository.readingCalls)
        assertEquals(listOf(7.0, 7.4), report.readings.map { it.ph })
        assertEquals(listOf(PhotoKind.BEFORE), report.photos.map { it.kind })
        assertEquals(1, report.missingPhotos)
        assertEquals(45.0, report.prices.total!!, 0.001)
        assertTrue(repository.quoteCalls.isEmpty())
    }

    @Test
    fun `reads the quote of the ticket the visit came from`() = runBlocking {
        repository.quote = Result.success(TicketQuote("paid", "diag", listOf(QuoteLine("Reparação", 1.0, 150.0))))

        val report = useCase(visit(ticketId = "t1")).getOrThrow()

        assertEquals(listOf("t1"), repository.quoteCalls)
        assertEquals(PriceSource.QUOTE, report.prices.source)
        assertEquals(150.0, report.prices.total!!, 0.001)
    }

    @Test
    fun `fails when the readings cannot be read`() = runBlocking {
        repository.readings = Result.failure(IllegalStateException("sem rede"))
        assertTrue(useCase(visit()).isFailure)
    }
}
