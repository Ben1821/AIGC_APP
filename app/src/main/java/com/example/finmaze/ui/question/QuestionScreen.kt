package com.example.finmaze.ui.question

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.finmaze.data.BlueLmFinMazeAiService
import com.example.finmaze.data.remote.NetworkModule
import com.example.finmaze.domain.QuestionContent
import com.example.finmaze.domain.model.ConceptLesson
import com.example.finmaze.domain.model.UserProfile
import com.example.finmaze.state.SessionViewModel
import com.example.finmaze.ui.components.DisclaimerBlock

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestionScreen(
    partId: String,
    sessionViewModel: SessionViewModel,
    onNextPart: () -> Unit,
    onGoToAnalysis: () -> Unit,
) {
    val sessionState by sessionViewModel.state.collectAsStateWithLifecycle()
    val entry = QuestionContent.byQuestionId[partId] ?: return
    val profile = sessionState.profile ?: return
    val cachedLesson = sessionState.lessons[partId]
    val selectedOptionId = sessionState.decisions[partId]
    val isLastPart = sessionState.parts.last().part.id == partId

    Scaffold(
        topBar = { TopAppBar(title = { Text("你會怎麼做?") }) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
        ) {
            when {
                cachedLesson != null -> ScrollableColumn {
                    QuestionLessonContent(cachedLesson, isLastPart, onNextPart, onGoToAnalysis)
                }
                selectedOptionId != null -> LiveQuestionLessonContent(
                    partId = partId,
                    optionId = selectedOptionId,
                    profile = profile,
                    isLastPart = isLastPart,
                    sessionViewModel = sessionViewModel,
                    onNextPart = onNextPart,
                    onGoToAnalysis = onGoToAnalysis,
                )
                else -> ScrollableColumn {
                    entry.options.forEach { option ->
                        OutlinedButton(
                            onClick = { sessionViewModel.selectOption(partId, option.id) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(option.text, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScrollableColumn(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        content()
    }
}

@Composable
private fun LiveQuestionLessonContent(
    partId: String,
    optionId: String,
    profile: UserProfile,
    isLastPart: Boolean,
    sessionViewModel: SessionViewModel,
    onNextPart: () -> Unit,
    onGoToAnalysis: () -> Unit,
) {
    val service = remember { BlueLmFinMazeAiService(NetworkModule.api) }
    val questionViewModel = viewModel<QuestionViewModel>(
        key = "$partId-$optionId",
        factory = viewModelFactory {
            initializer { QuestionViewModel(partId, optionId, profile, service) }
        }
    )
    val uiState by questionViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState) {
        val success = uiState as? QuestionUiState.Success ?: return@LaunchedEffect
        sessionViewModel.completePart(partId, success.lesson)
    }

    when (val state = uiState) {
        is QuestionUiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    CircularProgressIndicator()
                    Text("AI 正在生成觀念教學...", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }

        is QuestionUiState.Error -> {
            ScrollableColumn {
                Text(state.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = questionViewModel::retry) { Text("重試") }
                    OutlinedButton(onClick = questionViewModel::useFallback) { Text("查看基本說明") }
                }
            }
        }

        is QuestionUiState.Success -> ScrollableColumn {
            QuestionLessonContent(state.lesson, isLastPart, onNextPart, onGoToAnalysis)
        }
    }
}

@Composable
private fun QuestionLessonContent(
    lesson: ConceptLesson,
    isLastPart: Boolean,
    onNextPart: () -> Unit,
    onGoToAnalysis: () -> Unit,
) {
    Text(lesson.explanation, style = MaterialTheme.typography.bodyLarge)
    Text("學習建議:${lesson.advice}", style = MaterialTheme.typography.bodyLarge)
    DisclaimerBlock()
    Button(
        onClick = if (isLastPart) onGoToAnalysis else onNextPart,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(if (isLastPart) "前往 AI 分析" else "前往下一個地點")
    }
}
