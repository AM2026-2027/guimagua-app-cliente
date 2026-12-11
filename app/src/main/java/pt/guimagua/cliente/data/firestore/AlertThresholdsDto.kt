package pt.guimagua.cliente.data.firestore

import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import pt.guimagua.cliente.domain.model.AlertThresholds

/** Documento `settings/alert_thresholds` (D-11). Campos em falta usam os valores por omissão. */
@IgnoreExtraProperties
data class AlertThresholdsDto(
    @get:PropertyName("ph_min") @set:PropertyName("ph_min") var phMin: Double? = null,
    @get:PropertyName("ph_max") @set:PropertyName("ph_max") var phMax: Double? = null,
    @get:PropertyName("chlorine_min_ppm") @set:PropertyName("chlorine_min_ppm") var chlorineMinPpm: Double? = null,
    @get:PropertyName("chlorine_max_ppm") @set:PropertyName("chlorine_max_ppm") var chlorineMaxPpm: Double? = null,
    @get:PropertyName("temperature_min_c") @set:PropertyName("temperature_min_c") var temperatureMinC: Double? = null,
    @get:PropertyName("temperature_max_c") @set:PropertyName("temperature_max_c") var temperatureMaxC: Double? = null,
) {
    fun toDomain(): AlertThresholds {
        val defaults = AlertThresholds.DEFAULT
        return AlertThresholds(
            phMin = phMin ?: defaults.phMin,
            phMax = phMax ?: defaults.phMax,
            chlorineMinPpm = chlorineMinPpm ?: defaults.chlorineMinPpm,
            chlorineMaxPpm = chlorineMaxPpm ?: defaults.chlorineMaxPpm,
            temperatureMinC = temperatureMinC ?: defaults.temperatureMinC,
            temperatureMaxC = temperatureMaxC ?: defaults.temperatureMaxC,
        )
    }
}
