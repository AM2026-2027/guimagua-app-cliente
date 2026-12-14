package pt.guimagua.cliente.domain.requests

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class RequestRulesTest {

    private val now = Instant.parse("2026-12-14T10:00:00Z")
    private val form = RequestForm(
        type = RequestType.BREAKDOWN,
        poolId = "p-1",
        equipment = Equipment.HEATING,
        description = "  A bomba de calor não liga  ",
        photos = listOf("/a.jpg", "/b.jpg"),
    )

    @Test
    fun `validation uses the backoffice limits`() {
        assertTrue(RequestRules.validate(form, setOf("p-1")).isValid)
        val errors = RequestRules.validate(form.copy(poolId = null, description = "curto", photos = List(4) { "/$it" }), setOf("p-1"))
        assertEquals(RequestError.POOL_REQUIRED, errors.pool)
        assertEquals(RequestError.DESCRIPTION_TOO_SHORT, errors.description)
        assertEquals(RequestError.TOO_MANY_PHOTOS, errors.photos)
        assertEquals(RequestError.DESCRIPTION_TOO_LONG, RequestRules.validate(form.copy(description = "x".repeat(1001)), setOf("p-1")).description)
        assertEquals(RequestError.POOL_REQUIRED, RequestRules.validate(form.copy(poolId = "outra"), setOf("p-1")).pool)
    }

    @Test
    fun `a new breakdown awaits diagnosis with one anomaly from the client`() {
        val write = RequestRules.buildWrite(form.copy(urgent = true), "c-1", "uid-1", null, "new-1", now) as TicketWrite.Create
        assertEquals("new-1", write.ticketId)
        assertEquals(RequestType.BREAKDOWN, write.type)
        assertEquals(TicketPriority.HIGH, write.priority)
        assertEquals("Aquecimento: A bomba de calor não liga", write.description)
        assertEquals(listOf("tickets/new-1/anomaly_${now.toEpochMilli()}.jpg", "tickets/new-1/anomaly_${now.toEpochMilli() + 1}.jpg"), write.photoPaths)
        val anomaly = write.anomalies.single()
        assertEquals(ReporterRole.CLIENT, anomaly.reporterRole)
        assertEquals("uid-1", anomaly.reportedBy)
        assertNull(anomaly.appointmentId)
        assertEquals(write.photoPaths, anomaly.photoPaths)
    }

    @Test
    fun `a breakdown joins the open ticket of the pool and keeps the highest priority`() {
        val open = ticket(id = "t-9", description = "Bomba de filtração: Bomba faz barulho", priority = TicketPriority.HIGH, anomalies = listOf(anomaly(priority = TicketPriority.HIGH)))
        val write = RequestRules.buildWrite(form, "c-1", "uid-1", open, "new-1", now) as TicketWrite.AppendAnomalies
        assertEquals("t-9", write.ticketId)
        assertEquals(1, write.anomalies.size)
        assertEquals("Bomba de filtração: Bomba faz barulho\nAquecimento: A bomba de calor não liga", write.description)
        assertEquals(TicketPriority.HIGH, write.priority)
        assertTrue(write.photoPaths.all { it.startsWith("tickets/t-9/anomaly_") })
    }

    @Test
    fun `an old ticket without anomalies keeps its text as the first anomaly`() {
        val old = ticket(id = "t-2", quoteStatus = null, rawQuoteStatus = null, description = "Água verde", anomalies = emptyList())
        val write = RequestRules.buildWrite(form.copy(equipment = null), "c-1", "uid-1", old, "new-1", now) as TicketWrite.AppendAnomalies
        assertEquals(listOf("Água verde", "A bomba de calor não liga"), write.anomalies.map { it.description })
        assertEquals("Água verde\nA bomba de calor não liga", write.description)
    }

    @Test
    fun `responded, diagnosed or unknown tickets do not receive anomalies`() {
        assertFalse(RequestRules.acceptsAnomalies(ticket(status = TicketStatus.RESPONDED)))
        assertFalse(RequestRules.acceptsAnomalies(ticket(quoteStatus = QuoteStatus.READY)))
        assertFalse(RequestRules.acceptsAnomalies(ticket(quoteStatus = null, rawQuoteStatus = "novo_estado")))
        assertFalse(RequestRules.acceptsAnomalies(ticket(type = RequestType.QUOTE)))
        val older = ticket(id = "old", createdAt = Instant.parse("2026-11-01T00:00:00Z"))
        assertEquals("old", RequestRules.openTicket(listOf(ticket(id = "new"), older, ticket(id = "x", status = TicketStatus.RESPONDED)))?.id)
    }

    @Test
    fun `other request types always create a new ticket without anomalies`() {
        val open = ticket(id = "t-9")
        val write = RequestRules.buildWrite(form.copy(type = RequestType.QUOTE), "c-1", "uid-1", open, "new-1", now) as TicketWrite.Create
        assertEquals("new-1", write.ticketId)
        assertEquals(RequestType.QUOTE, write.type)
        assertEquals("A bomba de calor não liga", write.description)
        assertTrue(write.anomalies.isEmpty())
        assertTrue(write.photoPaths.all { it.startsWith("tickets/new-1/photo_") })
    }

    @Test
    fun `progress follows D-20 for breakdowns and the base status otherwise`() {
        assertEquals(ClientProgress.DIAGNOSIS_PENDING, RequestRules.progress(ticket()))
        assertEquals(ClientProgress.DIAGNOSIS_SCHEDULED, RequestRules.progress(ticket(appointmentId = "a-1")))
        assertEquals(ClientProgress.NOT_CONFIRMED, RequestRules.progress(ticket(quoteStatus = QuoteStatus.NOT_CONFIRMED, status = TicketStatus.RESPONDED)))
        assertEquals(ClientProgress.QUOTE_IN_PREPARATION, RequestRules.progress(ticket(quoteStatus = QuoteStatus.AWAITING_SUPPLIER_PRICES)))
        assertEquals(ClientProgress.QUOTE_IN_PREPARATION, RequestRules.progress(ticket(quoteStatus = QuoteStatus.READY)))
        assertEquals(ClientProgress.QUOTE_SENT, RequestRules.progress(ticket(quoteStatus = QuoteStatus.SENT_TO_CLIENT)))
        assertEquals(ClientProgress.REPAIR_SCHEDULED, RequestRules.progress(ticket(quoteStatus = QuoteStatus.REPAIR_SCHEDULED, status = TicketStatus.RESPONDED)))
        assertEquals(ClientProgress.IN_ANALYSIS, RequestRules.progress(ticket(quoteStatus = null, rawQuoteStatus = "novo", status = TicketStatus.IN_ANALYSIS)))
        assertEquals(ClientProgress.RECEIVED, RequestRules.progress(ticket(type = RequestType.MAINTENANCE, quoteStatus = null)))
        assertEquals(ClientProgress.RESPONDED, RequestRules.progress(ticket(type = RequestType.QUOTE, quoteStatus = null, status = TicketStatus.RESPONDED)))
    }
}
