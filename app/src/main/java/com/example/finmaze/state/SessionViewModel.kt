package com.example.finmaze.state

import androidx.lifecycle.ViewModel
import com.example.finmaze.domain.model.NodeStatus
import com.example.finmaze.domain.model.RiskExplanation
import com.example.finmaze.domain.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class SessionViewModel : ViewModel() {

    private val _state = MutableStateFlow(SessionState())
    val state: StateFlow<SessionState> = _state.asStateFlow()

    fun setProfile(profile: UserProfile) {
        _state.update { it.copy(profile = profile) }
    }

    fun selectOption(nodeId: String, optionId: String) {
        _state.update { current ->
            current.copy(
                decisions = current.decisions + (nodeId to optionId),
                currentNodeId = nodeId,
            )
        }
    }

    fun completeNode(nodeId: String, explanation: RiskExplanation) {
        _state.update { current ->
            val completedIndex = current.nodes.indexOfFirst { it.node.id == nodeId }
            val updatedNodes = current.nodes.mapIndexed { index, nodeState ->
                when {
                    index == completedIndex -> nodeState.copy(status = NodeStatus.COMPLETED)
                    index == completedIndex + 1 && nodeState.status == NodeStatus.LOCKED ->
                        nodeState.copy(status = NodeStatus.UNLOCKED)
                    else -> nodeState
                }
            }
            current.copy(
                nodes = updatedNodes,
                explanations = current.explanations + (nodeId to explanation),
            )
        }
    }

    fun reset() {
        _state.value = SessionState()
    }
}
