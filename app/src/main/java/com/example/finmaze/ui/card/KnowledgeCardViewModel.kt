package com.example.finmaze.ui.card

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.finmaze.domain.BlueLmException
import com.example.finmaze.domain.RiskExplanationService
import com.example.finmaze.domain.ScenarioContent
import com.example.finmaze.domain.model.RiskExplanation
import com.example.finmaze.domain.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface CardUiState {
    data object Loading : CardUiState
    data class Success(val explanation: RiskExplanation) : CardUiState
    data class Error(val message: String) : CardUiState
}

class KnowledgeCardViewModel(
    private val scenarioId: String,
    private val optionId: String,
    private val profile: UserProfile,
    private val service: RiskExplanationService,
) : ViewModel() {

    private val _uiState = MutableStateFlow<CardUiState>(CardUiState.Loading)
    val uiState: StateFlow<CardUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun retry() = load()

    fun useFallback() {
        val scenario = ScenarioContent.byId.getValue(scenarioId)
        val option = scenario.options.first { it.id == optionId }
        val fallback = scenario.fallback.getValue(optionId)
        _uiState.value = CardUiState.Success(
            RiskExplanation(scenarioId, option.riskLevel, fallback.explanation, fallback.advice)
        )
    }

    private fun load() {
        _uiState.value = CardUiState.Loading
        viewModelScope.launch {
            val result = service.explain(scenarioId, optionId, profile)
            _uiState.value = result.fold(
                onSuccess = { CardUiState.Success(it) },
                onFailure = { throwable ->
                    val message = (throwable as? BlueLmException)?.message ?: "發生未知錯誤,請重試。"
                    CardUiState.Error(message)
                },
            )
        }
    }
}
