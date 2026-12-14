package pt.guimagua.cliente.ui.auth

import pt.guimagua.cliente.domain.auth.AccessFailure
import pt.guimagua.cliente.domain.auth.ProfileErrors
import pt.guimagua.cliente.domain.auth.ProfileForm

data class CompleteProfileUiState(
    val form: ProfileForm = ProfileForm(),
    val errors: ProfileErrors = ProfileErrors(),
    val failure: AccessFailure? = null,
    val isSubmitting: Boolean = false,
    /** Evento de navegação, consumido pelo ecrã com `onNavigationHandled`. */
    val destination: SessionDestination? = null,
)
