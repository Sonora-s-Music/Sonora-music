package moe.susil.sonora.data.model

/** Keep saved ranks for known playlists, with new or unranked cards after them. */
fun List<ShelfItem>.inPlaylistOrder(savedIds: List<String>): List<ShelfItem> {
    val ranks = savedIds.distinct().withIndex().associate { (index, id) -> id to index }
    return sortedBy { item -> ranks[item.browseId] ?: Int.MAX_VALUE }
}
