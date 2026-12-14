package pt.guimagua.cliente.domain.model

import java.time.Instant

/** Valores medidos na água. */
enum class WaterMetric { PH, CHLORINE, TEMPERATURE, SALINITY }

/** Um envio do sensor (atual ou da lista das últimas 10). Cada valor pode faltar. */
data class WaterSample(
    val phLevel: Double?,
    val chlorinePpm: Double?,
    val temperatureC: Double?,
    val salinityGl: Double?,
) {
    fun valueOf(metric: WaterMetric): Double? = when (metric) {
        WaterMetric.PH -> phLevel
        WaterMetric.CHLORINE -> chlorinePpm
        WaterMetric.TEMPERATURE -> temperatureC
        WaterMetric.SALINITY -> salinityGl
    }
}

/**
 * Telemetria da piscina (`pool_telemetry/{poolId}`, D-22), escrita pelo simulador e, mais tarde, pelos sensores.
 * `recent` tem as últimas 10 leituras, da mais recente para a mais antiga.
 */
data class PoolTelemetry(
    val poolId: String,
    val current: WaterSample,
    /** `simulator` nesta fase, `sensor` quando houver sensores. */
    val source: String,
    val updatedAt: Instant?,
    val recent: List<WaterSample>,
)
