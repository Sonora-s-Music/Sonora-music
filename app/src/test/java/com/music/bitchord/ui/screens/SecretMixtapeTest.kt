package com.music.bitchord.ui.screens

import com.music.bitchord.data.model.Song
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SecretMixtapeTest {

    @Test
    fun `configures exact tracks, urls, and notes`() {
        assertEquals(2, SecretMixtapeTracks.size)

        val first = SecretMixtapeTracks[0]
        assertEquals("Munbe Vaa", first.title)
        assertEquals("A.R. Rahman", first.artist)
        assertEquals("_Z6wxp-WPjw", first.videoId)
        assertEquals("https://music.youtube.com/watch?v=_Z6wxp-WPjw", first.url)
        assertEquals("He has a soft spot. I've got the receipts. \uD83E\uDD2D", first.note)

        val second = SecretMixtapeTracks[1]
        assertEquals("Naan Un", second.title)
        assertEquals("A.R. Rahman", second.artist)
        assertEquals("lkMHudxfO0M", second.videoId)
        assertEquals("https://music.youtube.com/watch?v=lkMHudxfO0M", second.url)
        assertEquals("He picked this one himself. I\u2019m choosing to read into it. \uD83D\uDE09", second.note)
    }

    @Test
    fun `offers Munbe Vaa first and alternates on subsequent openings`() {
        var state = SecretMixtapeState()
        assertFalse(state.isOpen)

        state = openSecretMixtape(state)
        assertTrue(state.isOpen)
        assertEquals("Munbe Vaa", state.activeTrack.title)

        // Calling open while already open (e.g. duplicate tap) keeps the track fixed.
        val whileOpen = openSecretMixtape(state)
        assertEquals("Munbe Vaa", whileOpen.activeTrack.title)
        assertEquals(state, whileOpen)

        state = closeSecretMixtape(state)
        assertFalse(state.isOpen)

        state = openSecretMixtape(state)
        assertTrue(state.isOpen)
        assertEquals("Naan Un", state.activeTrack.title)

        state = closeSecretMixtape(state)
        state = openSecretMixtape(state)
        assertEquals("Munbe Vaa", state.activeTrack.title)
    }

    @Test
    fun `resolveExactMixtapeSong rejects unavailable or mismatched tracks`() = runTest {
        val unavailable = resolveExactMixtapeSong(
            videoId = "_Z6wxp-WPjw",
            fetchSong = { null },
            verifyStream = { true },
        )
        assertNull(unavailable)

        val mismatched = resolveExactMixtapeSong(
            videoId = "_Z6wxp-WPjw",
            fetchSong = {
                Song(
                    videoId = "DIFFERENT_ID",
                    title = "Wrong Track",
                    artist = "Other",
                    thumbnailUrl = null,
                )
            },
            verifyStream = { true },
        )
        assertNull(mismatched)

        val unstreamable = resolveExactMixtapeSong(
            videoId = "lkMHudxfO0M",
            fetchSong = { id ->
                Song(
                    videoId = id,
                    title = "Naan Un",
                    artist = "A.R. Rahman",
                    thumbnailUrl = null,
                )
            },
            verifyStream = { false },
        )
        assertNull(unstreamable)

        val exact = resolveExactMixtapeSong(
            videoId = "_Z6wxp-WPjw",
            fetchSong = { id ->
                Song(
                    videoId = id,
                    title = "Munbe Vaa",
                    artist = "A.R. Rahman",
                    thumbnailUrl = null,
                )
            },
            verifyStream = { true },
        )
        assertNotNull(exact)
        assertEquals("_Z6wxp-WPjw", exact!!.videoId)
    }
}
