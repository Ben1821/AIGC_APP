package com.example.finmaze.domain.model

data class MissionPart(
    val id: String,
    val order: Int,
    val latitude: Double,
    val longitude: Double,
    val locationLabel: String,
    val titleAsset: String,
    val videoAsset: String,
    val quaAsset: String,
    val introLine: String,
    val questionId: String,
)
