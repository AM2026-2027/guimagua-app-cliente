package pt.guimagua.cliente.ui.servicos

import androidx.compose.ui.graphics.Color

data class AppointmentUiModel(
    val id: String, // OS number / ID: dado fictício sem equivalente direto no modelo
    val timeText: String,
    val serviceTitle: String,
    val techName: String, // pendente de confirmação da equipa Android (users/{tech_id})
    val checklist: Map<String, Boolean>,
    val completedCount: Int,
    val totalCount: Int
)

data class HistoryItemUiModel(
    val serviceName: String,
    val dateText: String,
    val statusText: String,
    val statusColor: Color,
    val notes: String,
    val reportPdfPath: String?
)

sealed interface ServicosUiState {
    data object Loading : ServicosUiState
    data class Success(
        val activeAppointment: AppointmentUiModel?,
        val history: List<HistoryItemUiModel>,
        val isEmergencyAvailable: Boolean
    ) : ServicosUiState
    data class Error(val message: String) : ServicosUiState
    data object Empty : ServicosUiState
}
