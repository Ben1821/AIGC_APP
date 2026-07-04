package com.example.finmaze.ui.report

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.finmaze.domain.ScenarioContent
import com.example.finmaze.domain.model.RiskLevel
import com.example.finmaze.state.SessionViewModel
import com.example.finmaze.ui.components.DisclaimerBlock
import com.example.finmaze.ui.theme.FinMazeExtendedTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(
    sessionViewModel: SessionViewModel,
    onViewBackpack: () -> Unit,
    onRestart: () -> Unit,
) {
    val state by sessionViewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { TopAppBar(title = { Text("你的反詐素養小結") }) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            state.profile?.let { profile ->
                Text(
                    "${profile.ageGroup.label} · 金融知識水平:${profile.financeLevel.label}",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }

            state.nodes.forEachIndexed { index, nodeState ->
                val optionId = state.decisions[nodeState.node.id]
                val optionText = ScenarioContent.byId[nodeState.node.scenarioId]
                    ?.options
                    ?.find { it.id == optionId }
                    ?.text
                val riskLevel = state.explanations[nodeState.node.id]?.riskLevel
                ReportRow(order = index + 1, title = nodeState.node.title, optionText = optionText, riskLevel = riskLevel)
            }

            DisclaimerBlock()

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onViewBackpack) { Text("查看背包") }
                Button(onClick = onRestart) { Text("重新開始") }
            }
        }
    }
}

@Composable
private fun ReportRow(order: Int, title: String, optionText: String?, riskLevel: RiskLevel?) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("$order. $title", style = MaterialTheme.typography.titleMedium)
        if (optionText != null) {
            Text("你的選擇:「$optionText」", style = MaterialTheme.typography.bodyMedium)
        }
        riskLevel?.let { level ->
            val colors = FinMazeExtendedTheme.colors
            val (background, foreground) = when (level) {
                RiskLevel.HIGH -> colors.riskHighBg to colors.riskHighFg
                RiskLevel.MEDIUM -> colors.riskMediumBg to colors.riskMediumFg
                RiskLevel.SAFE -> colors.riskSafeBg to colors.riskSafeFg
            }
            Surface(color = background, contentColor = foreground, shape = MaterialTheme.shapes.small) {
                Text(
                    "風險等級:${level.label}",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}
