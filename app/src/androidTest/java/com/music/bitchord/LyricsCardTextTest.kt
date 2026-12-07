package com.music.bitchord

import android.graphics.Paint
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.music.bitchord.ui.player.lyricCardClusterBoundaries
import com.music.bitchord.ui.player.wrapLyricsCardText
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LyricsCardTextTest {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 32f }
    private val clusters = listOf("கி", "क्षि", "👩🏽‍🎤", "🇮🇳", "e\u0301")

    @Test
    fun liftBoundariesKeepMarksConjunctsAndEmojiTogether() {
        for (cluster in clusters) {
            assertArrayEquals(
                cluster,
                intArrayOf(0, 1, 1 + cluster.length, 2 + cluster.length),
                lyricCardClusterBoundaries("A${cluster}Z", paint),
            )
        }
    }

    @Test
    fun narrowRowsWrapOnlyBetweenWholeClusters() {
        val text = clusters.joinToString("")
        assertEquals(clusters, wrapLyricsCardText(text, paint, width = 1f))
    }
}
