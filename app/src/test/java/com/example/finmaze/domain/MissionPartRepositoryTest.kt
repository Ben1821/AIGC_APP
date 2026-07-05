package com.example.finmaze.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MissionPartRepositoryTest {

    @Test
    fun `returns 3 parts ordered 1 to 3, each linked to a real QuestionContent entry`() {
        val parts = MissionPartRepository.defaultParts()
        assertEquals(3, parts.size)
        assertEquals(listOf(1, 2, 3), parts.map { it.order })
        parts.forEach { part ->
            assertTrue(
                "part ${part.id} references an unknown questionId",
                QuestionContent.byQuestionId.containsKey(part.questionId)
            )
        }
    }

    @Test
    fun `part1 is the campus front-gate job scam location`() {
        val part1 = MissionPartRepository.defaultParts().first()
        assertEquals("part1", part1.id)
        assertEquals("逢甲大學大門口", part1.locationLabel)
        assertEquals(24.1788411, part1.latitude, 0.0000001)
        assertEquals(120.6466322, part1.longitude, 0.0000001)
        assertEquals("part1_title", part1.titleAsset)
        assertEquals("part1_video", part1.videoAsset)
        assertEquals("part1_qua", part1.quaAsset)
    }

    @Test
    fun `part2 and part3 use the college of business and Renyan building coordinates`() {
        val parts = MissionPartRepository.defaultParts()
        val part2 = parts[1]
        val part3 = parts[2]
        assertEquals("逢甲大學商學院", part2.locationLabel)
        assertEquals("逢甲大學人言大樓正門口", part3.locationLabel)
    }
}
