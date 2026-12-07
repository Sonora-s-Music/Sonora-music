package com.music.bitchord.ui.onboarding

import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

internal const val ONBOARDING_WELCOME_CUE_ASSET = "onboarding_welcome_cue.mp3"
internal const val WELCOME_CUE_TARGET_VOLUME = 0.28f
private const val WELCOME_CUE_PREPARE_GRACE_MILLIS = 150L
private const val WELCOME_CUE_FADE_IN_MILLIS = 120L
private const val WELCOME_CUE_FADE_STEPS = 8

internal data class WelcomeCueEnvironment(
    val alreadyPlayedInSession: Boolean,
    val alreadyPlayedPersisted: Boolean,
    val ringerMode: Int,
    val interruptionFilter: Int,
    val mediaAllowedInPriorityDnd: Boolean,
    val musicStreamVolume: Int,
    val musicStreamMuted: Boolean,
    val otherMusicActive: Boolean,
)

/**
 * Pure policy check deciding whether the onboarding welcome cue should play.
 *
 * Honors one-time playback guards, silent/vibrate ringer modes, Do Not Disturb
 * interruption filters, muted/zero media volume, and existing external music.
 */
internal fun shouldPlayOnboardingWelcomeCue(env: WelcomeCueEnvironment): Boolean {
    if (env.alreadyPlayedInSession || env.alreadyPlayedPersisted) return false
    if (env.ringerMode != AudioManager.RINGER_MODE_NORMAL) return false
    val dndAllowsMedia = when (env.interruptionFilter) {
        NotificationManager.INTERRUPTION_FILTER_ALL -> true
        NotificationManager.INTERRUPTION_FILTER_PRIORITY -> env.mediaAllowedInPriorityDnd
        else -> false
    }
    if (!dndAllowsMedia) return false
    if (env.musicStreamMuted || env.musicStreamVolume <= 0) return false
    if (env.otherMusicActive) return false
    return true
}

internal fun readWelcomeCueEnvironment(
    context: Context,
    alreadyPlayedInSession: Boolean,
    alreadyPlayedPersisted: Boolean,
): WelcomeCueEnvironment {
    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    val ringerMode = runCatching { audioManager?.ringerMode }
        .getOrNull() ?: AudioManager.RINGER_MODE_SILENT
    val interruptionFilter = runCatching { notificationManager?.currentInterruptionFilter }
        .getOrNull() ?: NotificationManager.INTERRUPTION_FILTER_ALL
    val mediaAllowedInPriorityDnd = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        runCatching {
            val policy = notificationManager?.notificationPolicy
            policy != null &&
                (policy.priorityCategories and NotificationManager.Policy.PRIORITY_CATEGORY_MEDIA) != 0
        }.getOrDefault(false)
    } else {
        false
    }
    val musicVolume = runCatching { audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) }
        .getOrNull() ?: 0
    val musicMuted = runCatching { audioManager?.isStreamMute(AudioManager.STREAM_MUSIC) }
        .getOrNull() ?: false
    val otherMusicActive = runCatching { audioManager?.isMusicActive }
        .getOrNull() ?: false
    return WelcomeCueEnvironment(
        alreadyPlayedInSession = alreadyPlayedInSession,
        alreadyPlayedPersisted = alreadyPlayedPersisted,
        ringerMode = ringerMode,
        interruptionFilter = interruptionFilter,
        mediaAllowedInPriorityDnd = mediaAllowedInPriorityDnd,
        musicStreamVolume = musicVolume,
        musicStreamMuted = musicMuted,
        otherMusicActive = otherMusicActive,
    )
}

/**
 * Self-contained MediaPlayer controller for the bundled onboarding welcome cue.
 * Never requests audio focus and never touches Sonora's playback queue.
 */
internal class OnboardingWelcomeCueController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val assetName: String = ONBOARDING_WELCOME_CUE_ASSET,
) {
    private var playJob: Job? = null
    private var activePlayer: MediaPlayer? = null
    private var readiness: CompletableDeferred<Unit>? = null
    private var stopped = false
    private var triggered = false

    fun preload(alreadyPlayedInSession: Boolean, alreadyPlayedPersisted: Boolean) {
        if (stopped || triggered || readiness != null) return
        val env = readWelcomeCueEnvironment(context, alreadyPlayedInSession, alreadyPlayedPersisted)
        if (!shouldPlayOnboardingWelcomeCue(env)) return

        val player = runCatching { MediaPlayer() }.getOrNull() ?: return
        val ready = CompletableDeferred<Unit>()
        readiness = ready
        activePlayer = player
        runCatching {
            player.setOnPreparedListener { prepared ->
                if (activePlayer === prepared) ready.complete(Unit)
            }
            player.setOnCompletionListener(::releasePlayer)
            player.setOnErrorListener { failed, _, _ ->
                releasePlayer(failed)
                true
            }
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            context.assets.openFd(assetName).use { afd ->
                player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            }
            player.setVolume(0f, 0f)
            player.prepareAsync()
        }.onFailure { releasePlayer(player) }
    }

    suspend fun awaitReady() {
        val ready = readiness ?: return
        withTimeoutOrNull(WELCOME_CUE_PREPARE_GRACE_MILLIS) { ready.await() }
    }

    fun triggerOnce(
        alreadyPlayedInSession: Boolean,
        alreadyPlayedPersisted: Boolean,
        onMarkPlayed: () -> Unit,
    ) {
        if (triggered || stopped) return
        triggered = true
        val env = readWelcomeCueEnvironment(
            context = context,
            alreadyPlayedInSession = alreadyPlayedInSession,
            alreadyPlayedPersisted = alreadyPlayedPersisted,
        )
        // Mark played before gating on sound settings so toggling ringer/volume
        // or rotating later on the welcome screen does not replay the cue.
        onMarkPlayed()
        val player = activePlayer ?: return
        // The stamp has already landed. Drop an unready cue so it never starts late.
        if (readiness?.isCompleted != true || !shouldPlayOnboardingWelcomeCue(env)) {
            releasePlayer(player)
            return
        }

        if (runCatching { player.start() }.isFailure) {
            releasePlayer(player)
            return
        }
        playJob = scope.launch {
            val stepDelay = WELCOME_CUE_FADE_IN_MILLIS / WELCOME_CUE_FADE_STEPS
            for (step in 1..WELCOME_CUE_FADE_STEPS) {
                if (!isActive || activePlayer !== player) break
                val level = WELCOME_CUE_TARGET_VOLUME * (step.toFloat() / WELCOME_CUE_FADE_STEPS)
                runCatching { player.setVolume(level, level) }
                delay(stepDelay)
            }
        }
    }

    fun stop() {
        stopped = true
        playJob?.cancel()
        playJob = null
        activePlayer?.let(::releasePlayer)
    }

    private fun releasePlayer(player: MediaPlayer) {
        if (activePlayer !== player) return
        activePlayer = null
        readiness?.complete(Unit)
        runCatching { player.release() }
    }
}
