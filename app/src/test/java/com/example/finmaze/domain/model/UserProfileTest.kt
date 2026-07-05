package com.example.finmaze.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class UserProfileTest {

    @Test
    fun `EducationLevel exposes the four SPEC options with labels`() {
        assertEquals(
            listOf("國中(含以下)", "高中職", "專科/大學", "碩士(含以上)"),
            EducationLevel.entries.map { it.label }
        )
    }

    @Test
    fun `UserProfile stores age, occupation and education`() {
        val profile = UserProfile(age = 20, occupation = "學生", education = EducationLevel.COLLEGE)
        assertEquals(20, profile.age)
        assertEquals("學生", profile.occupation)
        assertEquals(EducationLevel.COLLEGE, profile.education)
    }
}
