package pt.guimagua.cliente.domain.requests

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.guimagua.cliente.domain.auth.AccessFailure
import pt.guimagua.cliente.domain.auth.AuthError
import pt.guimagua.cliente.domain.auth.AuthException
import java.time.Instant

class SubmitRequestUseCaseTest {

    private val now = Instant.parse("2026-12-14T10:00:00Z")
    private val form = RequestForm(
        type = RequestType.BREAKDOWN,
        poolId = "p-1",
        description = "A bomba não arranca",
        photos = listOf("/a.jpg", "/b.jpg"),
    )

    @Test
    fun `saves the ticket first and then uploads the photos`() = runBlocking {
        val tickets = FakeTicketRepository(open = Result.success(listOf(ticket(id = "t-9"))))
        val photos = FakePhotoStorage()
        val useCase = SubmitRequestUseCase(tickets, photos)

        val prepared = useCase.prepare(form, "c-1", "uid-1", now).getOrThrow()
        val result = useCase.send(prepared) as SubmitResult.Sent

        assertEquals("t-9", result.ticketId)
        assertTrue(result.failedPhotos.isEmpty())
        assertTrue(tickets.saved.single() is TicketWrite.AppendAnomalies)
        assertEquals(listOf("/a.jpg", "/b.jpg"), photos.uploaded.map { it.first })
        assertTrue(photos.uploaded.all { it.second.startsWith("tickets/t-9/anomaly_") })
        assertEquals(listOf("/a.jpg", "/b.jpg"), photos.discarded)
    }

    @Test
    fun `failed photos are returned to retry and the ticket stays saved`() = runBlocking {
        val photos = FakePhotoStorage(failing = setOf("/b.jpg"))
        val useCase = SubmitRequestUseCase(FakeTicketRepository(), photos)

        val result = useCase.send(useCase.prepare(form, "c-1", "uid-1", now).getOrThrow()) as SubmitResult.Sent

        assertEquals(listOf("/b.jpg"), result.failedPhotos.map { it.localPath })
        assertEquals(listOf("/a.jpg"), photos.discarded)
        assertEquals(emptyList<PendingPhoto>(), useCase.uploadAll(emptyList()))
    }

    @Test
    fun `a failed save uploads nothing and keeps the same ticket for the retry`() = runBlocking {
        val tickets = FakeTicketRepository(saveResult = Result.failure(AuthException(AuthError.NETWORK)))
        val photos = FakePhotoStorage()
        val useCase = SubmitRequestUseCase(tickets, photos)
        val prepared = useCase.prepare(form, "c-1", "uid-1", now).getOrThrow()

        assertEquals(SubmitResult.Failed(AccessFailure.NETWORK), useCase.send(prepared))
        assertTrue(photos.uploaded.isEmpty())

        tickets.saveResult = Result.success(Unit)
        useCase.send(prepared)
        assertEquals(tickets.saved[0], tickets.saved[1])
    }

    @Test
    fun `only breakdowns look for the open ticket`() = runBlocking {
        val tickets = FakeTicketRepository()
        val useCase = SubmitRequestUseCase(tickets, FakePhotoStorage())

        useCase.prepare(form.copy(type = RequestType.MAINTENANCE), "c-1", "uid-1", now)
        assertEquals(0, tickets.openLookups)
        useCase.prepare(form, "c-1", "uid-1", now)
        assertEquals(1, tickets.openLookups)

        tickets.open = Result.failure(AuthException(AuthError.PERMISSION_DENIED))
        assertTrue(useCase.prepare(form, "c-1", "uid-1", now).isFailure)
    }
}
