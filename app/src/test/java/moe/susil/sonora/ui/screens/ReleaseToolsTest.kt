package moe.susil.sonora.ui.screens

import moe.susil.sonora.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Test

class ReleaseToolsTest {
    private val first = Song("a", "One", "Zed", null, durationText = "1:30")
    private val second = Song("b", "Two", "Alice", null, durationText = "10:00")

    @Test fun keepsDuplicateOccurrencesThroughSorting() {
        val copy = first.copy()
        val raw = listOf(first, second, copy, first)
        assertEquals(listOf(1, 0, 2, 3), releasePositions(raw, raw.extraOrder(ExtraOrder.ARTIST)))
        assertEquals(listOf(2, 0, 3), releasePositions(raw, listOf(copy, first, first)))
        assertEquals(setOf("a"), releaseDuplicates(raw))
    }

    @Test fun sortsByDurationAndLeavesOriginalUntouched() {
        val raw = listOf(first, second)
        assertEquals(listOf(second, first), raw.extraOrder(ExtraOrder.LENGTH))
        assertEquals(listOf(first, second), raw.extraOrder(ExtraOrder.NORMAL))
    }

    @Test fun unknownDatesStayLastInBothDirections() {
        val recent = first.copy(localDateAddedSeconds = 99L)
        val older = second.copy(localDateAddedSeconds = 1L)
        val raw = listOf(first, recent, older)
        assertEquals(listOf(recent, older, first), raw.extraOrder(ExtraOrder.NEWEST))
        assertEquals(listOf(older, recent, first), raw.extraOrder(ExtraOrder.OLDEST))
    }
}
