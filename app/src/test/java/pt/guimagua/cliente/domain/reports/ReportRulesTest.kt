package pt.guimagua.cliente.domain.reports

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportRulesTest {

    private val acceptedQuote = TicketQuote(
        quoteStatus = "accepted",
        diagnosisAppointmentId = "diag",
        lines = listOf(QuoteLine("Bomba nova", 1.0, 320.0), QuoteLine("Mão de obra", 2.0, 30.0)),
    )

    @Test
    fun `history leaves commercial surveys out`() {
        val history = ReportRules.history(listOf(visit("a1"), visit("a2", isSurvey = true), visit("a3")))
        assertEquals(listOf("a1", "a3"), history.map { it.id })
    }

    @Test
    fun `checklist is sorted and ignores blank tasks`() {
        val items = ReportRules.checklist(mapOf("Limpar skimmers" to true, " " to true, "aspirar fundo" to false))
        assertEquals(listOf(ChecklistItem("aspirar fundo", false), ChecklistItem("Limpar skimmers", true)), items)
    }

    @Test
    fun `photos come before, after, extras and the signature last`() {
        val paths = ReportRules.photoPaths(
            visit(
                photoPaths = listOf(
                    "appointments/a1/photos/extra_1.jpg",
                    "appointments/a1/photos/after.jpg",
                    "appointments/a1/photos/before.jpg",
                    "appointments/a1/photos/before.jpg",
                    "appointments/a1/photos/outra.png",
                ),
                signaturePath = "appointments/a1/photos/signature.png",
            ),
        )
        assertEquals(
            listOf(PhotoKind.BEFORE, PhotoKind.AFTER, PhotoKind.EXTRA, PhotoKind.SIGNATURE),
            paths.map { it.second },
        )
    }

    @Test
    fun `visit prices list the service and the products with a total`() {
        val table = ReportRules.prices(
            visit(products = listOf(UsedProduct("Cloro granulado", "kg", 2.0, 12.5), UsedProduct("pH-", "L", 0.0, 4.0))),
            quote = null,
        )
        assertEquals(PriceSource.VISIT, table.source)
        assertEquals(listOf(45.0, 25.0), table.lines.map { it.total })
        assertEquals(70.0, table.total!!, 0.001)
        assertFalse(table.hasMissingPrices)
    }

    @Test
    fun `old visits without prices show no total`() {
        val table = ReportRules.prices(
            visit(serviceName = null, servicePrice = null, products = listOf(UsedProduct(null, null, 1.0, null))),
            quote = null,
        )
        assertEquals(1, table.lines.size)
        assertNull(table.lines.single().total)
        assertTrue(table.hasMissingPrices)
        assertNull(table.total)
    }

    @Test
    fun `a repair with an accepted quote uses the quote lines`() {
        val table = ReportRules.prices(visit(ticketId = "t1"), acceptedQuote)
        assertEquals(PriceSource.QUOTE, table.source)
        assertEquals(380.0, table.total!!, 0.001)
    }

    @Test
    fun `the quote does not count for the diagnosis visit or a quote not accepted`() {
        assertFalse(ReportRules.quoteApplies(visit(id = "diag", ticketId = "t1"), acceptedQuote))
        assertFalse(ReportRules.quoteApplies(visit(ticketId = "t1"), acceptedQuote.copy(quoteStatus = "sent")))
        assertFalse(ReportRules.quoteApplies(visit(ticketId = null), acceptedQuote))
        assertTrue(ReportRules.quoteApplies(visit(ticketId = "t1"), acceptedQuote.copy(quoteStatus = "repair_scheduled")))
        assertEquals(PriceSource.VISIT, ReportRules.prices(visit(id = "diag", ticketId = "t1"), acceptedQuote).source)
    }
}
