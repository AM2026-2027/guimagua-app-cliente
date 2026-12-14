package pt.guimagua.cliente.domain.model

/**
 * Limiares de alerta (`settings/alert_thresholds`, D-11), editados pelo admin no backoffice.
 * A salinidade não tem limiares: é mostrada só como informação.
 */
data class AlertThresholds(
    val phMin: Double,
    val phMax: Double,
    val chlorineMinPpm: Double,
    val chlorineMaxPpm: Double,
    val temperatureMinC: Double,
    val temperatureMaxC: Double,
) {
    companion object {
        /** Os mesmos valores por omissão do backoffice (`DEFAULT_THRESHOLDS`, RF-WEB05). */
        val DEFAULT = AlertThresholds(
            phMin = 7.2,
            phMax = 7.6,
            chlorineMinPpm = 1.0,
            chlorineMaxPpm = 2.0,
            temperatureMinC = 22.0,
            temperatureMaxC = 30.0,
        )

        /** Cada campo em falta ou inválido usa o valor por omissão, como o `resolveThresholds` do backoffice. */
        fun from(
            phMin: Double?,
            phMax: Double?,
            chlorineMinPpm: Double?,
            chlorineMaxPpm: Double?,
            temperatureMinC: Double?,
            temperatureMaxC: Double?,
        ): AlertThresholds = AlertThresholds(
            phMin = phMin.orDefault(DEFAULT.phMin),
            phMax = phMax.orDefault(DEFAULT.phMax),
            chlorineMinPpm = chlorineMinPpm.orDefault(DEFAULT.chlorineMinPpm),
            chlorineMaxPpm = chlorineMaxPpm.orDefault(DEFAULT.chlorineMaxPpm),
            temperatureMinC = temperatureMinC.orDefault(DEFAULT.temperatureMinC),
            temperatureMaxC = temperatureMaxC.orDefault(DEFAULT.temperatureMaxC),
        )

        private fun Double?.orDefault(default: Double): Double = this?.takeIf { it.isFinite() } ?: default
    }
}
