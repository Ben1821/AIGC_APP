package com.example.finmaze.domain

import com.example.finmaze.domain.model.RiskExplanation
import com.example.finmaze.domain.model.UserProfile

interface RiskExplanationService {
    suspend fun explain(scenarioId: String, optionId: String, profile: UserProfile): Result<RiskExplanation>
}
