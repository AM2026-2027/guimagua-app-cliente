package pt.guimagua.cliente.domain.repository

import kotlinx.coroutines.flow.Flow
import pt.guimagua.cliente.domain.model.PoolTelemetry

/** Telemetria em tempo real de uma piscina; `null` quando ainda não há documento. */
interface TelemetryRepository {
    fun observe(poolId: String): Flow<PoolTelemetry?>
}
