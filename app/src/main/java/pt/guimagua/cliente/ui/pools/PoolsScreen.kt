package pt.guimagua.cliente.ui.pools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.delay
import pt.guimagua.cliente.R
import pt.guimagua.cliente.domain.model.Pool
import pt.guimagua.cliente.domain.model.PoolTelemetry
import pt.guimagua.cliente.domain.model.WaterSample
import pt.guimagua.cliente.domain.telemetry.WaterState
import pt.guimagua.cliente.ui.auth.messageRes
import pt.guimagua.cliente.ui.components.FormErrorMessage
import pt.guimagua.cliente.ui.theme.GuimaguaTheme

private const val CLOCK_TICK_MS = 60_000L

/** Separador Início. O ViewModel vem do ecrã principal, que também usa os alertas no sino do cabeçalho. */
@Composable
fun PoolsRoute(
    viewModel: PoolsViewModel,
    onRequestAssistance: (poolId: String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // Relógio para a idade dos dados: avança a cada minuto e acerta-se a cada envio novo.
    val now by produceState(initialValue = Instant.now(), uiState.telemetry) {
        value = Instant.now()
        while (true) {
            delay(CLOCK_TICK_MS)
            value = Instant.now()
        }
    }
    PoolsScreen(
        uiState = uiState,
        now = now,
        onSelectPool = viewModel::onSelectPool,
        onRetry = viewModel::onRetry,
        onRequestAssistance = { onRequestAssistance(uiState.selectedPoolId) },
        modifier = modifier,
    )
}

/** "A minha piscina" (RF-CLI01): próxima visita e estado da água em tempo real. */
@Composable
fun PoolsScreen(
    uiState: PoolsUiState,
    now: Instant,
    onSelectPool: (String) -> Unit,
    onRetry: () -> Unit,
    onRequestAssistance: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Greeting(name = uiState.clientFirstName, subtitle = uiState.selectedPool?.label)

        when {
            uiState.isLoading -> Loading(stringResource(R.string.pools_loading))
            uiState.failure != null -> {
                FormErrorMessage(stringResource(uiState.failure.messageRes()))
                Button(onClick = onRetry, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.pools_retry))
                }
            }
            uiState.pools.isEmpty() -> EmptyPools()
            else -> {
                PoolContent(uiState = uiState, now = now, onSelectPool = onSelectPool, onRetry = onRetry)
                AssistanceCard(onRequestAssistance)
            }
        }
    }
}

@Composable
private fun Greeting(name: String?, subtitle: String?) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = name?.let { stringResource(R.string.home_greeting, it) } ?: stringResource(R.string.home_greeting_no_name),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        subtitle?.let {
            Text(text = it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Loading(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
        Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EmptyPools() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = stringResource(R.string.pools_empty_title), style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(R.string.pools_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PoolContent(uiState: PoolsUiState, now: Instant, onSelectPool: (String) -> Unit, onRetry: () -> Unit) {
    if (uiState.pools.size > 1) PoolSelector(uiState.pools, uiState.selectedPoolId, onSelectPool)

    NextVisitCard(visit = uiState.nextVisit(now), isUnavailable = uiState.visits == null)

    Text(
        text = stringResource(R.string.water_title),
        modifier = Modifier.semantics { heading() },
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
    )

    val water = uiState.waterState(now)
    when {
        uiState.isTelemetryLoading -> Loading(stringResource(R.string.pools_loading))
        uiState.telemetryFailure != null -> {
            FormErrorMessage(stringResource(uiState.telemetryFailure.messageRes()))
            Button(onClick = onRetry, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.pools_retry))
            }
        }
        water == null -> Text(
            text = stringResource(R.string.water_no_data),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        else -> WaterSection(water)
    }
}

/** Atalho para "Novo pedido" (protótipo `pedido-avaria-orcamento`): abre o separador Serviços com o formulário. */
@Composable
private fun AssistanceCard(onRequestAssistance: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.assistance_kicker),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(R.string.assistance_title),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.assistance_text),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onRequestAssistance,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.assistance_action))
            }
        }
    }
}

@Composable
private fun PoolSelector(pools: List<Pool>, selectedPoolId: String?, onSelectPool: (String) -> Unit) {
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
private fun WaterSection(water: WaterState) {
    val age = water.ageMinutes?.let { formatAge(it) }
    if (water.isStale) {
        FormErrorMessage(
            age?.let { stringResource(R.string.water_stale, it) } ?: stringResource(R.string.water_stale_no_date),
        )
    } else if (age != null) {
        Text(
            text = stringResource(R.string.water_source_sensor, age),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    water.alerts.forEach { AlertCard(it) }
    MetricGrid(metrics = water.metrics, isStale = water.isStale)

    Text(
        text = stringResource(R.string.water_footer),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Preview(showBackground = true, heightDp = 1100)
@Composable
private fun PoolsScreenPreview() {
    val now = Instant.parse("2026-12-14T10:00:00Z")
    val samples = listOf(7.9, 7.8, 7.7, 7.6, 7.5, 7.4, 7.4, 7.3, 7.3, 7.2).map { ph ->
        WaterSample(phLevel = ph, chlorinePpm = 1.4, temperatureC = 26.0, salinityGl = 3.1)
    }
    GuimaguaTheme {
        Box {
            PoolsScreen(
                uiState = PoolsUiState(
                    isLoading = false,
                    clientFirstName = "Maria",
                    pools = listOf(
                        Pool("p1", "c1", "Piscina Exterior", "Rua das Flores, 10", isActive = true),
                        Pool("p2", "c1", "Piscina Interior", "Rua das Flores, 10", isActive = true),
                    ),
                    selectedPoolId = "p1",
                    telemetry = PoolTelemetry(
                        poolId = "p1",
                        current = samples.first(),
                        source = "simulator",
                        updatedAt = now.minus(Duration.ofMinutes(3)),
                        recent = samples,
                    ),
                ),
                now = now,
                onSelectPool = {},
                onRetry = {},
                onRequestAssistance = {},
            )
        }
    }
}
