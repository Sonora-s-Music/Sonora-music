package moe.susil.sonora.ui.screens

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import java.util.concurrent.TimeUnit
import moe.susil.sonora.data.sources.readBounded
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import moe.susil.sonora.BuildConfig
import moe.susil.sonora.R
import moe.susil.sonora.data.Http
import moe.susil.sonora.data.listentogether.ListenTogether
import moe.susil.sonora.data.YtMusicRepository
import moe.susil.sonora.data.innertube.StreamResolver
import moe.susil.sonora.data.model.HEADER_ART_PX
import moe.susil.sonora.data.model.Song
import moe.susil.sonora.data.model.artworkAt
import moe.susil.sonora.data.settings.AppSettings
import moe.susil.sonora.ui.haptics.Haptic
import moe.susil.sonora.ui.haptics.rememberHaptics
import moe.susil.sonora.ui.icons.SfIcons
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request

internal data class MixtapeEntry(
    val song: Song,
    val note: String? = null,
)

internal data class SecretMixtapeState(
    val title: String? = null,
    val subtitle: String? = null,
    val intro: String? = null,
    val caption: String? = null,
    val entries: List<MixtapeEntry> = DefaultMixtapeEntries,
    val metadata: Map<String, Song> = emptyMap(),
)

@Serializable
private data class RemoteMixtapeTrack(
    val videoId: String,
    val title: String = "",
    val artist: String = "",
    val note: String? = null,
)

@Serializable
private data class RemoteMixtapePayload(
    val title: String? = null,
    val subtitle: String? = null,
    val intro: String? = null,
    val caption: String? = null,
    val tracks: List<RemoteMixtapeTrack> = emptyList(),
)

private val MixtapeJson = Json { ignoreUnknownKeys = true }

private val MixtapeTracks = listOf(
    Song("_Z6wxp-WPjw", "Munbe Vaa", "A.R. Rahman, Shreya Ghoshal, Naresh Iyer", null),
    Song("lkMHudxfO0M", "Naan Un", "A.R. Rahman, Arijit Singh, Chinmayi", null),
    Song("-nBQFsq9UjQ", "Mudhal Mazhai", "Harris Jayaraj, R. Prasanna, Hariharan, Mahathi", null),
)

private val DefaultMixtapeEntries = MixtapeTracks.map { MixtapeEntry(song = it) }

private const val REMOTE_FETCH_TIMEOUT_SECONDS = 4L
private const val DEAL_CONFIRMATION_HOLD_MS = 1_150L

internal fun mixtapeQueue(
    metadata: Map<String, Song>,
    baseTracks: List<Song> = MixtapeTracks,
): List<Song> = baseTracks.map { track ->
    metadata[track.videoId]?.takeIf { it.videoId == track.videoId } ?: track
}

internal fun resolveMixtapeSong(song: Song, metadata: Map<String, Song>): Song =
    metadata[song.videoId]?.takeIf { it.videoId == song.videoId } ?: song

/**
 * Accepts either the full `/api/mixtape` endpoint or a bare Vercel deployment
 * origin (which would otherwise return the HTML editor instead of JSON).
 */
internal fun normalizeMixtapeEndpointUrl(raw: String): String? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    val parsed = trimmed.toHttpUrlOrNull() ?: return null
    return if (parsed.pathSegments.all { it.isEmpty() }) {
        parsed.newBuilder().addPathSegments("api/mixtape").build().toString()
    } else {
        parsed.toString()
    }
}

internal fun parseRemoteMixtapeJson(raw: String): SecretMixtapeState? = runCatching {
    val payload = MixtapeJson.decodeFromString(RemoteMixtapePayload.serializer(), raw)
    val entries = payload.tracks.mapNotNull { track ->
        val id = track.videoId.trim()
        if (id.isEmpty()) return@mapNotNull null
        MixtapeEntry(
            song = Song(
                videoId = id,
                title = track.title.trim().ifEmpty { id },
                artist = track.artist.trim(),
                thumbnailUrl = null,
            ),
            note = track.note?.trim()?.takeIf { it.isNotEmpty() },
        )
    }
    if (entries.isEmpty()) return@runCatching null
    SecretMixtapeState(
        title = payload.title?.trim()?.takeIf { it.isNotEmpty() },
        subtitle = payload.subtitle?.trim()?.takeIf { it.isNotEmpty() },
        intro = payload.intro?.trim()?.takeIf { it.isNotEmpty() },
        caption = payload.caption?.trim()?.takeIf { it.isNotEmpty() },
        entries = entries,
    )
}.getOrNull()

/**
 * Resolves metadata and verifies that the chosen song's stream resolves before
 * touching the active player queue.
 */
internal suspend fun prepareMixtapeTrack(
    song: Song,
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
): Song? {
    var candidate = resolveMixtapeSong(song, metadata)
    if (candidate.thumbnailUrl.isNullOrBlank()) {
        val fetched = try {
            fetchSong(song.videoId)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
        if (fetched != null && fetched.videoId == song.videoId) {
            candidate = fetched
        }
    }
    return if (verifyStream(candidate.videoId)) candidate else null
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

internal object SecretMixtapeRepository {
    private val preloadMutex = Mutex()
    private val _state = MutableStateFlow(SecretMixtapeState())
    val state: StateFlow<SecretMixtapeState> = _state.asStateFlow()

    /**
     * Preloads remote mixtape config (when [endpointUrl] is configured) and
     * track metadata in parallel so the secret sheet opens ready to swipe and play.
     */
    suspend fun preload(
        endpointUrl: String = BuildConfig.SECRET_MIXTAPE_URL,
        fetchRemote: suspend (String) -> String? = ::fetchRemoteMixtapeJson,
        fetchSong: suspend (String) -> Song? = { id ->
            YtMusicRepository.trackLinks(id).getOrNull()
        },
    ) {
        preloadMutex.withLock {
            val current = _state.value
            val remote = normalizeMixtapeEndpointUrl(endpointUrl)?.let { url ->
                try {
                    fetchRemote(url)?.let(::parseRemoteMixtapeJson)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                }
            }
            val base = if (remote != null) {
                remote.copy(metadata = current.metadata)
            } else {
                current
            }
            _state.value = base

            val missingIds = base.entries
                .map { it.song.videoId }
                .filter { id -> base.metadata[id]?.videoId != id }
                .distinct()
            if (missingIds.isEmpty()) return@withLock

            val fetchedMetadata = coroutineScope {
                missingIds.map { id ->
                    async {
                        val resolved = try {
                            fetchSong(id)
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            null
                        }
                        if (resolved != null && resolved.videoId == id) id to resolved else null
                    }
                }.awaitAll().filterNotNull().toMap()
            }
            if (fetchedMetadata.isNotEmpty()) {
                val latest = _state.value
                _state.value = latest.copy(metadata = latest.metadata + fetchedMetadata)
            }
        }
    }

    private suspend fun fetchRemoteMixtapeJson(url: String): String? = withContext(Dispatchers.IO) {
        val client = Http.transportClient.newBuilder()
            .callTimeout(REMOTE_FETCH_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
        val request = Request.Builder()
            .url(url)
            .header("Cache-Control", "no-cache")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful || response.header("X-Mixtape-Source") == "fallback-error") {
                return@withContext null
            }
            readBounded(response.body.byteStream(), 256 * 1024L).decodeToString()
        }
    }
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
    onPlayTrack: suspend (Song) -> Boolean,
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val reduceMotion = rememberMixtapeReduceMotion()
    val haptics = rememberHaptics()
    val playTrack by rememberUpdatedState(onPlayTrack)
    val dismiss by rememberUpdatedState(onDismiss)

    val mixtape by SecretMixtapeRepository.state.collectAsStateWithLifecycle()
    val entries = mixtape.entries
    val party by ListenTogether.state.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(pageCount = { entries.size.coerceAtLeast(1) })
    val selectedEntry = entries.getOrNull(pagerState.currentPage) ?: DefaultMixtapeEntries.first()
    val selectedSong = resolveMixtapeSong(selectedEntry.song, mixtape.metadata)

    var loading by remember { mutableStateOf(false) }
    var unavailable by remember { mutableStateOf(false) }
    var secretKept by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }

    LaunchedEffect(selectedEntry.song.videoId) {
        unavailable = false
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

    LaunchedEffect(secretKept) {
        if (secretKept) {
            delay(DEAL_CONFIRMATION_HOLD_MS)
            hide()
        }
    }

    AboutProfileModal(onDismiss = {
        if (!closing) {
            closing = true
            dismiss()
        }
    }, sheetState = state) {
        val colors = MaterialTheme.colorScheme
        val fallbackNote = mixtape.intro ?: stringResource(R.string.secret_mixtape_intro)
        val notes = remember(entries, fallbackNote) { entries.map { it.note ?: fallbackNote } }
        val noteStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, lineHeight = 22.sp)
        val noteMeasurer = rememberTextMeasurer(cacheSize = 12)
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = 22.dp, end = 22.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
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

                if (entries.size > 1) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        IconButton(
                            onClick = {
                                val prev = (pagerState.currentPage - 1).coerceAtLeast(0)
                                scope.launch {
                                    if (reduceMotion) pagerState.scrollToPage(prev) else pagerState.animateScrollToPage(prev)
                                }
                            },
                            enabled = pagerState.currentPage > 0 && !loading && !secretKept,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = stringResource(R.string.secret_mixtape_previous_track),
                                tint = if (pagerState.currentPage > 0) Color(0xFFFFC5D0) else Color(0xFF624D55),
                            )
                        }
                        IconButton(
                            onClick = {
                                val next = (pagerState.currentPage + 1).coerceAtMost(entries.lastIndex)
                                scope.launch {
                                    if (reduceMotion) pagerState.scrollToPage(next) else pagerState.animateScrollToPage(next)
                                }
                            },
                            enabled = pagerState.currentPage < entries.lastIndex && !loading && !secretKept,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = stringResource(R.string.secret_mixtape_next_track),
                                tint = if (pagerState.currentPage < entries.lastIndex) {
                                    Color(0xFFFFC5D0)
                                } else {
                                    Color(0xFF624D55)
                                },
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = mixtape.title ?: stringResource(R.string.secret_mixtape_title),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.onSurface,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = mixtape.subtitle ?: stringResource(R.string.secret_mixtape_subtitle),
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = Color(0xFFF0E5E9),
                )
            }

            if (entries.size > 1) {
                Text(
                    text = stringResource(
                        R.string.secret_mixtape_track_of,
                        (pagerState.settledPage + 1).coerceAtMost(entries.size),
                        entries.size,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFFFB2C0),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }

            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(0.dp),
                pageSpacing = 12.dp,
                key = { index ->
                    val id = entries[index].song.videoId
                    val occurrence = entries.subList(0, index).count { it.song.videoId == id }
                    "$id:$occurrence"
                },
                userScrollEnabled = entries.size > 1 && !loading && !secretKept,
            ) { pageIndex ->
                val entry = entries[pageIndex]
                val song = resolveMixtapeSong(entry.song, mixtape.metadata)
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
                                song.artworkAt(HEADER_ART_PX)?.let { art ->
                                    AsyncImage(
                                        model = art,
                                        contentDescription = song.title,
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
                                    text = song.title,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    minLines = 2,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = song.artist,
                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 19.sp),
                                    color = Color(0xFFEADEE2),
                                    minLines = 2,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        HorizontalDivider(color = Color(0xFF3A2930))

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            BoxWithConstraints(Modifier.fillMaxWidth()) {
                                val density = LocalDensity.current
                                val noteConstraints = constraints.copy(minWidth = 0, minHeight = 0, maxHeight = Constraints.Infinity)
                                // Reserve the tallest note so full text stays readable on every page.
                                val noteHeight = remember(notes, noteStyle, noteMeasurer, noteConstraints, density) {
                                    val tallest = notes.maxOf { note ->
                                        noteMeasurer.measure(note, style = noteStyle, constraints = noteConstraints).size.height
                                    }
                                    with(density) { tallest.toDp() }
                                }
                                Text(
                                    text = notes[pageIndex],
                                    style = noteStyle,
                                    color = Color(0xFFF4ECEF),
                                    modifier = Modifier.heightIn(min = noteHeight),
                                )
                            }
                            Text(
                                text = mixtape.caption ?: stringResource(R.string.secret_mixtape_caption),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontStyle = FontStyle.Italic,
                                    lineHeight = 20.sp,
                                ),
                                color = Color(0xFFFFB7C5),
                            )
                        }
                    }
                }
            }

            if (unavailable || party.controlsLocked) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF34151D),
                    border = BorderStroke(1.dp, Color(0xFF8C3B48)),
                ) {
                    Text(
                        stringResource(
                            if (party.controlsLocked) R.string.secret_mixtape_host_locked
                            else R.string.secret_mixtape_unavailable,
                        ),
                        color = Color(0xFFFFD6DA),
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                        modifier = Modifier
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }

            AnimatedContent(
                targetState = secretKept,
                transitionSpec = {
                    if (reduceMotion) {
                        androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                    } else {
                        fadeIn(animationSpec = tween(200)) togetherWith fadeOut(animationSpec = tween(160))
                    }
                },
                label = "secretMixtapeFooter",
            ) { confirmed ->
                if (confirmed) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFF2B171E),
                        border = BorderStroke(1.dp, Color(0xFFFF8DA1)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 20.dp)
                                .semantics { liveRegion = LiveRegionMode.Assertive },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = Color(0xFFFF98AA),
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = stringResource(R.string.secret_mixtape_kept),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFFFFDDE4),
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                if (!loading && !closing && !ListenTogether.state.value.controlsLocked) {
                                    haptics.play(Haptic.Tick)
                                    loading = true
                                    unavailable = false
                                    val targetSong = selectedSong
                                    scope.launch {
                                        try {
                                            val resolved = prepareMixtapeTrack(targetSong, mixtape.metadata)
                                            if (!closing && state.targetValue != SheetValue.Hidden) {
                                                if (resolved != null && playTrack(resolved)) hide() else unavailable = true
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
                            enabled = !loading && !closing && !party.controlsLocked && !pagerState.isScrollInProgress,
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
                                stringResource(
                                    when {
                                        loading -> R.string.secret_mixtape_finding_track
                                        unavailable && !party.controlsLocked -> R.string.secret_mixtape_retry
                                        else -> R.string.secret_mixtape_play_song
                                    },
                                ),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                if (!closing && !loading) {
                                    haptics.play(Haptic.Slam)
                                    secretKept = true
                                }
                            },
                            enabled = !closing && !loading,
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
    }
}
