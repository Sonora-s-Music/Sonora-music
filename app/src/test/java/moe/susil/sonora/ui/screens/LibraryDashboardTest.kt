package moe.susil.sonora.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryDashboardTest {
    @Test
    fun lastMatchingItemRemovedMakesFilterUnavailable() {
        assertFalse(PlaylistFilterChip.PINNED.available(false, true, true))
        assertFalse(PlaylistFilterChip.DOWNLOADED.available(true, false, true))
        assertFalse(PlaylistFilterChip.ON_DEVICE.available(true, true, false))
        assertTrue(PlaylistFilterChip.ALL.available(false, false, false))
    }

    @Test
    fun reopeningMovesToFrontAndHistoryIsBounded() {
        val history = (1..15).fold(emptyList<String>()) { old, id -> withRecentCollection(old, "song-$id") }
        assertEquals(12, history.size)
        val reordered = withRecentCollection(history, "song-10")
        assertEquals("song-10", reordered.first())
        assertEquals(12, reordered.distinct().size)
        assertEquals("song-15", reordered[1])
    }

    @Test
    fun searchFoldsAccentsAndCase() {
        assertEquals("beyonce", foldFilterText("BEYONCÉ"))
    }
}
