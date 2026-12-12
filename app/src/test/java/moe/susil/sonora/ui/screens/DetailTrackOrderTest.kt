package moe.susil.sonora.ui.screens

import moe.susil.sonora.data.model.Song
import moe.susil.sonora.data.settings.SongSort
import org.junit.Assert.assertEquals
import org.junit.Test

class DetailTrackOrderTest {
    private val first = Song("a", "One", "Zed", null, durationText = "1:30")
    private val second = Song("b", "Two", "Alice", null, durationText = "10:00")

    @Test fun keepsDuplicateOccurrencesThroughSorting() {
        val copy = first.copy()
        val raw = listOf(first, second, copy, first)
        assertEquals(listOf(0, 2, 3, 1), releasePositions(raw, raw.sortedForDetail(SongSort.TITLE_ASC)))
        assertEquals(listOf(2, 0, 3), releasePositions(raw, listOf(copy, first, first)))
    }
}
