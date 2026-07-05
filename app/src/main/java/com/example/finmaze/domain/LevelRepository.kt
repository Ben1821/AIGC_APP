package com.example.finmaze.domain

import com.example.finmaze.domain.model.LevelMeta

/**
 * 關卡列表資料(SPEC §4.3)。僅第一關「大學生活系列之一：初入社會」可進入;
 * 其餘為自由設計之占位資料,不可進入(SPEC §13 Non-Goals)。
 */
object LevelRepository {
    fun defaultLevels(): List<LevelMeta> = listOf(
        LevelMeta(
            levelId = "level1",
            title = "大學生活系列之一：初入社會",
            difficulty = 1,
            questionCount = 3,
            unlocked = true,
        ),
        LevelMeta(
            levelId = "level2",
            title = "投資的第一桶金",
            difficulty = 2,
            questionCount = 4,
            unlocked = false,
        ),
        LevelMeta(
            levelId = "level3",
            title = "租屋不踩雷",
            difficulty = 3,
            questionCount = 5,
            unlocked = false,
        ),
    )
}
