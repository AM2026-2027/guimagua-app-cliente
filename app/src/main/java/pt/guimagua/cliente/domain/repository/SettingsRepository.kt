package pt.guimagua.cliente.domain.repository

import pt.guimagua.cliente.domain.model.AlertThresholds

/** Limiares de alerta (`settings/alert_thresholds`); sem documento, os valores por omissão. */
interface SettingsRepository {
    suspend fun alertThresholds(): Result<AlertThresholds>
}
