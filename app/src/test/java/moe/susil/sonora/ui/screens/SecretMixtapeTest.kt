package moe.susil.sonora.ui.screens

import androidx.compose.runtime.saveable.SaverScope
import moe.susil.sonora.data.model.Song
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SecretMixtapeTest {

    @Test
    fun `configures exact tracks, urls, and notes`() {
        assertEquals(8, SecretMixtapeTracks.size)

        val first = SecretMixtapeTracks[0]
        assertEquals("Munbe Vaa", first.title)
        assertEquals("A.R. Rahman, Shreya Ghoshal, Naresh Iyer", first.artist)
        assertEquals("Vaali", first.lyricsBy)
        assertEquals("_Z6wxp-WPjw", first.videoId)
        assertEquals("https://music.youtube.com/watch?v=_Z6wxp-WPjw", first.url)
        assertEquals("He has a soft spot. I've got the receipts. \uD83E\uDD2D", first.note)

        val second = SecretMixtapeTracks[1]
        assertEquals("Naan Un", second.title)
        assertEquals("A.R. Rahman, Arijit Singh, Chinmayi Sripada", second.artist)
        assertEquals("Madhan Karky", second.lyricsBy)
        assertEquals("lkMHudxfO0M", second.videoId)
        assertEquals("https://music.youtube.com/watch?v=lkMHudxfO0M", second.url)
        assertEquals("He picked this one himself. I\u2019m choosing to read into it. \uD83D\uDE09", second.note)

        assertEquals(
            listOf(
                "Enna Oru Enna Oru" to "3rxR3EFBczQ",
                "Putaapu Gang" to "t8Udy3Qm7LI",
                "Oru Paarvaiyil" to "dEppEN9N11E",
                "Putham Puthu" to "xYnPknPmz_A",
                "Ennamo Yeadho" to "CTQvEx3ajJA",
                "Hosanna" to "VuhgLQUE0aQ",
            ),
            SecretMixtapeTracks.drop(2).map { it.title to it.videoId },
        )
        SecretMixtapeTracks.forEach { track ->
            assertEquals("https://music.youtube.com/watch?v=${track.videoId}", track.url)
        }
        val ennamo = SecretMixtapeTracks.first { it.videoId == "CTQvEx3ajJA" }
        assertEquals("Harris Jayaraj, Aalap Raju, Prashanthini, Emcee Jesz, Sricharan", ennamo.artist)
        assertEquals("Madhan Karky", ennamo.lyricsBy)
        val hosanna = SecretMixtapeTracks.first { it.videoId == "VuhgLQUE0aQ" }
        assertEquals("A.R. Rahman, Vijay Prakash, Suzanne D'Mello, Blaaze", hosanna.artist)
        assertEquals("Thamarai, Blaaze", hosanna.lyricsBy)
    }

    @Test
    fun `keeps Munbe Vaa first until playback starts`() {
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
        assertEquals("Munbe Vaa", state.activeTrack.title)
    }

    @Test
    fun `advances the intro in order only after playback starts`() {
        val random = Random(7)
        var state = SecretMixtapeState()
        for (title in listOf("Munbe Vaa", "Ennamo Yeadho", "Hosanna")) {
            state = openSecretMixtape(state, random)
            assertEquals(title, state.activeTrack.title)
            state = openSecretMixtape(closeSecretMixtape(state), random)
            assertEquals(title, state.activeTrack.title)
            state = closePlayedSecretMixtape(state, random)
        }
        assertNull(openSecretMixtape(state, random).activeTrack.introPosition)
    }

    @Test
    fun `shuffles the other favourites and avoids repeats across cycles`() {
        val random = Random(7)
        val shuffledTracks = SecretMixtapeTracks.filter { it.introPosition == null }.toSet()
        var state = SecretMixtapeState()
        repeat(3) { state = closePlayedSecretMixtape(openSecretMixtape(state, random), random) }
        var previousTrack = state.activeTrack

        fun openCycle(): List<SecretMixtapeTrack> = List(shuffledTracks.size) {
            state = openSecretMixtape(state, random)
            val track = state.activeTrack
            assertFalse(track == previousTrack)
            previousTrack = track
            state = closeSecretMixtape(state)
            track
        }

        repeat(3) { assertEquals(shuffledTracks, openCycle().toSet()) }
    }

    @Test
    fun `restores the shown track and the rest of the shuffle`() {
        val random = Random(7)
        var state = SecretMixtapeState()
        repeat(4) {
            state = openSecretMixtape(state, random)
            val saved = with(SecretMixtapeStateSaver) { SaverScope { true }.save(state) }
            assertNotNull(saved)
            assertEquals(state, SecretMixtapeStateSaver.restore(saved!!))
            state = closePlayedSecretMixtape(state, random)
        }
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
