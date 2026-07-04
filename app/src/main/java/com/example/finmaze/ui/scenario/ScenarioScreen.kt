package com.example.finmaze.ui.scenario

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.finmaze.domain.ScenarioContent
import com.example.finmaze.state.SessionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScenarioScreen(
    nodeId: String,
    sessionViewModel: SessionViewModel,
    onOptionSelected: (nodeId: String) -> Unit,
) {
    val state by sessionViewModel.state.collectAsStateWithLifecycle()
    val nodeState = state.nodes.find { it.node.id == nodeId } ?: return
    val scenario = ScenarioContent.byId[nodeState.node.scenarioId] ?: return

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
            Card {
                Text(
                    text = scenario.storyText,
                    modifier = Modifier.padding(20.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }

            Text("你會怎麼做?", style = MaterialTheme.typography.titleMedium)

            // 三個選項一律用同一個 OutlinedButton 樣式,不得依 option.riskLevel 改變外觀(見本檔最上方說明)。
            scenario.options.forEach { option ->
                OutlinedButton(
                    onClick = {
                        sessionViewModel.selectOption(nodeId, option.id)
                        onOptionSelected(nodeId)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = option.text,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Start,
                    )
                }
            }
        }
    }
}
