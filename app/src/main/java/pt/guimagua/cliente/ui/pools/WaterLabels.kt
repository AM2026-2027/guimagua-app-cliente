package pt.guimagua.cliente.ui.pools

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import pt.guimagua.cliente.R
import pt.guimagua.cliente.domain.model.WaterMetric
import pt.guimagua.cliente.domain.telemetry.MetricLevel
import java.util.Locale

private val PT = Locale.forLanguageTag("pt-PT")

@StringRes
fun WaterMetric.labelRes(): Int = when (this) {
    WaterMetric.PH -> R.string.metric_ph
    WaterMetric.CHLORINE -> R.string.metric_chlorine
    WaterMetric.TEMPERATURE -> R.string.metric_temperature
    WaterMetric.SALINITY -> R.string.metric_salinity
}

/** Unidade do valor; o pH não tem. */
@StringRes
fun WaterMetric.unitRes(): Int? = when (this) {
    WaterMetric.PH -> null
    WaterMetric.CHLORINE -> R.string.unit_chlorine
    WaterMetric.TEMPERATURE -> R.string.unit_temperature
    WaterMetric.SALINITY -> R.string.unit_salinity
}

@StringRes
fun MetricLevel.labelRes(): Int? = when (this) {
    MetricLevel.GOOD -> R.string.level_good
    MetricLevel.LOW -> R.string.level_low
    MetricLevel.HIGH -> R.string.level_high
    MetricLevel.INFO -> null
}

/** Número em PT-PT com uma casa decimal ("7,3"). */
fun formatWaterValue(value: Double): String = String.format(PT, "%.1f", value)

/** Valor com a unidade ("1,6 ppm", "7,3"). */
@Composable
fun formatWithUnit(metric: WaterMetric, value: Double): String {
    val unit = metric.unitRes()?.let { stringResource(it) }
    return if (unit == null) formatWaterValue(value) else "${formatWaterValue(value)} $unit"
}

/** Idade do último envio: "agora mesmo", "há 3 minutos", "há 2 horas". */
@Composable
fun formatAge(minutes: Long): String = when {
    minutes < 1 -> stringResource(R.string.water_age_now)
    minutes < 60 -> pluralStringResource(R.plurals.water_age_minutes, minutes.toInt(), minutes.toInt())
    else -> (minutes / 60).toInt().let { hours -> pluralStringResource(R.plurals.water_age_hours, hours, hours) }
}
