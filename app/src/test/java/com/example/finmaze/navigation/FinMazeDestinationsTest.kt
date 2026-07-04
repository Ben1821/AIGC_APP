package com.example.finmaze.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class FinMazeDestinationsTest {

    @Test
    fun `scenarioRoute builds the SPEC scenario slash nodeId path`() {
        assertEquals("scenario/node_library", FinMazeDestinations.scenarioRoute("node_library"))
    }

    @Test
    fun `cardRoute builds the SPEC card slash nodeId path`() {
        assertEquals("card/node_dorm", FinMazeDestinations.cardRoute("node_dorm"))
    }

    @Test
    fun `static routes match SPEC section 3_2`() {
        assertEquals("home", FinMazeDestinations.HOME)
        assertEquals("map", FinMazeDestinations.MAP)
        assertEquals("report", FinMazeDestinations.REPORT)
        assertEquals("backpack", FinMazeDestinations.BACKPACK)
    }
}
