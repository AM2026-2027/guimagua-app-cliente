package pt.guimagua.cliente.domain.auth

import pt.guimagua.cliente.domain.repository.AuthRepository
import pt.guimagua.cliente.domain.repository.ClientRepository
import javax.inject.Inject

/**
 * Decide o passo seguinte da sessão: entrar, confirmar o email, preencher os dados ou o início.
 * Liga a conta à ficha criada no backoffice quando o email coincide (D-08) e só depois de o email
 * estar confirmado, para ninguém ficar com a ficha de outra pessoa.
 * Sem rede, a sessão fica guardada e a pessoa vê o login com o aviso de falta de ligação; nos outros
 * erros a sessão é terminada, para não ficar a meio.
 */
class ResolveSessionUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val clientRepository: ClientRepository,
) {
    suspend operator fun invoke(): SessionStep {
        if (!authRepository.isSignedIn) return SessionStep.SignedOut

        val user = authRepository.currentUser().getOrElse { return deny(it) }
        accountFailure(user)?.let { failure ->
            authRepository.signOut()
            return SessionStep.Denied(failure)
        }
        checkNotNull(user)

        val verified = authRepository.refreshEmailVerified().getOrElse { return deny(it) }
        if (!verified) return SessionStep.VerifyEmail

        val linked = clientRepository.findByUserId(user.id).getOrElse { return deny(it) }
        val byEmail = if (linked == null) {
            clientRepository.findByEmail(user.email).getOrElse { return deny(it) }
        } else {
            null
        }

        val client = when (val decision = decideClient(user.id, linked, byEmail)) {
            is ClientDecision.Use -> decision.client
            is ClientDecision.Link -> {
                clientRepository.link(decision.client.id, user.id).getOrElse { return deny(it) }
                decision.client.copy(userId = user.id)
            }
            ClientDecision.Create -> return SessionStep.CompleteProfile
            ClientDecision.Conflict -> return deny(AccessFailure.EMAIL_LINKED_ELSEWHERE)
        }

        // Ficha desativada no backoffice: a conta fica ligada, mas não entra.
        if (!client.isActive) return deny(AccessFailure.INACTIVE)
        return SessionStep.Ready(client)
    }

    private fun deny(error: Throwable): SessionStep = deny(error.toAuthError().toAccessFailure())

    private fun deny(failure: AccessFailure): SessionStep {
        if (failure != AccessFailure.NETWORK) authRepository.signOut()
        return SessionStep.Denied(failure)
    }
}
