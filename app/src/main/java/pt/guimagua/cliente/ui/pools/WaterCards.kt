package pt.guimagua.cliente.ui.pools

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pt.guimagua.cliente.R
import pt.guimagua.cliente.core.time.LisbonTime
import pt.guimagua.cliente.domain.model.Visit
import pt.guimagua.cliente.domain.telemetry.MetricLevel
import pt.guimagua.cliente.domain.telemetry.MetricState

/** Cartão de um valor da água: valor, estado face aos limiares, intervalo ideal e últimas leituras. */
@Composable
fun MetricCard(state: MetricState, isStale: Boolean, modifier: Modifier = Modifier) {
    val isOut = !isStale && (state.level == MetricLevel.LOW || state.level == MetricLevel.HIGH)
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = CardDefaults.outlinedCardBorder(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(state.metric.labelRes()),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = state.value?.let { formatWithUnit(state.metric, it) } ?: stringResource(R.string.metric_no_value),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (isOut) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
            // Com dados antigos não se mostra o estado: o valor pode já não ser verdade.
            if (!isStale) state.level?.labelRes()?.let { LevelBadge(stringResource(it), isOut) }
            if (state.idealMin != null && state.idealMax != null) {
                Text(
                    text = stringResource(R.string.metric_ideal, formatWaterValue(state.idealMin), formatWaterValue(state.idealMax)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Sparkline(values = state.history, isOut = isOut)
        }
    }
}

@Composable
private fun LevelBadge(text: String, isOut: Boolean) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (isOut) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
        contentColor = if (isOut) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Text(text = text, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp), style = MaterialTheme.typography.labelMedium)
    }
}

/** Mini gráfico das últimas leituras (da mais antiga para a mais recente), sem eixos. */
@Composable
private fun Sparkline(values: List<Double>, isOut: Boolean) {
    if (values.size < 2) return
    val color = if (isOut) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val description = pluralStringResource(
        R.plurals.metric_history,
        values.size,
        values.size,
        formatWaterValue(values.min()),
        formatWaterValue(values.max()),
    )
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .semantics { contentDescription = description },
    ) {
        val min = values.min()
        val span = (values.max() - min).takeIf { it > 0 } ?: 1.0
        val stepX = size.width / (values.size - 1)
        val path = Path()
        values.forEachIndexed { index, value ->
            val point = Offset(index * stepX, size.height - ((value - min) / span * size.height).toFloat())
            if (index == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
        }
        drawPath(path, color = color, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
    }
}

/** Cartão de alerta em linguagem simples, anunciado pelos leitores de ecrã. */
@Composable
fun AlertCard(state: MetricState, modifier: Modifier = Modifier) {
    val value = state.value ?: return
    val name = stringResource(state.metric.labelRes())
    val title = if (state.level == MetricLevel.LOW) {
        stringResource(R.string.alert_low, name, formatWithUnit(state.metric, value))
    } else {
        stringResource(R.string.alert_high, name, formatWithUnit(state.metric, value))
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            if (state.idealMin != null && state.idealMax != null) {
                Text(
                    text = stringResource(R.string.alert_body, formatWaterValue(state.idealMin), formatWaterValue(state.idealMax)),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

/** Próxima visita agendada da piscina escolhida. */
@Composable
fun NextVisitCard(visit: Visit?, isUnavailable: Boolean, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = stringResource(R.string.visit_title), style = MaterialTheme.typography.labelLarge)
            when {
                isUnavailable -> Text(stringResource(R.string.visit_unavailable), style = MaterialTheme.typography.bodyMedium)
                visit == null -> Text(stringResource(R.string.visit_none), style = MaterialTheme.typography.bodyMedium)
                else -> {
                    val day = LisbonTime.formatDayHeader(visit.date.atZone(LisbonTime.ZONE).toLocalDate())
                    Text(
                        text = stringResource(R.string.visit_date_time, day.replaceFirstChar { it.uppercase() }, LisbonTime.formatTime(visit.date)),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    visit.techName?.let {
                        Text(text = stringResource(R.string.visit_technician, it), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

/** Grelha de duas colunas com os cartões dos valores. */
@Composable
fun MetricGrid(metrics: List<MetricState>, isStale: Boolean, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        metrics.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                row.forEach { MetricCard(state = it, isStale = isStale, modifier = Modifier.weight(1f)) }
                if (row.size == 1) Column(modifier = Modifier.weight(1f)) {}
            }
        }
    }
}
