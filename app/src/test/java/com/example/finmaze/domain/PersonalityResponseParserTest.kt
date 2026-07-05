package com.example.finmaze.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class PersonalityResponseParserTest {

    @Test
    fun `splits personality and advice on the simplified markers`() {
        val (personality, advice) = PersonalityResponseParser.parse(
            "金融人格特质:你属于守护者,习惯查证信息。\n金融知识建议:持续保持查证习惯。",
            defaultPersonality = "fallback personality",
            defaultAdvice = "fallback advice",
        )
        assertEquals("你属于守护者,习惯查证信息。", personality)
        assertEquals("持续保持查证习惯。", advice)
    }

    @Test
    fun `falls back to defaults when no markers are found`() {
        val (personality, advice) = PersonalityResponseParser.parse(
            "这是一段完全没有标记的文字。",
            defaultPersonality = "预设人格文案",
            defaultAdvice = "预设建议文案",
        )
        assertEquals("这是一段完全没有标记的文字。", personality)
        assertEquals("预设建议文案", advice)
    }
}
