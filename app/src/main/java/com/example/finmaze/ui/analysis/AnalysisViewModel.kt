package com.example.finmaze.ui.analysis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.finmaze.domain.AnswerRecord
import com.example.finmaze.domain.BlueLmException
import com.example.finmaze.domain.FinMazeAiService
import com.example.finmaze.domain.PersonalityFallback
import com.example.finmaze.domain.model.PersonalityReport
import com.example.finmaze.domain.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AnalysisUiState {
    data object Loading : AnalysisUiState
    data class Success(val report: PersonalityReport) : AnalysisUiState
    data class Error(val message: String) : AnalysisUiState
}

class AnalysisViewModel(
    private val answers: List<AnswerRecord>,
    private val profile: UserProfile,
    private val service: FinMazeAiService,
) : ViewModel() {

    private val _uiState = MutableStateFlow<AnalysisUiState>(AnalysisUiState.Loading)
    val uiState: StateFlow<AnalysisUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun retry() = load()

    fun useFallback() {
        _uiState.value = AnalysisUiState.Success(
            PersonalityReport(personality = PersonalityFallback.PERSONALITY, knowledgeAdvice = PersonalityFallback.ADVICE)
        )
    }

    private fun load() {
        _uiState.value = AnalysisUiState.Loading
        viewModelScope.launch {
            val result = service.analyze(answers, profile)
            _uiState.value = result.fold(
                onSuccess = { AnalysisUiState.Success(it) },
                onFailure = { throwable ->
                    val message = (throwable as? BlueLmException)?.message ?: "發生未知錯誤,請重試。"
                    AnalysisUiState.Error(message)
                },
            )
        }
    }
}
