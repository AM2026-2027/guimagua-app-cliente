package pt.guimagua.cliente.domain.repository

import kotlinx.coroutines.flow.Flow
import pt.guimagua.cliente.domain.model.PoolTelemetry

interface TelemetryRepository {
    /** Valores em tempo real da piscina; emite `null` se ainda não houver documento. Termina com erro se a leitura falhar. */
    fun observe(poolId: String): Flow<PoolTelemetry?>
}
