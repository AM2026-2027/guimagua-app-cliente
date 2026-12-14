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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import pt.guimagua.cliente.R
import pt.guimagua.cliente.domain.auth.ClientRules
import pt.guimagua.cliente.domain.requests.RequestType
import pt.guimagua.cliente.ui.auth.SessionDestination
import pt.guimagua.cliente.ui.pools.PoolsRoute
import pt.guimagua.cliente.ui.pools.PoolsViewModel
import pt.guimagua.cliente.ui.profile.ProfileRoute
import pt.guimagua.cliente.ui.profile.ProfileViewModel
import pt.guimagua.cliente.ui.requests.RequestsRoute
import pt.guimagua.cliente.ui.requests.RequestsViewModel
import java.time.Instant

/**
 * Ecrã principal da App Cliente: cabeçalho, barra inferior e os 4 separadores (estrutura do PR #9 da
 * App Cliente, segundo o protótipo). Serviços tem os pedidos (RF-CLI02); Piscinas (RF-CLI03) chega no próximo PR.
 */
@Composable
fun MainRoute(
    onNavigate: (SessionDestination) -> Unit,
    poolsViewModel: PoolsViewModel = hiltViewModel(),
    profileViewModel: ProfileViewModel = hiltViewModel(),
    requestsViewModel: RequestsViewModel = hiltViewModel(),
) {
    val poolsState by poolsViewModel.uiState.collectAsStateWithLifecycle()
    val profileState by profileViewModel.uiState.collectAsStateWithLifecycle()
    val requestsState by requestsViewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableStateOf(HomeTab.HOME) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Sessão terminada ou sem ficha: os dois separadores podem pedir para voltar ao login.
    LaunchedEffect(poolsState.destination) {
        poolsState.destination?.let { destination ->
            onNavigate(destination)
            poolsViewModel.onNavigationHandled()
        }
    }
    LaunchedEffect(requestsState.destination) {
        requestsState.destination?.let { destination ->
            onNavigate(destination)
            requestsViewModel.onNavigationHandled()
        }
    }
    LaunchedEffect(profileState.destination) {
        profileState.destination?.let { destination ->
            onNavigate(destination)
            profileViewModel.onNavigationHandled()
        }
    }

    val name = profileState.client?.name ?: poolsState.clientName
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            GuimaguaHeader(
                initials = ClientRules.initials(name),
                hasAlert = poolsState.hasWaterAlerts(Instant.now()),
                // O sino leva ao Início, onde estão os alertas da água.
                onNotificationsClick = { selectedTab = HomeTab.HOME },
                onProfileClick = { selectedTab = HomeTab.PROFILE },
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                HomeTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = tab == selectedTab,
                        onClick = { selectedTab = tab },
                        // O rótulo já identifica o separador para os leitores de ecrã.
                        icon = { Icon(painterResource(tab.iconRes), contentDescription = null) },
                        label = { Text(stringResource(tab.labelRes)) },
                    )
                }
            }
        },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding)
        when (selectedTab) {
            HomeTab.HOME -> PoolsRoute(
                viewModel = poolsViewModel,
                onRequestAssistance = { poolId ->
                    requestsViewModel.onNewRequest(RequestType.BREAKDOWN, poolId)
                    selectedTab = HomeTab.SERVICES
                },
                modifier = contentModifier,
            )
            HomeTab.SERVICES -> RequestsRoute(
                viewModel = requestsViewModel,
                onSent = { message -> scope.launch { snackbarHostState.showSnackbar(message) } },
                modifier = contentModifier,
            )
            HomeTab.POOLS -> TabPlaceholder(
                title = stringResource(R.string.tab_pools),
                message = stringResource(R.string.pools_placeholder),
                modifier = contentModifier,
            )
            HomeTab.PROFILE -> ProfileRoute(
                viewModel = profileViewModel,
                onProfileSaved = { message ->
                    // O nome pode ter mudado: o Início volta a ler a ficha para a saudação.
                    poolsViewModel.onRetry()
                    scope.launch { snackbarHostState.showSnackbar(message) }
                },
                modifier = contentModifier,
            )
        }
    }
}

@Composable
private fun TabPlaceholder(title: String, message: String, modifier: Modifier = Modifier) {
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
