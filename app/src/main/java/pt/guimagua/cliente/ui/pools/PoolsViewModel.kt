package pt.guimagua.cliente.ui.pools

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.guimagua.cliente.domain.auth.toAccessFailure
import pt.guimagua.cliente.domain.auth.toAuthError
import pt.guimagua.cliente.domain.repository.AuthRepository
import pt.guimagua.cliente.domain.repository.TelemetryRepository
import pt.guimagua.cliente.domain.telemetry.LoadPoolsResult
import pt.guimagua.cliente.domain.telemetry.LoadPoolsUseCase
import pt.guimagua.cliente.ui.auth.SessionDestination
import javax.inject.Inject

/**
 * "A minha piscina" (RF-CLI01): piscinas do cliente, próxima visita e telemetria em tempo real.
 * Só existe uma subscrição de cada vez, a da piscina escolhida; ao mudar de piscina, a anterior é fechada.
 */
@HiltViewModel
class PoolsViewModel @Inject constructor(
    private val loadPools: LoadPoolsUseCase,
    private val telemetryRepository: TelemetryRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PoolsUiState())
    val uiState: StateFlow<PoolsUiState> = _uiState.asStateFlow()

    /** Piscina escolhida e tentativa: "Tentar de novo" volta a subscrever a mesma piscina. */
    private data class Selection(val poolId: String?, val attempt: Int)

    private val selection = MutableStateFlow(Selection(poolId = null, attempt = 0))

    init {
        load()
        viewModelScope.launch {
            selection.collectLatest { (poolId, _) ->
                if (poolId == null) return@collectLatest
                _uiState.update { it.copy(telemetry = null, isTelemetryLoading = true, telemetryFailure = null) }
                telemetryRepository.observe(poolId)
                    .catch { error ->
                        _uiState.update {
                            it.copy(isTelemetryLoading = false, telemetryFailure = error.toAuthError().toAccessFailure())
                        }
                    }
                    .collect { telemetry ->
                        _uiState.update { it.copy(telemetry = telemetry, isTelemetryLoading = false) }
                    }
            }
        }
    }

    fun onSelectPool(poolId: String) {
        if (poolId == _uiState.value.selectedPoolId) return
        _uiState.update { it.copy(selectedPoolId = poolId) }
        selection.update { Selection(poolId, it.attempt) }
    }

    fun onRetry() = load()

    fun onSignOut() {
        authRepository.signOut()
        _uiState.update { it.copy(destination = SessionDestination.Login()) }
    }

    fun onNavigationHandled() {
        _uiState.update { it.copy(destination = null) }
    }

    private fun load() {
        _uiState.update { it.copy(isLoading = true, failure = null) }
        viewModelScope.launch {
            when (val result = loadPools()) {
                is LoadPoolsResult.Loaded -> {
                    val overview = result.overview
                    val current = _uiState.value.selectedPoolId
                    // Mantém a piscina escolhida se ainda existir; senão, a primeira.
                    val selected = overview.pools.firstOrNull { it.id == current }?.id ?: overview.pools.firstOrNull()?.id
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            clientFirstName = overview.clientName.trim().substringBefore(' ').ifBlank { null },
                            pools = overview.pools,
                            selectedPoolId = selected,
                            thresholds = overview.thresholds,
                            visits = overview.visits,
                        )
                    }
                    selection.update { Selection(selected, it.attempt + 1) }
                }
                is LoadPoolsResult.Failed -> _uiState.update { it.copy(isLoading = false, failure = result.failure) }
                LoadPoolsResult.SignedOut -> {
                    authRepository.signOut()
                    _uiState.update { it.copy(isLoading = false, destination = SessionDestination.Login()) }
                }
            }
        }
    }
}
