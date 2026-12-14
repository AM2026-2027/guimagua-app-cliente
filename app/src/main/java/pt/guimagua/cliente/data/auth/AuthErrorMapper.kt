package pt.guimagua.cliente.data.auth

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.storage.StorageException
import kotlin.coroutines.cancellation.CancellationException
import pt.guimagua.cliente.domain.auth.AuthError
import pt.guimagua.cliente.domain.auth.AuthException

/** Converte as exceções do Firebase em erros do domínio, para a UI não depender do Firebase. */
internal object AuthErrorMapper {

    fun toAuthException(error: Throwable): AuthException = when (error) {
        is AuthException -> error
        else -> AuthException(toAuthError(error), error)
    }

    private fun toAuthError(error: Throwable): AuthError = when (error) {
        // A palavra-passe fraca é uma subclasse das credenciais inválidas: tem de vir primeiro.
        is FirebaseAuthWeakPasswordException -> AuthError.WEAK_PASSWORD
        is FirebaseAuthUserCollisionException -> AuthError.EMAIL_IN_USE
        is FirebaseAuthInvalidCredentialsException ->
            if (error.errorCode == "ERROR_INVALID_EMAIL") AuthError.INVALID_EMAIL else AuthError.INVALID_CREDENTIALS
        is FirebaseAuthInvalidUserException ->
            if (error.errorCode == "ERROR_USER_DISABLED") AuthError.ACCOUNT_DISABLED else AuthError.INVALID_CREDENTIALS
        is FirebaseTooManyRequestsException -> AuthError.TOO_MANY_ATTEMPTS
        is FirebaseNetworkException -> AuthError.NETWORK
        is FirebaseFirestoreException -> when (error.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED -> AuthError.PERMISSION_DENIED
            FirebaseFirestoreException.Code.UNAVAILABLE -> AuthError.NETWORK
            else -> AuthError.UNKNOWN
        }
        is StorageException -> when (error.errorCode) {
            StorageException.ERROR_NOT_AUTHORIZED, StorageException.ERROR_NOT_AUTHENTICATED -> AuthError.PERMISSION_DENIED
            StorageException.ERROR_RETRY_LIMIT_EXCEEDED -> AuthError.NETWORK
            else -> if (error.isRecoverableException) AuthError.NETWORK else AuthError.UNKNOWN
        }
        else -> AuthError.UNKNOWN
    }
}

/** Corre um pedido ao Firebase e devolve `Result`, com os erros já convertidos para o domínio. */
internal suspend fun <T> runCatchingFirebase(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (cancellation: CancellationException) {
    throw cancellation
} catch (error: Exception) {
    Result.failure(AuthErrorMapper.toAuthException(error))
}
