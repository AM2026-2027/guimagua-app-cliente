package pt.guimagua.cliente.ui.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.guimagua.cliente.domain.auth.toAccessFailure
import pt.guimagua.cliente.domain.auth.toAuthError
import pt.guimagua.cliente.domain.reports.CompletedVisit
import pt.guimagua.cliente.domain.reports.LoadReportUseCase
import pt.guimagua.cliente.domain.reports.ReportDocument
import pt.guimagua.cliente.domain.reports.ReportRules
import pt.guimagua.cliente.domain.repository.AuthRepository
import pt.guimagua.cliente.domain.repository.ClientRepository
import pt.guimagua.cliente.domain.repository.PoolRepository
import pt.guimagua.cliente.domain.repository.ReportExporter
import pt.guimagua.cliente.domain.repository.ReportRepository
import pt.guimagua.cliente.ui.auth.SessionDestination
import javax.inject.Inject

/** Separador Piscinas (RF-CLI03): histórico de visitas de cada piscina e o relatório de cada intervenção. */
@HiltViewModel
class ReportsViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val clientRepository: ClientRepository,
    private val poolRepository: PoolRepository,
    private val reportRepository: ReportRepository,
    private val loadReport: LoadReportUseCase,
    private val exporter: ReportExporter,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReportsUiState())
    val uiState: StateFlow<ReportsUiState> = _uiState.asStateFlow()

    private var clientId: String? = null
    private var visitsJob: Job? = null
    private var reportJob: Job? = null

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
            val selected = _uiState.value.selectedPoolId?.takeIf { id -> pools.any { it.id == id } } ?: pools.firstOrNull()?.id
            _uiState.update {
                it.copy(isLoading = false, clientName = client.name, pools = pools, selectedPoolId = selected)
            }
            loadVisits()
        }
    }

    fun onSelectPool(poolId: String) {
        if (poolId == _uiState.value.selectedPoolId) return
        _uiState.update { it.copy(selectedPoolId = poolId) }
        loadVisits()
    }

    fun onRetryVisits() = loadVisits()

    private fun loadVisits() {
        val client = clientId ?: return
        val poolId = _uiState.value.selectedPoolId ?: return
        visitsJob?.cancel()
        _uiState.update { it.copy(visits = emptyList(), nextAfter = null, isLoadingVisits = true, visitsFailure = null) }
        visitsJob = viewModelScope.launch {
            reportRepository.completedVisits(client, poolId, after = null, limit = PAGE_SIZE)
                .onSuccess { page ->
                    _uiState.update {
                        it.copy(isLoadingVisits = false, visits = ReportRules.history(page.visits), nextAfter = page.nextAfter)
                    }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isLoadingVisits = false, visitsFailure = error.toAuthError().toAccessFailure()) }
                }
        }
    }

    fun loadMore() {
        val state = _uiState.value
        val client = clientId ?: return
        val poolId = state.selectedPoolId ?: return
        val after = state.nextAfter ?: return
        if (state.isLoadingMore) return
        _uiState.update { it.copy(isLoadingMore = true, visitsFailure = null) }
        viewModelScope.launch {
            reportRepository.completedVisits(client, poolId, after, PAGE_SIZE)
                .onSuccess { page ->
                    _uiState.update {
                        if (it.selectedPoolId != poolId) return@update it.copy(isLoadingMore = false)
                        it.copy(
                            isLoadingMore = false,
                            visits = it.visits + ReportRules.history(page.visits),
                            nextAfter = page.nextAfter,
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isLoadingMore = false, visitsFailure = error.toAuthError().toAccessFailure()) }
                }
        }
    }

    fun onOpenReport(visit: CompletedVisit) {
        reportJob?.cancel()
        _uiState.update { it.copy(openVisit = visit, report = null, reportFailure = null) }
        reportJob = viewModelScope.launch {
            loadReport(visit)
                .onSuccess { report -> _uiState.update { if (it.openVisit?.id == visit.id) it.copy(report = report) else it } }
                .onFailure { error ->
                    _uiState.update {
                        if (it.openVisit?.id == visit.id) it.copy(reportFailure = error.toAuthError().toAccessFailure()) else it
                    }
                }
        }
    }

    fun onRetryReport() {
        _uiState.value.openVisit?.let(::onOpenReport)
    }

    fun onCloseReport() {
        reportJob?.cancel()
        _uiState.update { it.copy(openVisit = null, report = null, reportFailure = null, isExporting = false) }
    }

    /** Nome sugerido no seletor "Guardar PDF". */
    fun suggestedFileName(): String? = document()?.let(exporter::fileName)

    fun onSavePdf(targetUri: String) = export { document ->
        exporter.save(document, targetUri).map { null }
    }

    fun onSharePdf() = export { document -> exporter.share(document) }

    private fun export(action: suspend (ReportDocument) -> Result<String?>) {
        val document = document() ?: return
        if (_uiState.value.isExporting) return
        _uiState.update { it.copy(isExporting = true) }
        viewModelScope.launch {
            action(document)
                .onSuccess { uri ->
                    _uiState.update {
                        if (uri != null) it.copy(isExporting = false, shareUri = uri)
                        else it.copy(isExporting = false, exportEvent = ExportEvent.SAVED)
                    }
                }
                .onFailure { _uiState.update { it.copy(isExporting = false, exportEvent = ExportEvent.FAILED) } }
        }
    }

    private fun document(): ReportDocument? {
        val state = _uiState.value
        val report = state.report ?: return null
        val pool = state.pools.firstOrNull { it.id == report.visit.poolId }
        return ReportDocument(
            report = report,
            clientName = state.clientName,
            poolLabel = pool?.label.orEmpty(),
            poolAddress = pool?.address.orEmpty(),
        )
    }

    fun onExportShown() {
        _uiState.update { it.copy(exportEvent = null) }
    }

    fun onShareHandled() {
        _uiState.update { it.copy(shareUri = null) }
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

    private companion object {
        const val PAGE_SIZE = 20
    }
}
