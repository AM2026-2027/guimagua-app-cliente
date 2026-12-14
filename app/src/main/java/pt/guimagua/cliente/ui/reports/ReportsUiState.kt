package pt.guimagua.cliente.ui.reports

import pt.guimagua.cliente.domain.auth.AccessFailure
import pt.guimagua.cliente.domain.model.Pool
import pt.guimagua.cliente.domain.reports.CompletedVisit
import pt.guimagua.cliente.domain.reports.VisitReport
import pt.guimagua.cliente.ui.auth.SessionDestination
import java.time.Instant

/** Resultado de "Guardar PDF" / "Partilhar", mostrado uma vez (o ecrã chama `onExportShown`). */
enum class ExportEvent { SAVED, FAILED }

data class ReportsUiState(
    val isLoading: Boolean = true,
    val failure: AccessFailure? = null,
    val clientName: String = "",
    val pools: List<Pool> = emptyList(),
    val selectedPoolId: String? = null,
    val visits: List<CompletedVisit> = emptyList(),
    val isLoadingVisits: Boolean = false,
    val visitsFailure: AccessFailure? = null,
    val nextAfter: Instant? = null,
    val isLoadingMore: Boolean = false,
    /** Visita aberta na folha do relatório; `null` com a folha fechada. */
    val openVisit: CompletedVisit? = null,
    val report: VisitReport? = null,
    val reportFailure: AccessFailure? = null,
    val isExporting: Boolean = false,
    val exportEvent: ExportEvent? = null,
    /** `content://` do PDF a partilhar (evento consumido pelo ecrã). */
    val shareUri: String? = null,
    val destination: SessionDestination? = null,
) {
    val selectedPool: Pool?
        get() = pools.firstOrNull { it.id == selectedPoolId }
}
