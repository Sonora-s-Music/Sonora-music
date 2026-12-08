package moe.susil.sonora.ui.screens

import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import moe.susil.sonora.R
import moe.susil.sonora.data.YtMusicRepository
import moe.susil.sonora.data.innertube.StreamResolver
import moe.susil.sonora.data.model.HEADER_ART_PX
import moe.susil.sonora.data.model.Song
import moe.susil.sonora.data.model.artworkAt
import moe.susil.sonora.data.settings.AppSettings
import moe.susil.sonora.ui.haptics.Haptic
import moe.susil.sonora.ui.haptics.rememberHaptics
import moe.susil.sonora.ui.icons.SfIcons

private val MixtapeTracks = listOf(
    Song("_Z6wxp-WPjw", "Munbe Vaa", "A.R. Rahman, Shreya Ghoshal, Naresh Iyer", null),
    Song("lkMHudxfO0M", "Naan Un", "A.R. Rahman, Arijit Singh, Chinmayi", null),
    Song("-nBQFsq9UjQ", "Mudhal Mazhai", "Harris Jayaraj, R. Prasanna, Hariharan, Mahathi", null),
)

internal fun mixtapeQueue(metadata: Map<String, Song>): List<Song> = MixtapeTracks.map { track ->
    metadata[track.videoId]?.takeIf { it.videoId == track.videoId } ?: track
}

/**
 * Refreshes any missing track metadata and confirms the opener stream resolves
 * before the active playback queue is touched.
 */
internal suspend fun prepareMixtapeQueue(
    metadata: Map<String, Song>,
    fetchSong: suspend (String) -> Song? = { id ->
        YtMusicRepository.trackLinks(id).getOrNull()
    },
    verifyStream: suspend (String) -> Boolean = { id ->
        try {
            StreamResolver.resolve(id).isNotBlank()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            false
        }
    },
): List<Song>? {
    val enriched = metadata.toMutableMap()
    for (track in MixtapeTracks) {
        if (enriched[track.videoId]?.videoId != track.videoId) {
            val fetched = try {
                fetchSong(track.videoId)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
            if (fetched != null && fetched.videoId == track.videoId) {
                enriched[track.videoId] = fetched
            }
        }
    }
    val queue = mixtapeQueue(enriched)
    val opener = queue.firstOrNull() ?: return null
    return if (verifyStream(opener.videoId)) queue else null
}

private val ProfileSheetColors = darkColorScheme(
    surface = Color(0xFF0D0A0B),
    surfaceVariant = Color(0xFF1E171A),
    onSurface = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0xFFE6DADF),
    outline = Color(0xFF7D6C73),
    error = Color(0xFFFFC2C7),
)

@Composable
internal fun rememberMixtapeReduceMotion(): Boolean {
    val context = LocalContext.current
    val appReduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val systemAnimationsOff = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
    return appReduceAnimation || systemAnimationsOff
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AboutProfileModal(
    onDismiss: () -> Unit,
    sheetState: SheetState,
    content: @Composable ColumnScope.() -> Unit,
) {
    MaterialTheme(colorScheme = ProfileSheetColors) {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = ProfileSheetColors.surface,
            contentColor = ProfileSheetColors.onSurface,
            tonalElevation = 0.dp,
            dragHandle = { BottomSheetDefaults.DragHandle(color = ProfileSheetColors.outline) },
            content = content,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SecretMixtapeSheet(
    onDismiss: () -> Unit,
    onPlayMixtape: suspend (List<Song>) -> Boolean,
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reduceMotion = rememberMixtapeReduceMotion()
    val haptics = rememberHaptics()
    val playMixtape by rememberUpdatedState(onPlayMixtape)
    val dismiss by rememberUpdatedState(onDismiss)
    val trackMetadata = remember { mutableStateMapOf<String, Song>() }
    var loading by remember { mutableStateOf(false) }
    var unavailable by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }

    MixtapeTracks.forEach { track ->
        LaunchedEffect(track.videoId) {
            YtMusicRepository.trackLinks(track.videoId).getOrNull()?.let { trackMetadata[track.videoId] = it }
        }
    }

    val queue = mixtapeQueue(trackMetadata)
    val opener = queue.first()

    fun hide() {
        if (closing) return
        closing = true
        if (reduceMotion) {
            dismiss()
        } else {
            scope.launch {
                try {
                    state.hide()
                } finally {
                    // A simultaneous swipe or Back may interrupt the hide animation.
                    dismiss()
                }
            }
        }
    }

    AboutProfileModal(onDismiss = {
        if (!closing) {
            closing = true
            dismiss()
        }
    }, sheetState = state) {
        val colors = MaterialTheme.colorScheme
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = 22.dp, end = 22.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xFF2B171E),
                border = BorderStroke(1.dp, Color(0xFF5D3441)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(SfIcons.Lock, null, Modifier.size(14.dp), tint = Color(0xFFFFA8B8))
                    Text(
                        text = stringResource(R.string.secret_mixtape_eyebrow).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp,
                        ),
                        color = Color(0xFFFFC5D0),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.secret_mixtape_title),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.onSurface,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    stringResource(R.string.secret_mixtape_subtitle),
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = Color(0xFFF0E5E9),
                )
            }

            // Editorial opener spotlight card with clear contrast and track metadata.
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF171114),
                border = BorderStroke(1.dp, Color(0xFF47323A)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF28161C), Color(0xFF171114)),
                            ),
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF2F1A22)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = SfIcons.MusicNote,
                                contentDescription = null,
                                tint = Color(0xFFFFA8B8),
                                modifier = Modifier.size(28.dp),
                            )
                            opener.artworkAt(HEADER_ART_PX)?.let { art ->
                                AsyncImage(
                                    model = art,
                                    contentDescription = opener.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.secret_mixtape_track_tag).uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.9.sp,
                                ),
                                color = Color(0xFFFFB2C0),
                            )
                            Text(
                                text = opener.title,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = opener.artist,
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 19.sp),
                                color = Color(0xFFEADEE2),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    HorizontalDivider(color = Color(0xFF3A2930))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.secret_mixtape_intro),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 15.sp,
                                lineHeight = 22.sp,
                            ),
                            color = Color(0xFFF4ECEF),
                        )
                        Text(
                            text = stringResource(R.string.secret_mixtape_caption),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontStyle = FontStyle.Italic,
                                lineHeight = 20.sp,
                            ),
                            color = Color(0xFFFFB7C5),
                        )
                    }
                }
            }

            if (unavailable) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF34151D),
                    border = BorderStroke(1.dp, Color(0xFF8C3B48)),
                ) {
                    Text(
                        stringResource(R.string.secret_mixtape_unavailable),
                        color = Color(0xFFFFD6DA),
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                        modifier = Modifier
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        if (!loading && !closing) {
                            haptics.play(Haptic.Tick)
                            loading = true
                            unavailable = false
                            scope.launch {
                                try {
                                    val resolvedQueue = prepareMixtapeQueue(trackMetadata)
                                    if (!closing && state.targetValue != SheetValue.Hidden) {
                                        if (resolvedQueue != null && playMixtape(resolvedQueue)) hide() else unavailable = true
                                    }
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    unavailable = true
                                } finally {
                                    loading = false
                                }
                            }
                        }
                    },
                    enabled = !loading && !closing,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF0D0A0B),
                        disabledContainerColor = Color(0xFFDCD3D7),
                        disabledContentColor = Color(0xFF1F181B),
                    ),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) {
                    if (loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF1F181B),
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                    Text(
                        stringResource(if (loading) R.string.secret_mixtape_finding_track else R.string.secret_mixtape_play),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
                OutlinedButton(
                    onClick = {
                        if (!closing) {
                            haptics.play(Haptic.Tick)
                            Toast.makeText(context, R.string.secret_mixtape_kept, Toast.LENGTH_SHORT).show()
                            hide()
                        }
                    },
                    enabled = !closing,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color(0xFF7D6C73)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0xFF191315),
                        contentColor = Color(0xFFFAF4F6),
                    ),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text(
                        stringResource(R.string.secret_mixtape_keep),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    )
                }
            }
        }
    }
}
