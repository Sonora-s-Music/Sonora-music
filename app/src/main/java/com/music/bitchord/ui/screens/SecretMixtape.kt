package com.music.bitchord.ui.screens

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import com.music.bitchord.R
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.innertube.StreamResolver
import com.music.bitchord.data.model.CARD_ART_PX
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import com.music.bitchord.ui.icons.SfIcons
import com.music.bitchord.ui.theme.AccentRed
import kotlinx.coroutines.launch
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
private val SongCardShape = RoundedCornerShape(20.dp)
private val ArtworkShape = RoundedCornerShape(12.dp)
private val ErrorBannerShape = RoundedCornerShape(14.dp)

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
    val colors = MaterialTheme.colorScheme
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

    ModalBottomSheet(
        onDismissRequest = {
            if (!closing) {
                closing = true
                currentOnDismiss()
            }
        },
        sheetState = sheetState,
        shape = SheetCornerShape,
        containerColor = colors.surface,
        scrimColor = Color.Black.copy(alpha = 0.64f),
        dragHandle = { SecretMixtapeDragHandle() },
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

@Composable
private fun SecretMixtapeDragHandle() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 36.dp, height = 4.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.36f)),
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
    val density = LocalDensity.current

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

    val cardReveal = remember(track.videoId) {
        Animatable(if (reduceMotion) 1f else 0f)
    }
    LaunchedEffect(track.videoId, reduceMotion) {
        if (reduceMotion) {
            cardReveal.snapTo(1f)
        } else {
            cardReveal.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 360,
                    delayMillis = 70,
                    easing = FastOutSlowInEasing,
                ),
            )
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                // Subtle top accent wash tied to Sonora's developer card palette.
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to AccentRed.copy(alpha = 0.11f),
                        0.45f to AccentRed.copy(alpha = 0.03f),
                        1f to Color.Transparent,
                        startY = 0f,
                        endY = size.height * 0.58f,
                    ),
                )
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        val compact = maxWidth < 360.dp
        val horizontalInset = if (compact) 20.dp else 24.dp
        val artworkSize = if (compact) 62.dp else 70.dp
        val cardOffsetPx = with(density) { 12.dp.toPx() }

        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = horizontalInset)
                .padding(top = 8.dp, bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.secret_mixtape_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
                modifier = Modifier.semantics { heading() },
            )

            Spacer(Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.secret_mixtape_intro),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                ),
                color = colors.onSurface.copy(alpha = 0.78f),
            )

            Spacer(Modifier.height(22.dp))

            SecretMixtapeSongCard(
                track = track,
                resolvedSong = resolvedSong,
                artworkSize = artworkSize,
                reduceMotion = reduceMotion,
                modifier = Modifier.graphicsLayer {
                    val p = cardReveal.value
                    alpha = p
                    translationY = cardOffsetPx * (1f - p)
                    val s = 0.975f + 0.025f * p
                    scaleX = s
                    scaleY = s
                },
            )

            AnimatedVisibility(
                visible = errorMessage != null,
                enter = if (reduceMotion) EnterTransition.None else fadeIn() + expandVertically(),
                exit = if (reduceMotion) ExitTransition.None else fadeOut() + shrinkVertically(),
            ) {
                errorMessage?.let { msg ->
                    Surface(
                        shape = ErrorBannerShape,
                        color = colors.errorContainer.copy(alpha = 0.78f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            SecretMixtapePrimaryButton(
                label = stringResource(R.string.secret_mixtape_play),
                isLoading = isLoading,
                reduceMotion = reduceMotion,
                onClick = {
                    haptics.play(Haptic.Tap)
                    onPlayFavourite()
                },
            )

            Spacer(Modifier.height(10.dp))

            SecretMixtapeSecondaryButton(
                label = stringResource(R.string.secret_mixtape_keep),
                enabled = !isLoading,
                reduceMotion = reduceMotion,
                onClick = {
                    haptics.play(Haptic.Tap)
                    onKeepSecret()
                },
            )
        }
    }
}

@Composable
private fun SecretMixtapeSongCard(
    track: SecretMixtapeTrack,
    resolvedSong: Song?,
    artworkSize: Dp,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val displayArtist = resolvedSong?.artist?.takeIf { it.isNotBlank() } ?: track.artist
    val artworkUrl = resolvedSong?.artworkAt(CARD_ART_PX)
    var artworkLoaded by remember(track.videoId, artworkUrl) { mutableStateOf(false) }

    val glowAlpha by animateFloatAsState(
        targetValue = if (artworkLoaded) 0.34f else 0.16f,
        animationSpec = if (reduceMotion) snap() else tween(durationMillis = 420),
        label = "mixtapeArtworkGlow",
    )
    val artworkAlpha by animateFloatAsState(
        targetValue = if (artworkLoaded) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else tween(durationMillis = 280),
        label = "mixtapeArtworkAlpha",
    )

    Surface(
        shape = SongCardShape,
        color = colors.surfaceVariant.copy(alpha = 0.62f),
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.7f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    // Subtle warm accent wash anchoring the artwork inside the card.
                    val center = Offset(x = size.height * 0.5f, y = size.height * 0.5f)
                    val radius = size.height * 1.15f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                AccentRed.copy(alpha = glowAlpha * 0.35f),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = radius,
                        ),
                        radius = radius,
                        center = center,
                    )
                }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(artworkSize)
                    .drawBehind {
                        val radius = size.maxDimension * 0.85f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    AccentRed.copy(alpha = glowAlpha),
                                    Color.Transparent,
                                ),
                                center = center,
                                radius = radius,
                            ),
                            radius = radius,
                            center = center,
                        )
                    }
                    .clip(ArtworkShape)
                    .border(1.dp, colors.onSurface.copy(alpha = 0.14f), ArtworkShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                AccentRed.copy(alpha = 0.18f),
                                colors.surface,
                            ),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = SfIcons.MusicNote,
                    contentDescription = null,
                    tint = colors.onSurface.copy(alpha = 0.72f),
                    modifier = Modifier.size(26.dp),
                )
                if (artworkUrl != null) {
                    AsyncImage(
                        model = artworkUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        onState = { state ->
                            artworkLoaded = state is AsyncImagePainter.State.Success
                        },
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer { alpha = artworkAlpha },
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.sp,
                        lineHeight = 22.sp,
                    ),
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = displayArtist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = track.note,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.5.sp,
                        lineHeight = 18.sp,
                    ),
                    color = colors.onSurface.copy(alpha = 0.82f),
                )
            }
        }
    }
}

@Composable
private fun SecretMixtapePrimaryButton(
    label: String,
    isLoading: Boolean,
    reduceMotion: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !isLoading && !reduceMotion) 0.97f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(stiffness = 900f),
        label = "mixtapePlayScale",
    )

    Button(
        onClick = onClick,
        enabled = !isLoading,
        interactionSource = interaction,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.primary,
            contentColor = colors.onPrimary,
            disabledContainerColor = colors.primary.copy(alpha = 0.72f),
            disabledContentColor = colors.onPrimary.copy(alpha = 0.85f),
        ),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                strokeWidth = 2.dp,
                color = colors.onPrimary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SecretMixtapeSecondaryButton(
    label: String,
    enabled: Boolean,
    reduceMotion: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reduceMotion) 0.97f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(stiffness = 900f),
        label = "mixtapeKeepScale",
    )

    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
        shape = CircleShape,
        border = BorderStroke(1.dp, colors.outline),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 13.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
