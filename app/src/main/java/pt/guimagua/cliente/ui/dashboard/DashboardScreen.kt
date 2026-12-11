package pt.guimagua.cliente.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import pt.guimagua.cliente.R
import pt.guimagua.cliente.domain.model.AlertThresholds
import pt.guimagua.cliente.domain.model.Appointment
import pt.guimagua.cliente.domain.model.AppointmentStatus
import pt.guimagua.cliente.domain.model.Client
import pt.guimagua.cliente.domain.model.Pool
import pt.guimagua.cliente.domain.model.PoolTelemetry
import pt.guimagua.cliente.domain.model.TelemetrySource
import pt.guimagua.cliente.domain.telemetry.WaterQuality
import pt.guimagua.cliente.ui.theme.GuimaguaTheme
import java.time.Instant

/** Ecrã Início (Dashboard do Cliente), sem estado interno: recebe `uiState` e callbacks. */
@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onSelectPool: (String) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        uiState.isLoading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        !uiState.isSignedIn -> {
            DashboardEmptyState(
                title = stringResource(R.string.dashboard_signed_out_title),
                message = stringResource(R.string.dashboard_signed_out_message),
                modifier = modifier,
            )
        }

        uiState.hasError && uiState.selectedPool == null -> {
            DashboardEmptyState(
                title = stringResource(R.string.app_name),
                message = stringResource(R.string.dashboard_load_error),
                actionLabel = stringResource(R.string.dashboard_retry),
                onAction = onRetry,
                modifier = modifier,
            )
        }

        uiState.client == null -> {
            DashboardEmptyState(
                title = stringResource(R.string.app_name),
                message = stringResource(R.string.dashboard_no_client_message),
                modifier = modifier,
            )
        }

        uiState.selectedPool == null -> {
            DashboardEmptyState(
                title = stringResource(R.string.dashboard_no_pools_title),
                message = stringResource(R.string.dashboard_no_pools_message),
                modifier = modifier,
            )
        }

        else -> {
            val pool = uiState.selectedPool!!
            val assessment = uiState.assessment

            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "pool_selector") {
                    PoolSelectorCard(
                        pools = uiState.pools,
                        selectedPool = pool,
                        onSelectPool = onSelectPool,
                    )
                }

                item(key = "water_hero") {
                    WaterQualityHeroCard(
                        assessment = assessment,
                        temperatureC = uiState.telemetry?.temperatureC,
                        onRefresh = onRefresh,
                    )
                }

                if (assessment.quality == WaterQuality.STALE) {
                    item(key = "stale_banner") {
                        StaleTelemetryBanner()
                    }
                }

                item(key = "water_metrics") {
                    WaterMetricsSection(
                        telemetry = uiState.telemetry,
                        thresholds = uiState.thresholds,
                        assessment = assessment,
                    )
                }

                item(key = "next_visit") {
                    NextVisitCard(visit = uiState.nextVisit)
                }
            }
        }
    }
}

@Composable
private fun DashboardEmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        if (actionLabel != null && onAction != null) {
            Button(onClick = onAction) {
                Text(text = actionLabel)
            }
        }
    }
}

@Preview(name = "Dashboard com dados", showBackground = true)
@Composable
private fun DashboardScreenPreview() {
    val now = Instant.parse("2026-05-20T10:30:00Z")
    GuimaguaTheme {
        DashboardScreen(
            uiState = DashboardUiState(
                isLoading = false,
                isSignedIn = true,
                client = Client(
                    id = "c1",
                    userId = "u1",
                    name = "Dr. Manuel Antunes",
                    email = "m.antunes@example.pt",
                    phone = "+351 912 345 678",
                    address = "Rua de Santa Luzia, Guimarães",
                    nif = "123456789",
                    isActive = true,
                ),
                pools = listOf(
                    Pool("p1", "c1", "Piscina Principal", "Quinta da Boavista, Guimarães", "sal", true),
                    Pool("p2", "c1", "Spa Interior", "Quinta da Boavista, Guimarães", "cloro", true),
                ),
                selectedPoolId = "p1",
                telemetry = PoolTelemetry(
                    poolId = "p1",
                    phLevel = 7.3,
                    chlorinePpm = 1.8,
                    temperatureC = 27.5,
                    salinityGl = 3.2,
                    source = TelemetrySource.SIMULATOR,
                    updatedAt = now.minusSeconds(12 * 60),
                ),
                thresholds = AlertThresholds.DEFAULT,
                nextVisit = Appointment(
                    id = "a1",
                    poolId = "p1",
                    date = Instant.parse("2026-05-24T09:30:00Z"),
                    status = AppointmentStatus.SCHEDULED,
                    serviceName = "Manutenção Quinzenal",
                    techName = "Rui Ferreira",
                ),
                evaluatedAt = now,
            ),
            onSelectPool = {},
            onRefresh = {},
            onRetry = {},
        )
    }
}

@Preview(name = "Dashboard desatualizado", showBackground = true)
@Composable
private fun DashboardScreenStalePreview() {
    val now = Instant.parse("2026-05-20T10:30:00Z")
    GuimaguaTheme {
        DashboardScreen(
            uiState = DashboardUiState(
                isLoading = false,
                isSignedIn = true,
                client = Client("c1", "u1", "Manuel Antunes", "m@example.pt", "912345678", "Guimarães", null, true),
                pools = listOf(Pool("p1", "c1", "Piscina Exterior", "Guimarães", "cloro", true)),
                selectedPoolId = "p1",
                telemetry = PoolTelemetry("p1", 7.8, 1.5, 26.0, null, TelemetrySource.SIMULATOR, now.minusSeconds(45 * 60)),
                thresholds = AlertThresholds.DEFAULT,
                nextVisit = null,
                evaluatedAt = now,
            ),
            onSelectPool = {},
            onRefresh = {},
            onRetry = {},
        )
    }
}

@Preview(name = "Dashboard sem sessão", showBackground = true)
@Composable
private fun DashboardScreenSignedOutPreview() {
    GuimaguaTheme {
        DashboardScreen(
            uiState = DashboardUiState(isLoading = false, isSignedIn = false),
            onSelectPool = {},
            onRefresh = {},
            onRetry = {},
        )
    }
}
