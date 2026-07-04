package com.example.finmaze.state

import com.example.finmaze.domain.model.AgeGroup
import com.example.finmaze.domain.model.FinanceLevel
import com.example.finmaze.domain.model.NodeStatus
import com.example.finmaze.domain.model.RiskExplanation
import com.example.finmaze.domain.model.RiskLevel
import com.example.finmaze.domain.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionViewModelTest {

    @Test
    fun `initial state has node 1 unlocked and the rest locked`() {
        val vm = SessionViewModel()
        val nodes = vm.state.value.nodes
        assertEquals(NodeStatus.UNLOCKED, nodes[0].status)
        assertEquals(NodeStatus.LOCKED, nodes[1].status)
        assertEquals(NodeStatus.LOCKED, nodes[2].status)
    }

    @Test
    fun `setProfile stores the profile`() {
        val vm = SessionViewModel()
        val profile = UserProfile(AgeGroup.UNDERGRADUATE, FinanceLevel.BEGINNER)
        vm.setProfile(profile)
        assertEquals(profile, vm.state.value.profile)
    }

    @Test
    fun `selectOption records the decision for a node`() {
        val vm = SessionViewModel()
        val firstNodeId = vm.state.value.nodes[0].node.id
        vm.selectOption(firstNodeId, "opt_verify_official")
        assertEquals("opt_verify_official", vm.state.value.decisions[firstNodeId])
    }

    @Test
    fun `completeNode marks the node completed, unlocks the next one and fills the backpack`() {
        val vm = SessionViewModel()
        val nodeId = vm.state.value.nodes[0].node.id
        val explanation = RiskExplanation(
            scenarioId = "scenario_night_market_job_scam",
            riskLevel = RiskLevel.SAFE,
            explanation = "做得好",
            advice = "保持警觉",
        )

        vm.completeNode(nodeId, explanation)

        val state = vm.state.value
        assertEquals(NodeStatus.COMPLETED, state.nodes[0].status)
        assertEquals(NodeStatus.UNLOCKED, state.nodes[1].status)
        assertEquals(explanation, state.explanations[nodeId])
    }

    @Test
    fun `reset restores the initial state`() {
        val vm = SessionViewModel()
        val nodeId = vm.state.value.nodes[0].node.id
        vm.setProfile(UserProfile(AgeGroup.GRADUATE, FinanceLevel.ADVANCED))
        vm.selectOption(nodeId, "opt_ignore")
        vm.completeNode(
            nodeId,
            RiskExplanation("scenario_night_market_job_scam", RiskLevel.MEDIUM, "e", "a")
        )

        vm.reset()

        val state = vm.state.value
        assertNull(state.profile)
        assertEquals(NodeStatus.UNLOCKED, state.nodes[0].status)
        assertEquals(NodeStatus.LOCKED, state.nodes[1].status)
        assertEquals(emptyMap<String, String>(), state.decisions)
        assertEquals(emptyMap<String, RiskExplanation>(), state.explanations)
    }
}
