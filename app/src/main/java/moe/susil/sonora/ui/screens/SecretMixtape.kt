package moe.susil.sonora.ui.screens

import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import moe.susil.sonora.R
import moe.susil.sonora.data.YtMusicRepository
import moe.susil.sonora.data.innertube.StreamResolver
import moe.susil.sonora.data.model.CARD_ART_PX
import moe.susil.sonora.data.model.Song
import moe.susil.sonora.data.model.artworkAt
import moe.susil.sonora.data.settings.AppSettings
import moe.susil.sonora.ui.haptics.Haptic
import moe.susil.sonora.ui.haptics.rememberHaptics
import moe.susil.sonora.ui.icons.SfIcons

internal const val FEATURED_MIXTAPE_VIDEO_ID = "zVyo8I1Fe-c"

private val MixtapeEncore = listOf(
    Song("lkMHudxfO0M", "Naan Un", "A.R. Rahman, Arijit Singh, Chinmayi", null),
    Song("-nBQFsq9UjQ", "Mudhal Mazhai", "Harris Jayaraj, R. Prasanna, Hariharan, Mahathi", null),
)

private suspend fun fetchMixtapeSong(videoId: String): Song? =
    YtMusicRepository.trackLinks(videoId).getOrNull()?.takeIf { it.videoId == videoId }

internal suspend fun resolveExactMixtapeSong(
    videoId: String,
    fetchSong: suspend (String) -> Song? = ::fetchMixtapeSong,
    verifyStream: suspend (String) -> Boolean = { StreamResolver.resolve(it).isNotBlank() },
): Song? = try {
    val song = fetchSong(videoId)?.takeIf { it.videoId == videoId }
    song?.takeIf { verifyStream(it.videoId) }
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: Exception) {
    null
}

private val ProfileSheetColors = darkColorScheme(
    surface = Color(0xFF0D0A0B),
    surfaceVariant = Color(0xFF20191C),
    onSurface = Color(0xFFFFF8FA),
    onSurfaceVariant = Color(0xFFC4B9BD),
    outline = Color(0xFF716369),
    error = Color(0xFFFFB4B8),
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
    onPlayMixtape: (List<Song>) -> Boolean,
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reduceMotion = rememberMixtapeReduceMotion()
    val haptics = rememberHaptics()
    val playMixtape by rememberUpdatedState(onPlayMixtape)
    val dismiss by rememberUpdatedState(onDismiss)
    var featuredSong by remember { mutableStateOf<Song?>(null) }
    val encoreMetadata = remember { mutableStateMapOf<String, Song>() }
    var loading by remember { mutableStateOf(false) }
    var unavailable by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        featuredSong = fetchMixtapeSong(FEATURED_MIXTAPE_VIDEO_ID)
    }
    MixtapeEncore.forEach { track ->
        LaunchedEffect(track.videoId) {
            fetchMixtapeSong(track.videoId)?.let { encoreMetadata[track.videoId] = it }
        }
    }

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
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier.size(44.dp).background(Color(0xFF32171F), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(SfIcons.Lock, null, Modifier.size(20.dp), tint = Color(0xFFFF98A9))
            }
            Text(
                stringResource(R.string.secret_mixtape_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            Text(stringResource(R.string.secret_mixtape_subtitle), style = MaterialTheme.typography.titleSmall)
            Text(
                stringResource(R.string.secret_mixtape_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            FeaturedSongCard(featuredSong?.artworkAt(CARD_ART_PX), reduceMotion)
            Text(
                stringResource(R.string.secret_mixtape_caption),
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFFFA9B7),
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.secret_mixtape_encore),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.semantics { heading() },
                )
                MixtapeEncore.forEach { track ->
                    Column {
                        Text(track.title, style = MaterialTheme.typography.titleSmall)
                        Text(track.artist, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                }
            }
            if (unavailable) {
                Text(
                    stringResource(R.string.secret_mixtape_unavailable),
                    color = colors.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            Button(
                onClick = {
                    if (!loading && !closing) {
                        haptics.play(Haptic.Tick)
                        loading = true
                        unavailable = false
                        scope.launch {
                            try {
                                val song = resolveExactMixtapeSong(FEATURED_MIXTAPE_VIDEO_ID, fetchSong = { id ->
                                    featuredSong ?: fetchMixtapeSong(id)
                                })
                                if (!closing && state.targetValue != SheetValue.Hidden) {
                                    val encore = MixtapeEncore.map { encoreMetadata[it.videoId] ?: it }
                                    if (song != null && playMixtape(listOf(song) + encore)) hide() else unavailable = true
                                }
                            } finally {
                                loading = false
                            }
                        }
                    }
                },
                enabled = !loading && !closing,
                colors = ButtonDefaults.buttonColors(containerColor = colors.onSurface, contentColor = colors.surface),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            ) {
                Text(
                    stringResource(if (loading) R.string.secret_mixtape_finding_track else R.string.secret_mixtape_play),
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
                border = BorderStroke(1.dp, colors.outline),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurface),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.secret_mixtape_keep))
            }
        }
    }
}

@Composable
private fun FeaturedSongCard(artworkUrl: String?, reduceMotion: Boolean) {
    val appear = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) appear.snapTo(1f) else appear.animateTo(1f, tween(240, delayMillis = 75))
    }
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().graphicsLayer {
            alpha = appear.value
            translationY = (1f - appear.value) * 8.dp.toPx()
        }.clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF2C171E), colors.surfaceVariant)))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier.size(68.dp).clip(RoundedCornerShape(12.dp)).background(colors.surface),
            contentAlignment = Alignment.Center,
        ) {
            Icon(SfIcons.MusicNote, null, Modifier.size(22.dp), tint = colors.onSurfaceVariant)
            if (artworkUrl != null) {
                AsyncImage(
                    model = artworkUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(stringResource(R.string.secret_mixtape_song), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.secret_mixtape_artists),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            Text(
                stringResource(R.string.secret_mixtape_lyricist),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
            )
        }
    }
}
