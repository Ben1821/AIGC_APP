package com.example.finmaze.domain.model

enum class AgeGroup(val label: String) {
    HIGH_SCHOOL("高中生"),
    UNDERGRADUATE("大學生"),
    GRADUATE("研究生"),
    OTHER("其他"),
}

enum class FinanceLevel(val label: String) {
    BEGINNER("初級"),
    INTERMEDIATE("中級"),
    ADVANCED("進階"),
}

data class UserProfile(
    val ageGroup: AgeGroup,
    val financeLevel: FinanceLevel,
)
