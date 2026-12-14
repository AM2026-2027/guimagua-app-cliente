package pt.guimagua.cliente.domain.repository

import pt.guimagua.cliente.domain.auth.NewAccount
import pt.guimagua.cliente.domain.model.ClientUser

/** Conta do cliente: Firebase Auth e o perfil `users/{uid}`. */
interface AuthRepository {
    val isSignedIn: Boolean

    /** `uid` da sessão atual. */
    val currentUserId: String?

    /** Email da sessão atual, para o ecrã "Confirme o seu email". */
    val currentEmail: String?

    suspend fun signIn(email: String, password: String): Result<Unit>

    /** Cria a conta no Firebase Auth e o perfil `users/{uid}` (`role: client`) e envia o email de verificação. */
    suspend fun register(account: NewAccount): Result<Unit>

    suspend fun sendEmailVerification(): Result<Unit>

    /**
     * Volta a ler a conta no Firebase Auth e diz se o email já foi confirmado. Renova também o token,
     * para as regras do Firestore verem `email_verified`.
     */
    suspend fun refreshEmailVerified(): Result<Boolean>

    suspend fun sendPasswordReset(email: String): Result<Unit>

    /** Perfil `users/{uid}` da sessão atual; `null` sem sessão ou sem documento. */
    suspend fun currentUser(): Result<ClientUser?>

    fun signOut()
}
