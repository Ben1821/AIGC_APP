package com.example.finmaze.domain

import com.example.finmaze.domain.model.MissionPart

/**
 * 逢甲大學 3 個地點的座標(SPEC §4.2,依現場覆核後的實測值)。
 */
object MissionPartRepository {
    fun defaultParts(): List<MissionPart> = listOf(
        MissionPart(
            id = "part1",
            order = 1,
            latitude = 24.1788411,
            longitude = 120.6466322,
            locationLabel = "逢甲大學大門口",
            titleAsset = "part1_title",
            videoAsset = "part1_video",
            quaAsset = "part1_qua",
            introLine = "第一次找工作时,薪水固然重要,但更重要的是保护自己的个人信息。",
            questionId = "part1",
        ),
        MissionPart(
            id = "part2",
            order = 2,
            latitude = 24.1783581,
            longitude = 120.6494951,
            locationLabel = "逢甲大學商學院",
            titleAsset = "part2_title",
            videoAsset = "part2_video",
            quaAsset = "part2_qua",
            introLine = "每一次投资决策,都反映了你面对风险的方式。",
            questionId = "part2",
        ),
        MissionPart(
            id = "part3",
            order = 3,
            latitude = 24.1797159,
            longitude = 120.6485496,
            locationLabel = "逢甲大學人言大樓正門口",
            titleAsset = "part3_title",
            videoAsset = "part3_video",
            quaAsset = "part3_qua",
            introLine = "真正的理性消费,不只是买得起,而是买得安心。",
            questionId = "part3",
        ),
    )
}
