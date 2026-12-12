package moe.susil.sonora.data.model

import kotlin.test.Test
import kotlin.test.assertEquals

class PlaylistCollectionOrderTest {
    private fun card(id: String?, title: String) = ShelfItem(title, "", null, null, id)

    @Test
    fun savedIdsSurviveRenamesAndRefreshWithNewPlaylistsAtTheEnd() {
        val first = card("first", "First")
        val second = card("second", "Renamed")
        val added = card("new", "New")
        val uncatalogued = card(null, "Unknown")
        val refreshed = listOf(added, first, uncatalogued, second)
        assertEquals(
            listOf(second, first, added, uncatalogued),
            refreshed.inPlaylistOrder(listOf("removed", "second", "first", "second")),
        )
        assertEquals(refreshed, refreshed.inPlaylistOrder(emptyList()))
    }
}
