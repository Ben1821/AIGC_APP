package com.example.finmaze.ui.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.finmaze.data.BlueLmRiskExplanationService
import com.example.finmaze.data.remote.NetworkModule
import com.example.finmaze.domain.model.RiskLevel
import com.example.finmaze.state.SessionViewModel
import com.example.finmaze.ui.components.DisclaimerBlock
import com.example.finmaze.ui.theme.FinMazeExtendedTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KnowledgeCardScreen(
    nodeId: String,
    sessionViewModel: SessionViewModel,
    onBackToMap: () -> Unit,
    onViewReport: () -> Unit,
) {
    val sessionState by sessionViewModel.state.collectAsStateWithLifecycle()
    val nodeState = sessionState.nodes.find { it.node.id == nodeId } ?: return
    val optionId = sessionState.decisions[nodeId] ?: return
    val profile = sessionState.profile ?: return

    val service = androidx.compose.runtime.remember { BlueLmRiskExplanationService(NetworkModule.api) }
    val cardViewModel = viewModel<KnowledgeCardViewModel>(
        factory = viewModelFactory {
            initializer {
                KnowledgeCardViewModel(nodeState.node.scenarioId, optionId, profile, service)
            }
        }
    )
    val uiState by cardViewModel.uiState.collectAsStateWithLifecycle()
    val isLastNode = sessionState.nodes.indexOf(nodeState) == sessionState.nodes.lastIndex

    LaunchedEffect(uiState) {
        val success = uiState as? CardUiState.Success ?: return@LaunchedEffect
        sessionViewModel.completeNode(nodeId, success.explanation)
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text(nodeState.node.title) }) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            when (val state = uiState) {
                is CardUiState.Loading -> {
                    CircularProgressIndicator()
                    Text("AI 正在生成風險解說...", style = MaterialTheme.typography.bodyLarge)
                }

                is CardUiState.Error -> {
                    Text(state.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = cardViewModel::retry) { Text("重試") }
                        OutlinedButton(onClick = cardViewModel::useFallback) { Text("仍要繼續(查看基本說明)") }
                    }
                }

                is CardUiState.Success -> {
                    RiskBadge(state.explanation.riskLevel)
                    Text(state.explanation.explanation, style = MaterialTheme.typography.bodyLarge)
                    Text("學習建議:${state.explanation.advice}", style = MaterialTheme.typography.bodyLarge)
                    DisclaimerBlock()
                    Text(
                        "已收錄至背包",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = onBackToMap) { Text("返回地圖") }
                        if (isLastNode) {
                            Button(onClick = onViewReport) { Text("查看素養報告") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RiskBadge(riskLevel: RiskLevel) {
    val colors = FinMazeExtendedTheme.colors
    val (background, foreground, icon) = when (riskLevel) {
        RiskLevel.HIGH -> Triple(colors.riskHighBg, colors.riskHighFg, "⚠")
        RiskLevel.MEDIUM -> Triple(colors.riskMediumBg, colors.riskMediumFg, "◐")
        RiskLevel.SAFE -> Triple(colors.riskSafeBg, colors.riskSafeFg, "✓")
    }
    Surface(color = background, contentColor = foreground, shape = MaterialTheme.shapes.small) {
        Text(
            text = "$icon ${riskLevel.label}",
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelLarge,
        )
    }
}
