package com.example.finmaze.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestionContentTest {

    @Test
    fun `has exactly part1, part2 and part3 entries`() {
        assertEquals(setOf("part1", "part2", "part3"), QuestionContent.byQuestionId.keys)
    }

    @Test
    fun `every entry has exactly options A, B and C`() {
        QuestionContent.byQuestionId.values.forEach { entry ->
            assertEquals(listOf("A", "B", "C"), entry.options.map { it.id })
        }
    }

    @Test
    fun `every option has a fallback lesson for AI failure`() {
        QuestionContent.byQuestionId.values.forEach { entry ->
            entry.options.forEach { option ->
                assertTrue(
                    "missing fallback for ${entry.questionId}/${option.id}",
                    entry.fallback.containsKey(option.id)
                )
                val fallback = entry.fallback.getValue(option.id)
                assertTrue(fallback.explanation.isNotBlank())
                assertTrue(fallback.advice.isNotBlank())
            }
        }
    }

    @Test
    fun `part1 option A is the impulsive pay-deposit choice`() {
        val part1 = QuestionContent.byQuestionId.getValue("part1")
        assertEquals("先支付保证金,反正之后会退。", part1.options.first { it.id == "A" }.text)
    }
}
