package pt.guimagua.cliente.domain.repository

import pt.guimagua.cliente.domain.model.AlertThresholds

interface SettingsRepository {
    /** Limiares de alerta, lidos uma vez por sessão. Sem documento, devolve [AlertThresholds.DEFAULT]. */
    suspend fun alertThresholds(): Result<AlertThresholds>
}
