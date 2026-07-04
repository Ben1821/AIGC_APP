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
            PlaceholderScreen(title = "地圖 Map") {
                Button(onClick = { navController.navigate(FinMazeDestinations.scenarioRoute("node_night_market")) }) {
                    Text("進入節點 1")
                }
                Button(onClick = { navController.navigate(FinMazeDestinations.BACKPACK) }) {
                    Text("背包")
                }
                Button(onClick = { navController.navigate(FinMazeDestinations.REPORT) }) {
                    Text("素養報告")
                }
            }
        }
        composable(FinMazeDestinations.SCENARIO) { backStackEntry ->
            val nodeId = backStackEntry.arguments?.getString("nodeId").orEmpty()
            PlaceholderScreen(title = "劇情 Scenario($nodeId)") {
                Button(onClick = { navController.navigate(FinMazeDestinations.cardRoute(nodeId)) }) {
                    Text("選擇選項")
                }
            }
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
