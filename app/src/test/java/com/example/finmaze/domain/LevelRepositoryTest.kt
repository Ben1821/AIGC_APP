package com.example.finmaze.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelRepositoryTest {

    @Test
    fun `returns 3 levels, only the first unlocked`() {
        val levels = LevelRepository.defaultLevels()
        assertEquals(3, levels.size)
        assertTrue(levels[0].unlocked)
        assertFalse(levels[1].unlocked)
        assertFalse(levels[2].unlocked)
    }

    @Test
    fun `first level is the 3-part 初入社會 chapter`() {
        val first = LevelRepository.defaultLevels().first()
        assertEquals("level1", first.levelId)
        assertEquals("大學生活系列之一：初入社會", first.title)
        assertEquals(3, first.questionCount)
    }
}
