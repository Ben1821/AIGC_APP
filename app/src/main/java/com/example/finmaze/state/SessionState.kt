package com.example.finmaze.state

import com.example.finmaze.domain.MissionNodeRepository
import com.example.finmaze.domain.model.MissionNode
import com.example.finmaze.domain.model.NodeStatus
import com.example.finmaze.domain.model.RiskExplanation
import com.example.finmaze.domain.model.UserProfile

data class MissionNodeState(
    val node: MissionNode,
    val status: NodeStatus,
)

data class SessionState(
    val profile: UserProfile? = null,
    val nodes: List<MissionNodeState> = defaultNodeStates(),
    val decisions: Map<String, String> = emptyMap(),
    val explanations: Map<String, RiskExplanation> = emptyMap(),
    val currentNodeId: String? = null,
)

fun defaultNodeStates(): List<MissionNodeState> =
    MissionNodeRepository.defaultNodes().mapIndexed { index, node ->
        MissionNodeState(node = node, status = if (index == 0) NodeStatus.UNLOCKED else NodeStatus.LOCKED)
    }
