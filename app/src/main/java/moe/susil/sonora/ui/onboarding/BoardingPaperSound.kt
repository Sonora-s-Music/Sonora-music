package moe.susil.sonora.ui.onboarding

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import moe.susil.sonora.R

/** Preloads the short tear and flip cue so it can start with the first frame. */
internal class BoardingPaperSound {
    private var pool: SoundPool? = null
    private var readySample = 0
    private var stream = 0

    fun load(context: Context) {
        runCatching {
            val player = SoundPool.Builder()
                .setMaxStreams(1)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .build()
            pool = player
            player.setOnLoadCompleteListener { source, sample, status ->
                if (source === pool && status == 0) readySample = sample
            }
            player.load(context, R.raw.boarding_paper, 1)
        }.onFailure { release() }
    }

    fun play() {
        if (readySample == 0) return
        stop()
        stream = pool?.play(readySample, 0.32f, 0.32f, 1, 0, 1f) ?: 0
    }

    fun stop() {
        if (stream != 0) pool?.stop(stream)
        stream = 0
    }

    fun release() {
        stop()
        val player = pool
        pool = null
        readySample = 0
        player?.release()
    }
}
