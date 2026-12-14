package pt.guimagua.cliente.ui.reports

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pt.guimagua.cliente.R
import pt.guimagua.cliente.core.time.LisbonTime
import pt.guimagua.cliente.domain.model.Pool
import pt.guimagua.cliente.domain.reports.CompletedVisit
import pt.guimagua.cliente.ui.auth.messageRes
import pt.guimagua.cliente.ui.components.FormErrorMessage
import pt.guimagua.cliente.ui.theme.GuimaguaTheme
import java.time.Instant

/** Separador Piscinas. O ViewModel vem do ecrã principal; as mensagens vão para o snackbar dele. */
@Composable
fun ReportsRoute(
    viewModel: ReportsViewModel,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val savedMessage = stringResource(R.string.report_saved)
    val failedMessage = stringResource(R.string.report_export_failed)
    val shareTitle = stringResource(R.string.report_share_title)
    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(PDF)) { uri ->
        uri?.let { viewModel.onSavePdf(it.toString()) }
    }

    LaunchedEffect(uiState.exportEvent) {
        when (uiState.exportEvent) {
            ExportEvent.SAVED -> onMessage(savedMessage)
            ExportEvent.FAILED -> onMessage(failedMessage)
            null -> return@LaunchedEffect
        }
        viewModel.onExportShown()
    }
    LaunchedEffect(uiState.shareUri) {
        val uri = uiState.shareUri ?: return@LaunchedEffect
        val send = Intent(Intent.ACTION_SEND).apply {
            type = PDF
            putExtra(Intent.EXTRA_STREAM, uri.toUri())
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(Intent.createChooser(send, shareTitle))
        } catch (_: ActivityNotFoundException) {
            onMessage(failedMessage)
        }
        viewModel.onShareHandled()
    }

    ReportsScreen(
        uiState = uiState,
        onSelectPool = viewModel::onSelectPool,
        onOpenReport = viewModel::onOpenReport,
        onLoadMore = viewModel::loadMore,
        onRetry = viewModel::load,
        onRetryVisits = viewModel::onRetryVisits,
        modifier = modifier,
    )

    uiState.openVisit?.let { visit ->
        ReportSheet(
            visit = visit,
            report = uiState.report,
            failure = uiState.reportFailure,
            isExporting = uiState.isExporting,
            onRetry = viewModel::onRetryReport,
            onSave = { viewModel.suggestedFileName()?.let(saveLauncher::launch) },
            onShare = viewModel::onSharePdf,
            onDismiss = viewModel::onCloseReport,
        )
    }
}

/** "Histórico de visitas e relatórios" (RF-CLI03, protótipo `historico-e-faturacao`). */
@Composable
fun ReportsScreen(
    uiState: ReportsUiState,
    onSelectPool: (String) -> Unit,
    onOpenReport: (CompletedVisit) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onRetryVisits: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        uiState.isLoading -> Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        uiState.failure != null -> Column(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            FormErrorMessage(stringResource(uiState.failure.messageRes()))
            Button(onClick = onRetry, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.pools_retry))
            }
        }
        else -> LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") { ReportsHeader(uiState.selectedPool) }
            if (uiState.pools.size > 1) {
                item(key = "pools") { PoolChips(uiState.pools, uiState.selectedPoolId, onSelectPool) }
            }
            when {
                uiState.pools.isEmpty() -> item(key = "no_pools") { Muted(stringResource(R.string.requests_no_pools)) }
                uiState.isLoadingVisits -> item(key = "loading") {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                uiState.visits.isEmpty() && uiState.visitsFailure == null -> item(key = "empty") {
                    Muted(stringResource(R.string.reports_empty))
                }
            }
            items(uiState.visits, key = { it.id }) { visit -> VisitCard(visit = visit, onOpen = { onOpenReport(visit) }) }
            uiState.visitsFailure?.let { failure ->
                item(key = "failure") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FormErrorMessage(stringResource(failure.messageRes()))
                        OutlinedButton(onClick = onRetryVisits, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.pools_retry))
                        }
                    }
                }
            }
            if (uiState.nextAfter != null && uiState.visitsFailure == null) {
                item(key = "more") {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        OutlinedButton(
                            onClick = onLoadMore,
                            enabled = !uiState.isLoadingMore,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(stringResource(R.string.reports_load_more))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportsHeader(pool: Pool?) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.reports_kicker),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(R.string.reports_title),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        pool?.let {
            Text(
                text = listOf(it.label, it.address).filter(String::isNotBlank).distinct().joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = stringResource(R.string.reports_intro),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PoolChips(pools: List<Pool>, selectedPoolId: String?, onSelectPool: (String) -> Unit) {
    val description = stringResource(R.string.pools_selector)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        pools.forEach { pool ->
            FilterChip(
                selected = pool.id == selectedPoolId,
                onClick = { onSelectPool(pool.id) },
                label = { Text(pool.label) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
}

@Composable
private fun Muted(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(vertical = 24.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun VisitCard(visit: CompletedVisit, onOpen: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = LisbonTime.formatDateTime(visit.date),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = visit.serviceName ?: stringResource(R.string.report_service_unknown),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            visit.techName?.let {
                Text(
                    text = stringResource(R.string.report_by_technician, it),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(onClick = onOpen, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.reports_open))
            }
        }
    }
}

private const val PDF = "application/pdf"

@Preview(showBackground = true, heightDp = 700)
@Composable
private fun ReportsScreenPreview() {
    GuimaguaTheme {
        ReportsScreen(
            uiState = ReportsUiState(
                isLoading = false,
                pools = listOf(Pool("p1", "c1", "Piscina Exterior", "Rua das Flores, 10", isActive = true)),
                selectedPoolId = "p1",
                visits = listOf(
                    CompletedVisit(
                        id = "a1", poolId = "p1", date = Instant.parse("2026-12-10T10:00:00Z"), checkinAt = null,
                        checkoutAt = null, serviceName = "Manutenção preventiva", servicePrice = 45.0,
                        techName = "Tiago Rocha", techNotes = null, checklist = emptyList(), products = emptyList(),
                        photoPaths = emptyList(), signaturePath = null, ticketId = null, isSurvey = false,
                    ),
                ),
            ),
            onSelectPool = {},
            onOpenReport = {},
            onLoadMore = {},
            onRetry = {},
            onRetryVisits = {},
        )
    }
}
