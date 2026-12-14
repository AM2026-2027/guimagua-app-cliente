package pt.guimagua.cliente.domain.repository

import pt.guimagua.cliente.domain.model.Pool

/** Piscinas ativas do cliente (`pools` com o `client_id` da ficha). */
interface PoolRepository {
    suspend fun activePools(clientId: String): Result<List<Pool>>
}
