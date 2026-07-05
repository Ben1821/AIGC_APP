package com.example.finmaze.domain.model

data class LevelMeta(
    val levelId: String,
    val title: String,
    val difficulty: Int,
    val questionCount: Int,
    val unlocked: Boolean,
)
