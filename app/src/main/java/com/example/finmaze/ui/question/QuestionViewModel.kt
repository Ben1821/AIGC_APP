package com.example.finmaze.ui.question

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.finmaze.domain.BlueLmException
import com.example.finmaze.domain.FinMazeAiService
import com.example.finmaze.domain.QuestionContent
import com.example.finmaze.domain.model.ConceptLesson
import com.example.finmaze.domain.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface QuestionUiState {
    data object Loading : QuestionUiState
    data class Success(val lesson: ConceptLesson) : QuestionUiState
    data class Error(val message: String) : QuestionUiState
}

class QuestionViewModel(
    private val partId: String,
    private val optionId: String,
    private val profile: UserProfile,
    private val service: FinMazeAiService,
) : ViewModel() {

    private val _uiState = MutableStateFlow<QuestionUiState>(QuestionUiState.Loading)
    val uiState: StateFlow<QuestionUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun retry() = load()

    fun useFallback() {
        val entry = QuestionContent.byQuestionId.getValue(partId)
        val fallback = entry.fallback.getValue(optionId)
        _uiState.value = QuestionUiState.Success(
            ConceptLesson(partId = partId, explanation = fallback.explanation, advice = fallback.advice)
        )
    }

    private fun load() {
        _uiState.value = QuestionUiState.Loading
        viewModelScope.launch {
            val result = service.explain(partId, optionId, profile)
            _uiState.value = result.fold(
                onSuccess = { QuestionUiState.Success(it) },
                onFailure = { throwable ->
                    val message = (throwable as? BlueLmException)?.message ?: "發生未知錯誤,請重試。"
                    QuestionUiState.Error(message)
                },
            )
        }
    }
}
