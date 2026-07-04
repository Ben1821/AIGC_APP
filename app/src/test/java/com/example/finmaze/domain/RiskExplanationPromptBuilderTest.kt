package com.example.finmaze.domain

import com.example.finmaze.domain.model.AgeGroup
import com.example.finmaze.domain.model.FinanceLevel
import com.example.finmaze.domain.model.UserProfile
import org.junit.Assert.assertTrue
import org.junit.Test

class RiskExplanationPromptBuilderTest {

    @Test
    fun `system prompt forbids investment advice`() {
        assertTrue(RiskExplanationPromptBuilder.SYSTEM_PROMPT.contains("绝不提供任何投资建议"))
    }

    @Test
    fun `user prompt embeds profile, scenario label, option text and the advice marker instruction`() {
        val profile = UserProfile(AgeGroup.UNDERGRADUATE, FinanceLevel.BEGINNER)
        val prompt = RiskExplanationPromptBuilder.buildUserPrompt(
            scenarioId = "scenario_night_market_job_scam",
            optionText = "加对方 LINE,转账缴纳 200 元保证金,尽快抢到名额",
            profile = profile,
        )

        assertTrue(prompt.contains("大學生"))
        assertTrue(prompt.contains("初級"))
        assertTrue(prompt.contains("逢甲夜市打工邀约"))
        assertTrue(prompt.contains("加对方 LINE,转账缴纳 200 元保证金,尽快抢到名额"))
        assertTrue(prompt.contains("学习建议:"))
    }
}
