package pt.guimagua.cliente.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import pt.guimagua.cliente.ui.auth.CompleteProfileRoute
import pt.guimagua.cliente.ui.auth.LoginRoute
import pt.guimagua.cliente.ui.auth.RegisterRoute
import pt.guimagua.cliente.ui.auth.SessionDestination
import pt.guimagua.cliente.ui.auth.StartRoute
import pt.guimagua.cliente.ui.auth.VerifyEmailRoute
import pt.guimagua.cliente.ui.pools.PoolsRoute

/**
 * Grafo de navegação: arranque → entrar ou criar conta → confirmar email → os seus dados → a minha piscina.
 * Cada mudança de sessão limpa o histórico, para o botão "voltar" não regressar a um passo já feito.
 */
@Composable
fun GuimaguaNavHost(navController: NavHostController = rememberNavController()) {
    val navigate: (SessionDestination) -> Unit = { destination -> navController.navigateClearingBackStack(destination) }

    NavHost(navController = navController, startDestination = Routes.START) {
        composable(Routes.START) {
            StartRoute(onNavigate = navigate)
        }
        composable(
            route = Routes.LOGIN,
            arguments = listOf(
                navArgument(Routes.LOGIN_NOTICE_ARG) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) {
            LoginRoute(
                onNavigate = navigate,
                onCreateAccount = { navController.navigate(Routes.REGISTER) { launchSingleTop = true } },
            )
        }
        composable(Routes.REGISTER) {
            RegisterRoute(onNavigate = navigate, onBack = { navController.popBackStack() })
        }
        composable(Routes.VERIFY_EMAIL) {
            VerifyEmailRoute(onNavigate = navigate)
        }
        composable(Routes.COMPLETE_PROFILE) {
            CompleteProfileRoute(onNavigate = navigate)
        }
        composable(Routes.HOME) {
            PoolsRoute(onNavigate = navigate)
        }
    }
}

private fun NavHostController.navigateClearingBackStack(destination: SessionDestination) {
    navigate(Routes.of(destination)) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}
