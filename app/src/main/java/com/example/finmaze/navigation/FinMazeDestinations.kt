package com.example.finmaze.navigation

object FinMazeDestinations {
    const val HOME = "home"
    const val MAP = "map"
    const val SCENARIO = "scenario/{nodeId}"
    const val CARD = "card/{nodeId}"
    const val REPORT = "report"
    const val BACKPACK = "backpack"

    fun scenarioRoute(nodeId: String) = "scenario/$nodeId"
    fun cardRoute(nodeId: String) = "card/$nodeId"
}
