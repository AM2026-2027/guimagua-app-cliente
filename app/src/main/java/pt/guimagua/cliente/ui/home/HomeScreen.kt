package pt.guimagua.cliente.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import pt.guimagua.cliente.R
import pt.guimagua.cliente.domain.telemetry.WaterQuality
import pt.guimagua.cliente.ui.dashboard.DashboardScreen
import pt.guimagua.cliente.ui.dashboard.DashboardUiState
import pt.guimagua.cliente.ui.dashboard.DashboardViewModel
import pt.guimagua.cliente.ui.profile.ProfileRoute
import pt.guimagua.cliente.ui.profile.ProfileScreen
import pt.guimagua.cliente.ui.profile.ProfileUiState
import pt.guimagua.cliente.ui.theme.GuimaguaTheme

/** Ecrã principal da App Cliente com header, barra inferior e as 4 abas. */
@Composable
fun HomeScreen(viewModel: DashboardViewModel = hiltViewModel()) {
    val dashboardState by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScaffold(
        dashboardState = dashboardState,
        onSelectPool = viewModel::selectPool,
        onRefresh = viewModel::refresh,
        onRetry = viewModel::loadDashboard,
        profileContent = { modifier, showMessage ->
            ProfileRoute(
                onProfileUpdated = viewModel::loadDashboard,
                onSignedOut = viewModel::loadDashboard,
                onShowMessage = showMessage,
                modifier = modifier,
            )
        },
    )
}

@Composable
internal fun HomeScaffold(
    dashboardState: DashboardUiState,
    onSelectPool: (String) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    profileContent: @Composable (Modifier, (String) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by rememberSaveable { mutableStateOf(HomeTab.HOME) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val showMessage: (String) -> Unit = { message ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    val alertMessage = stringResource(
        when (dashboardState.assessment.quality) {
            WaterQuality.OUT_OF_RANGE -> R.string.header_alert_out_of_range
            WaterQuality.WARNING -> R.string.header_alert_warning
            WaterQuality.STALE -> R.string.header_alert_stale
            WaterQuality.GOOD, WaterQuality.NO_DATA -> R.string.header_alert_none
        },
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            GuimaguaHeader(
                initials = dashboardState.clientInitials,
                hasAlert = dashboardState.assessment.needsAttention,
                onNotificationsClick = { showMessage(alertMessage) },
                onProfileClick = { selectedTab = HomeTab.PROFILE },
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                HomeTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = tab == selectedTab,
                        onClick = { selectedTab = tab },
                        // O rótulo já identifica a aba para os leitores de ecrã.
                        icon = { Icon(painterResource(tab.iconRes), contentDescription = null) },
                        label = { Text(stringResource(tab.labelRes)) },
                    )
                }
            }
        },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding)
        when (selectedTab) {
            HomeTab.HOME -> DashboardScreen(
                uiState = dashboardState,
                onSelectPool = onSelectPool,
                onRefresh = onRefresh,
                onRetry = onRetry,
                modifier = contentModifier,
            )

            HomeTab.SERVICES -> TabPlaceholder(
                title = stringResource(R.string.tab_services),
                message = stringResource(R.string.services_placeholder),
                modifier = contentModifier,
            )

            HomeTab.POOLS -> TabPlaceholder(
                title = stringResource(R.string.tab_pools),
                message = stringResource(R.string.pools_placeholder),
                modifier = contentModifier,
            )

            HomeTab.PROFILE -> profileContent(contentModifier, showMessage)
        }
    }
}

@Composable
private fun TabPlaceholder(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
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
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    GuimaguaTheme {
        HomeScaffold(
            dashboardState = DashboardUiState(isLoading = false, isSignedIn = false),
            onSelectPool = {},
            onRefresh = {},
            onRetry = {},
            profileContent = { modifier, _ ->
                ProfileScreen(
                    uiState = ProfileUiState(isLoading = false, isSignedIn = false),
                    appVersion = "0.1.0",
                    onEditClick = {},
                    onCallSupport = {},
                    onSignOut = {},
                    onRetry = {},
                    modifier = modifier,
                )
            },
        )
    }
}
