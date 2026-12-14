package pt.guimagua.cliente.ui.reports

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pt.guimagua.cliente.R
import pt.guimagua.cliente.core.format.Formats
import pt.guimagua.cliente.core.time.LisbonTime
import pt.guimagua.cliente.domain.auth.AccessFailure
import pt.guimagua.cliente.domain.reports.CompletedVisit
import pt.guimagua.cliente.domain.reports.PhotoKind
import pt.guimagua.cliente.domain.reports.PriceSource
import pt.guimagua.cliente.domain.reports.ReportPhoto
import pt.guimagua.cliente.domain.reports.VisitReport
import pt.guimagua.cliente.ui.auth.messageRes
import pt.guimagua.cliente.ui.components.FormErrorMessage

/** Relatório de uma intervenção, com "Guardar PDF" e "Partilhar" (o PDF tem a mesma informação). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportSheet(
    visit: CompletedVisit,
    report: VisitReport?,
    failure: AccessFailure?,
    isExporting: Boolean,
    onRetry: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.report_title),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Section(stringResource(R.string.report_section_visit))
            Field(stringResource(R.string.report_field_date), LisbonTime.formatDateTime(visit.date))
            visit.checkinAt?.let { Field(stringResource(R.string.report_field_checkin), LisbonTime.formatDateTime(it)) }
            visit.checkoutAt?.let { Field(stringResource(R.string.report_field_checkout), LisbonTime.formatDateTime(it)) }
            Field(stringResource(R.string.report_field_service), visit.serviceName ?: stringResource(R.string.report_service_unknown))
            Field(stringResource(R.string.report_field_technician), visit.techName ?: "—")

            when {
                failure != null -> {
                    FormErrorMessage(stringResource(failure.messageRes()))
                    Button(onClick = onRetry, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.pools_retry))
                    }
                }
                report == null -> Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                else -> ReportBody(report)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onShare,
                    enabled = report != null && !isExporting,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.report_share))
                }
                Button(
                    onClick = onSave,
                    enabled = report != null && !isExporting,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Text(stringResource(R.string.report_save_pdf))
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportBody(report: VisitReport) {
    val visit = report.visit

    Section(stringResource(R.string.report_section_readings))
    if (report.readings.isEmpty()) {
        Muted(stringResource(R.string.report_no_readings))
    } else {
        report.readings.forEach { reading ->
            val values = listOfNotNull(
                reading.ph?.let { stringResource(R.string.report_value_ph, Formats.number(it)) },
                reading.chlorine?.let { stringResource(R.string.report_value_chlorine, Formats.number(it)) },
                reading.temperature?.let { stringResource(R.string.report_value_temperature, Formats.number(it)) },
                reading.salinity?.let { stringResource(R.string.report_value_salinity, Formats.number(it)) },
            ).joinToString(" · ")
            Text(text = values, style = MaterialTheme.typography.bodyMedium)
        }
    }

    Section(stringResource(R.string.report_section_checklist))
    if (visit.checklist.isEmpty()) {
        Muted(stringResource(R.string.report_no_checklist))
    } else {
        visit.checklist.forEach { item ->
            val state = stringResource(if (item.done) R.string.report_task_done else R.string.report_task_not_done)
            Text(text = "• ${item.task} — $state", style = MaterialTheme.typography.bodyMedium)
        }
    }

    Section(stringResource(R.string.report_section_prices))
    val prices = report.prices
    if (prices.source == PriceSource.QUOTE) Muted(stringResource(R.string.report_prices_from_quote))
    if (prices.lines.isEmpty()) {
        Muted(stringResource(R.string.report_no_prices))
    } else {
        val notRecorded = stringResource(R.string.report_price_not_recorded)
        prices.lines.forEach { line ->
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = line.description ?: stringResource(R.string.report_product_unknown),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = "${Formats.quantity(line.quantity, line.unit)} × ${line.unitPrice?.let(Formats::money) ?: notRecorded}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = line.total?.let(Formats::money) ?: notRecorded,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        prices.total?.let { total ->
            Text(
                text = stringResource(R.string.report_price_grand_total, Formats.money(total)),
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
        if (prices.hasMissingPrices) Muted(stringResource(R.string.report_prices_missing))
        Muted(stringResource(R.string.report_prices_vat))
    }

    Section(stringResource(R.string.report_section_notes))
    Text(text = visit.techNotes ?: "—", style = MaterialTheme.typography.bodyMedium)

    Section(stringResource(R.string.report_section_photos))
    if (report.photos.isEmpty()) Muted(stringResource(R.string.report_no_photos)) else Photos(report.photos)
    if (report.missingPhotos > 0) {
        Muted(pluralStringResource(R.plurals.report_photos_missing_count, report.missingPhotos, report.missingPhotos))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Photos(photos: List<ReportPhoto>) {
    var extra = 0
    val captions = photos.map { photo ->
        when (photo.kind) {
            PhotoKind.BEFORE -> stringResource(R.string.report_photo_before)
            PhotoKind.AFTER -> stringResource(R.string.report_photo_after)
            PhotoKind.SIGNATURE -> stringResource(R.string.report_photo_signature)
            PhotoKind.EXTRA -> stringResource(R.string.report_photo_extra, ++extra)
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        photos.forEachIndexed { index, photo -> PhotoTile(photo, captions[index]) }
    }
}

@Composable
private fun PhotoTile(photo: ReportPhoto, caption: String) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, photo.path) {
        value = withContext(Dispatchers.Default) { decode(photo.bytes) }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(TILE_DP.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .semantics { contentDescription = caption },
            contentAlignment = Alignment.Center,
        ) {
            bitmap?.let {
                Image(
                    bitmap = it,
                    contentDescription = null,
                    contentScale = if (photo.kind == PhotoKind.SIGNATURE) ContentScale.Fit else ContentScale.Crop,
                    modifier = Modifier.size(TILE_DP.dp),
                )
            }
        }
        Text(text = caption, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun decode(bytes: ByteArray): ImageBitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= TILE_PX) sample *= 2
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
        ?.asImageBitmap()
}

@Composable
private fun Section(text: String) {
    Text(
        text = text,
        modifier = Modifier
            .padding(top = 8.dp)
            .semantics { heading() },
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun Field(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            modifier = Modifier.weight(0.4f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = value, modifier = Modifier.weight(0.6f), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Muted(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private const val TILE_DP = 100
private const val TILE_PX = 300
