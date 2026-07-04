package com.example.finmaze.domain

import com.example.finmaze.domain.model.RiskLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScenarioContentTest {

    @Test
    fun `every scenario has exactly one HIGH, one MEDIUM and one SAFE option`() {
        ScenarioContent.byId.values.forEach { scenario ->
            val levels = scenario.options.map { it.riskLevel }.toSet()
            assertEquals(
                "scenario ${scenario.scenarioId} must expose all three risk levels",
                setOf(RiskLevel.HIGH, RiskLevel.MEDIUM, RiskLevel.SAFE),
                levels
            )
            assertEquals(3, scenario.options.size)
        }
    }

    @Test
    fun `every option has a fallback explanation for AI failure`() {
        ScenarioContent.byId.values.forEach { scenario ->
            scenario.options.forEach { option ->
                assertTrue(
                    "missing fallback for ${scenario.scenarioId}/${option.id}",
                    scenario.fallback.containsKey(option.id)
                )
            }
        }
    }

    @Test
    fun `MissionNodeRepository returns 3 nodes ordered 1 to 3 linked to real scenarios`() {
        val nodes = MissionNodeRepository.defaultNodes()
        assertEquals(3, nodes.size)
        assertEquals(listOf(1, 2, 3), nodes.map { it.order })
        nodes.forEach { node ->
            assertTrue(
                "node ${node.id} references an unknown scenarioId",
                ScenarioContent.byId.containsKey(node.scenarioId)
            )
        }
    }
}
