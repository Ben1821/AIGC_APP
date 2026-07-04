package com.example.finmaze.domain.model

data class MissionNode(
    val id: String,
    val title: String,
    val latitude: Double,
    val longitude: Double,
    val order: Int,
    val scenarioId: String,
)
