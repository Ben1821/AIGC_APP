package com.example.finmaze

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
            PlaceholderScreen(title = "知識卡 Card($nodeId)") {
                Button(onClick = { navController.popBackStack(FinMazeDestinations.MAP, inclusive = false) }) {
                    Text("返回地圖")
                }
                Button(onClick = { navController.navigate(FinMazeDestinations.REPORT) }) {
                    Text("查看素養報告")
                }
            }
        }
        composable(FinMazeDestinations.REPORT) {
            PlaceholderScreen(title = "素養報告 Report") {
                Button(onClick = { navController.navigate(FinMazeDestinations.BACKPACK) }) {
                    Text("查看背包")
                }
                Button(
                    onClick = {
                        sessionViewModel.reset()
                        navController.navigate(FinMazeDestinations.HOME) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                ) {
                    Text("重新開始")
                }
            }
        }
        composable(FinMazeDestinations.BACKPACK) {
            PlaceholderScreen(title = "背包 Backpack") {
                Button(onClick = { navController.popBackStack() }) {
                    Text("返回")
                }
            }
        }
    }
}

@Composable
private fun PlaceholderScreen(title: String, actions: @Composable () -> Unit) {
    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        ) {
            Text(title, style = MaterialTheme.typography.headlineMedium)
            actions()
        }
    }
}
