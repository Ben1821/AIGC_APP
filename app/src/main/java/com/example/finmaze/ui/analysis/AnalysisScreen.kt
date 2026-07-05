package com.example.finmaze.ui.analysis

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.finmaze.data.BlueLmFinMazeAiService
import com.example.finmaze.data.remote.NetworkModule
import com.example.finmaze.domain.AnswerRecord
import com.example.finmaze.domain.model.PersonalityReport
import com.example.finmaze.state.SessionViewModel
import com.example.finmaze.ui.components.DisclaimerBlock

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalysisScreen(
    sessionViewModel: SessionViewModel,
    onBackToLevels: () -> Unit,
) {
    val sessionState by sessionViewModel.state.collectAsStateWithLifecycle()
    val profile = sessionState.profile ?: return
    val answers = sessionState.decisions.map { (partId, optionId) -> AnswerRecord(partId, optionId) }
    val cachedReport = sessionState.personality

    val service = remember { BlueLmFinMazeAiService(NetworkModule.api) }
    val viewModel = viewModel<AnalysisViewModel>(
        factory = viewModelFactory {
            initializer { AnalysisViewModel(answers, profile, service) }
        }
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { TopAppBar(title = { Text("你的金融人格分析") }) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            when {
                cachedReport != null -> AnalysisContent(cachedReport, onBackToLevels)
                else -> when (val state = uiState) {
                    is AnalysisUiState.Loading -> {
                        CircularProgressIndicator()
                        Text("AI 正在分析你的金融人格...", style = MaterialTheme.typography.bodyLarge)
                    }

                    is AnalysisUiState.Error -> {
                        Text(state.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(onClick = viewModel::retry) { Text("重試") }
                            OutlinedButton(onClick = viewModel::useFallback) { Text("查看基本說明") }
                        }
                    }

                    is AnalysisUiState.Success -> {
                        sessionViewModel.setPersonality(state.report)
                        AnalysisContent(state.report, onBackToLevels)
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalysisContent(report: PersonalityReport, onBackToLevels: () -> Unit) {
    Text("金融人格特質", style = MaterialTheme.typography.titleLarge)
    Text(report.personality, style = MaterialTheme.typography.bodyLarge)
    Text("金融知識建議", style = MaterialTheme.typography.titleLarge)
    Text(report.knowledgeAdvice, style = MaterialTheme.typography.bodyLarge)
    DisclaimerBlock()
    Button(onClick = onBackToLevels, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text("回到關卡列表")
    }
}
