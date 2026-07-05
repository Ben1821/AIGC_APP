package com.example.finmaze.domain.model

enum class EducationLevel(val label: String) {
    MIDDLE_SCHOOL("國中(含以下)"),
    HIGH_SCHOOL("高中職"),
    COLLEGE("專科/大學"),
    GRADUATE("碩士(含以上)"),
}

data class UserProfile(
    val age: Int,
    val occupation: String,
    val education: EducationLevel,
)
