package pt.guimagua.cliente.core.format

import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/** Números e valores em euros em PT-PT (ex.: "12,50 €", "1,5"), iguais no ecrã e no PDF. */
object Formats {
    private val LOCALE: Locale = Locale.forLanguageTag("pt-PT")

    fun money(value: Double): String = NumberFormat.getCurrencyInstance(LOCALE).apply {
        currency = Currency.getInstance("EUR")
    }.format(value)

    /** Até 2 casas decimais, sem zeros à direita. */
    fun number(value: Double): String = NumberFormat.getNumberInstance(LOCALE).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = 0
    }.format(value)

    fun quantity(value: Double, unit: String?): String = listOfNotNull(number(value), unit?.takeIf { it.isNotBlank() }).joinToString(" ")
}
