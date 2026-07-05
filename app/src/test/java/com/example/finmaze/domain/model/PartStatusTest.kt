package com.example.finmaze.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class PartStatusTest {

    @Test
    fun `PartStatus has exactly LOCKED, TARGET, COMPLETED in that order`() {
        assertEquals(listOf(PartStatus.LOCKED, PartStatus.TARGET, PartStatus.COMPLETED), PartStatus.entries)
    }
}
