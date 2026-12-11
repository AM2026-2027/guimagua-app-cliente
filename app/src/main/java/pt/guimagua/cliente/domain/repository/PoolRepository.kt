package pt.guimagua.cliente.domain.repository

import pt.guimagua.cliente.domain.model.Pool

interface PoolRepository {
    /** Piscinas ativas do cliente, ordenadas pelo nome. */
    suspend fun activePoolsOf(clientId: String): Result<List<Pool>>
}
