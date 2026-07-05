package com.example.finmaze.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class FinMazeDestinationsTest {

    @Test
    fun `arnavRoute builds the SPEC arnav slash partId path`() {
        assertEquals("arnav/part2", FinMazeDestinations.arnavRoute("part2"))
    }

    @Test
    fun `missionRoute builds the SPEC mission slash partId path`() {
        assertEquals("mission/part3", FinMazeDestinations.missionRoute("part3"))
    }

    @Test
    fun `questionRoute builds the SPEC question slash partId path`() {
        assertEquals("question/part1", FinMazeDestinations.questionRoute("part1"))
    }

    @Test
    fun `static routes match SPEC section 3_2`() {
        assertEquals("home", FinMazeDestinations.HOME)
        assertEquals("levels", FinMazeDestinations.LEVELS)
        assertEquals("map", FinMazeDestinations.MAP)
        assertEquals("arnav/{partId}", FinMazeDestinations.ARNAV)
        assertEquals("mission/{partId}", FinMazeDestinations.MISSION)
        assertEquals("question/{partId}", FinMazeDestinations.QUESTION)
        assertEquals("analysis", FinMazeDestinations.ANALYSIS)
    }
}
