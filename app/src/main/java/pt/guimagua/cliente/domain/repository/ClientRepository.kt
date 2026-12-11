package pt.guimagua.cliente.domain.repository

import pt.guimagua.cliente.domain.model.Client

interface ClientRepository {
    /** `true` se há uma sessão iniciada no Firebase Auth. */
    val isSignedIn: Boolean

    /** Cliente ligado à conta com sessão (`clients.user_id == uid`); `null` sem sessão ou sem ficha de cliente. */
    suspend fun currentClient(): Result<Client?>

    /** Atualiza os dados pessoais e de faturação do próprio cliente. */
    suspend fun updateProfile(
        clientId: String,
        name: String,
        phone: String,
        address: String,
        nif: String?,
    ): Result<Unit>

    /** Termina a sessão atual no Firebase Auth. */
    fun signOut()
}
