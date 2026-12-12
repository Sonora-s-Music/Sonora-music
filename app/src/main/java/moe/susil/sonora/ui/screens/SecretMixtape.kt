package moe.susil.sonora.ui.screens

import android.provider.Settings
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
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
import moe.susil.sonora.data.YtMusicRepository
import moe.susil.sonora.data.innertube.StreamResolver
import moe.susil.sonora.data.listentogether.ListenTogether
import moe.susil.sonora.data.model.CARD_ART_PX
import moe.susil.sonora.data.model.Song
import moe.susil.sonora.data.model.artworkAt
import moe.susil.sonora.data.settings.AppSettings
import moe.susil.sonora.data.sources.readBounded
import moe.susil.sonora.playback.PlayerState
import moe.susil.sonora.ui.haptics.Haptic
import moe.susil.sonora.ui.haptics.rememberHaptics
import moe.susil.sonora.ui.onboarding.OnboardingType
import moe.susil.sonora.ui.theme.rememberArtworkPalette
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
    dismissOnBack: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    ProvideSessionsColors {
        val colors = sessionsColors
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
            containerColor = colors.paper,
            contentColor = colors.ink,
            tonalElevation = 0.dp,
            properties = ModalBottomSheetProperties(shouldDismissOnBackPress = dismissOnBack),
            dragHandle = {
                BottomSheetDefaults.DragHandle(
                    width = 32.dp, height = 3.dp, color = colors.mutedRose.copy(alpha = 0.55f),
                )
            },
            content = content,
        )
    }
}

private val TrackNoteResources = mapOf(
    "_Z6wxp-WPjw" to R.string.sessions_note_munbe_vaa,
    "lkMHudxfO0M" to R.string.sessions_note_naan_un,
    "-nBQFsq9UjQ" to R.string.sessions_note_mudhal_mazhai,
)

private val PlayButtonFill = Brush.linearGradient(
    listOf(Color(0xFFA1324D), Color(0xFF962B45), Color(0xFF822039)),
)

@Composable
internal fun SecretMixtapeContent(
    player: PlayerState,
    active: Boolean,
    onBack: () -> Unit,
    onKeepSecret: () -> Unit,
    onTogglePlayback: (String) -> Boolean,
    onPlayTrack: suspend (Song) -> Boolean,
) {
    val scope = rememberCoroutineScope()
    val reduceMotion = rememberMixtapeReduceMotion()
    val haptics = rememberHaptics()
    val playTrack by rememberUpdatedState(onPlayTrack)
    val keepSecret by rememberUpdatedState(onKeepSecret)
    val colors = sessionsColors
    val mixtape by SecretMixtapeRepository.state.collectAsStateWithLifecycle()
    val party by ListenTogether.state.collectAsStateWithLifecycle()
    val entries = mixtape.entries.ifEmpty { DefaultMixtapeEntries }
    val pageKeys = remember(entries) {
        val occurrences = mutableMapOf<String, Int>()
        entries.map { entry ->
            val id = entry.song.videoId
            val occurrence = occurrences.getOrDefault(id, 0)
            occurrences[id] = occurrence + 1
            "${id}:$occurrence"
        }
    }
    val pagerState = rememberPagerState(pageCount = { entries.size })
    val page = pagerState.currentPage.coerceIn(entries.indices)
    val selectedEntry = entries[page]
    val song = resolveMixtapeSong(selectedEntry.song, mixtape.metadata)
    val artwork = song.artworkAt(CARD_ART_PX)
    val palette = rememberArtworkPalette(artwork)
    val atmosphere by animateColorAsState(
        targetValue = if (artwork == null) colors.wash else lerp(colors.wash, palette.accent, 0.12f),
        animationSpec = if (reduceMotion) snap() else tween(280),
        label = "Sleeve atmosphere",
    )
    val labelTint by animateColorAsState(
        targetValue = if (artwork == null) Color(0xFF962B45) else lerp(Color(0xFF962B45), palette.accent, 0.44f),
        animationSpec = if (reduceMotion) snap() else tween(280),
        label = "Record label",
    )

    var preparing by remember { mutableStateOf(false) }
    var unavailableId by remember { mutableStateOf<String?>(null) }
    var closing by remember { mutableStateOf(false) }
    var introVisible by rememberSaveable { mutableStateOf(true) }
    val closeProgress = remember { Animatable(0f) }
    val isCurrent = player.song?.videoId == song.videoId
    val playing = isCurrent && player.isPlaying
    val loading = preparing || (isCurrent && player.isLoading && player.error == null)
    val unavailable = unavailableId == song.videoId || (isCurrent && player.error != null)
    val canNavigate = active && !preparing && !closing
    val canPlay = active && !loading && !party.controlsLocked && !closing && !pagerState.isScrollInProgress

    LaunchedEffect(song.videoId) {
        unavailableId = null
    }

    LaunchedEffect(pagerState) {
        var previous = pagerState.settledPage
        snapshotFlow { pagerState.settledPage }.collect { settled ->
            if (settled != previous) {
                haptics.play(Haptic.Tick)
                introVisible = false
                previous = settled
            }
        }
    }

    Column(
        Modifier.fillMaxWidth()
            .sessionsAtmosphere(colors.paper) { atmosphere }
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, bottom = 20.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    stringResource(R.string.about_developer_profile_back),
                    tint = colors.rose,
                )
            }
            SessionsLabel(stringResource(R.string.sessions_private_collection))
        }
        Column(Modifier.semantics(mergeDescendants = true) { heading() }) {
            Text(stringResource(R.string.sessions_heading_first), style = sessionsDisplay(36, 39), color = colors.ink)
            Text(stringResource(R.string.sessions_heading_second), style = sessionsDisplay(36, 39, true), color = colors.rose)
        }
        Text(
            mixtape.subtitle?.takeUnless { it == stringResource(R.string.secret_mixtape_subtitle) }
                ?: stringResource(R.string.sessions_subtitle),
            style = OnboardingType.ui(14),
            color = colors.secondary,
            modifier = Modifier.padding(top = 5.dp, bottom = 14.dp),
        )
        SessionsLabel(
            stringResource(R.string.sessions_track_index, page + 1, entries.size),
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )

        HorizontalPager(
            state = pagerState,
            key = { pageKeys[it] },
            userScrollEnabled = canNavigate,
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        ) { index ->
            val entry = entries.getOrNull(index) ?: return@HorizontalPager
            val track = resolveMixtapeSong(entry.song, mixtape.metadata)
            val displayed = index == page
            AlbumSleeve(
                song = track,
                labelTint = if (displayed) labelTint else Color(0xFF962B45),
                spinning = displayed && playing && active && !closing && !reduceMotion,
                closeProgress = { closeProgress.value },
                modifier = Modifier.graphicsLayer {
                    if (!reduceMotion) {
                        val distance = kotlin.math.abs(pagerState.currentPage - index + pagerState.currentPageOffsetFraction)
                        alpha = 1f - distance.coerceIn(0f, 1f) * 0.42f
                    }
                },
            )
        }

        Crossfade(
            targetState = song.title to song.artist,
            animationSpec = if (reduceMotion) snap() else tween(260),
            label = "Track credits",
        ) { (title, artist) ->
            Column(Modifier.fillMaxWidth().padding(top = 9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    title, style = OnboardingType.ui(21, FontWeight.Bold), color = colors.ink,
                    textAlign = TextAlign.Center,
                )
                if (artist.isNotBlank()) {
                    Text(
                        artist, style = OnboardingType.ui(13, FontWeight.Medium, 19),
                        color = colors.secondary, textAlign = TextAlign.Center,
                    )
                }
            }
        }

        if (entries.size > 1) {
            TrackNavigation(
                page, entries.size, canNavigate && !pagerState.isScrollInProgress, reduceMotion,
            ) { target ->
                scope.launch {
                    if (reduceMotion) pagerState.scrollToPage(target)
                    else pagerState.animateScrollToPage(target, animationSpec = tween(290, easing = FastOutSlowInEasing))
                }
            }
        } else {
            Spacer(Modifier.height(10.dp))
        }

        SessionsRuledLabel(stringResource(R.string.sessions_between_us), centered = false)
        if (introVisible) {
            val legacyTitle = stringResource(R.string.secret_mixtape_title)
            mixtape.title?.takeUnless { it == legacyTitle }?.let { title ->
                Text(
                    title, style = OnboardingType.ui(13, FontWeight.SemiBold),
                    color = colors.ink, modifier = Modifier.padding(top = 6.dp),
                )
            }
            Text(
                mixtape.intro?.takeUnless { it == stringResource(R.string.secret_mixtape_intro) }
                    ?: stringResource(R.string.sessions_liner_intro),
                style = OnboardingType.ui(13, lineHeight = 19),
                color = colors.secondary,
                modifier = Modifier.padding(top = 6.dp),
            )
            val legacyCaption = stringResource(R.string.secret_mixtape_caption)
            mixtape.caption?.takeUnless { it == legacyCaption }?.let { caption ->
                Text(caption, style = OnboardingType.ui(12), color = colors.mutedRose)
            }
        }
        val note = selectedEntry.note ?: stringResource(
            TrackNoteResources[song.videoId] ?: R.string.sessions_note_fallback,
        )
        Crossfade(note, animationSpec = if (reduceMotion) snap() else tween(260), label = "Track liner note") {
            Text(
                it, style = sessionsDisplay(16, 23, italic = true), color = colors.rose,
                modifier = Modifier.padding(top = 5.dp, bottom = 12.dp),
            )
        }

        if (unavailable || party.controlsLocked) {
            Text(
                stringResource(
                    if (party.controlsLocked) R.string.secret_mixtape_host_locked
                    else R.string.secret_mixtape_unavailable,
                ),
                color = colors.secondary,
                style = OnboardingType.ui(13),
                modifier = Modifier.padding(bottom = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
            )
        }

        SessionPlaybackButton(
            enabled = canPlay,
            loading = loading,
            playing = playing,
            resumable = isCurrent && !unavailable,
            unavailable = unavailable,
            reduceMotion = reduceMotion,
        ) {
            if (!preparing && !closing && active && !ListenTogether.state.value.controlsLocked) {
                haptics.play(Haptic.Tap)
                unavailableId = null
                if (isCurrent && player.error == null && onTogglePlayback(song.videoId)) {
                    return@SessionPlaybackButton
                }
                preparing = true
                scope.launch {
                    try {
                        val resolved = prepareMixtapeTrack(song, mixtape.metadata)
                        if (resolved == null || !playTrack(resolved)) unavailableId = song.videoId
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        unavailableId = song.videoId
                    } finally {
                        preparing = false
                    }
                }
            }
        }
        TextButton(
            onClick = {
                if (!closing && !preparing && active) {
                    closing = true
                    scope.launch {
                        if (!reduceMotion) closeProgress.animateTo(1f, tween(430, easing = LinearEasing))
                        keepSecret()
                    }
                }
            },
            enabled = active && !closing && !preparing,
            colors = ButtonDefaults.textButtonColors(contentColor = colors.rose),
            modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.secret_mixtape_keep), style = OnboardingType.ui(14, FontWeight.Medium))
        }
    }
}

@Composable
private fun TrackNavigation(
    page: Int,
    count: Int,
    enabled: Boolean,
    reduceMotion: Boolean,
    onSelect: (Int) -> Unit,
) {
    val colors = sessionsColors
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { onSelect(page - 1) }, enabled = enabled && page > 0, modifier = Modifier.size(48.dp)) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                stringResource(R.string.secret_mixtape_previous_track),
                tint = if (page > 0) colors.rose else colors.mutedRose.copy(alpha = 0.45f),
            )
        }
        Row(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Keep the pagination legible for remotely configured collections of any length.
            val visible = minOf(7, count)
            val start = (page - visible / 2).coerceIn(0, count - visible)
            repeat(visible) { slot ->
                val selected = start + slot == page
                val width by animateDpAsState(
                    if (selected) 16.dp else 5.dp,
                    animationSpec = if (reduceMotion) snap() else tween(260),
                    label = "Page indicator",
                )
                Box(Modifier.size(width, 5.dp).background(
                    if (selected) colors.rose else colors.mutedRose.copy(alpha = 0.40f), CircleShape,
                ))
            }
        }
        IconButton(onClick = { onSelect(page + 1) }, enabled = enabled && page < count - 1, modifier = Modifier.size(48.dp)) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                stringResource(R.string.secret_mixtape_next_track),
                tint = if (page < count - 1) colors.rose else colors.mutedRose.copy(alpha = 0.45f),
            )
        }
    }
}

@Composable
private fun SessionPlaybackButton(
    enabled: Boolean,
    loading: Boolean,
    playing: Boolean,
    resumable: Boolean,
    unavailable: Boolean,
    reduceMotion: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(17.dp)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        if (pressed && !reduceMotion) 0.98f else 1f, tween(110), label = "Playback button press",
    )
    val buttonText = Color(0xFFF8F3E9)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 54.dp)
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .clip(shape)
            .then(if (enabled) Modifier.background(PlayButtonFill) else Modifier.background(sessionsColors.panel))
            .clickable(interactionSource = interaction, indication = ripple(), enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val foreground = if (enabled) buttonText else sessionsColors.secondary
        if (loading) {
            CircularProgressIndicator(Modifier.size(16.dp), color = foreground, strokeWidth = 2.dp)
        } else {
            Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, Modifier.size(20.dp), tint = foreground)
        }
        Text(
            stringResource(
                when {
                    loading -> R.string.sessions_loading_track
                    unavailable -> R.string.secret_mixtape_retry
                    playing -> R.string.sessions_pause_track
                    resumable -> R.string.sessions_resume_track
                    else -> R.string.sessions_play_track
                },
            ),
            style = OnboardingType.ui(15, FontWeight.SemiBold),
            color = foreground,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

