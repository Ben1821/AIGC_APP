package com.example.finmaze.ui.map

import com.example.finmaze.domain.model.PartStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PartMarkerRendererTest {

    @Test
    fun `icon size at the base zoom level equals the base size`() {
        assertEquals(PartMarkerRenderer.BASE_ICON_SIZE_DP, PartMarkerRenderer.computeIconSizeDp(PartMarkerRenderer.BASE_ZOOM))
    }

    @Test
    fun `icon size grows when zoomed in past the base zoom level`() {
        val sizeAtBase = PartMarkerRenderer.computeIconSizeDp(PartMarkerRenderer.BASE_ZOOM)
        val sizeZoomedIn = PartMarkerRenderer.computeIconSizeDp(PartMarkerRenderer.BASE_ZOOM * 1.5)
        assertTrue(sizeZoomedIn > sizeAtBase)
    }

    @Test
    fun `icon size is clamped between the minimum and maximum`() {
        assertEquals(PartMarkerRenderer.MIN_ICON_SIZE_DP, PartMarkerRenderer.computeIconSizeDp(1.0))
        assertEquals(PartMarkerRenderer.MAX_ICON_SIZE_DP, PartMarkerRenderer.computeIconSizeDp(50.0))
    }

    @Test
    fun `each PartStatus maps to a distinct drawable resource`() {
        val resIds = PartStatus.entries.map { PartMarkerRenderer.iconResFor(it) }
        assertEquals(3, resIds.toSet().size)
    }
}
