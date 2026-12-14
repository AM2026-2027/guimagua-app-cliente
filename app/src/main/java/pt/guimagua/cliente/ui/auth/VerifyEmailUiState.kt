package pt.guimagua.cliente.ui.auth

import pt.guimagua.cliente.domain.auth.AccessFailure

data class VerifyEmailUiState(
    val email: String? = null,
    /** Carregou em "Já confirmei", mas o email ainda não está confirmado. */
    val isNotYetVerified: Boolean = false,
    val isResent: Boolean = false,
    val failure: AccessFailure? = null,
    val isBusy: Boolean = false,
    /** Evento de navegação, consumido pelo ecrã com `onNavigationHandled`. */
    val destination: SessionDestination? = null,
)
