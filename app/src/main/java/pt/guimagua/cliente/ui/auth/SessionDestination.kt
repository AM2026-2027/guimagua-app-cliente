package pt.guimagua.cliente.ui.auth

import pt.guimagua.cliente.domain.auth.AccessFailure
import pt.guimagua.cliente.domain.auth.SessionStep

/** Para onde a navegação segue depois de decidir o estado da sessão. */
sealed interface SessionDestination {
    /** `notice` é o aviso a mostrar no login (ex.: conta inativa). */
    data class Login(val notice: AccessFailure? = null) : SessionDestination
    data object VerifyEmail : SessionDestination
    data object CompleteProfile : SessionDestination
    data object Home : SessionDestination
}

fun SessionStep.toDestination(): SessionDestination = when (this) {
    SessionStep.SignedOut -> SessionDestination.Login()
    is SessionStep.Denied -> SessionDestination.Login(failure)
    SessionStep.VerifyEmail -> SessionDestination.VerifyEmail
    SessionStep.CompleteProfile -> SessionDestination.CompleteProfile
    is SessionStep.Ready -> SessionDestination.Home
}
