package moe.susil.sonora.ui.player

import moe.susil.sonora.data.model.QueueTier
import moe.susil.sonora.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Test

class QueueOptionsTest {
    private fun song(id: String, tier: QueueTier = QueueTier.USER_QUEUE) =
        Song(id, id, "Artist", null, queueTier = tier)

    @Test fun preservesHistoryCurrentAndFirstUpcomingOccurrence() {
        val queue = listOf(song("a"), song("a"), song("a"), song("b"), song("a", QueueTier.CONTEXT))
        val tracks = splitQueue(queue, 1, showHistory = true)
        val duplicates = queueRepeats(tracks.user + tracks.context + tracks.autoplay)
        assertEquals(listOf(4), duplicates.map { it.timelineIndex })
        assertEquals(3, selectedQueueEntryIdentities(duplicates, queue).single().occurrence)
    }

    @Test fun distinctDeviceFilesStaySeparate() {
        val queue = listOf(song("now"), song("a").copy(localUri = "file:///one"),
            song("a").copy(localUri = "file:///two"))
        assertEquals(0, queueRepeats(splitQueue(queue, 0).user).size)
    }
}
