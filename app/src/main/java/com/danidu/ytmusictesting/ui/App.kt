package com.danidu.ytmusictesting

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

private const val ROUTE_HOME = "home"
private const val ROUTE_SEARCH = "search"
private const val ROUTE_PLAYER = "player"

@Composable
fun AppNav() {
    val vm: PlayerViewModel = viewModel()
    val nav = rememberNavController()

    NavHost(navController = nav, startDestination = ROUTE_HOME) {
        composable(ROUTE_HOME) {
            HomeScreen(
                vm = vm,
                onOpenPlayer = { nav.navigate(ROUTE_PLAYER) },
                onSearch = { nav.navigate(ROUTE_SEARCH) { launchSingleTop = true } },
            )
        }
        composable(ROUTE_SEARCH) {
            SearchScreen(
                vm = vm,
                onOpenPlayer = { nav.navigate(ROUTE_PLAYER) },
                onHome = { nav.popBackStack(ROUTE_HOME, inclusive = false) },
            )
        }
        composable(ROUTE_PLAYER) {
            PlayerScreen(vm = vm, onBack = { nav.popBackStack() })
        }
    }
}
