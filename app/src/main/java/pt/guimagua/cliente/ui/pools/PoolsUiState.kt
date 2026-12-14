package pt.guimagua.cliente.ui.pools

import pt.guimagua.cliente.domain.auth.AccessFailure
import pt.guimagua.cliente.domain.model.AlertThresholds
import pt.guimagua.cliente.domain.model.Pool
import pt.guimagua.cliente.domain.model.PoolTelemetry
import pt.guimagua.cliente.domain.model.Visit
import pt.guimagua.cliente.domain.telemetry.WaterRules
import pt.guimagua.cliente.domain.telemetry.WaterState
import pt.guimagua.cliente.ui.auth.SessionDestination
import java.time.Instant

data class PoolsUiState(
    val isLoading: Boolean = true,
    /** Erro ao ler a ficha ou as piscinas; o ecrã mostra "Tentar de novo". */
    val failure: AccessFailure? = null,
    val clientFirstName: String? = null,
    /** Nome completo, para as iniciais do avatar no cabeçalho. */
    val clientName: String = "",
    val pools: List<Pool> = emptyList(),
    val selectedPoolId: String? = null,
    val thresholds: AlertThresholds = AlertThresholds.DEFAULT,
    /** `null` quando não foi possível ler as visitas. */
    val visits: List<Visit>? = emptyList(),
    val telemetry: PoolTelemetry? = null,
    val isTelemetryLoading: Boolean = false,
    val telemetryFailure: AccessFailure? = null,
    /** Evento de navegação, consumido pelo ecrã com `onNavigationHandled`. */
    val destination: SessionDestination? = null,
) {
    val selectedPool: Pool?
        get() = pools.firstOrNull { it.id == selectedPoolId }

    /** Estado derivado: calculado a partir da telemetria e do relógio, nunca guardado. */
    fun waterState(now: Instant): WaterState? = telemetry?.let { WaterRules.evaluate(it, thresholds, now) }

    /** O sino do cabeçalho fica marcado quando a piscina escolhida tem valores fora dos limiares. */
    fun hasWaterAlerts(now: Instant): Boolean = waterState(now)?.alerts?.isNotEmpty() == true

    fun nextVisit(now: Instant): Visit? {
        val poolId = selectedPoolId ?: return null
        return visits?.let { WaterRules.nextVisit(it, poolId, now) }
    }
}
