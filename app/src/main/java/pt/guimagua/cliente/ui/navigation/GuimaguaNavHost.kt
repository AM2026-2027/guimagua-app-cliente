package pt.guimagua.cliente.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import pt.guimagua.cliente.ui.home.HomeScreen

/** Grafo de navegação. Nesta fase só tem o ecrã inicial; o login do cliente entra na fase 1. */
@Composable
fun GuimaguaNavHost(navController: NavHostController = rememberNavController()) {
    NavHost(navController = navController, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen()
        }
    }
}
