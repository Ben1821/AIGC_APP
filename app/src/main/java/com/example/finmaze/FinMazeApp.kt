package com.example.finmaze

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.finmaze.navigation.FinMazeDestinations
import com.example.finmaze.state.SessionViewModel
import com.example.finmaze.ui.analysis.AnalysisScreen
import com.example.finmaze.ui.arnav.ARNavScreen
import com.example.finmaze.ui.home.HomeScreen
import com.example.finmaze.ui.levels.LevelListScreen
import com.example.finmaze.ui.map.MapScreen
import com.example.finmaze.ui.mission.MissionScreen
import com.example.finmaze.ui.question.QuestionScreen

@Composable
fun FinMazeApp(sessionViewModel: SessionViewModel = viewModel()) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = FinMazeDestinations.HOME) {
        composable(FinMazeDestinations.HOME) {
            HomeScreen(
                onStart = { profile ->
                    sessionViewModel.setProfile(profile)
                    navController.navigate(FinMazeDestinations.LEVELS)
                }
            )
        }
        composable(FinMazeDestinations.LEVELS) {
            LevelListScreen(
                onLevelSelected = { levelId ->
                    sessionViewModel.enterLevel(levelId)
                    navController.navigate(FinMazeDestinations.MAP)
                }
            )
        }
        composable(FinMazeDestinations.MAP) {
            MapScreen(
                sessionViewModel = sessionViewModel,
                onOpenArNav = { partId -> navController.navigate(FinMazeDestinations.arnavRoute(partId)) },
            )
        }
        composable(FinMazeDestinations.ARNAV) { backStackEntry ->
            val partId = backStackEntry.arguments?.getString("partId").orEmpty()
            ARNavScreen(
                partId = partId,
                onArrived = { arrivedPartId -> navController.navigate(FinMazeDestinations.missionRoute(arrivedPartId)) },
                onBackToMap = { navController.popBackStack() },
            )
        }
        composable(FinMazeDestinations.MISSION) { backStackEntry ->
            val partId = backStackEntry.arguments?.getString("partId").orEmpty()
            MissionScreen(
                partId = partId,
                onAnswer = { answeredPartId -> navController.navigate(FinMazeDestinations.questionRoute(answeredPartId)) },
            )
        }
        composable(FinMazeDestinations.QUESTION) { backStackEntry ->
            val partId = backStackEntry.arguments?.getString("partId").orEmpty()
            QuestionScreen(
                partId = partId,
                sessionViewModel = sessionViewModel,
                onNextPart = { navController.popBackStack(FinMazeDestinations.MAP, inclusive = false) },
                onGoToAnalysis = {
                    navController.navigate(FinMazeDestinations.ANALYSIS) {
                        popUpTo(FinMazeDestinations.MAP) { inclusive = true }
                    }
                },
            )
        }
        composable(FinMazeDestinations.ANALYSIS) {
            AnalysisScreen(
                sessionViewModel = sessionViewModel,
                onBackToLevels = {
                    sessionViewModel.reset()
                    navController.navigate(FinMazeDestinations.LEVELS) {
                        popUpTo(0) { inclusive = true }
                    }
                },
            )
        }
    }
}
