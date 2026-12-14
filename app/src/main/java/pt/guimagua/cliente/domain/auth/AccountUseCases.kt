package pt.guimagua.cliente.domain.auth

import pt.guimagua.cliente.domain.repository.AuthRepository
import pt.guimagua.cliente.domain.repository.ClientRepository
import javax.inject.Inject

sealed interface SignInResult {
    data class InvalidInput(val emailError: FieldError?, val passwordMissing: Boolean) : SignInResult
    data class Done(val step: SessionStep) : SignInResult
}

/** Entrar com email e palavra-passe; depois aplica as mesmas regras da abertura da app. */
class SignInUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val resolveSession: ResolveSessionUseCase,
) {
    suspend operator fun invoke(email: String, password: String): SignInResult {
        val emailError = ClientRules.validateEmail(email)
        val passwordMissing = password.isEmpty()
        if (emailError != null || passwordMissing) return SignInResult.InvalidInput(emailError, passwordMissing)

        authRepository.signIn(ClientRules.normalizeEmail(email), password).onFailure { error ->
            return SignInResult.Done(SessionStep.Denied(error.toAuthError().toAccessFailure()))
        }
        return SignInResult.Done(resolveSession())
    }
}

sealed interface RegisterResult {
    data class InvalidInput(val errors: RegistrationErrors) : RegisterResult
    data class Denied(val failure: AccessFailure) : RegisterResult
    /** Conta criada e email de verificação enviado. */
    data object Created : RegisterResult
}

/** Criar conta na app (D-08, card #93). A ficha só é ligada ou criada depois de o email estar confirmado. */
class RegisterUseCase @Inject constructor(
    private val authRepository: AuthRepository,
) {
    suspend operator fun invoke(form: RegistrationForm): RegisterResult {
        val errors = form.validate()
        if (!errors.isValid) return RegisterResult.InvalidInput(errors)
        return authRepository.register(form.toNewAccount()).fold(
            onSuccess = { RegisterResult.Created },
            onFailure = { RegisterResult.Denied(it.toAuthError().toAccessFailure()) },
        )
    }
}

sealed interface CompleteProfileResult {
    data class InvalidInput(val errors: ProfileErrors) : CompleteProfileResult
    /** A ficha não foi gravada; o formulário mantém os dados (RNF-GLB03). */
    data class Failed(val failure: AccessFailure) : CompleteProfileResult
    data class Done(val step: SessionStep) : CompleteProfileResult
}

/** "Os seus dados": cria a ficha do cliente que não existia no backoffice. */
class CompleteProfileUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val clientRepository: ClientRepository,
    private val resolveSession: ResolveSessionUseCase,
) {
    suspend operator fun invoke(form: ProfileForm): CompleteProfileResult {
        val errors = form.validate()
        if (!errors.isValid) return CompleteProfileResult.InvalidInput(errors)

        val user = authRepository.currentUser().getOrElse { error ->
            return CompleteProfileResult.Failed(error.toAuthError().toAccessFailure())
        } ?: return CompleteProfileResult.Done(SessionStep.SignedOut)

        clientRepository.create(form.toNewClient(user.id, user.name, user.email, user.phone)).onFailure { error ->
            return CompleteProfileResult.Failed(error.toAuthError().toAccessFailure())
        }
        return CompleteProfileResult.Done(resolveSession())
    }
}

/** "Esqueceu-se da palavra-passe?": envia o link do Firebase para o email escrito no login. */
class SendPasswordResetUseCase @Inject constructor(
    private val authRepository: AuthRepository,
) {
    sealed interface Result {
        data class InvalidEmail(val error: FieldError) : Result
        data class Failed(val failure: AccessFailure) : Result
        data object Sent : Result
    }

    suspend operator fun invoke(email: String): Result {
        ClientRules.validateEmail(email)?.let { return Result.InvalidEmail(it) }
        return authRepository.sendPasswordReset(ClientRules.normalizeEmail(email)).fold(
            onSuccess = { Result.Sent },
            onFailure = { Result.Failed(it.toAuthError().toAccessFailure()) },
        )
    }
}
