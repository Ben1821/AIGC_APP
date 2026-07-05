package com.example.finmaze.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class LevelMetaTest {

    @Test
    fun `LevelMeta is a plain data holder`() {
        val meta = LevelMeta(levelId = "level1", title = "大學生活系列之一：初入社會", difficulty = 1, questionCount = 3, unlocked = true)
        assertEquals("大學生活系列之一：初入社會", meta.title)
        assertEquals(3, meta.questionCount)
    }

    @Test
    fun `locked levels expose unlocked false`() {
        val meta = LevelMeta(levelId = "level2", title = "投資的第一桶金", difficulty = 2, questionCount = 4, unlocked = false)
        assertFalse(meta.unlocked)
    }
}
