package com.example.finmaze

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.finmaze.navigation.FinMazeDestinations
import com.example.finmaze.state.SessionViewModel

@Composable
fun FinMazeApp(sessionViewModel: SessionViewModel = viewModel()) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = FinMazeDestinations.HOME) {
        composable(FinMazeDestinations.HOME) {
            com.example.finmaze.ui.home.HomeScreen(
                onStart = { profile ->
                    sessionViewModel.setProfile(profile)
                    navController.navigate(FinMazeDestinations.MAP)
                }
            )
        }
        composable(FinMazeDestinations.MAP) {
            com.example.finmaze.ui.map.MapScreen(
                sessionViewModel = sessionViewModel,
                onOpenScenario = { nodeId -> navController.navigate(FinMazeDestinations.scenarioRoute(nodeId)) },
                onOpenBackpack = { navController.navigate(FinMazeDestinations.BACKPACK) },
                onOpenReport = { navController.navigate(FinMazeDestinations.REPORT) },
            )
        }
        composable(FinMazeDestinations.SCENARIO) { backStackEntry ->
            val nodeId = backStackEntry.arguments?.getString("nodeId").orEmpty()
            com.example.finmaze.ui.scenario.ScenarioScreen(
                nodeId = nodeId,
                sessionViewModel = sessionViewModel,
                onOptionSelected = { navController.navigate(FinMazeDestinations.cardRoute(nodeId)) },
            )
        }
        composable(FinMazeDestinations.CARD) { backStackEntry ->
            val nodeId = backStackEntry.arguments?.getString("nodeId").orEmpty()
            com.example.finmaze.ui.card.KnowledgeCardScreen(
                nodeId = nodeId,
                sessionViewModel = sessionViewModel,
                onBackToMap = { navController.popBackStack(FinMazeDestinations.MAP, inclusive = false) },
                onViewReport = { navController.navigate(FinMazeDestinations.REPORT) },
            )
        }
        composable(FinMazeDestinations.REPORT) {
            com.example.finmaze.ui.report.ReportScreen(
                sessionViewModel = sessionViewModel,
                onViewBackpack = { navController.navigate(FinMazeDestinations.BACKPACK) },
                onRestart = {
                    sessionViewModel.reset()
                    navController.navigate(FinMazeDestinations.HOME) {
                        popUpTo(0) { inclusive = true }
                    }
                },
            )
        }
        composable(FinMazeDestinations.BACKPACK) {
            com.example.finmaze.ui.backpack.BackpackScreen(
                sessionViewModel = sessionViewModel,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
