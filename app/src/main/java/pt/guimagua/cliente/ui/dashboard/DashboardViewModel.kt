package pt.guimagua.cliente.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.guimagua.cliente.domain.model.AlertThresholds
import pt.guimagua.cliente.domain.repository.AppointmentRepository
import pt.guimagua.cliente.domain.repository.ClientRepository
import pt.guimagua.cliente.domain.repository.PoolRepository
import pt.guimagua.cliente.domain.repository.SettingsRepository
import pt.guimagua.cliente.domain.repository.TelemetryRepository
import java.time.Instant
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val clientRepository: ClientRepository,
    private val poolRepository: PoolRepository,
    private val telemetryRepository: TelemetryRepository,
    private val settingsRepository: SettingsRepository,
    private val appointmentRepository: AppointmentRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private var telemetryJob: Job? = null
    private var visitJob: Job? = null

    init {
        loadDashboard()
    }

    fun loadDashboard() {
        if (!clientRepository.isSignedIn) {
            telemetryJob?.cancel()
            visitJob?.cancel()
            _uiState.update {
                DashboardUiState(isLoading = false, isSignedIn = false, evaluatedAt = Instant.now())
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, isSignedIn = true, hasError = false) }

            val clientResult = clientRepository.currentClient()
            if (clientResult.isFailure) {
                _uiState.update { it.copy(isLoading = false, hasError = true) }
                return@launch
            }

            val client = clientResult.getOrNull()
            if (client == null) {
                _uiState.update { it.copy(isLoading = false, client = null, pools = emptyList()) }
                return@launch
            }

            // Limiares lidos uma vez por sessão; se falhar, usa os valores por omissão sem bloquear o ecrã.
            val thresholds = settingsRepository.alertThresholds().getOrDefault(AlertThresholds.DEFAULT)
            val poolsResult = poolRepository.activePoolsOf(client.id)
            if (poolsResult.isFailure) {
                _uiState.update {
                    it.copy(isLoading = false, client = client, thresholds = thresholds, hasError = true)
                }
                return@launch
            }

            val pools = poolsResult.getOrDefault(emptyList())
            val previousId = _uiState.value.selectedPoolId
            val activePoolId = pools.firstOrNull { it.id == previousId }?.id ?: pools.firstOrNull()?.id

            _uiState.update {
                it.copy(
                    isLoading = false,
                    client = client,
                    pools = pools,
                    selectedPoolId = activePoolId,
                    thresholds = thresholds,
                    evaluatedAt = Instant.now(),
                )
            }

            if (activePoolId != null) {
                observePool(clientId = client.id, poolId = activePoolId)
            }
        }
    }

    fun selectPool(poolId: String) {
        val clientId = _uiState.value.client?.id ?: return
        if (poolId == _uiState.value.selectedPoolId) return
        _uiState.update {
            it.copy(
                selectedPoolId = poolId,
                telemetry = null,
                nextVisit = null,
                evaluatedAt = Instant.now(),
            )
        }
        observePool(clientId = clientId, poolId = poolId)
    }

    fun refresh() {
        val state = _uiState.value
        val clientId = state.client?.id
        val poolId = state.selectedPool?.id
        if (clientId == null || poolId == null) {
            loadDashboard()
            return
        }
        _uiState.update { it.copy(evaluatedAt = Instant.now(), hasError = false) }
        loadNextVisit(clientId = clientId, poolId = poolId)
    }

    private fun observePool(clientId: String, poolId: String) {
        telemetryJob?.cancel()
        telemetryJob = viewModelScope.launch {
            telemetryRepository.observe(poolId)
                .catch {
                    _uiState.update { it.copy(hasError = true, evaluatedAt = Instant.now()) }
                }
                .collect { telemetry ->
                    _uiState.update {
                        it.copy(telemetry = telemetry, hasError = false, evaluatedAt = Instant.now())
                    }
                }
        }
        loadNextVisit(clientId = clientId, poolId = poolId)
    }

    private fun loadNextVisit(clientId: String, poolId: String) {
        visitJob?.cancel()
        visitJob = viewModelScope.launch {
            val visit = appointmentRepository.nextVisit(clientId, poolId, Instant.now()).getOrNull()
            _uiState.update { it.copy(nextVisit = visit) }
        }
    }
}
