package pt.guimagua.cliente.data.auth

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import pt.guimagua.cliente.data.firestore.FirestoreCollections
import pt.guimagua.cliente.data.firestore.UserDto
import pt.guimagua.cliente.domain.auth.AuthError
import pt.guimagua.cliente.domain.auth.AuthException
import pt.guimagua.cliente.domain.auth.NewAccount
import pt.guimagua.cliente.domain.model.ClientUser
import pt.guimagua.cliente.domain.model.UserRole
import pt.guimagua.cliente.domain.repository.AuthRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException

/** Firebase Auth + documento `users/{uid}`. */
@Singleton
class FirebaseAuthRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
) : AuthRepository {

    override val isSignedIn: Boolean
        get() = auth.currentUser != null

    override val currentUserId: String?
        get() = auth.currentUser?.uid

    override val currentEmail: String?
        get() = auth.currentUser?.email

    override suspend fun signIn(email: String, password: String): Result<Unit> = runCatchingFirebase {
        auth.signInWithEmailAndPassword(email, password).await()
        Unit
    }

    override suspend fun register(account: NewAccount): Result<Unit> = runCatchingFirebase {
        val user = auth.createUserWithEmailAndPassword(account.email, account.password).await().user
            ?: throw AuthException(AuthError.UNKNOWN)
        try {
            // 1 escrita. As regras só deixam criar o próprio perfil com `role: client` e `is_active: true`.
            firestore.collection(FirestoreCollections.USERS).document(user.uid)
                .set(
                    mapOf(
                        "email" to account.email,
                        "name" to account.name,
                        "phone" to account.phone,
                        "role" to UserRole.CLIENT.firestoreValue,
                        "is_active" to true,
                        "created_at" to FieldValue.serverTimestamp(),
                        "updated_at" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
        } catch (error: Exception) {
            // Sem perfil, a conta não serve para nada: apaga-se para o cliente poder tentar de novo com o mesmo email.
            if (error !is CancellationException) runCatching { user.delete().await() }
            throw error
        }
        // Se o envio falhar, a conta fica criada e o cliente pode reenviar no ecrã seguinte.
        sendVerification()
    }

    override suspend fun sendEmailVerification(): Result<Unit> = runCatchingFirebase {
        val user = auth.currentUser ?: throw AuthException(AuthError.INVALID_CREDENTIALS)
        auth.useAppLanguage()
        user.sendEmailVerification().await()
        Unit
    }

    override suspend fun refreshEmailVerified(): Result<Boolean> = runCatchingFirebase {
        val user = auth.currentUser ?: throw AuthException(AuthError.INVALID_CREDENTIALS)
        user.reload().await()
        val verified = auth.currentUser?.isEmailVerified == true
        // O token guardado ainda diz `email_verified: false`; sem o renovar, as regras recusam a ficha.
        if (verified) user.getIdToken(true).await()
        verified
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> = runCatchingFirebase {
        auth.useAppLanguage()
        auth.sendPasswordResetEmail(email).await()
        Unit
    }

    override suspend fun currentUser(): Result<ClientUser?> = runCatchingFirebase {
        val uid = auth.currentUser?.uid ?: return@runCatchingFirebase null
        // 1 leitura.
        val snapshot = firestore.collection(FirestoreCollections.USERS).document(uid).get().await()
        snapshot.toObject(UserDto::class.java)?.toDomain()
    }

    override fun signOut() {
        auth.signOut()
    }

    private suspend fun sendVerification() {
        try {
            auth.useAppLanguage()
            auth.currentUser?.sendEmailVerification()?.await()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            // Ignorado: o ecrã "Confirme o seu email" tem o botão "Reenviar email".
        }
    }
}
