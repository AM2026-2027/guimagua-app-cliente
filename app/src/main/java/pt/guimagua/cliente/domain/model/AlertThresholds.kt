package pt.guimagua.cliente.domain.model

/** Limiares de alerta (`settings/alert_thresholds`, D-11), editados pelo admin no backoffice. */
data class AlertThresholds(
    val phMin: Double,
    val phMax: Double,
    val chlorineMinPpm: Double,
    val chlorineMaxPpm: Double,
    val temperatureMinC: Double,
    val temperatureMaxC: Double,
) {
    companion object {
        /**
         * Usados só se o documento ainda não existir. pH 7,2–7,6 são os valores iniciais do RF-WEB05;
         * o cloro e a temperatura ficam dentro dos intervalos válidos do modelo (0,5–3,0 ppm e 0–45 °C).
         */
        val DEFAULT = AlertThresholds(
            phMin = 7.2,
            phMax = 7.6,
            chlorineMinPpm = 1.0,
            chlorineMaxPpm = 3.0,
            temperatureMinC = 24.0,
            temperatureMaxC = 30.0,
        )
    }
}
