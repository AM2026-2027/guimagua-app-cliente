package pt.guimagua.cliente.domain.repository

import pt.guimagua.cliente.domain.auth.NewClient
import pt.guimagua.cliente.domain.auth.ProfileUpdate
import pt.guimagua.cliente.domain.model.Client

/** Fichas de clientes (`clients`). */
interface ClientRepository {
    /** Ficha já ligada à conta. */
    suspend fun findByUserId(userId: String): Result<Client?>

    /** Ficha com o email da conta (criada no backoffice). As regras só deixam ler com o email confirmado. */
    suspend fun findByEmail(email: String): Result<Client?>

    /** Liga a ficha criada no backoffice à conta (`user_id`). */
    suspend fun link(clientId: String, userId: String): Result<Unit>

    /** Cria a ficha com o próximo número de cliente (`settings/counters`), numa transação. */
    suspend fun create(client: NewClient): Result<Unit>

    /** Dados pessoais e de faturação alterados pelo próprio cliente no Perfil. */
    suspend fun updateProfile(clientId: String, update: ProfileUpdate): Result<Unit>
}
