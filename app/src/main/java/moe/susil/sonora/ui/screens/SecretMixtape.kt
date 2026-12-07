package moe.susil.sonora.ui.screens

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import moe.susil.sonora.R
import moe.susil.sonora.data.YtMusicRepository
import moe.susil.sonora.data.innertube.StreamResolver
import moe.susil.sonora.data.model.HEADER_ART_PX
import moe.susil.sonora.data.model.Song
import moe.susil.sonora.data.model.artworkAt
import moe.susil.sonora.data.settings.AppSettings
import moe.susil.sonora.ui.components.PAGE_GUTTER
import moe.susil.sonora.ui.haptics.Haptic
import moe.susil.sonora.ui.haptics.rememberHaptics
import moe.susil.sonora.ui.icons.SfIcons
import moe.susil.sonora.ui.theme.AccentRed
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

internal data class SecretMixtapeTrack(
    val title: String,
    val artist: String? = null,
    val videoId: String,
    val url: String,
    val note: String? = null,
    val lyricsBy: String? = null,
    val introPosition: Int? = null,
)

internal val SecretMixtapeTracks: List<SecretMixtapeTrack> = listOf(
    SecretMixtapeTrack(
        title = "Munbe Vaa",
        artist = "A.R. Rahman, Shreya Ghoshal, Naresh Iyer",
        videoId = "_Z6wxp-WPjw",
        url = "https://music.youtube.com/watch?v=_Z6wxp-WPjw",
        note = "He has a soft spot. I've got the receipts. \uD83E\uDD2D",
        lyricsBy = "Vaali",
        introPosition = 1,
    ),
    SecretMixtapeTrack(
        title = "Naan Un",
        artist = "A.R. Rahman, Arijit Singh, Chinmayi Sripada",
        videoId = "lkMHudxfO0M",
        url = "https://music.youtube.com/watch?v=lkMHudxfO0M",
        note = "He picked this one himself. I\u2019m choosing to read into it. \uD83D\uDE09",
        lyricsBy = "Madhan Karky",
    ),
    SecretMixtapeTrack(
        title = "Enna Oru Enna Oru",
        artist = "Thaman S, Karthik",
        videoId = "3rxR3EFBczQ",
        url = "https://music.youtube.com/watch?v=3rxR3EFBczQ",
        lyricsBy = "Na. Muthukumar",
    ),
    SecretMixtapeTrack(
        title = "Putaapu Gang",
        artist = "Anirudh Ravichander, Thamizh Aadhavan",
        videoId = "t8Udy3Qm7LI",
        url = "https://music.youtube.com/watch?v=t8Udy3Qm7LI",
        lyricsBy = "Thamizh Aadhavan",
    ),
    SecretMixtapeTrack(
        title = "Oru Paarvaiyil",
        artist = "Yuvan Shankar Raja, Ranjith Govind",
        videoId = "dEppEN9N11E",
        url = "https://music.youtube.com/watch?v=dEppEN9N11E",
        lyricsBy = "Na. Muthukumar",
    ),
    SecretMixtapeTrack(
        title = "Putham Puthu",
        videoId = "xYnPknPmz_A",
        url = "https://music.youtube.com/watch?v=xYnPknPmz_A",
    ),
    SecretMixtapeTrack(
        title = "Ennamo Yeadho",
        artist = "Harris Jayaraj, Aalap Raju, Prashanthini, Emcee Jesz, Sricharan",
        videoId = "CTQvEx3ajJA",
        url = "https://music.youtube.com/watch?v=CTQvEx3ajJA",
        lyricsBy = "Madhan Karky",
        introPosition = 2,
    ),
    SecretMixtapeTrack(
        title = "Hosanna",
        artist = "A.R. Rahman, Vijay Prakash, Suzanne D'Mello, Blaaze",
        videoId = "VuhgLQUE0aQ",
        url = "https://music.youtube.com/watch?v=VuhgLQUE0aQ",
        lyricsBy = "Thamarai, Blaaze",
        introPosition = 3,
    ),
)

private val mixtapeIntroIndices = SecretMixtapeTracks.indices
    .filter { SecretMixtapeTracks[it].introPosition != null }
    .sortedBy { SecretMixtapeTracks[it].introPosition }
private val mixtapeShuffleIndices = SecretMixtapeTracks.indices - mixtapeIntroIndices.toSet()

internal data class SecretMixtapeState(
    val isOpen: Boolean = false,
    val activeTrackIndex: Int = 0,
    // Null during the ordered intro. An empty list starts a new shuffle cycle.
    val remainingTrackIndices: List<Int>? = null,
) {
    val activeTrack: SecretMixtapeTrack
        get() = SecretMixtapeTracks[activeTrackIndex.mod(SecretMixtapeTracks.size)]
}

internal val SecretMixtapeStateSaver: Saver<SecretMixtapeState, Any> = listSaver(
    save = { listOf(it.isOpen, it.activeTrackIndex, it.remainingTrackIndices?.toIntArray() ?: false) },
    restore = {
        val savedOrder = it[2]
        SecretMixtapeState(
            isOpen = it[0] as Boolean,
            activeTrackIndex = if (savedOrder is Int) 0 else it[1] as Int,
            remainingTrackIndices = (savedOrder as? IntArray)
                ?.filter { index -> index in mixtapeShuffleIndices },
        )
    },
)

internal fun openSecretMixtape(state: SecretMixtapeState): SecretMixtapeState =
    openSecretMixtape(state, Random.Default)

internal fun openSecretMixtape(state: SecretMixtapeState, random: Random): SecretMixtapeState {
    if (state.isOpen) return state
    val remaining = state.remainingTrackIndices ?: return state.copy(isOpen = true)
    val order = remaining.ifEmpty {
        val shuffled = mixtapeShuffleIndices.shuffled(random)
        if (shuffled.first() == state.activeTrackIndex) shuffled.drop(1) + shuffled.first() else shuffled
    }
    return state.copy(
        isOpen = true,
        activeTrackIndex = order.first(),
        remainingTrackIndices = order.drop(1),
    )
}

internal fun closeSecretMixtape(state: SecretMixtapeState): SecretMixtapeState =
    state.copy(isOpen = false)

internal fun closePlayedSecretMixtape(
    state: SecretMixtapeState,
    random: Random = Random.Default,
): SecretMixtapeState {
    if (state.remainingTrackIndices != null) return closeSecretMixtape(state)

    val nextIntroIndex = mixtapeIntroIndices.getOrNull(mixtapeIntroIndices.indexOf(state.activeTrackIndex) + 1)
    return if (nextIntroIndex != null) {
        state.copy(isOpen = false, activeTrackIndex = nextIntroIndex)
    } else {
        state.copy(isOpen = false, remainingTrackIndices = mixtapeShuffleIndices.shuffled(random))
    }
}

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

    val dismissMixtape: (SecretMixtapeState) -> Unit = { closedState ->
        isLoading = false
        errorMessage = null
        currentOnStateChange(closedState)
    }

    SecretMixtapeModalSheet(
        track = track,
        isLoading = isLoading,
        errorMessage = errorMessage,
        onPlayFavourite = play@{ onPlayStarted ->
            if (isLoading) return@play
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
            dismissMixtape(closeSecretMixtape(currentState))
            onKeptNotice(keptMessage)
        },
        onPlayed = { dismissMixtape(closePlayedSecretMixtape(currentState)) },
        onDismiss = { dismissMixtape(closeSecretMixtape(currentState)) },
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
    onPlayed: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val reduceMotion = rememberMixtapeReduceMotion()
    var closing by remember(track.videoId) { mutableStateOf(false) }
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val currentOnKeepSecret by rememberUpdatedState(onKeepSecret)
    val currentOnPlayed by rememberUpdatedState(onPlayed)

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
                        dismissWithAnimation { currentOnPlayed() }
                    }
                }
            },
            onKeepSecret = {
                dismissWithAnimation { currentOnKeepSecret() }
            },
        )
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

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        // Short windows and large text need room to scroll the actions as well as the sleeve.
        val keepActionsVisible = maxHeight >= 260.dp + (100 * LocalDensity.current.fontScale).dp
        val scroll = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (keepActionsVisible) Modifier else Modifier.verticalScroll(scroll))
                .padding(top = 4.dp, bottom = 12.dp),
        ) {
            val bodyScroll = if (keepActionsVisible) {
                Modifier.weight(1f, fill = false).verticalScroll(scroll)
            } else {
                Modifier
            }
            Column(
                modifier = bodyScroll
                    .fillMaxWidth()
                    .padding(horizontal = PAGE_GUTTER)
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = stringResource(R.string.secret_mixtape_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.onSurface,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = stringResource(R.string.secret_mixtape_caption),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
                SecretMixtapeTrackCard(track, resolvedSong, reduceMotion)
            }

            if (keepActionsVisible && (scroll.canScrollForward || scroll.canScrollBackward)) {
                HorizontalDivider(color = colors.outline)
            }
            Column(modifier = Modifier.padding(horizontal = PAGE_GUTTER).padding(top = 4.dp)) {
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
                            modifier = Modifier
                                .padding(bottom = 8.dp)
                                .semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    }
                }

                Button(
                    onClick = {
                        haptics.play(Haptic.Tap)
                        onPlayFavourite()
                    },
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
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
                    Text(
                        text = stringResource(
                            when {
                                isLoading -> R.string.secret_mixtape_finding_track
                                errorMessage != null -> R.string.try_again
                                else -> R.string.secret_mixtape_play
                            },
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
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
    }
}

@Composable
private fun SecretMixtapeTrackCard(track: SecretMixtapeTrack, song: Song?, reduceMotion: Boolean) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
        ) {
            MixtapeSleeve(track.videoId, song?.artworkAt(HEADER_ART_PX), reduceMotion)
            Column(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    track.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.onSurface,
                    modifier = Modifier.semantics { heading() },
                )
                val artist = track.artist ?: song?.artist?.takeIf { it.isNotBlank() }
                if (artist != null) {
                    Text(
                        text = artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
                if (track.lyricsBy != null) {
                    Text(
                        text = stringResource(R.string.secret_mixtape_lyrics_by, track.lyricsBy),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            if (track.note != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(GroupShape)
                        .background(colors.surface)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        stringResource(R.string.secret_mixtape_track_note),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                    )
                    Text(
                        track.note,
                        style = MaterialTheme.typography.bodyLarge,
                        fontStyle = FontStyle.Italic,
                        color = colors.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun MixtapeSleeve(videoId: String, artworkUrl: String?, reduceMotion: Boolean) {
    val colors = MaterialTheme.colorScheme
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1f else -1f
    val reveal = remember(videoId) { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(reveal, reduceMotion) {
        if (reduceMotion) {
            reveal.snapTo(1f)
        } else if (reveal.value < 1f) {
            reveal.animateTo(1f, tween(durationMillis = 420, delayMillis = 80, easing = FastOutSlowInEasing))
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .clip(GroupShape)
            .background(Brush.verticalGradient(listOf(colors.surface, colors.surfaceVariant)))
            .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        val sleeveSize = (maxWidth * 0.72f).coerceAtMost(232.dp)
        val artworkShape = RoundedCornerShape(10.dp)
        Box(Modifier.size(width = sleeveSize * 1.32f, height = sleeveSize)) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(sleeveSize * 0.92f)
                    .graphicsLayer {
                        val progress = if (reduceMotion) 1f else reveal.value
                        translationX = direction * (sleeveSize * 0.40f).toPx() * progress
                        rotationZ = direction * 18f * progress
                    }
                    .clip(CircleShape)
                    .background(colors.surface)
                    .drawRecordFace(colors.onSurface, AccentRed)
                    .border(1.dp, colors.outline, CircleShape),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(sleeveSize)
                    .clip(artworkShape)
                    .background(colors.surfaceVariant)
                    .border(1.dp, colors.outline, artworkShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(SfIcons.MusicNote, null, Modifier.size(44.dp), tint = colors.onSurfaceVariant)
                if (artworkUrl != null) {
                    AsyncImage(
                        model = artworkUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                }
            }
        }
    }
}
