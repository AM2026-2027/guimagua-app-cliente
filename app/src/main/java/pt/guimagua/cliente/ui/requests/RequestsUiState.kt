package pt.guimagua.cliente.ui.requests

import pt.guimagua.cliente.domain.auth.AccessFailure
import pt.guimagua.cliente.domain.model.Pool
import pt.guimagua.cliente.domain.requests.ClientTicket
import pt.guimagua.cliente.domain.requests.PendingPhoto
import pt.guimagua.cliente.domain.requests.RequestErrors
import pt.guimagua.cliente.domain.requests.RequestForm
import pt.guimagua.cliente.ui.auth.SessionDestination
import java.time.Instant

data class RequestsUiState(
    val isLoading: Boolean = true,
    /** Erro ao abrir o separador; o ecrã mostra "Tentar de novo". */
    val failure: AccessFailure? = null,
    val pools: List<Pool> = emptyList(),
    val tickets: List<ClientTicket> = emptyList(),
    /** Cursor da página seguinte; `null` quando já não há mais pedidos. */
    val nextAfter: Instant? = null,
    val isLoadingMore: Boolean = false,
    val loadMoreFailure: AccessFailure? = null,
    /** Formulário "Novo pedido"; `null` com a folha fechada. */
    val form: RequestForm? = null,
    val formErrors: RequestErrors = RequestErrors(),
    val isSubmitting: Boolean = false,
    /** Erro ao gravar; o que o cliente escreveu fica no formulário (RNF-GLB03). */
    val submitFailure: AccessFailure? = null,
    /** Não foi possível usar a câmara ou ler a fotografia escolhida. */
    val photoFailure: Boolean = false,
    /** Fotografias de um pedido já gravado que ficaram por enviar ("Tentar de novo"). */
    val failedPhotos: List<PendingPhoto> = emptyList(),
    val isRetryingPhotos: Boolean = false,
    /** Evento: pedido gravado (o ecrã mostra a confirmação e chama `onSentShown`). */
    val sent: Boolean = false,
    val destination: SessionDestination? = null,
) {
    fun poolLabel(poolId: String): String? = pools.firstOrNull { it.id == poolId }?.label
}
