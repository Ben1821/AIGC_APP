package com.example.finmaze.navigation

object FinMazeDestinations {
    const val HOME = "home"
    const val LEVELS = "levels"
    const val MAP = "map"
    const val ARNAV = "arnav/{partId}"
    const val MISSION = "mission/{partId}"
    const val QUESTION = "question/{partId}"
    const val ANALYSIS = "analysis"

    fun arnavRoute(partId: String) = "arnav/$partId"
    fun missionRoute(partId: String) = "mission/$partId"
    fun questionRoute(partId: String) = "question/$partId"
}
