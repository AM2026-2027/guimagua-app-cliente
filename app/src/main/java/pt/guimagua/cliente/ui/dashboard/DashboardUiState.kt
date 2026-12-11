package pt.guimagua.cliente.ui.dashboard

import pt.guimagua.cliente.domain.client.ClientNames
import pt.guimagua.cliente.domain.model.AlertThresholds
import pt.guimagua.cliente.domain.model.Appointment
import pt.guimagua.cliente.domain.model.Client
import pt.guimagua.cliente.domain.model.Pool
import pt.guimagua.cliente.domain.model.PoolTelemetry
import pt.guimagua.cliente.domain.telemetry.WaterAssessment
import pt.guimagua.cliente.domain.telemetry.WaterQualityRules
import java.time.Instant

/** Estado imutável do ecrã Início (Dashboard do Cliente). */
data class DashboardUiState(
    val isLoading: Boolean = true,
    val isSignedIn: Boolean = true,
    val client: Client? = null,
    val pools: List<Pool> = emptyList(),
    val selectedPoolId: String? = null,
    val telemetry: PoolTelemetry? = null,
    val thresholds: AlertThresholds = AlertThresholds.DEFAULT,
    val nextVisit: Appointment? = null,
    val evaluatedAt: Instant = Instant.now(),
    val hasError: Boolean = false,
) {
    /** Piscina atualmente selecionada (estado derivado, não duplicado). */
    val selectedPool: Pool?
        get() = pools.firstOrNull { it.id == selectedPoolId } ?: pools.firstOrNull()

    /** Iniciais do cliente para o avatar do header. */
    val clientInitials: String
        get() = client?.name?.let(ClientNames::initials).orEmpty()

    /** Classificação da água calculada a partir da telemetria e dos limiares. */
    val assessment: WaterAssessment
        get() = WaterQualityRules.evaluate(telemetry, thresholds, evaluatedAt)
}
