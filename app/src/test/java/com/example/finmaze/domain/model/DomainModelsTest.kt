package com.example.finmaze.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class DomainModelsTest {

    @Test
    fun `AgeGroup has exactly the four SPEC options`() {
        assertEquals(
            listOf(AgeGroup.HIGH_SCHOOL, AgeGroup.UNDERGRADUATE, AgeGroup.GRADUATE, AgeGroup.OTHER),
            AgeGroup.entries
        )
    }

    @Test
    fun `FinanceLevel has exactly the three SPEC options`() {
        assertEquals(
            listOf(FinanceLevel.BEGINNER, FinanceLevel.INTERMEDIATE, FinanceLevel.ADVANCED),
            FinanceLevel.entries
        )
    }

    @Test
    fun `RiskLevel exposes a display label for each of the three levels`() {
        assertEquals("高風險", RiskLevel.HIGH.label)
        assertEquals("中風險", RiskLevel.MEDIUM.label)
        assertEquals("正確示範", RiskLevel.SAFE.label)
    }

    @Test
    fun `MissionNode is a plain data holder`() {
        val node = MissionNode(
            id = "node_night_market",
            title = "逢甲夜市・打工陷阱",
            latitude = 24.1804,
            longitude = 120.6459,
            order = 1,
            scenarioId = "scenario_night_market_job_scam",
        )
        assertEquals(1, node.order)
        assertEquals(NodeStatus.LOCKED, NodeStatus.entries.first())
    }
}
