package com.example.finmaze.domain

import com.example.finmaze.domain.model.EducationLevel
import com.example.finmaze.domain.model.UserProfile
import org.junit.Assert.assertTrue
import org.junit.Test

class ConceptLessonPromptBuilderTest {

    @Test
    fun `system prompt forbids investment advice and asks for a xuexi jianyi marker`() {
        assertTrue(ConceptLessonPromptBuilder.SYSTEM_PROMPT.contains("绝不提供任何投资建议"))
        assertTrue(ConceptLessonPromptBuilder.SYSTEM_PROMPT.contains("学习建议"))
    }

    @Test
    fun `user prompt embeds profile, scenario label, option text and the advice marker instruction`() {
        val profile = UserProfile(age = 20, occupation = "學生", education = EducationLevel.COLLEGE)
        val prompt = ConceptLessonPromptBuilder.buildUserPrompt(
            scenarioLabel = "校园兼职招聘,对方要求先付保证金才能上工",
            optionText = "先支付保证金,反正之后会退。",
            profile = profile,
        )

        assertTrue(prompt.contains("20"))
        assertTrue(prompt.contains("學生"))
        assertTrue(prompt.contains("專科/大學"))
        assertTrue(prompt.contains("校园兼职招聘,对方要求先付保证金才能上工"))
        assertTrue(prompt.contains("先支付保证金,反正之后会退。"))
        assertTrue(prompt.contains("学习建议:"))
    }
}
