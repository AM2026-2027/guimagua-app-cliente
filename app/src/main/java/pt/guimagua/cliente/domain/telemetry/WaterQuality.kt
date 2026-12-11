package pt.guimagua.cliente.domain.telemetry

import pt.guimagua.cliente.domain.model.AlertThresholds
import pt.guimagua.cliente.domain.model.PoolTelemetry
import java.time.Duration
import java.time.Instant

/** Posição de um valor face ao intervalo recomendado. */
enum class ParameterStatus { IDEAL, LOW, HIGH, UNKNOWN }

/** Estado global da água mostrado ao cliente. */
enum class WaterQuality { GOOD, WARNING, OUT_OF_RANGE, STALE, NO_DATA }

data class WaterAssessment(
    val quality: WaterQuality,
    val ph: ParameterStatus,
    val chlorine: ParameterStatus,
    val temperature: ParameterStatus,
    /** Minutos desde o último envio; `null` se não houver hora de envio. */
    val minutesSinceUpdate: Long?,
) {
    /** Mostra o ponto vermelho no sino do header. */
    val needsAttention: Boolean
        get() = quality == WaterQuality.OUT_OF_RANGE || quality == WaterQuality.WARNING || quality == WaterQuality.STALE
}

/** Regras puras para classificar a água a partir da telemetria e dos limiares (D-11, D-12, D-22). */
object WaterQualityRules {

    /** D-22: valores com mais de 30 minutos são mostrados como desatualizados. */
    const val STALE_AFTER_MINUTES = 30L

    fun statusOf(value: Double?, min: Double, max: Double): ParameterStatus = when {
        value == null -> ParameterStatus.UNKNOWN
        value < min -> ParameterStatus.LOW
        value > max -> ParameterStatus.HIGH
        else -> ParameterStatus.IDEAL
    }

    fun minutesSince(updatedAt: Instant?, now: Instant): Long? =
        updatedAt?.let { Duration.between(it, now).toMinutes().coerceAtLeast(0) }

    fun evaluate(telemetry: PoolTelemetry?, thresholds: AlertThresholds, now: Instant): WaterAssessment {
        if (telemetry == null) {
            return WaterAssessment(
                quality = WaterQuality.NO_DATA,
                ph = ParameterStatus.UNKNOWN,
                chlorine = ParameterStatus.UNKNOWN,
                temperature = ParameterStatus.UNKNOWN,
                minutesSinceUpdate = null,
            )
        }
        val ph = statusOf(telemetry.phLevel, thresholds.phMin, thresholds.phMax)
        val chlorine = statusOf(telemetry.chlorinePpm, thresholds.chlorineMinPpm, thresholds.chlorineMaxPpm)
        val temperature = statusOf(telemetry.temperatureC, thresholds.temperatureMinC, thresholds.temperatureMaxC)
        val minutes = minutesSince(telemetry.updatedAt, now)

        val quality = when {
            ph == ParameterStatus.UNKNOWN && chlorine == ParameterStatus.UNKNOWN -> WaterQuality.NO_DATA
            // Sem hora de envio, ou com mais de 30 min, não se afirma nada sobre a água.
            minutes == null || minutes > STALE_AFTER_MINUTES -> WaterQuality.STALE
            // O pH e o cloro decidem se a água é segura para banho.
            ph.isOutOfRange() || chlorine.isOutOfRange() -> WaterQuality.OUT_OF_RANGE
            // A temperatura só afeta o conforto.
            temperature.isOutOfRange() -> WaterQuality.WARNING
            else -> WaterQuality.GOOD
        }
        return WaterAssessment(quality, ph, chlorine, temperature, minutes)
    }

    private fun ParameterStatus.isOutOfRange() = this == ParameterStatus.LOW || this == ParameterStatus.HIGH
}
