package pt.guimagua.cliente.ui.navigation

import pt.guimagua.cliente.domain.auth.AccessFailure
import pt.guimagua.cliente.ui.auth.SessionDestination

/** Rotas da navegação principal. */
object Routes {
    const val START = "start"

    const val LOGIN_NOTICE_ARG = "notice"
    const val LOGIN = "login?$LOGIN_NOTICE_ARG={$LOGIN_NOTICE_ARG}"

    const val REGISTER = "register"
    const val VERIFY_EMAIL = "verify_email"
    const val COMPLETE_PROFILE = "complete_profile"
    const val HOME = "home"

    /** O aviso (ex.: conta inativa) vai na rota para o login o mostrar. */
    fun login(notice: AccessFailure? = null): String =
        if (notice == null) "login" else "login?$LOGIN_NOTICE_ARG=${notice.name}"

    fun of(destination: SessionDestination): String = when (destination) {
        is SessionDestination.Login -> login(destination.notice)
        SessionDestination.VerifyEmail -> VERIFY_EMAIL
        SessionDestination.CompleteProfile -> COMPLETE_PROFILE
        SessionDestination.Home -> HOME
    }
}
