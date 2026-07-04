package com.example.finmaze.ui.backpack

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.finmaze.domain.model.RiskExplanation
import com.example.finmaze.domain.model.RiskLevel
import com.example.finmaze.state.SessionViewModel
import com.example.finmaze.ui.theme.FinMazeExtendedTheme
import androidx.compose.material3.ExperimentalMaterial3Api

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackpackScreen(sessionViewModel: SessionViewModel, onBack: () -> Unit) {
    val state by sessionViewModel.state.collectAsStateWithLifecycle()
    var expanded by remember { mutableStateOf<RiskExplanation?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("背包") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Text("←", style = MaterialTheme.typography.titleLarge) }
                },
            )
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(state.nodes, key = { it.node.id }) { nodeState ->
                val explanation = state.explanations[nodeState.node.id]
                if (explanation != null) {
                    CollectedCard(nodeState.node.title, explanation, onClick = { expanded = explanation })
                } else {
                    PlaceholderCard(nodeState.node.title)
                }
            }
        }
    }

    expanded?.let { explanation ->
        AlertDialog(
            onDismissRequest = { expanded = null },
            confirmButton = { TextButton(onClick = { expanded = null }) { Text("關閉") } },
            title = { Text(explanation.riskLevel.label) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(explanation.explanation)
                    Text("學習建議:${explanation.advice}")
                }
            },
        )
    }
}

@Composable
private fun CollectedCard(title: String, explanation: RiskExplanation, onClick: () -> Unit) {
    val colors = FinMazeExtendedTheme.colors
    val (background, foreground) = when (explanation.riskLevel) {
        RiskLevel.HIGH -> colors.riskHighBg to colors.riskHighFg
        RiskLevel.MEDIUM -> colors.riskMediumBg to colors.riskMediumFg
        RiskLevel.SAFE -> colors.riskSafeBg to colors.riskSafeFg
    }
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = background, contentColor = foreground),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(explanation.riskLevel.label, style = MaterialTheme.typography.labelLarge)
            Text(
                explanation.explanation,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun PlaceholderCard(title: String) {
    val colors = FinMazeExtendedTheme.colors
    Card(colors = CardDefaults.cardColors(containerColor = colors.nodeLockedBg, contentColor = colors.nodeLockedFg)) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("🔒", style = MaterialTheme.typography.headlineMedium)
            Text(title, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
            Text("未收集", style = MaterialTheme.typography.labelSmall)
        }
    }
}
