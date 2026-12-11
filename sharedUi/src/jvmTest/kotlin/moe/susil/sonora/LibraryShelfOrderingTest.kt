package moe.susil.sonora

import moe.susil.sonora.data.model.HomeShelf
import moe.susil.sonora.data.model.ShelfItem
import moe.susil.sonora.data.settings.LibrarySort
import moe.susil.sonora.ui.screens.inLibraryOrder
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryShelfOrderingTest {

    private fun item(id: String, title: String) = ShelfItem(
        title = title,
        subtitle = "Playlist",
        thumbnailUrl = null,
        videoId = null,
        browseId = id,
    )

    @Test
    fun `pinned playlists appear at the start of the shelf items`() {
        val p1 = item("VL1", "Chill Beats")
        val p2 = item("VL2", "Workout Mix")
        val p3 = item("VL3", "Study Session")
        val shelf = HomeShelf("Playlists", listOf(p1, p2, p3))

        val pinned = listOf("VL3")
        assertEquals(listOf(p3, p1, p2), shelf.inLibraryOrder(pinned, LibrarySort.DEFAULT, null).items)
    }

    @Test
    fun `empty pinned list leaves original playlist order unchanged`() {
        val p1 = item("VL1", "Rock")
        val p2 = item("VL2", "Jazz")
        val shelf = HomeShelf("Playlists", listOf(p1, p2))

        assertEquals(listOf(p1, p2), shelf.inLibraryOrder(emptyList(), LibrarySort.DEFAULT, null).items)
    }

    @Test
    fun `saved order takes precedence over title sorting and pins`() {
        val a = item("VL1", "Albums")
        val b = item("VL2", "B-sides")
        val c = item("VL3", "Classics")
        val shelf = HomeShelf("Playlists", listOf(a, b, c))

        val sorted = shelf.inLibraryOrder(listOf("VL2"), LibrarySort.TITLE_ASC, listOf("VL3", "VL1"))
        assertEquals(listOf(c, a, b), sorted.items)
    }
}
