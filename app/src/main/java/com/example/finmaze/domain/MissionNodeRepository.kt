package com.example.finmaze.domain

import com.example.finmaze.domain.model.MissionNode

/**
 * 逢甲大學 3 個節點的座標為概略值(SPEC §4.2),非實測 GPS 數據。
 */
object MissionNodeRepository {
    fun defaultNodes(): List<MissionNode> = listOf(
        MissionNode(
            id = "node_night_market",
            title = "逢甲夜市・打工陷阱",
            latitude = 24.1804,
            longitude = 120.6459,
            order = 1,
            scenarioId = "scenario_night_market_job_scam",
        ),
        MissionNode(
            id = "node_library",
            title = "圖書館・投資陷阱",
            latitude = 24.1793,
            longitude = 120.6465,
            order = 2,
            scenarioId = "scenario_dating_investment_scam",
        ),
        MissionNode(
            id = "node_dorm",
            title = "學生宿舍・分期陷阱",
            latitude = 24.1774,
            longitude = 120.6494,
            order = 3,
            scenarioId = "scenario_installment_cash_card_trap",
        ),
    )
}
