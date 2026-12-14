package pt.guimagua.cliente.ui.requests

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pt.guimagua.cliente.R
import pt.guimagua.cliente.core.time.LisbonTime
import pt.guimagua.cliente.domain.model.Pool
import pt.guimagua.cliente.domain.requests.ClientTicket
import pt.guimagua.cliente.domain.requests.RequestRules
import pt.guimagua.cliente.domain.requests.RequestType
import pt.guimagua.cliente.domain.requests.TicketPriority
import pt.guimagua.cliente.domain.requests.TicketStatus
import pt.guimagua.cliente.ui.auth.messageRes
import pt.guimagua.cliente.ui.components.FormErrorMessage
import pt.guimagua.cliente.ui.theme.GuimaguaTheme
import java.time.Instant

/** Separador Serviços. O ViewModel vem do ecrã principal, que também abre o formulário a partir do Início. */
@Composable
fun RequestsRoute(
    viewModel: RequestsViewModel,
    onSent: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val sentMessage = stringResource(R.string.request_sent)
    val sentWithoutPhotos = stringResource(R.string.request_sent_photos_pending)

    LaunchedEffect(uiState.sent) {
        if (uiState.sent) {
            onSent(if (uiState.failedPhotos.isEmpty()) sentMessage else sentWithoutPhotos)
            viewModel.onSentShown()
        }
    }

    RequestsScreen(
        uiState = uiState,
        onNewRequest = { viewModel.onNewRequest() },
        onLoadMore = viewModel::loadMore,
        onRetry = viewModel::load,
        onRetryPhotos = viewModel::onRetryPhotos,
        onDiscardPhotos = viewModel::onDiscardFailedPhotos,
        modifier = modifier,
    )

    uiState.form?.let { form ->
        NewRequestSheet(
            form = form,
            errors = uiState.formErrors,
            pools = uiState.pools,
            isSubmitting = uiState.isSubmitting,
            submitFailure = uiState.submitFailure,
            photoFailure = uiState.photoFailure,
            onChange = viewModel::onFormChange,
            onStartCamera = viewModel::startCamera,
            onCameraResult = viewModel::onCameraResult,
            onCameraUnavailable = viewModel::onCameraUnavailable,
            onPhotoPicked = viewModel::onPhotoPicked,
            onRemovePhoto = viewModel::onRemovePhoto,
            onSubmit = viewModel::onSubmit,
            onDismiss = viewModel::onDismissForm,
        )
    }
}

/** "Os meus pedidos" (RF-CLI02): pedidos de assistência, orçamentos e avarias, do mais recente para o mais antigo. */
@Composable
fun RequestsScreen(
    uiState: RequestsUiState,
    onNewRequest: () -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onRetryPhotos: () -> Unit,
    onDiscardPhotos: () -> Unit,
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
            item(key = "header") {
                RequestsHeader(canCreate = uiState.pools.isNotEmpty(), onNewRequest = onNewRequest)
            }
            if (uiState.failedPhotos.isNotEmpty()) {
                item(key = "failed_photos") {
                    FailedPhotosCard(
                        count = uiState.failedPhotos.size,
                        isRetrying = uiState.isRetryingPhotos,
                        onRetry = onRetryPhotos,
                        onDiscard = onDiscardPhotos,
                    )
                }
            }
            if (uiState.pools.isEmpty()) {
                item(key = "no_pools") { EmptyMessage(stringResource(R.string.requests_no_pools)) }
            } else if (uiState.tickets.isEmpty()) {
                item(key = "empty") { EmptyMessage(stringResource(R.string.requests_empty)) }
            }
            items(uiState.tickets, key = { it.id }) { ticket ->
                RequestCard(ticket = ticket, poolLabel = uiState.poolLabel(ticket.poolId))
            }
            if (uiState.nextAfter != null) {
                item(key = "more") {
                    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        uiState.loadMoreFailure?.let { FormErrorMessage(stringResource(it.messageRes())) }
                        OutlinedButton(
                            onClick = onLoadMore,
                            enabled = !uiState.isLoadingMore,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(stringResource(R.string.requests_load_more))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RequestsHeader(canCreate: Boolean, onNewRequest: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.requests_kicker),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(R.string.requests_title),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = stringResource(R.string.requests_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
            onClick = onNewRequest,
            enabled = canCreate,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.requests_new))
        }
    }
}

@Composable
private fun EmptyMessage(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(vertical = 24.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun FailedPhotosCard(count: Int, isRetrying: Boolean, onRetry: () -> Unit, onDiscard: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = pluralStringResource(R.plurals.requests_photos_failed, count, count),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onRetry, enabled = !isRetrying, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.requests_photos_retry))
                }
                TextButton(onClick = onDiscard, enabled = !isRetrying, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.requests_photos_discard))
                }
            }
        }
    }
}

@Composable
private fun RequestCard(ticket: ClientTicket, poolLabel: String?) {
    val progress = RequestRules.progress(ticket)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(ticket.type.labelRes()),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                ProgressBadge(text = stringResource(progress.labelRes()), closed = progress.isClosed)
            }
            val details = listOfNotNull(
                poolLabel,
                ticket.createdAt?.let(LisbonTime::formatDate),
                stringResource(R.string.request_urgent).takeIf { ticket.priority == TicketPriority.HIGH },
            ).joinToString(" · ")
            if (details.isNotBlank()) {
                Text(
                    text = details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = ticket.description,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = DESCRIPTION_LINES,
                overflow = TextOverflow.Ellipsis,
            )
            if (ticket.anomalies.size > 1) {
                Text(
                    text = pluralStringResource(R.plurals.request_anomalies, ticket.anomalies.size, ticket.anomalies.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ticket.responseMessage?.let { ResponseBox(it) }
        }
    }
}

@Composable
private fun ProgressBadge(text: String, closed: Boolean) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (closed) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primaryContainer,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = if (closed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

@Composable
private fun ResponseBox(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.request_response),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(text = message, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private const val DESCRIPTION_LINES = 4

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun RequestsScreenPreview() {
    GuimaguaTheme {
        RequestsScreen(
            uiState = RequestsUiState(
                isLoading = false,
                pools = listOf(Pool("p1", "c1", "Piscina Exterior", "Rua das Flores, 10", isActive = true)),
                tickets = listOf(
                    ClientTicket(
                        id = "t1",
                        poolId = "p1",
                        type = RequestType.BREAKDOWN,
                        status = TicketStatus.PENDING,
                        quoteStatus = null,
                        rawQuoteStatus = null,
                        priority = TicketPriority.HIGH,
                        description = "Bomba de filtração: faz barulho e não arranca.",
                        anomalies = emptyList(),
                        photoPaths = emptyList(),
                        createdAt = Instant.parse("2026-12-10T10:00:00Z"),
                        responseMessage = null,
                        appointmentId = null,
                    ),
                ),
            ),
            onNewRequest = {},
            onLoadMore = {},
            onRetry = {},
            onRetryPhotos = {},
            onDiscardPhotos = {},
        )
    }
}
