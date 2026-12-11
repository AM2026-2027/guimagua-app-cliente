package pt.guimagua.cliente.ui.profile

import pt.guimagua.cliente.domain.client.ClientFormField
import pt.guimagua.cliente.domain.client.ClientNames
import pt.guimagua.cliente.domain.client.ClientValidationError
import pt.guimagua.cliente.domain.model.Client
import pt.guimagua.cliente.domain.model.Pool

/** Estado imutável do ecrã Perfil & Definições. */
data class ProfileUiState(
    val isLoading: Boolean = true,
    val isSignedIn: Boolean = true,
    val client: Client? = null,
    val pools: List<Pool> = emptyList(),
    val hasError: Boolean = false,
    val isEditing: Boolean = false,
    val editName: String = "",
    val editPhone: String = "",
    val editAddress: String = "",
    val editNif: String = "",
    val validationErrors: Map<ClientFormField, ClientValidationError> = emptyMap(),
    val isSaving: Boolean = false,
    val saveError: Boolean = false,
    val saveSuccess: Boolean = false,
) {
    /** Iniciais derivadas do nome do cliente. */
    val initials: String
        get() = client?.name?.let(ClientNames::initials).orEmpty()
}
