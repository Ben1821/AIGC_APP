package com.example.finmaze.state

import com.example.finmaze.domain.MissionPartRepository
import com.example.finmaze.domain.model.ConceptLesson
import com.example.finmaze.domain.model.MissionPart
import com.example.finmaze.domain.model.PartStatus
import com.example.finmaze.domain.model.PersonalityReport
import com.example.finmaze.domain.model.UserProfile

data class MissionPartState(
    val part: MissionPart,
    val status: PartStatus,
)

data class SessionState(
    val profile: UserProfile? = null,
    val currentLevelId: String? = null,
    val parts: List<MissionPartState> = defaultPartStates(),
    val decisions: Map<String, String> = emptyMap(),
    val lessons: Map<String, ConceptLesson> = emptyMap(),
    val currentPartId: String? = null,
    val personality: PersonalityReport? = null,
)

fun defaultPartStates(): List<MissionPartState> =
    MissionPartRepository.defaultParts().mapIndexed { index, part ->
        MissionPartState(part = part, status = if (index == 0) PartStatus.TARGET else PartStatus.LOCKED)
    }
