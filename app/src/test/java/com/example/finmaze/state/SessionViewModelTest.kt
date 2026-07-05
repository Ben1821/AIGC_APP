package com.example.finmaze.state

import com.example.finmaze.domain.model.ConceptLesson
import com.example.finmaze.domain.model.EducationLevel
import com.example.finmaze.domain.model.PartStatus
import com.example.finmaze.domain.model.PersonalityReport
import com.example.finmaze.domain.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionViewModelTest {

    @Test
    fun `initial state has part1 as TARGET and the rest LOCKED`() {
        val vm = SessionViewModel()
        val parts = vm.state.value.parts
        assertEquals(PartStatus.TARGET, parts[0].status)
        assertEquals(PartStatus.LOCKED, parts[1].status)
        assertEquals(PartStatus.LOCKED, parts[2].status)
    }

    @Test
    fun `setProfile stores the profile`() {
        val vm = SessionViewModel()
        val profile = UserProfile(age = 20, occupation = "學生", education = EducationLevel.COLLEGE)
        vm.setProfile(profile)
        assertEquals(profile, vm.state.value.profile)
    }

    @Test
    fun `enterLevel stores the current level id`() {
        val vm = SessionViewModel()
        vm.enterLevel("level1")
        assertEquals("level1", vm.state.value.currentLevelId)
    }

    @Test
    fun `selectOption records the decision and current part`() {
        val vm = SessionViewModel()
        val partId = vm.state.value.parts[0].part.id
        vm.selectOption(partId, "C")
        assertEquals("C", vm.state.value.decisions[partId])
        assertEquals(partId, vm.state.value.currentPartId)
    }

    @Test
    fun `completePart marks the part completed, unlocks the next one and stores the lesson`() {
        val vm = SessionViewModel()
        val partId = vm.state.value.parts[0].part.id
        val lesson = ConceptLesson(partId = partId, explanation = "做得好", advice = "保持警觉")

        vm.completePart(partId, lesson)

        val state = vm.state.value
        assertEquals(PartStatus.COMPLETED, state.parts[0].status)
        assertEquals(PartStatus.TARGET, state.parts[1].status)
        assertEquals(lesson, state.lessons[partId])
    }

    @Test
    fun `setPersonality stores the personality report`() {
        val vm = SessionViewModel()
        val report = PersonalityReport(personality = "守护者", knowledgeAdvice = "持续查证")
        vm.setPersonality(report)
        assertEquals(report, vm.state.value.personality)
    }

    @Test
    fun `reset restores the initial state`() {
        val vm = SessionViewModel()
        val partId = vm.state.value.parts[0].part.id
        vm.setProfile(UserProfile(age = 25, occupation = "上班族", education = EducationLevel.GRADUATE))
        vm.enterLevel("level1")
        vm.selectOption(partId, "A")
        vm.completePart(partId, ConceptLesson(partId, "e", "a"))
        vm.setPersonality(PersonalityReport("p", "k"))

        vm.reset()

        val state = vm.state.value
        assertNull(state.profile)
        assertNull(state.currentLevelId)
        assertNull(state.personality)
        assertEquals(PartStatus.TARGET, state.parts[0].status)
        assertEquals(PartStatus.LOCKED, state.parts[1].status)
        assertEquals(emptyMap<String, String>(), state.decisions)
        assertEquals(emptyMap<String, ConceptLesson>(), state.lessons)
    }
}
