package pt.guimagua.cliente.domain.telemetry

import pt.guimagua.cliente.domain.model.AlertThresholds
import pt.guimagua.cliente.domain.model.PoolTelemetry
import pt.guimagua.cliente.domain.model.Visit
import pt.guimagua.cliente.domain.model.WaterMetric
import java.time.Duration
import java.time.Instant

/** Estado de um valor face aos limiares. `INFO` = sem limiares (salinidade). */
enum class MetricLevel { GOOD, LOW, HIGH, INFO }

data class MetricState(
    val metric: WaterMetric,
    val value: Double?,
    /** Intervalo ideal; `null` para a salinidade. */
    val idealMin: Double?,
    val idealMax: Double?,
    val level: MetricLevel?,
    /** Valores das últimas leituras, da mais antiga para a mais recente, para o mini gráfico. */
    val history: List<Double>,
)

data class WaterState(
    /** Minutos desde o último envio; `null` sem data. */
    val ageMinutes: Long?,
    /** Mais de 30 minutos sem envios (simulador ou sensor parado), ou sem data. */
    val isStale: Boolean,
    val metrics: List<MetricState>,
    /** Valores fora dos limiares. Com dados antigos não há alertas, como no backoffice. */
    val alerts: List<MetricState>,
)

/** Regras da telemetria na App Cliente (RF-CLI01, D-22), iguais às do dashboard do backoffice. */
object WaterRules {
    /** A telemetria só conta com 30 minutos ou menos (backoffice e App Guimágua). */
    val MAX_AGE: Duration = Duration.ofMinutes(30)

    fun ageMinutes(updatedAt: Instant?, now: Instant): Long? =
        updatedAt?.let { Duration.between(it, now).toMinutes().coerceAtLeast(0) }

    fun isStale(updatedAt: Instant?, now: Instant): Boolean {
        val age = ageMinutes(updatedAt, now) ?: return true
        return age > MAX_AGE.toMinutes()
    }

    fun idealRange(metric: WaterMetric, thresholds: AlertThresholds): ClosedFloatingPointRange<Double>? = when (metric) {
        WaterMetric.PH -> thresholds.phMin..thresholds.phMax
        WaterMetric.CHLORINE -> thresholds.chlorineMinPpm..thresholds.chlorineMaxPpm
        WaterMetric.TEMPERATURE -> thresholds.temperatureMinC..thresholds.temperatureMaxC
        WaterMetric.SALINITY -> null
    }

    fun level(value: Double?, range: ClosedFloatingPointRange<Double>?): MetricLevel? = when {
        value == null -> null
        range == null -> MetricLevel.INFO
        value < range.start -> MetricLevel.LOW
        value > range.endInclusive -> MetricLevel.HIGH
        else -> MetricLevel.GOOD
    }

    /**
     * Estado da água da piscina. A salinidade só aparece quando o sensor a envia.
     * Com dados antigos os valores continuam visíveis, mas sem alertas.
     */
    fun evaluate(telemetry: PoolTelemetry, thresholds: AlertThresholds, now: Instant): WaterState {
        val stale = isStale(telemetry.updatedAt, now)
        val metrics = WaterMetric.entries.mapNotNull { metric ->
            val value = telemetry.current.valueOf(metric)
            val history = telemetry.recent.asReversed().mapNotNull { it.valueOf(metric) }
            if (metric == WaterMetric.SALINITY && value == null && history.isEmpty()) return@mapNotNull null
            val range = idealRange(metric, thresholds)
            MetricState(
                metric = metric,
                value = value,
                idealMin = range?.start,
                idealMax = range?.endInclusive,
                level = level(value, range),
                history = history,
            )
        }
        val alerts = if (stale) emptyList() else metrics.filter { it.level == MetricLevel.LOW || it.level == MetricLevel.HIGH }
        return WaterState(ageMinutes(telemetry.updatedAt, now), stale, metrics, alerts)
    }

    /** Próxima visita agendada da piscina: a primeira `scheduled` a partir de agora. */
    fun nextVisit(visits: List<Visit>, poolId: String, now: Instant): Visit? =
        visits.filter { it.poolId == poolId && it.isScheduled && !it.date.isBefore(now) }.minByOrNull { it.date }
}
