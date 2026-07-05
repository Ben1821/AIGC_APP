package com.example.finmaze.state

import androidx.lifecycle.ViewModel
import com.example.finmaze.domain.model.ConceptLesson
import com.example.finmaze.domain.model.PartStatus
import com.example.finmaze.domain.model.PersonalityReport
import com.example.finmaze.domain.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class SessionViewModel : ViewModel() {

    private val _state = MutableStateFlow(SessionState())
    val state: StateFlow<SessionState> = _state.asStateFlow()

    fun setProfile(profile: UserProfile) {
        _state.update { it.copy(profile = profile) }
    }

    fun enterLevel(levelId: String) {
        _state.update { it.copy(currentLevelId = levelId) }
    }

    fun selectOption(partId: String, optionId: String) {
        _state.update { current ->
            current.copy(
                decisions = current.decisions + (partId to optionId),
                currentPartId = partId,
            )
        }
    }

    fun completePart(partId: String, lesson: ConceptLesson) {
        _state.update { current ->
            val completedIndex = current.parts.indexOfFirst { it.part.id == partId }
            val updatedParts = current.parts.mapIndexed { index, partState ->
                when {
                    index == completedIndex -> partState.copy(status = PartStatus.COMPLETED)
                    index == completedIndex + 1 && partState.status == PartStatus.LOCKED ->
                        partState.copy(status = PartStatus.TARGET)
                    else -> partState
                }
            }
            current.copy(
                parts = updatedParts,
                lessons = current.lessons + (partId to lesson),
            )
        }
    }

    fun setPersonality(report: PersonalityReport) {
        _state.update { it.copy(personality = report) }
    }

    fun reset() {
        _state.value = SessionState()
    }
}
