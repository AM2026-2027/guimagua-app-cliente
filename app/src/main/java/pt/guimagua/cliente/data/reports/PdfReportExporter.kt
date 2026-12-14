package pt.guimagua.cliente.data.reports

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.graphics.withTranslation
import androidx.core.net.toUri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pt.guimagua.cliente.R
import pt.guimagua.cliente.core.format.Formats
import pt.guimagua.cliente.core.time.LisbonTime
import pt.guimagua.cliente.domain.reports.PhotoKind
import pt.guimagua.cliente.domain.reports.PriceSource
import pt.guimagua.cliente.domain.reports.ReportDocument
import pt.guimagua.cliente.domain.reports.ReportPhoto
import pt.guimagua.cliente.domain.repository.ReportExporter
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * PDF do relatório da intervenção (RF-CLI03), gerado no dispositivo com o `PdfDocument` do Android: dados da
 * visita, leituras, checklist, preços discriminados (com IVA), notas do técnico e fotografias.
 */
@Singleton
class PdfReportExporter @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : ReportExporter {

    override fun fileName(document: ReportDocument): String =
        "relatorio-guimagua-${LisbonTime.today(document.report.visit.date)}.pdf"

    override suspend fun save(document: ReportDocument, targetUri: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val output = context.contentResolver.openOutputStream(targetUri.toUri(), "wt")
                ?: throw IOException("Ficheiro indisponível")
            output.use { write(document, it) }
        }
    }

    override suspend fun share(document: ReportDocument): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val folder = File(context.cacheDir, FOLDER).apply { mkdirs() }
            // Só fica o PDF mais recente: os anteriores já foram partilhados.
            folder.listFiles()?.forEach { it.delete() }
            val file = File(folder, fileName(document))
            file.outputStream().use { write(document, it) }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file).toString()
        }
    }

    private fun write(document: ReportDocument, output: OutputStream) {
        val pdf = PdfDocument()
        try {
            PdfWriter(pdf).apply {
                content(document)
                finish()
            }
            pdf.writeTo(output)
        } finally {
            pdf.close()
        }
    }

    private fun string(id: Int, vararg args: Any): String = context.getString(id, *args)

    /** Desenha página a página, de cima para baixo, abrindo uma página nova quando a atual enche. */
    private inner class PdfWriter(private val pdf: PdfDocument) {
        private var pageNumber = 0
        private var page: PdfDocument.Page? = null
        private var y = 0f
        private val canvas: Canvas get() = requireNotNull(page).canvas

        private val title = textPaint(18f, bold = true, color = PRIMARY)
        private val subtitle = textPaint(12f, bold = true, color = PRIMARY)
        private val body = textPaint(10f)
        private val bold = textPaint(10f, bold = true)
        private val muted = textPaint(9f, color = MUTED)
        private val line = Paint().apply { color = BORDER; strokeWidth = 0.8f }

        fun content(document: ReportDocument) {
            val report = document.report
            val visit = report.visit
            newPage()
            text(string(R.string.report_pdf_brand), title)
            text(string(R.string.report_pdf_title), subtitle)
            y += 4f
            rule()

            section(string(R.string.report_section_visit))
            info(string(R.string.report_pdf_client), document.clientName)
            info(string(R.string.report_pdf_pool), listOf(document.poolLabel, document.poolAddress).filter { it.isNotBlank() }.distinct().joinToString(" · "))
            info(string(R.string.report_field_date), LisbonTime.formatDateTime(visit.date))
            visit.checkinAt?.let { info(string(R.string.report_field_checkin), LisbonTime.formatDateTime(it)) }
            visit.checkoutAt?.let { info(string(R.string.report_field_checkout), LisbonTime.formatDateTime(it)) }
            info(string(R.string.report_field_service), visit.serviceName ?: string(R.string.report_service_unknown))
            info(string(R.string.report_field_technician), visit.techName ?: "—")

            section(string(R.string.report_section_readings))
            if (report.readings.isEmpty()) {
                text(string(R.string.report_no_readings), muted)
            } else {
                table(
                    widths = listOf(0.28f, 0.14f, 0.2f, 0.2f, 0.18f),
                    header = listOf(
                        string(R.string.report_reading_time), string(R.string.report_reading_ph),
                        string(R.string.report_reading_chlorine), string(R.string.report_reading_temperature),
                        string(R.string.report_reading_salinity),
                    ),
                    rows = report.readings.map { reading ->
                        listOf(
                            reading.timestamp?.let(LisbonTime::formatDateTime) ?: "—",
                            reading.ph.format(), reading.chlorine.format(), reading.temperature.format(), reading.salinity.format(),
                        )
                    },
                )
            }

            section(string(R.string.report_section_checklist))
            if (visit.checklist.isEmpty()) {
                text(string(R.string.report_no_checklist), muted)
            } else {
                visit.checklist.forEach { item ->
                    val state = string(if (item.done) R.string.report_task_done else R.string.report_task_not_done)
                    text("• ${item.task} — $state", body)
                }
            }

            section(string(R.string.report_section_prices))
            val prices = report.prices
            if (prices.source == PriceSource.QUOTE) text(string(R.string.report_prices_from_quote), muted)
            if (prices.lines.isEmpty()) {
                text(string(R.string.report_no_prices), muted)
            } else {
                val notRecorded = string(R.string.report_price_not_recorded)
                table(
                    widths = listOf(0.46f, 0.16f, 0.19f, 0.19f),
                    header = listOf(
                        string(R.string.report_price_description), string(R.string.report_price_quantity),
                        string(R.string.report_price_unit), string(R.string.report_price_total),
                    ),
                    rows = prices.lines.map { priceLine ->
                        listOf(
                            priceLine.description ?: string(R.string.report_product_unknown),
                            Formats.quantity(priceLine.quantity, priceLine.unit),
                            priceLine.unitPrice?.let(Formats::money) ?: notRecorded,
                            priceLine.total?.let(Formats::money) ?: notRecorded,
                        )
                    },
                )
                prices.total?.let { total ->
                    text(string(R.string.report_price_grand_total, Formats.money(total)), bold, Layout.Alignment.ALIGN_OPPOSITE)
                }
                if (prices.hasMissingPrices) text(string(R.string.report_prices_missing), muted)
                text(string(R.string.report_prices_vat), muted)
            }

            section(string(R.string.report_section_notes))
            text(visit.techNotes ?: "—", body)

            section(string(R.string.report_section_photos))
            if (report.photos.isEmpty()) {
                text(string(R.string.report_no_photos), muted)
            } else {
                photos(report.photos)
            }
            if (report.missingPhotos > 0) {
                val missing = context.resources.getQuantityString(R.plurals.report_photos_missing_count, report.missingPhotos, report.missingPhotos)
                text(missing, muted)
            }
        }

        fun finish() {
            page?.let { footerAndClose(it) }
            page = null
        }

        private fun newPage() {
            page?.let { footerAndClose(it) }
            pageNumber++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            y = MARGIN
        }

        private fun footerAndClose(current: PdfDocument.Page) {
            val footer = string(R.string.report_pdf_footer, LisbonTime.formatDateTime(Instant.now()), pageNumber)
            current.canvas.drawText(footer, MARGIN, PAGE_HEIGHT - MARGIN / 2, muted)
            pdf.finishPage(current)
        }

        private fun ensure(height: Float) {
            if (y + height > PAGE_HEIGHT - MARGIN) newPage()
        }

        private fun layout(value: String, paint: TextPaint, width: Float, align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL): StaticLayout =
            StaticLayout.Builder.obtain(value, 0, value.length, paint, width.toInt().coerceAtLeast(1))
                .setAlignment(align)
                .build()

        private fun text(value: String, paint: TextPaint, align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL) {
            val layout = layout(value, paint, CONTENT_WIDTH, align)
            ensure(layout.height.toFloat())
            draw(layout, MARGIN, y)
            y += layout.height + 3f
        }

        private fun draw(layout: StaticLayout, x: Float, top: Float) {
            canvas.withTranslation(x, top) { layout.draw(this) }
        }

        private fun rule() {
            ensure(6f)
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, line)
            y += 6f
        }

        private fun section(name: String) {
            ensure(40f)
            y += 10f
            text(name, subtitle)
        }

        private fun info(label: String, value: String) {
            val labelLayout = layout(label, bold, CONTENT_WIDTH * LABEL_SHARE)
            val valueLayout = layout(value, body, CONTENT_WIDTH * (1 - LABEL_SHARE))
            val height = maxOf(labelLayout.height, valueLayout.height).toFloat()
            ensure(height)
            draw(labelLayout, MARGIN, y)
            draw(valueLayout, MARGIN + CONTENT_WIDTH * LABEL_SHARE, y)
            y += height + 3f
        }

        private fun table(widths: List<Float>, header: List<String>, rows: List<List<String>>) {
            row(widths, header, bold)
            rows.forEach { row(widths, it, body) }
        }

        private fun row(widths: List<Float>, cells: List<String>, paint: TextPaint) {
            val layouts = cells.mapIndexed { index, cell -> layout(cell, paint, CONTENT_WIDTH * widths[index] - CELL_GAP) }
            val height = layouts.maxOf { it.height }.toFloat() + 4f
            ensure(height + 2f)
            var x = MARGIN
            layouts.forEachIndexed { index, cellLayout ->
                draw(cellLayout, x, y + 2f)
                x += CONTENT_WIDTH * widths[index]
            }
            y += height
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, line)
            y += 2f
        }

        /** Duas fotografias por linha, com a legenda por baixo. */
        private fun photos(photos: List<ReportPhoto>) {
            var extra = 0
            photos.chunked(2).forEach { pair ->
                val cellWidth = (CONTENT_WIDTH - PHOTO_GAP) / 2
                ensure(PHOTO_HEIGHT + 18f)
                pair.forEachIndexed { index, photo ->
                    val left = MARGIN + index * (cellWidth + PHOTO_GAP)
                    decode(photo.bytes)?.let { bitmap ->
                        val box = fit(bitmap, left, y, cellWidth, PHOTO_HEIGHT)
                        canvas.drawBitmap(bitmap, null, box, null)
                        bitmap.recycle()
                    }
                    val caption = when (photo.kind) {
                        PhotoKind.BEFORE -> string(R.string.report_photo_before)
                        PhotoKind.AFTER -> string(R.string.report_photo_after)
                        PhotoKind.SIGNATURE -> string(R.string.report_photo_signature)
                        PhotoKind.EXTRA -> string(R.string.report_photo_extra, ++extra)
                    }
                    canvas.drawText(caption, left, y + PHOTO_HEIGHT + 12f, muted)
                }
                y += PHOTO_HEIGHT + 22f
            }
        }

        private fun fit(bitmap: Bitmap, left: Float, top: Float, width: Float, height: Float): RectF {
            val scale = minOf(width / bitmap.width, height / bitmap.height)
            val w = bitmap.width * scale
            val h = bitmap.height * scale
            return RectF(left, top, left + w, top + h)
        }

        /** Lê a fotografia já reduzida, para o PDF não ficar pesado nem gastar memória. */
        private fun decode(bytes: ByteArray): Bitmap? {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= PHOTO_MAX_PX) sample *= 2
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
        }

        private fun Double?.format(): String = this?.let(Formats::number) ?: "—"
    }

    private fun textPaint(size: Float, bold: Boolean = false, color: Int = TEXT): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

    private companion object {
        const val FOLDER = "reports"

        // A4 em pontos (1/72 polegada).
        const val PAGE_WIDTH = 595
        const val PAGE_HEIGHT = 842
        const val MARGIN = 40f
        const val CONTENT_WIDTH = PAGE_WIDTH - 2 * MARGIN
        const val LABEL_SHARE = 0.3f
        const val CELL_GAP = 6f
        const val PHOTO_GAP = 12f
        const val PHOTO_HEIGHT = 180f
        const val PHOTO_MAX_PX = 900

        // Cores Guimágua (primária #0B4F6C).
        val PRIMARY = Color.rgb(0x0B, 0x4F, 0x6C)
        val TEXT = Color.rgb(0x1E, 0x29, 0x3B)
        val MUTED = Color.rgb(0x64, 0x74, 0x8B)
        val BORDER = Color.rgb(0xE2, 0xE8, 0xF0)
    }
}
