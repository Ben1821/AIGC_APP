package com.example.finmaze.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ConceptLessonTest {

    @Test
    fun `ConceptLesson has no risk level field, only partId, explanation and advice`() {
        val lesson = ConceptLesson(partId = "part1", explanation = "解释文字", advice = "学习建议文字")
        assertEquals("part1", lesson.partId)
        assertEquals("解释文字", lesson.explanation)
        assertEquals("学习建议文字", lesson.advice)
    }

    @Test
    fun `PersonalityReport stores personality and knowledgeAdvice`() {
        val report = PersonalityReport(personality = "你是守护者", knowledgeAdvice = "持续查证")
        assertEquals("你是守护者", report.personality)
        assertEquals("持续查证", report.knowledgeAdvice)
    }
}
