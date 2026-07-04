package com.example.finmaze.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class RiskExplanationResponseParserTest {

    @Test
    fun `splits explanation and advice on the simplified halfwidth marker`() {
        val (explanation, advice) = RiskExplanationResponseParser.parse(
            "这个选择风险很高,容易造成财物损失。学习建议:先查证再行动。",
            defaultAdvice = "fallback advice",
        )
        assertEquals("这个选择风险很高,容易造成财物损失。", explanation)
        assertEquals("先查证再行动。", advice)
    }

    @Test
    fun `splits on the fullwidth colon variant`() {
        val (explanation, advice) = RiskExplanationResponseParser.parse(
            "做得很好。学习建议：保持警觉心。",
            defaultAdvice = "fallback advice",
        )
        assertEquals("做得很好。", explanation)
        assertEquals("保持警觉心。", advice)
    }

    @Test
    fun `falls back to the provided default advice when no marker is found`() {
        val (explanation, advice) = RiskExplanationResponseParser.parse(
            "这是一段完全没有标记的说明文字。",
            defaultAdvice = "预设学习建议",
        )
        assertEquals("这是一段完全没有标记的说明文字。", explanation)
        assertEquals("预设学习建议", advice)
    }
}
