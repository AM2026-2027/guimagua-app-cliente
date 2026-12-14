package pt.guimagua.cliente.ui.auth

import pt.guimagua.cliente.domain.auth.AccessFailure
import pt.guimagua.cliente.domain.auth.FieldError

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val emailError: FieldError? = null,
    val isPasswordMissing: Boolean = false,
    /** Erro geral do formulário ou aviso vindo de outro ecrã (ex.: conta inativa). */
    val failure: AccessFailure? = null,
    /** O link para escolher uma palavra-passe nova foi pedido. */
    val isResetSent: Boolean = false,
    val isSubmitting: Boolean = false,
    /** Evento de navegação, consumido pelo ecrã com `onNavigationHandled`. */
    val destination: SessionDestination? = null,
)
