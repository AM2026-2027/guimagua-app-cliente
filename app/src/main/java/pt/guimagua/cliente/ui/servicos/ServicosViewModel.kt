package pt.guimagua.cliente.ui.servicos

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import pt.guimagua.cliente.BuildConfig
import pt.guimagua.cliente.data.model.AppointmentStatus
import pt.guimagua.cliente.data.repository.FakeServicosRepository
import pt.guimagua.cliente.data.repository.ServicosRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class TestScenario {
    IN_PROGRESS,
    SCHEDULED_ONLY,
    EMPTY,
    ERROR
}

class ServicosViewModel(
    private val repository: ServicosRepository = FakeServicosRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow<ServicosUiState>(ServicosUiState.Loading)
    val uiState: StateFlow<ServicosUiState> = _uiState.asStateFlow()

    init {
        loadData(TestScenario.IN_PROGRESS)
    }

    fun setScenario(scenario: TestScenario) {
        loadData(scenario)
    }

    private fun loadData(scenario: TestScenario) {
        viewModelScope.launch {
            _uiState.value = ServicosUiState.Loading
            try {
                when (scenario) {
                    TestScenario.ERROR -> {
                        _uiState.value = ServicosUiState.Error("Erro ao carregar dados do servidor.")
                        return@launch
                    }
                    TestScenario.EMPTY -> {
                        _uiState.value = ServicosUiState.Empty
                        return@launch
                    }
                    else -> {
                        repository.streamActiveAppointment("pool-principal").collect { appointment ->
                            val historyPage = repository.loadHistoryPage("pool-principal", 10, null)

                            val activeModel = if (scenario == TestScenario.SCHEDULED_ONLY) {
                                appointment?.copy(status = AppointmentStatus.SCHEDULED)
                            } else {
                                appointment
                            }

                            val activeUi = activeModel?.let { app ->
                                val timeFormat = SimpleDateFormat("HH:mm", Locale("pt", "PT")).apply {
                                    timeZone = TimeZone.getTimeZone("Europe/Lisbon")
                                }
                                val timeStr = timeFormat.format(Date(app.date))
                                AppointmentUiModel(
                                    id = app.id, // OS number / ID: dado fictício sem equivalente direto no modelo
                                    timeText = timeStr,
                                    serviceTitle = app.notes.ifBlank { "Intervenção Técnica" },
                                    techName = "Rui Ferreira", // pendente de confirmação da equipa Android (users/{tech_id})
                                    checklist = app.checklistResults,
                                    completedCount = app.checklistResults.values.count { it },
                                    totalCount = app.checklistResults.size
                                )
                            }

                            val historyUi = historyPage.items.map { hist ->
                                val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale("pt", "PT")).apply {
                                    timeZone = TimeZone.getTimeZone("Europe/Lisbon")
                                }
                                val dateStr = dateFormat.format(Date(hist.date))
                                HistoryItemUiModel(
                                    serviceName = hist.notes.ifBlank { "Intervenção Periódica" },
                                    dateText = dateStr,
                                    statusText = "Concluído",
                                    statusColor = Color(0xFF2E8B57), // Verde sucesso com ícone
                                    notes = "",
                                    reportPdfPath = hist.reportPdfPath
                                )
                            }

                            val isEmergency = BuildConfig.EMERGENCY_PHONE.isNotBlank()

                            if (activeUi == null && historyUi.isEmpty()) {
                                _uiState.value = ServicosUiState.Empty
                            } else {
                                _uiState.value = ServicosUiState.Success(
                                    activeAppointment = activeUi,
                                    history = historyUi,
                                    isEmergencyAvailable = isEmergency
                                )
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                _uiState.value = ServicosUiState.Error(e.localizedMessage ?: "Erro desconhecido")
            }
        }
    }
}
