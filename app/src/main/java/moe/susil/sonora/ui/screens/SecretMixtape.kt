package moe.susil.sonora.ui.screens

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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

internal val SheetCornerShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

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

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = PAGE_GUTTER)
            .padding(top = 4.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier.size(42.dp).clip(CircleShape)
                    .background(AccentRed.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(SfIcons.Lock, null, Modifier.size(20.dp), tint = AccentRed)
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.secret_mixtape_title),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(R.string.secret_mixtape_subtitle),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        }
        Text(
            text = stringResource(R.string.secret_mixtape_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        )

        Spacer(Modifier.height(16.dp))
        SecretMixtapeTrackCard(track, resolvedSong, reduceMotion)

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

@Composable
private fun SecretMixtapeTrackCard(
    track: SecretMixtapeTrack,
    song: Song?,
    reduceMotion: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    val artworkUrl = song?.artworkAt(CARD_ART_PX)

    val appear = remember(track.videoId) { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(track.videoId, reduceMotion) {
        if (!reduceMotion) appear.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 200f))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val reveal = if (reduceMotion) 1f else appear.value
                alpha = reveal.coerceIn(0f, 1f)
                translationY = (1f - reveal) * 28.dp.toPx()
            },
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.surfaceVariant,
            border = BorderStroke(1.dp, colors.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(listOf(AccentRed.copy(alpha = 0.12f), colors.surfaceVariant)),
                    )
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(shape = GroupShape, color = colors.surface) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier.size(54.dp).clip(RoundedCornerShape(10.dp))
                                    .background(colors.surfaceVariant),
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
                                val artist = track.artist ?: song?.artist?.takeIf { it.isNotBlank() }
                                if (artist != null) {
                                    Text(
                                        text = artist,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        track.lyricsBy?.let { lyricist ->
                            Text(
                                text = stringResource(R.string.secret_mixtape_lyrics_by, lyricist),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
                CassetteWindow(Modifier.align(Alignment.CenterHorizontally))
            }
        }

        if (track.note != null) {
            LinerNote(modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)) {
                Text(
                    text = track.note,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CassetteWindow(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = modifier,
    ) {
        Canvas(Modifier.size(width = 116.dp, height = 34.dp)) {
            val radius = minOf(9.dp.toPx(), size.width / 6, size.height / 2)
            val leftReel = Offset(radius * 2, center.y)
            val rightReel = Offset(size.width - leftReel.x, center.y)
            val tapeHeight = radius * 0.85f
            drawRoundRect(
                color = AccentRed.copy(alpha = 0.5f),
                topLeft = Offset(leftReel.x, center.y - tapeHeight / 2),
                size = Size(rightReel.x - leftReel.x, tapeHeight),
                cornerRadius = CornerRadius(tapeHeight / 2),
            )
            for (reel in listOf(leftReel, rightReel)) {
                drawCircle(colors.surfaceVariant, radius, reel)
                drawCircle(colors.onSurfaceVariant, radius, reel, style = Stroke(1.dp.toPx()))
                drawCircle(colors.onSurfaceVariant, radius / 3, reel)
            }
        }
    }
}
