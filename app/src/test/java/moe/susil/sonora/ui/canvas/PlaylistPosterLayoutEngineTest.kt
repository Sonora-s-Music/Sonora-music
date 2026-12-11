package moe.susil.sonora.ui.canvas

import moe.susil.sonora.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistPosterLayoutEngineTest {

    private fun makeSongs(count: Int): List<Song> = (1..count).map { i ->
        Song(
            videoId = "id_$i",
            title = if (i % 2 == 0) "முன்பே வா - Track $i (Extended Acoustic Version)" else "Midnight City Drive #$i",
            artist = if (i % 2 == 0) "A.R. Rahman, Shreya Ghoshal" else "Various Artists & Ensemble",
            thumbnailUrl = "https://example.com/$i.jpg",
            durationText = "3:${(10 + (i % 45)).toString().padStart(2, '0')}",
        )
    }

    private fun makeData(
        trackCount: Int,
        title: String = "Late Night Tamil & Chill Classics — Curated Mix",
        description: String? = "இரவு நேர இசை பயணம் · Late night drives, warm acoustic melodies, and timeless favourites.",
    ) = PlaylistPosterData(
        browseId = "VLPLtest123",
        title = title,
        author = "Susil",
        subtitle = "Playlist • 2026",
        description = description,
        coverUrl = "https://example.com/cover.jpg",
        trackCount = trackCount,
        countIsComplete = true,
        tracks = makeSongs(trackCount),
    )

    @Test
    fun allStylesAndRatiosStayWithinBoundsWithoutOverlap() {
        val data = makeData(120)
        for (style in PlaylistPosterStyle.entries) {
            for (ratio in PlaylistPosterRatio.entries) {
                val cfg = PlaylistPosterConfig(
                    style = style,
                    ratio = ratio,
                    visibility = PlaylistPosterContentVisibility(showQrCode = true),
                )
                val plan = PlaylistPosterLayoutEngine.layout(
                    data = data,
                    config = cfg,
                    selectedTracks = data.tracks,
                    hasValidQrUrl = true,
                    accurateDurationText = "4h 12m",
                    metaTrackCountText = "120 Tracks",
                    ownerDisplayText = "Playlist by Susil",
                )

                val w = ratio.width.toFloat()
                val h = ratio.height.toFloat()
                assertTrue("$style $ratio title out of bounds", plan.titleRect.isInside(w, h))
                assertTrue("$style $ratio footer out of bounds", plan.footerRect.isInside(w, h))
                plan.artworkRect?.let { assertTrue("$style $ratio artwork out of bounds", it.isInside(w, h)) }
                plan.descriptionRect?.let {
                    assertTrue("$style $ratio description out of bounds", it.isInside(w, h))
                }
                plan.qrRect?.let { qr ->
                    assertTrue("$style $ratio QR out of bounds", qr.isInside(w, h))
                }

                assertTrue("$style $ratio should display tracks", plan.placedTracks.isNotEmpty())
                val expectedRemaining = 120 - plan.placedTracks.size
                assertEquals(expectedRemaining, plan.remainingCount)
                assertNotNull(plan.remainingRect)

                for (row in plan.placedTracks) {
                    assertTrue("$style $ratio track row out of bounds", row.rowRect.isInside(w, h))
                    assertFalse(
                        "$style $ratio track row overlaps footer",
                        row.rowRect.overlaps(plan.footerRect),
                    )
                    plan.qrRect?.let { qr ->
                        assertFalse(
                            "$style $ratio track row overlaps QR",
                            row.rowRect.overlaps(qr),
                        )
                    }
                }
            }
        }
    }

    @Test
    fun blankDescriptionOccupiesNoSpaceInAnyStyle() {
        val data = makeData(trackCount = 1, description = "  ")
        for (style in PlaylistPosterStyle.entries) {
            val plan = PlaylistPosterLayoutEngine.layout(
                data = data,
                config = PlaylistPosterConfig(
                    style = style,
                    visibility = PlaylistPosterContentVisibility(showDescription = true),
                ),
                selectedTracks = data.tracks,
                hasValidQrUrl = false,
                accurateDurationText = null,
                metaTrackCountText = "1 Track",
                ownerDisplayText = null,
            )
            assertNull("$style reserved space for a blank description", plan.descriptionRect)
            assertNull("$style rendered a blank description", plan.descriptionText)
        }
    }

    @Test
    fun emptyAndSingleTrackPlaylistsRenderCleanly() {
        val emptyData = makeData(trackCount = 0, description = null)
        val emptyPlan = PlaylistPosterLayoutEngine.layout(
            data = emptyData,
            config = PlaylistPosterConfig(),
            selectedTracks = emptyList(),
            hasValidQrUrl = true,
            accurateDurationText = null,
            metaTrackCountText = "0 Tracks",
            ownerDisplayText = null,
        )
        assertTrue(emptyPlan.placedTracks.isEmpty())
        assertEquals(0, emptyPlan.remainingCount)
        assertNull(emptyPlan.remainingRect)
        assertNotNull(emptyPlan.artworkRect)
        assertTrue(emptyPlan.artworkRect!!.width >= 400f)

        val singleData = makeData(trackCount = 1)
        val singlePlan = PlaylistPosterLayoutEngine.layout(
            data = singleData,
            config = PlaylistPosterConfig(),
            selectedTracks = singleData.tracks,
            hasValidQrUrl = true,
            accurateDurationText = "3 min",
            metaTrackCountText = "1 Track",
            ownerDisplayText = "Playlist by Susil",
        )
        assertEquals(1, singlePlan.placedTracks.size)
        assertEquals(0, singlePlan.remainingCount)
        assertNull(singlePlan.remainingRect)
    }

    @Test
    fun landscapeRatioUsesHorizontalSplitComposition() {
        val data = makeData(24)
        val plan = PlaylistPosterLayoutEngine.layout(
            data = data,
            config = PlaylistPosterConfig(ratio = PlaylistPosterRatio.LANDSCAPE),
            selectedTracks = data.tracks,
            hasValidQrUrl = false,
            accurateDurationText = "1h 10m",
            metaTrackCountText = "24 Tracks",
            ownerDisplayText = "Playlist by Susil",
        )
        assertTrue(plan.isLandscapeSplit)
        assertNotNull(plan.artworkRect)
        assertTrue(plan.placedTracks.isNotEmpty())
        assertTrue(plan.placedTracks.first().rowRect.left > plan.artworkRect!!.right)
    }

    @Test
    fun disablingArtworkAndTracklistRedistributesSpace() {
        val data = makeData(30)
        val hiddenPlan = PlaylistPosterLayoutEngine.layout(
            data = data,
            config = PlaylistPosterConfig(
                visibility = PlaylistPosterContentVisibility(
                    showArtwork = false,
                    showTracklist = false,
                    showDescription = true,
                ),
            ),
            selectedTracks = data.tracks,
            hasValidQrUrl = false,
            accurateDurationText = "1h 30m",
            metaTrackCountText = "30 Tracks",
            ownerDisplayText = "Playlist by Susil",
        )
        assertNull(hiddenPlan.artworkRect)
        assertTrue(hiddenPlan.placedTracks.isEmpty())
        assertTrue(hiddenPlan.titleRect.width > 800f)
    }
}
