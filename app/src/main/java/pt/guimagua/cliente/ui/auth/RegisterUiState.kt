package pt.guimagua.cliente.ui.auth

import pt.guimagua.cliente.domain.auth.AccessFailure
import pt.guimagua.cliente.domain.auth.RegistrationErrors
import pt.guimagua.cliente.domain.auth.RegistrationForm

data class RegisterUiState(
    val form: RegistrationForm = RegistrationForm(),
    val errors: RegistrationErrors = RegistrationErrors(),
    val isPasswordVisible: Boolean = false,
    val failure: AccessFailure? = null,
    val isSubmitting: Boolean = false,
    /** Evento de navegação, consumido pelo ecrã com `onNavigationHandled`. */
    val destination: SessionDestination? = null,
)
