package pt.guimagua.cliente.ui.requests

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.guimagua.cliente.domain.auth.toAccessFailure
import pt.guimagua.cliente.domain.auth.toAuthError
import pt.guimagua.cliente.domain.repository.AuthRepository
import pt.guimagua.cliente.domain.repository.CameraFile
import pt.guimagua.cliente.domain.repository.ClientRepository
import pt.guimagua.cliente.domain.repository.PhotoStorage
import pt.guimagua.cliente.domain.repository.PoolRepository
import pt.guimagua.cliente.domain.repository.TicketRepository
import pt.guimagua.cliente.domain.requests.PreparedRequest
import pt.guimagua.cliente.domain.requests.RequestErrors
import pt.guimagua.cliente.domain.requests.RequestForm
import pt.guimagua.cliente.domain.requests.RequestRules
import pt.guimagua.cliente.domain.requests.RequestType
import pt.guimagua.cliente.domain.requests.SubmitRequestUseCase
import pt.guimagua.cliente.domain.requests.SubmitResult
import pt.guimagua.cliente.ui.auth.SessionDestination
import javax.inject.Inject

/** Separador Serviços (RF-CLI02): "Os meus pedidos" e o formulário "Novo pedido". */
@HiltViewModel
class RequestsViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val clientRepository: ClientRepository,
    private val poolRepository: PoolRepository,
    private val ticketRepository: TicketRepository,
    private val photoStorage: PhotoStorage,
    private val submitRequest: SubmitRequestUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RequestsUiState())
    val uiState: StateFlow<RequestsUiState> = _uiState.asStateFlow()

    private var clientId: String? = null
    private var userId: String? = null

    /** Pedido já preparado: repetir o envio do mesmo formulário usa o mesmo ticket (não duplica). */
    private var prepared: PreparedRequest? = null
    private var pendingCamera: CameraFile? = null

    init {
        load()
    }

    fun load() {
        _uiState.update { it.copy(isLoading = true, failure = null) }
        viewModelScope.launch {
            val uid = authRepository.currentUserId ?: return@launch signedOut()
            val client = clientRepository.findByUserId(uid).getOrElse { return@launch failed(it) }
                ?: return@launch signedOut()
            val pools = poolRepository.activePools(client.id).getOrElse { return@launch failed(it) }
            clientId = client.id
            userId = uid
            _uiState.update { state ->
                // Um pedido aberto antes de a lista carregar (ex.: a partir do Início) fica com a piscina certa.
                val form = state.form?.let { it.copy(poolId = it.poolId ?: pools.singleOrNull()?.id) }
                state.copy(pools = pools, form = form)
            }
            loadFirstPage()
        }
    }

    private suspend fun loadFirstPage() {
        val id = clientId ?: return
        ticketRepository.page(id, after = null, limit = PAGE_SIZE)
            .onSuccess { page ->
                _uiState.update {
                    it.copy(isLoading = false, failure = null, tickets = page.tickets, nextAfter = page.nextAfter)
                }
            }
            .onFailure { failed(it) }
    }

    fun loadMore() {
        val state = _uiState.value
        val id = clientId ?: return
        val after = state.nextAfter ?: return
        if (state.isLoadingMore) return
        _uiState.update { it.copy(isLoadingMore = true, loadMoreFailure = null) }
        viewModelScope.launch {
            ticketRepository.page(id, after, PAGE_SIZE)
                .onSuccess { page ->
                    _uiState.update {
                        it.copy(isLoadingMore = false, tickets = it.tickets + page.tickets, nextAfter = page.nextAfter)
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isLoadingMore = false, loadMoreFailure = error.toAuthError().toAccessFailure())
                    }
                }
        }
    }

    /** Abre "Novo pedido". Do Início chega com o tipo Avaria e a piscina escolhida. */
    fun onNewRequest(type: RequestType = RequestType.BREAKDOWN, poolId: String? = null) {
        if (_uiState.value.form != null) return
        val pools = _uiState.value.pools
        val pool = poolId?.takeIf { id -> pools.isEmpty() || pools.any { it.id == id } } ?: pools.singleOrNull()?.id
        _uiState.update {
            it.copy(
                form = RequestForm(type = type, poolId = pool),
                formErrors = RequestErrors(),
                submitFailure = null,
                photoFailure = false,
            )
        }
    }

    fun onFormChange(form: RequestForm) {
        _uiState.update { state ->
            val previous = state.form
            // Ao mexer num campo, o erro desse campo desaparece.
            val errors = state.formErrors.copy(
                pool = state.formErrors.pool.takeIf { previous?.poolId == form.poolId },
                description = state.formErrors.description.takeIf { previous?.description == form.description },
                photos = state.formErrors.photos.takeIf { previous?.photos == form.photos },
            )
            state.copy(form = form, formErrors = errors, submitFailure = null)
        }
    }

    /** Ficheiro para a app de câmara; `null` se não for possível criá-lo. */
    fun startCamera(): CameraFile? = photoStorage.newCameraFile()
        .onSuccess { pendingCamera = it }
        .onFailure { _uiState.update { it.copy(photoFailure = true) } }
        .getOrNull()

    fun onCameraResult(success: Boolean) {
        val file = pendingCamera ?: return
        pendingCamera = null
        if (success) addPhoto(file.localPath) else photoStorage.discard(file.localPath)
    }

    fun onCameraUnavailable() {
        pendingCamera?.let { photoStorage.discard(it.localPath) }
        pendingCamera = null
        _uiState.update { it.copy(photoFailure = true) }
    }

    fun onPhotoPicked(contentUri: String) {
        viewModelScope.launch {
            photoStorage.importPicked(contentUri)
                .onSuccess(::addPhoto)
                .onFailure { _uiState.update { it.copy(photoFailure = true) } }
        }
    }

    private fun addPhoto(localPath: String) {
        val form = _uiState.value.form
        if (form == null || !form.canAddPhoto) {
            photoStorage.discard(localPath)
            return
        }
        onFormChange(form.copy(photos = form.photos + localPath))
        _uiState.update { it.copy(photoFailure = false) }
    }

    fun onRemovePhoto(localPath: String) {
        val form = _uiState.value.form ?: return
        if (_uiState.value.isSubmitting) return
        photoStorage.discard(localPath)
        onFormChange(form.copy(photos = form.photos - localPath))
    }

    fun onDismissForm() {
        val state = _uiState.value
        if (state.isSubmitting) return
        state.form?.photos?.forEach(photoStorage::discard)
        prepared = null
        _uiState.update { it.copy(form = null, formErrors = RequestErrors(), submitFailure = null, photoFailure = false) }
    }

    fun onSubmit() {
        val state = _uiState.value
        val form = state.form ?: return
        val client = clientId ?: return
        val user = userId ?: return
        if (state.isSubmitting) return
        val errors = RequestRules.validate(form, state.pools.map { it.id }.toSet())
        if (!errors.isValid) {
            _uiState.update { it.copy(formErrors = errors) }
            return
        }
        _uiState.update { it.copy(isSubmitting = true, submitFailure = null) }
        viewModelScope.launch {
            val request = prepared?.takeIf { it.form == form }
                ?: submitRequest.prepare(form, client, user).getOrElse { error ->
                    _uiState.update { it.copy(isSubmitting = false, submitFailure = error.toAuthError().toAccessFailure()) }
                    return@launch
                }
            prepared = request
            when (val result = submitRequest.send(request)) {
                is SubmitResult.Sent -> {
                    prepared = null
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            form = null,
                            formErrors = RequestErrors(),
                            failedPhotos = result.failedPhotos,
                            sent = true,
                        )
                    }
                    loadFirstPage()
                }
                is SubmitResult.Failed -> _uiState.update { it.copy(isSubmitting = false, submitFailure = result.failure) }
            }
        }
    }

    fun onRetryPhotos() {
        val photos = _uiState.value.failedPhotos
        if (photos.isEmpty() || _uiState.value.isRetryingPhotos) return
        _uiState.update { it.copy(isRetryingPhotos = true) }
        viewModelScope.launch {
            val failed = submitRequest.uploadAll(photos)
            _uiState.update { it.copy(isRetryingPhotos = false, failedPhotos = failed) }
        }
    }

    /** O cliente desiste das fotografias por enviar: o pedido fica sem elas. */
    fun onDiscardFailedPhotos() {
        if (_uiState.value.isRetryingPhotos) return
        _uiState.value.failedPhotos.forEach { photoStorage.discard(it.localPath) }
        _uiState.update { it.copy(failedPhotos = emptyList()) }
    }

    fun onSentShown() {
        _uiState.update { it.copy(sent = false) }
    }

    fun onNavigationHandled() {
        _uiState.update { it.copy(destination = null) }
    }

    private fun signedOut() {
        _uiState.update { it.copy(isLoading = false, destination = SessionDestination.Login()) }
    }

    private fun failed(error: Throwable) {
        _uiState.update { it.copy(isLoading = false, failure = error.toAuthError().toAccessFailure()) }
    }

    override fun onCleared() {
        // Fotografias que ficaram no formulário aberto não chegam a ser usadas.
        _uiState.value.form?.photos?.forEach(photoStorage::discard)
        pendingCamera?.let { photoStorage.discard(it.localPath) }
    }

    private companion object {
        const val PAGE_SIZE = 20
    }
}
