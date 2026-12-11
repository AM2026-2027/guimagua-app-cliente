package pt.guimagua.cliente.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pt.guimagua.cliente.R
import pt.guimagua.cliente.core.time.LisbonTime
import pt.guimagua.cliente.domain.model.AlertThresholds
import pt.guimagua.cliente.domain.model.Appointment
import pt.guimagua.cliente.domain.model.Pool
import pt.guimagua.cliente.domain.model.PoolTelemetry
import pt.guimagua.cliente.domain.telemetry.ParameterStatus
import pt.guimagua.cliente.domain.telemetry.WaterAssessment
import pt.guimagua.cliente.domain.telemetry.WaterQuality
import java.util.Locale

private val PT_LOCALE: Locale = Locale.forLanguageTag("pt-PT")

/** Cartão de seleção de piscina; o menu só abre se o cliente tiver mais do que uma. */
@Composable
internal fun PoolSelectorCard(
    pools: List<Pool>,
    selectedPool: Pool,
    onSelectPool: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val canSwitch = pools.size > 1
    val displayName = selectedPool.name.ifBlank { stringResource(R.string.pool_default_name) }

    Box(modifier = modifier.fillMaxWidth()) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (canSwitch) {
                        Modifier.clickable(
                            role = Role.DropdownList,
                            onClickLabel = stringResource(R.string.pool_selector_cd),
                        ) { expanded = true }
                    } else {
                        Modifier
                    },
                ),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_location),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (canSwitch) {
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                painter = painterResource(R.drawable.ic_expand_more),
                                contentDescription = stringResource(R.string.pool_selector_cd),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    if (selectedPool.localAddress.isNotBlank()) {
                        Text(
                            text = selectedPool.localAddress,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        if (canSwitch) {
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                pools.forEach { pool ->
                    val label = pool.name.ifBlank { stringResource(R.string.pool_default_name) }
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (pool.id == selectedPool.id) FontWeight.SemiBold else FontWeight.Normal,
                                )
                                if (pool.localAddress.isNotBlank()) {
                                    Text(
                                        text = pool.localAddress,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        },
                        onClick = {
                            expanded = false
                            onSelectPool(pool.id)
                        },
                    )
                }
            }
        }
    }
}

/** Cartão azul em destaque com o estado global da água e a temperatura. */
@Composable
internal fun WaterQualityHeroCard(
    assessment: WaterAssessment,
    temperatureC: Double?,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val gradient = Brush.horizontalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.secondary,
        ),
    )

    val (badgeRes, titleRes, subtitleRes) = when (assessment.quality) {
        WaterQuality.GOOD -> Triple(R.string.water_badge_good, R.string.water_title_good, R.string.water_subtitle_good)
        WaterQuality.WARNING -> Triple(R.string.water_badge_warning, R.string.water_title_warning, R.string.water_subtitle_warning)
        WaterQuality.OUT_OF_RANGE -> Triple(R.string.water_badge_out_of_range, R.string.water_title_out_of_range, R.string.water_subtitle_out_of_range)
        WaterQuality.STALE -> Triple(R.string.water_badge_stale, R.string.water_title_stale, R.string.water_subtitle_stale)
        WaterQuality.NO_DATA -> Triple(R.string.water_badge_no_data, R.string.water_title_no_data, R.string.water_subtitle_no_data)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(gradient)
            .padding(20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (assessment.quality == WaterQuality.OUT_OF_RANGE) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            painter = painterResource(
                                if (assessment.quality == WaterQuality.GOOD) {
                                    R.drawable.ic_check_circle
                                } else {
                                    R.drawable.ic_warning
                                },
                            ),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(badgeRes),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }

                IconButton(onClick = onRefresh) {
                    Icon(
                        painter = painterResource(R.drawable.ic_refresh),
                        contentDescription = stringResource(R.string.dashboard_refresh_cd),
                        tint = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.water_quality_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                    )
                    Text(
                        text = stringResource(titleRes),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Text(
                        text = stringResource(subtitleRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                    )
                    val updatedLabel = formatUpdatedAgo(assessment.minutesSinceUpdate)
                    if (updatedLabel != null) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = updatedLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f),
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.End,
                    ) {
                        Text(
                            text = stringResource(R.string.water_temperature_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                        )
                        Text(
                            text = if (temperatureC != null) {
                                stringResource(R.string.water_temperature_value, temperatureC)
                            } else {
                                stringResource(R.string.water_temperature_missing)
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
            }
        }
    }
}

/** Aviso apresentado quando a última leitura tem mais de 30 minutos (D-22). */
@Composable
internal fun StaleTelemetryBanner(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_warning),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = stringResource(R.string.telemetry_stale_banner),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}

/** Secção com pH, Cloro livre e (se aplicável) Sal. */
@Composable
internal fun WaterMetricsSection(
    telemetry: PoolTelemetry?,
    thresholds: AlertThresholds,
    assessment: WaterAssessment,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.section_water_values),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ParameterCard(
                label = stringResource(R.string.metric_ph_label),
                valueText = telemetry?.phLevel?.let { String.format(PT_LOCALE, "%.1f", it) }
                    ?: stringResource(R.string.metric_value_missing),
                unit = "",
                status = assessment.ph,
                targetText = stringResource(R.string.metric_target_range, thresholds.phMin, thresholds.phMax),
                value = telemetry?.phLevel,
                idealMin = thresholds.phMin,
                idealMax = thresholds.phMax,
                scaleMin = 6.8,
                scaleMax = 8.2,
                modifier = Modifier.weight(1f),
            )

            ParameterCard(
                label = stringResource(R.string.metric_chlorine_label),
                valueText = telemetry?.chlorinePpm?.let { String.format(PT_LOCALE, "%.1f", it) }
                    ?: stringResource(R.string.metric_value_missing),
                unit = stringResource(R.string.metric_unit_ppm),
                status = assessment.chlorine,
                targetText = stringResource(
                    R.string.metric_target_range_ppm,
                    thresholds.chlorineMinPpm,
                    thresholds.chlorineMaxPpm,
                ),
                value = telemetry?.chlorinePpm,
                idealMin = thresholds.chlorineMinPpm,
                idealMax = thresholds.chlorineMaxPpm,
                scaleMin = 0.0,
                scaleMax = 4.0,
                modifier = Modifier.weight(1f),
            )
        }

        // O cartão do sal só aparece quando existe valor (piscinas de tratamento a sal).
        val salinity = telemetry?.salinityGl
        if (salinity != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.metric_salinity_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(R.string.metric_salinity_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = String.format(PT_LOCALE, "%.1f", salinity),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.metric_unit_gl),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 3.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ParameterCard(
    label: String,
    valueText: String,
    unit: String,
    status: ParameterStatus,
    targetText: String,
    value: Double?,
    idealMin: Double,
    idealMax: Double,
    scaleMin: Double,
    scaleMax: Double,
    modifier: Modifier = Modifier,
) {
    val isOutOfRange = status == ParameterStatus.LOW || status == ParameterStatus.HIGH
    val badgeBg = when {
        isOutOfRange -> MaterialTheme.colorScheme.errorContainer
        status == ParameterStatus.IDEAL -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.background
    }
    val badgeFg = when {
        isOutOfRange -> MaterialTheme.colorScheme.error
        status == ParameterStatus.IDEAL -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val statusTextRes = when (status) {
        ParameterStatus.IDEAL -> R.string.param_status_ideal
        ParameterStatus.LOW -> R.string.param_status_low
        ParameterStatus.HIGH -> R.string.param_status_high
        ParameterStatus.UNKNOWN -> R.string.param_status_unknown
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = badgeBg,
                ) {
                    Text(
                        text = stringResource(statusTextRes),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (unit.isNotEmpty()) {
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
            }

            RangeGauge(
                value = value,
                idealMin = idealMin,
                idealMax = idealMax,
                scaleMin = scaleMin,
                scaleMax = scaleMax,
                isOutOfRange = isOutOfRange,
            )

            Text(
                text = targetText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Barra simples com zona ideal destacada e marcador do valor atual. */
@Composable
private fun RangeGauge(
    value: Double?,
    idealMin: Double,
    idealMax: Double,
    scaleMin: Double,
    scaleMax: Double,
    isOutOfRange: Boolean,
) {
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val idealColor = MaterialTheme.colorScheme.primaryContainer
    val markerColor = if (isOutOfRange) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp),
    ) {
        val barHeight = 5.dp.toPx()
        val barTop = (size.height - barHeight) / 2f
        val radius = CornerRadius(barHeight / 2f, barHeight / 2f)
        val span = (scaleMax - scaleMin).coerceAtLeast(0.01)

        drawRoundRect(
            color = trackColor,
            topLeft = Offset(0f, barTop),
            size = Size(size.width, barHeight),
            cornerRadius = radius,
        )

        val idealStart = (((idealMin - scaleMin) / span).coerceIn(0.0, 1.0) * size.width).toFloat()
        val idealEnd = (((idealMax - scaleMin) / span).coerceIn(0.0, 1.0) * size.width).toFloat()
        if (idealEnd > idealStart) {
            drawRoundRect(
                color = idealColor,
                topLeft = Offset(idealStart, barTop),
                size = Size(idealEnd - idealStart, barHeight),
                cornerRadius = radius,
            )
        }

        if (value != null) {
            val fraction = ((value - scaleMin) / span).coerceIn(0.0, 1.0).toFloat()
            val dotRadius = size.height / 2f
            val cx = (fraction * size.width).coerceIn(dotRadius, size.width - dotRadius)
            drawCircle(
                color = markerColor,
                radius = dotRadius,
                center = Offset(cx, size.height / 2f),
            )
        }
    }
}

/** Cartão da próxima visita agendada (data, serviço e técnico). */
@Composable
internal fun NextVisitCard(
    visit: Appointment?,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_calendar),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.section_next_visit),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                if (visit != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = stringResource(R.string.visit_status_scheduled),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            if (visit == null) {
                Text(
                    text = stringResource(R.string.visit_none_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val visitDay = LisbonTime.today(visit.date)
                val dayHeader = LisbonTime.formatDayHeader(visitDay)
                    .replaceFirstChar { it.titlecase(PT_LOCALE) }
                val timeLabel = LisbonTime.formatTime(visit.date)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = LisbonTime.formatWeekdayShort(visitDay),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                            )
                            Text(
                                text = visitDay.dayOfMonth.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.visit_date_at_time, dayHeader, timeLabel),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = visit.serviceName ?: stringResource(R.string.visit_default_service),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (!visit.techName.isNullOrBlank()) {
                            Text(
                                text = stringResource(R.string.visit_technician_label, visit.techName),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun formatUpdatedAgo(minutes: Long?): String? = when {
    minutes == null -> null
    minutes <= 0L -> stringResource(R.string.telemetry_updated_just_now)
    minutes < 60L -> stringResource(R.string.telemetry_updated_minutes_ago, minutes)
    else -> stringResource(R.string.telemetry_updated_hours_ago, minutes / 60L)
}
