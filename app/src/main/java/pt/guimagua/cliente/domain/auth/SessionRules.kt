package pt.guimagua.cliente.domain.auth

import pt.guimagua.cliente.domain.model.Client
import pt.guimagua.cliente.domain.model.ClientUser
import pt.guimagua.cliente.domain.model.UserRole

/** Passo seguinte da sessão, decidido ao abrir a app e depois de cada ação da conta. */
sealed interface SessionStep {
    data object SignedOut : SessionStep
    data class Denied(val failure: AccessFailure) : SessionStep
    data object VerifyEmail : SessionStep
    data object CompleteProfile : SessionStep
    data class Ready(val client: Client) : SessionStep
}

/**
 * Só entram contas `client` ativas (D-18). O perfil é verificado antes do estado, para uma conta da
 * equipa ver sempre "não é de cliente" e não "conta desativada".
 */
fun accountFailure(user: ClientUser?): AccessFailure? = when {
    user == null -> AccessFailure.PROFILE_NOT_FOUND
    user.role != UserRole.CLIENT -> AccessFailure.NOT_A_CLIENT
    !user.isActive -> AccessFailure.INACTIVE
    else -> null
}

/** O que fazer com as fichas encontradas para a conta. */
sealed interface ClientDecision {
    data class Use(val client: Client) : ClientDecision
    /** Ficha criada no backoffice com o mesmo email e ainda sem conta. */
    data class Link(val client: Client) : ClientDecision
    /** Não há ficha: o cliente preenche "Os seus dados". */
    data object Create : ClientDecision
    /** A ficha com este email já pertence a outra conta. */
    data object Conflict : ClientDecision
}

fun decideClient(userId: String, linked: Client?, byEmail: Client?): ClientDecision = when {
    linked != null -> ClientDecision.Use(linked)
    byEmail == null -> ClientDecision.Create
    byEmail.userId == null -> ClientDecision.Link(byEmail)
    byEmail.userId == userId -> ClientDecision.Use(byEmail)
    else -> ClientDecision.Conflict
}
