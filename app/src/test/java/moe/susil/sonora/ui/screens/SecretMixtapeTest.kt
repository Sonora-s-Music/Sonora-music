package moe.susil.sonora.ui.screens

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import moe.susil.sonora.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class SecretMixtapeTest {
    @Test
    fun `resolveExactMixtapeSong rejects unavailable or mismatched tracks`() = runBlocking {
        val unavailable = resolveExactMixtapeSong(
            videoId = FEATURED_MIXTAPE_VIDEO_ID,
            fetchSong = { null },
            verifyStream = { true },
        )
        assertNull(unavailable)

        val mismatched = resolveExactMixtapeSong(
            videoId = FEATURED_MIXTAPE_VIDEO_ID,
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
            videoId = FEATURED_MIXTAPE_VIDEO_ID,
            fetchSong = { id ->
                Song(
                    videoId = id,
                    title = "Munbe Vaa",
                    artist = "A.R. Rahman",
                    thumbnailUrl = null,
                )
            },
            verifyStream = { false },
        )
        assertNull(unstreamable)

        val exact = resolveExactMixtapeSong(
            videoId = FEATURED_MIXTAPE_VIDEO_ID,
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
        assertEquals(FEATURED_MIXTAPE_VIDEO_ID, exact!!.videoId)
    }

    @Test
    fun `stream errors are recoverable and cancellation propagates`() = runBlocking {
        val song = Song(FEATURED_MIXTAPE_VIDEO_ID, "Munbe Vaa", "A.R. Rahman", null)
        assertNull(resolveExactMixtapeSong(song.videoId, { song }, { error("Unavailable") }))

        val cancellation = CancellationException("Sheet dismissed")
        val result = runCatching {
            resolveExactMixtapeSong(song.videoId, { song }, { throw cancellation })
        }
        assertSame(cancellation, result.exceptionOrNull())
    }
}
