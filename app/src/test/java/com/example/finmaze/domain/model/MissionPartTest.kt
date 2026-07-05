package com.example.finmaze.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class MissionPartTest {

    @Test
    fun `PartOption is a plain id-text holder`() {
        val option = PartOption(id = "A", text = "先支付保证金,反正之后会退。")
        assertEquals("A", option.id)
        assertEquals("先支付保证金,反正之后会退。", option.text)
    }

    @Test
    fun `MissionPart is a plain data holder with all SPEC section 4_1 fields`() {
        val part = MissionPart(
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
        )
        assertEquals(1, part.order)
        assertEquals("逢甲大學大門口", part.locationLabel)
        assertEquals("part1_qua", part.quaAsset)
    }
}
