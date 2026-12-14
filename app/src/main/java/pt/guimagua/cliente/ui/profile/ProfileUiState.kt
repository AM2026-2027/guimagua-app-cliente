package pt.guimagua.cliente.ui.profile

import pt.guimagua.cliente.domain.auth.AccessFailure
import pt.guimagua.cliente.domain.auth.BillingErrors
import pt.guimagua.cliente.domain.auth.BillingForm
import pt.guimagua.cliente.domain.auth.ClientRules
import pt.guimagua.cliente.domain.model.Client
import pt.guimagua.cliente.domain.model.Pool
import pt.guimagua.cliente.ui.auth.SessionDestination

data class ProfileUiState(
    val isLoading: Boolean = true,
    /** Erro ao ler a ficha; o ecrã mostra "Tentar de novo". */
    val failure: AccessFailure? = null,
    val client: Client? = null,
    val pools: List<Pool> = emptyList(),
    /** Formulário da folha de edição; `null` com a folha fechada. */
    val editForm: BillingForm? = null,
    val editErrors: BillingErrors = BillingErrors(),
    val isSaving: Boolean = false,
    /** Erro ao gravar; os dados escritos ficam no formulário (RNF-GLB03). */
    val saveFailure: AccessFailure? = null,
    /** Evento: dados gravados (o ecrã mostra a confirmação e chama `onSavedShown`). */
    val saved: Boolean = false,
    /** Evento de navegação, consumido pelo ecrã com `onNavigationHandled`. */
    val destination: SessionDestination? = null,
) {
    val initials: String
        get() = client?.name?.let(ClientRules::initials).orEmpty()
}
