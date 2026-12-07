package moe.susil.sonora.ui.screens

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import moe.susil.sonora.R
import moe.susil.sonora.data.YtMusicRepository
import moe.susil.sonora.data.innertube.StreamResolver
import moe.susil.sonora.data.model.CARD_ART_PX
import moe.susil.sonora.data.model.Song
import moe.susil.sonora.data.model.artworkAt
import moe.susil.sonora.data.settings.AppSettings
import moe.susil.sonora.ui.components.PAGE_GUTTER
import moe.susil.sonora.ui.haptics.Haptic
import moe.susil.sonora.ui.haptics.rememberHaptics
import moe.susil.sonora.ui.icons.SfIcons
import moe.susil.sonora.ui.theme.AccentRed
import moe.susil.sonora.ui.theme.DarkColors
import java.util.concurrent.ConcurrentHashMap

internal data class SecretMixtapeTrack(
    val title: String,
    val artist: String,
    val videoId: String,
    val url: String,
    val note: String,
)

internal val SecretMixtapeTracks: List<SecretMixtapeTrack> = listOf(
    SecretMixtapeTrack(
        title = "Munbe Vaa",
        artist = "A.R. Rahman",
        videoId = "_Z6wxp-WPjw",
        url = "https://music.youtube.com/watch?v=_Z6wxp-WPjw",
        note = "He has a soft spot. I've got the receipts. \uD83E\uDD2D",
    ),
    SecretMixtapeTrack(
        title = "Naan Un",
        artist = "A.R. Rahman",
        videoId = "lkMHudxfO0M",
        url = "https://music.youtube.com/watch?v=lkMHudxfO0M",
        note = "He picked this one himself. I\u2019m choosing to read into it. \uD83D\uDE09",
    ),
)

internal data class SecretMixtapeState(
    val isOpen: Boolean = false,
    val activeTrackIndex: Int = 0,
    val nextTrackIndex: Int = 0,
) {
    val activeTrack: SecretMixtapeTrack
        get() = SecretMixtapeTracks[activeTrackIndex.mod(SecretMixtapeTracks.size)]
}

internal val SecretMixtapeStateSaver: Saver<SecretMixtapeState, Any> = listSaver(
    save = { listOf(it.isOpen, it.activeTrackIndex, it.nextTrackIndex) },
    restore = {
        SecretMixtapeState(
            isOpen = it[0] as Boolean,
            activeTrackIndex = it[1] as Int,
            nextTrackIndex = it[2] as Int,
        )
    },
)

internal fun openSecretMixtape(state: SecretMixtapeState): SecretMixtapeState {
    if (state.isOpen) return state
    val chosen = state.nextTrackIndex.mod(SecretMixtapeTracks.size)
    return SecretMixtapeState(
        isOpen = true,
        activeTrackIndex = chosen,
        nextTrackIndex = (chosen + 1).mod(SecretMixtapeTracks.size),
    )
}

internal fun closeSecretMixtape(state: SecretMixtapeState): SecretMixtapeState =
    state.copy(isOpen = false)

/**
 * Resolves the exact track metadata and verifies that a stream is playable
 * before touching Sonora's active playback queue.
 */
internal suspend fun resolveExactMixtapeSong(
    videoId: String,
    fetchSong: suspend (String) -> Song? = { id ->
        YtMusicRepository.trackLinks(id).getOrNull()
    },
    verifyStream: suspend (String) -> Boolean = { id ->
        runCatching { StreamResolver.resolve(id).isNotBlank() }.getOrDefault(false)
    },
): Song? {
    val song = fetchSong(videoId)?.takeIf { it.videoId == videoId } ?: return null
    return if (verifyStream(song.videoId)) song else null
}

private val mixtapeMetadataCache = ConcurrentHashMap<String, Song>()

private val SheetCornerShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

@Composable
internal fun rememberMixtapeReduceMotion(): Boolean {
    val context = LocalContext.current
    val appReduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val systemAnimationsOff = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
    return appReduceAnimation || systemAnimationsOff
}

@Composable
internal fun SecretMixtapeHost(
    state: SecretMixtapeState,
    onStateChange: (SecretMixtapeState) -> Unit,
    hasController: Boolean,
    onPlayRadio: (Song) -> Unit,
    onKeptNotice: (String) -> Unit,
) {
    if (!state.isOpen) return

    val track = state.activeTrack
    val unavailableMessage = stringResource(R.string.secret_mixtape_unavailable)
    val keptMessage = stringResource(R.string.secret_mixtape_kept)
    val scope = rememberCoroutineScope()
    val currentState by rememberUpdatedState(state)
    val currentOnStateChange by rememberUpdatedState(onStateChange)

    var isLoading by remember(track.videoId) { mutableStateOf(false) }
    var errorMessage by remember(track.videoId) { mutableStateOf<String?>(null) }

    val dismissMixtape = {
        isLoading = false
        errorMessage = null
        currentOnStateChange(closeSecretMixtape(currentState))
    }

    SecretMixtapeModalSheet(
        track = track,
        isLoading = isLoading,
        errorMessage = errorMessage,
        onPlayFavourite = { onPlayStarted ->
            errorMessage = null
            isLoading = true
            scope.launch {
                try {
                    val song = if (!hasController) {
                        null
                    } else {
                        resolveExactMixtapeSong(track.videoId)
                    }
                    if (song == null) {
                        if (currentState.isOpen && currentState.activeTrack.videoId == track.videoId) {
                            errorMessage = unavailableMessage
                        }
                    } else if (currentState.isOpen && currentState.activeTrack.videoId == track.videoId) {
                        onPlayRadio(song)
                        errorMessage = null
                        onPlayStarted()
                    }
                } finally {
                    isLoading = false
                }
            }
        },
        onKeepSecret = {
            dismissMixtape()
            onKeptNotice(keptMessage)
        },
        onDismiss = dismissMixtape,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SecretMixtapeModalSheet(
    track: SecretMixtapeTrack,
    isLoading: Boolean,
    errorMessage: String?,
    onPlayFavourite: (onPlayStarted: () -> Unit) -> Unit,
    onKeepSecret: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val reduceMotion = rememberMixtapeReduceMotion()
    var closing by remember(track.videoId) { mutableStateOf(false) }
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val currentOnKeepSecret by rememberUpdatedState(onKeepSecret)

    val dismissWithAnimation: (() -> Unit) -> Unit = { onHidden ->
        if (!closing) {
            closing = true
            if (reduceMotion) {
                onHidden()
            } else {
                scope.launch {
                    runCatching { sheetState.hide() }
                }.invokeOnCompletion {
                    onHidden()
                }
            }
        }
    }

    MaterialTheme(colorScheme = DarkColors) {
        ModalBottomSheet(
            onDismissRequest = {
                if (!closing) {
                    closing = true
                    currentOnDismiss()
                }
            },
            sheetState = sheetState,
            shape = SheetCornerShape,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 0.dp,
        ) {
            SecretMixtapeSheet(
                track = track,
                isLoading = isLoading,
                errorMessage = errorMessage,
                reduceMotion = reduceMotion,
                onPlayFavourite = {
                    if (!closing && !isLoading) {
                        onPlayFavourite {
                            dismissWithAnimation { currentOnDismiss() }
                        }
                    }
                },
                onKeepSecret = {
                    dismissWithAnimation { currentOnKeepSecret() }
                },
            )
        }
    }
}

@Composable
internal fun SecretMixtapeSheet(
    track: SecretMixtapeTrack,
    isLoading: Boolean,
    errorMessage: String?,
    onPlayFavourite: () -> Unit,
    onKeepSecret: () -> Unit,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = rememberMixtapeReduceMotion(),
    fetchTrackMetadata: suspend (String) -> Song? = { id ->
        YtMusicRepository.trackLinks(id).getOrNull()
    },
) {
    val colors = MaterialTheme.colorScheme
    val haptics = rememberHaptics()

    var resolvedSong by remember(track.videoId) {
        mutableStateOf(mixtapeMetadataCache[track.videoId])
    }
    LaunchedEffect(track.videoId) {
        if (resolvedSong == null) {
            val fetched = runCatching { fetchTrackMetadata(track.videoId) }.getOrNull()
            if (fetched != null && fetched.videoId == track.videoId) {
                mixtapeMetadataCache[track.videoId] = fetched
                resolvedSong = fetched
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = PAGE_GUTTER)
            .padding(top = 4.dp, bottom = 12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = SfIcons.MusicNote,
                    contentDescription = null,
                    tint = AccentRed,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = stringResource(R.string.secret_mixtape_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.secret_mixtape_subtitle),
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.secret_mixtape_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
        )

        Spacer(Modifier.height(16.dp))
        SecretMixtapeTrackCard(track, resolvedSong)

        AnimatedVisibility(
            visible = errorMessage != null,
            enter = if (reduceMotion) EnterTransition.None else fadeIn() + expandVertically(),
            exit = if (reduceMotion) ExitTransition.None else fadeOut() + shrinkVertically(),
        ) {
            errorMessage?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.error,
                    modifier = Modifier.padding(top = 12.dp).semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                haptics.play(Haptic.Tap)
                onPlayFavourite()
            },
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    color = colors.onSurfaceVariant,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(ButtonDefaults.IconSize),
                )
            } else {
                Icon(SfIcons.Play, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            }
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.secret_mixtape_play), textAlign = TextAlign.Center)
        }

        TextButton(
            onClick = {
                haptics.play(Haptic.Tap)
                onKeepSecret()
            },
            enabled = !isLoading,
            colors = ButtonDefaults.textButtonColors(contentColor = colors.onSurfaceVariant),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.secret_mixtape_keep), textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun SecretMixtapeTrackCard(track: SecretMixtapeTrack, song: Song?) {
    val colors = MaterialTheme.colorScheme
    val artworkUrl = song?.artworkAt(CARD_ART_PX)
    Surface(
        shape = GroupShape,
        color = colors.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = SfIcons.MusicNote,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                    if (artworkUrl != null) {
                        AsyncImage(
                            model = artworkUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize(),
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(track.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = song?.artist?.takeIf { it.isNotBlank() } ?: track.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = track.note,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }
    }
}
