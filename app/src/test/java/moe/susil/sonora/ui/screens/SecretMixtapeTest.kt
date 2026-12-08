package moe.susil.sonora.ui.screens

import kotlinx.coroutines.runBlocking
import moe.susil.sonora.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class SecretMixtapeTest {
    @Test
    fun `the original opener and encores are playable without a metadata lookup`() {
        val queue = mixtapeQueue(emptyMap())
        assertEquals(listOf("_Z6wxp-WPjw", "lkMHudxfO0M", "-nBQFsq9UjQ"), queue.map { it.videoId })
        assertEquals(listOf("Munbe Vaa", "Naan Un", "Mudhal Mazhai"), queue.map { it.title })
    }

    @Test
    fun `metadata enriches an exact match and leaves other tracks intact`() {
        val opener = Song("_Z6wxp-WPjw", "Munbe Vaa", "A.R. Rahman", "cover")
        val mismatch = Song("different-id", "Different song", "Other artist", null)
        val queue = mixtapeQueue(mapOf(opener.videoId to opener, "lkMHudxfO0M" to mismatch))

        assertSame(opener, queue.first())
        assertEquals("lkMHudxfO0M", queue[1].videoId)
        assertEquals("Naan Un", queue[1].title)
        assertEquals("Mudhal Mazhai", queue[2].title)
    }

    @Test
    fun `prepareMixtapeQueue resolves missing metadata and verifies opener stream`() = runBlocking {
        val enrichedOpener = Song("_Z6wxp-WPjw", "Munbe Vaa", "A.R. Rahman", "art")
        val queue = prepareMixtapeQueue(
            metadata = emptyMap(),
            fetchSong = { id -> if (id == "_Z6wxp-WPjw") enrichedOpener else null },
            verifyStream = { id -> id == "_Z6wxp-WPjw" },
        )

        assertNotNull(queue)
        assertSame(enrichedOpener, queue!!.first())
        assertEquals(listOf("_Z6wxp-WPjw", "lkMHudxfO0M", "-nBQFsq9UjQ"), queue.map { it.videoId })
    }

    @Test
    fun `prepareMixtapeQueue returns null when opener stream is unavailable`() = runBlocking {
        val queue = prepareMixtapeQueue(
            metadata = emptyMap(),
            fetchSong = { null },
            verifyStream = { false },
        )

        assertNull(queue)
    }
}
