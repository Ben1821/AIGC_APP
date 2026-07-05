package com.example.finmaze.domain

import com.example.finmaze.domain.model.ConceptLesson
import com.example.finmaze.domain.model.PersonalityReport
import com.example.finmaze.domain.model.UserProfile

data class AnswerRecord(
    val partId: String,
    val optionId: String,
)

interface FinMazeAiService {
    suspend fun explain(partId: String, optionId: String, profile: UserProfile): Result<ConceptLesson>
    suspend fun analyze(answers: List<AnswerRecord>, profile: UserProfile): Result<PersonalityReport>
}
