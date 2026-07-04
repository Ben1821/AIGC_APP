package com.example.finmaze.domain.model

data class RiskExplanation(
    val scenarioId: String,
    val riskLevel: RiskLevel,
    val explanation: String,
    val advice: String,
)
