package moe.susil.sonora.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.text.format.Formatter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import moe.susil.sonora.R
import moe.susil.sonora.data.LocalGroups
import moe.susil.sonora.data.LocalMediaRepository
import moe.susil.sonora.data.OfflinePlaylists
import moe.susil.sonora.data.model.LibraryPage
import moe.susil.sonora.data.model.ShelfItem
import moe.susil.sonora.data.model.Song
import moe.susil.sonora.data.settings.AppSettings
import moe.susil.sonora.download.Downloads
import moe.susil.sonora.playback.AudioCache
import moe.susil.sonora.ui.components.ReorderLibraryPlaylists
import moe.susil.sonora.ui.icons.SonoraIcons
import moe.susil.sonora.ui.onboarding.OnboardingType
import moe.susil.sonora.ui.theme.rememberArtworkPalette
import org.jetbrains.compose.resources.painterResource
import org.json.JSONArray

internal class LibraryMemory(context: Context, private val profile: String?) {
    private val prefs = context.getSharedPreferences("library_dashboard", Context.MODE_PRIVATE)
    private fun read(key: String) = runCatching {
        val array = JSONArray(prefs.getString(key, "[]") ?: "[]")
        List(array.length()) { array.getString(it) }
    }.getOrDefault(emptyList())
    private fun write(key: String, ids: List<String>) {
        prefs.edit().putString(key, JSONArray(ids).toString()).apply()
    }
    var recent by mutableStateOf(if (profile == null) emptyList() else read("recent:$profile"))
        private set
    var order by mutableStateOf(read("shortcutOrder"))
        private set
    var filter: PlaylistFilterChip
        get() = if (profile == null) PlaylistFilterChip.ALL else PlaylistFilterChip.entries
            .firstOrNull { it.name == prefs.getString("filter:$profile", null) } ?: PlaylistFilterChip.ALL
        set(value) {
            if (profile != null) prefs.edit().putString("filter:$profile", value.name).apply()
        }
    fun open(id: String) {
        if (profile == null || id.isBlank() || id.startsWith("app:")) return
        recent = withRecentCollection(recent, id)
        write("recent:$profile", recent)
    }
    fun clear() {
        recent = emptyList()
        if (profile != null) prefs.edit().remove("recent:$profile").apply()
    }
    fun arrange(ids: List<String>) {
        order = ids + order.filterNot { it in ids }
        write("shortcutOrder", order)
    }
}

internal fun withRecentCollection(history: List<String>, id: String): List<String> =
    (listOf(id) + history.filterNot { it == id }).take(12)

private fun shortcutId(id: String?): String = when (id) {
    OfflinePlaylists.PREFIX + OfflinePlaylists.LIKED_ID, moe.susil.sonora.data.YtMusicRepository.LIKED_MUSIC -> "liked"
    else -> id.orEmpty()
}

private enum class LibraryPanel { SEARCH, SHORTCUTS, PINS, REORDER }
private data class DeviceSummary(val count: Int, val bytes: Long?)

private suspend fun downloadSummary(context: Context, uris: Collection<String>): DeviceSummary =
    withContext(Dispatchers.IO) {
        val unique = uris.toSet()
        var total = 0L
        for (raw in unique) {
            ensureActive()
            val uri = Uri.parse(raw)
            val bytes: Long? = runCatching {
                if (uri.scheme == "file") File(requireNotNull(uri.path)).takeIf { it.isFile }?.length()
                else context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use {
                    if (it.moveToFirst() && !it.isNull(0)) it.getLong(0) else null
                }
            }.getOrNull()
            if (bytes == null || bytes < 0) return@withContext DeviceSummary(unique.size, null)
            total += bytes
        }
        DeviceSummary(unique.size, total)
    }

@Composable
internal fun LibraryDashboard(
    memory: LibraryMemory,
    links: List<LibraryLink>,
    page: LibraryPage?,
    playlists: List<ShelfItem>,
    device: List<ShelfItem>,
    offlineSongs: List<Song>,
    hideRecents: Boolean,
    onOpen: (ShelfItem) -> Unit,
    onHold: (ShelfItem) -> Unit,
    onCreate: () -> Unit,
    onPlay: (List<Song>, Int) -> Unit,
) {
    val context = LocalContext.current
    val pins by AppSettings.pinnedPlaylists.collectAsStateWithLifecycle()
    val downloads by Downloads.saved.collectAsStateWithLifecycle()
    val cacheRevision by AudioCache.contentsChanged.collectAsStateWithLifecycle()
    val reduced by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val palette = MaterialTheme.colorScheme
    var panel by rememberSaveable(memory) { mutableStateOf<LibraryPanel?>(null) }
    var showSources by rememberSaveable { mutableStateOf(false) }
    val (sources, shortcuts) = links.partition {
        it.item.browseId == SPOTIFY_BROWSE_ID ||
            it.item.browseId == moe.susil.sonora.data.webdav.WebDavConfig.BROWSE_ID ||
            it.item.browseId == moe.susil.sonora.data.smb.SmbConfig.BROWSE_ID
    }
    val ordered = shortcuts.sortedBy { link ->
        memory.order.indexOf(shortcutId(link.item.browseId)).takeIf { it >= 0 } ?: Int.MAX_VALUE
    }
    val collections = remember(playlists, page, device) {
        (playlists + device + page?.shelves.orEmpty().flatMap { it.items })
            .filter { !it.browseId.isNullOrBlank() }.distinctBy { it.browseId }
    }
    val byId = remember(collections) { collections.associateBy { it.browseId } }
    val pinned = pins.mapNotNull { byId[it] }
    val recent = if (hideRecents) emptyList() else memory.recent.mapNotNull { byId[it] }.take(8)
    val artwork = remember(playlists) { playlists.asSequence().mapNotNull { it.thumbnailUrl }.distinct().take(4).toList() }
    var disk by remember(downloads) { mutableStateOf<DeviceSummary?>(null) }
    var cache by remember { mutableStateOf<DeviceSummary?>(null) }
    val showCache = shortcuts.any { it.item.browseId == CACHE_FOLDER_BROWSE_ID }
    LaunchedEffect(downloads) {
        delay(350)
        disk = downloadSummary(context, downloads.values)
    }
    LaunchedEffect(cacheRevision, showCache) {
        if (showCache) {
            delay(600)
            cache = try {
                val songs = AudioCache.cachedSongs()
                DeviceSummary(songs.size, songs.sumOf { it.bytes })
            } catch (e: CancellationException) { throw e } catch (_: Exception) { null }
        }
    }
    fun caption(summary: DeviceSummary?): String? = summary?.let {
        if (it.bytes == null) it.count.toString()
        else context.getString(R.string.hub_size, it.count, Formatter.formatShortFileSize(context, it.bytes))
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 8.dp, bottom = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.library), style = OnboardingType.display(32, 38), color = palette.onBackground)
                Text(stringResource(R.string.hub_tagline), style = OnboardingType.ui(14), color = palette.onSurfaceVariant)
            }
            IconButton(onClick = { panel = LibraryPanel.SEARCH }) {
                Icon(SonoraIcons.Search, stringResource(R.string.hub_search))
            }
            FilledTonalIconButton(onClick = onCreate) {
                Icon(SonoraIcons.Plus, stringResource(R.string.hub_create))
            }
        }
        HubHeading(R.string.hub_folders, R.string.hub_edit) { panel = LibraryPanel.SHORTCUTS }
        BoxWithConstraints {
            val columns = when {
                maxWidth < 270.dp -> 1
                maxWidth >= 640.dp -> 3
                else -> 2
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ordered.chunked(columns).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { link ->
                            val id = link.item.browseId
                            val (accent, detail) = when (id) {
                                PLAYLISTS_BROWSE_ID -> palette.primary to playlists.size.toString()
                                "local:downloads" -> Color(0xFF28996C) to caption(disk)
                                "local:all" -> Color(0xFF4285D4) to null
                                CACHE_FOLDER_BROWSE_ID -> Color(0xFFD99A34) to caption(cache)
                                else -> Color(0xFFE15280) to page?.takeIf { it.likedContinuation == null }?.likedSongs?.size?.toString()
                            }
                            Shortcut(link, accent, detail, if (id == PLAYLISTS_BROWSE_ID) artwork else emptyList(),
                                reduced, Modifier.weight(1f)) { onOpen(link.item) }
                        }
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        HubHeading(R.string.hub_pinned, R.string.hub_pin) { panel = LibraryPanel.PINS }
        if (pinned.isNotEmpty()) {
            CoverStrip(pinned, onOpen, onHold)
            if (pinned.size > 1) TextButton(onClick = { panel = LibraryPanel.REORDER }) {
                Text(stringResource(R.string.hub_order))
            }
        } else Text(stringResource(R.string.hub_empty_pins), style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceVariant)
        if (recent.isNotEmpty()) {
            HubHeading(R.string.hub_recent, R.string.hub_clear, memory::clear)
            CoverStrip(recent, onOpen, onHold)
        }
        if (sources.isNotEmpty()) {
            TextButton(onClick = { showSources = !showSources }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.hub_sources), Modifier.weight(1f))
                Text(if (showSources) "−" else "+")
            }
            AnimatedVisibility(showSources) {
                Column {
                    sources.forEach { link ->
                        Row(Modifier.fillMaxWidth().clickable { onOpen(link.item) }.heightIn(min = 52.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            val logo = link.logo
                            if (logo != null) Icon(painterResource(logo), null, Modifier.size(24.dp))
                            else Icon(link.icon, null)
                            Text(link.item.title, Modifier.padding(start = 12.dp))
                        }
                    }
                }
            }
        }
    }
    val visible = panel ?: return
    val close: () -> Unit = { panel = null }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = palette.background) {
            when (visible) {
                LibraryPanel.SEARCH -> SearchLibrary(collections, links, page, offlineSongs, showCache, onOpen, onPlay, close)
                LibraryPanel.PINS -> ManagePins(playlists, pins, close)
                LibraryPanel.SHORTCUTS, LibraryPanel.REORDER -> {
                    val editingPins = visible == LibraryPanel.REORDER
                    ReorderLibraryPlaylists(
                        title = stringResource(if (editingPins) R.string.hub_reorder_pins else R.string.hub_edit),
                        playlists = if (editingPins) pinned else ordered.map { it.item },
                        palette = rememberArtworkPalette(imageUrl = null),
                        contentPadding = PaddingValues(bottom = 32.dp),
                        onClose = close,
                        onSave = { ids ->
                            if (editingPins) AppSettings.setPinnedPlaylists(ids + pins.filterNot { it in ids })
                            else memory.arrange(ids.map(::shortcutId))
                            close()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun HubHeading(title: Int, action: Int, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(title), Modifier.weight(1f), style = OnboardingType.ui(18, FontWeight.Bold, 23))
        TextButton(onClick = onClick) { Text(stringResource(action), style = MaterialTheme.typography.labelMedium) }
    }
}

@Composable
private fun Cover(url: String?, modifier: Modifier) {
    val context = LocalContext.current
    val reduced by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val request = remember(url, context, reduced) {
        ImageRequest.Builder(context).data(url).crossfade(if (reduced) 0 else 200).build()
    }
    Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
        if (url.isNullOrBlank()) Icon(Icons.Rounded.LibraryMusic, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        else AsyncImage(request, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}

@Composable
private fun Shortcut(
    link: LibraryLink, accent: Color, detail: String?, artwork: List<String>, reduced: Boolean,
    modifier: Modifier, onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && !reduced) 0.97f else 1f, tween(120), label = "Shortcut press")
    val colors = MaterialTheme.colorScheme
    Column(
        modifier.graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(20.dp)).background(colors.surface)
            .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.23f), accent.copy(alpha = 0.06f))))
            .clickable(interactionSource = source, indication = ripple(), onClick = onClick)
            .heightIn(min = 116.dp).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().height(36.dp)) {
            Icon(link.icon, null, Modifier.size(25.dp), tint = colors.onSurface)
            Spacer(Modifier.weight(1f))
            if (artwork.size == 4) {
                Column(Modifier.size(36.dp).clip(RoundedCornerShape(8.dp))) {
                    artwork.chunked(2).forEach { pair -> Row { pair.forEach { Cover(it, Modifier.size(18.dp)) } } }
                }
            } else if (artwork.isNotEmpty()) Cover(artwork.first(), Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)))
        }
        Text(link.item.title, style = OnboardingType.ui(15, FontWeight.SemiBold, 19), color = colors.onSurface)
        detail?.let { Text(it, style = OnboardingType.ui(12, FontWeight.Medium, 16), color = colors.onSurfaceVariant) }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun CoverStrip(covers: List<ShelfItem>, onOpen: (ShelfItem) -> Unit, onHold: (ShelfItem) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(covers, key = { requireNotNull(it.browseId) }) { item ->
            Column(Modifier.width(112.dp).combinedClickable(onClick = { onOpen(item) }, onLongClick = { onHold(item) })) {
                Cover(item.thumbnailUrl, Modifier.size(112.dp).clip(RoundedCornerShape(16.dp)))
                Text(item.title, Modifier.padding(top = 6.dp), maxLines = 2, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

@Composable
private fun PanelTitle(title: Int, close: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(title), Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
        IconButton(onClick = close) { Icon(Icons.Rounded.Close, stringResource(R.string.hub_close)) }
    }
}

@Composable
private fun ManagePins(playlists: List<ShelfItem>, pins: List<String>, close: () -> Unit) {
    val eligible = remember(playlists) {
        playlists.filter { item ->
            val id = item.browseId
            !id.isNullOrBlank() && !id.startsWith(OfflinePlaylists.PREFIX) && !id.startsWith(LocalGroups.PREFIX)
        }.distinctBy { it.browseId }
    }
    var chosen by remember(pins) { mutableStateOf(pins) }
    val limit = AppSettings.MAX_PINNED_PLAYLISTS
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(20.dp)) {
        PanelTitle(R.string.hub_pin, close)
        Text(stringResource(R.string.hub_pin_count, chosen.size, limit))
        if (eligible.isEmpty()) Text(stringResource(R.string.hub_no_eligible), Modifier.padding(vertical = 20.dp))
        LazyColumn(Modifier.weight(1f)) {
            items(eligible, key = { requireNotNull(it.browseId) }) { item ->
                val id = requireNotNull(item.browseId)
                val checked = id in chosen
                val enabled = checked || chosen.size < limit
                Row(Modifier.fillMaxWidth().toggleable(value = checked, enabled = enabled,
                    role = androidx.compose.ui.semantics.Role.Checkbox,
                    onValueChange = { chosen = if (it) chosen + id else chosen - id })
                    .padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Cover(item.thumbnailUrl, Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)))
                    Text(item.title, Modifier.weight(1f).padding(horizontal = 12.dp))
                    Checkbox(checked, null, enabled = enabled)
                }
            }
        }
        Button(onClick = { AppSettings.setPinnedPlaylists(chosen); close() },
            enabled = chosen != pins, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.hub_save)) }
    }
}

private data class SearchTrack(val song: Song, val offline: Boolean, val text: String)

@Composable
private fun SearchLibrary(
    collections: List<ShelfItem>, links: List<LibraryLink>, page: LibraryPage?, offlineSongs: List<Song>,
    showCache: Boolean, onOpen: (ShelfItem) -> Unit, onPlay: (List<Song>, Int) -> Unit, close: () -> Unit,
) {
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var newest by rememberSaveable { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var incomplete by remember { mutableStateOf(false) }
    var tracks by remember { mutableStateOf(emptyList<SearchTrack>()) }
    val permission = LocalMediaRepository.hasStoragePermission(context)
    LaunchedEffect(page, offlineSongs, showCache, permission) {
        loading = true
        incomplete = false
        val result = withContext(Dispatchers.IO) {
            var failed = false
            suspend fun read(block: suspend () -> List<Song>): List<Song> = try {
                block()
            } catch (e: CancellationException) { throw e } catch (_: Exception) {
                failed = true
                emptyList()
            }
            val downloaded = read { Downloads.getDownloadedSongs(context) }
            val local = if (permission) read { LocalMediaRepository.getLocalMusic(context) } else emptyList()
            val cached = if (showCache) read { AudioCache.cachedSongs().filter { it.complete }.map { it.song } } else emptyList()
            val playable = downloaded + local + cached
            val offline = playable.mapTo(hashSetOf()) { it.videoId }
            val all = playable + offlineSongs + page?.likedSongs.orEmpty() + page?.librarySongs.orEmpty()
            all.distinctBy { it.videoId }.map { song ->
                SearchTrack(song, song.videoId in offline, foldFilterText("${song.title} ${song.artist} ${song.albumName.orEmpty()}"))
            } to failed
        }
        tracks = result.first
        incomplete = result.second
        loading = false
    }
    val allItems = remember(links, collections) {
        (links.map { it.item } + collections).distinctBy { it.browseId }.map {
            it to foldFilterText("${it.title} ${it.subtitle}")
        }
    }
    val words = remember(query) { foldFilterText(query).split(Regex("\\s+")).filter { it.isNotEmpty() } }
    val matches = remember(allItems, words) {
        allItems.filter { (_, text) -> words.all { it in text } }.map { it.first }
    }
    val songs = remember(tracks, words, newest) {
        val filtered = tracks.filter { track -> words.all { it in track.text } }
        if (newest) filtered.sortedByDescending { it.song.localDateAddedSeconds ?: Long.MIN_VALUE } else filtered
    }
    val list = androidx.compose.foundation.lazy.rememberLazyListState()
    LaunchedEffect(query, newest) { list.scrollToItem(0) }
    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(horizontal = 20.dp)) {
        PanelTitle(R.string.hub_search, close)
        OutlinedTextField(
            value = query, onValueChange = { query = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(stringResource(R.string.hub_hint)) },
            trailingIcon = {
                if (query.isNotEmpty()) IconButton(onClick = { query = "" }) {
                    Icon(Icons.Rounded.Close, stringResource(R.string.hub_clear_search))
                }
            },
        )
        FilterChip(selected = newest, onClick = { newest = !newest }, label = { Text(stringResource(R.string.hub_recent_sort)) })
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        LazyColumn(Modifier.weight(1f), state = list, contentPadding = PaddingValues(bottom = 32.dp)) {
            if (!permission) item { Text(stringResource(R.string.hub_access), style = MaterialTheme.typography.bodySmall) }
            if (incomplete) item { Text(stringResource(R.string.hub_scan_error)) }
            if (!loading && matches.isEmpty() && songs.isEmpty()) item { Text(stringResource(R.string.hub_empty)) }
            if (matches.isNotEmpty()) {
                item { Text(stringResource(R.string.hub_collections), Modifier.padding(vertical = 12.dp), style = MaterialTheme.typography.titleMedium) }
                items(matches, key = { "collection:${it.browseId}" }) { item ->
                    ResultRow(item.title, item.subtitle, item.thumbnailUrl) { close(); onOpen(item) }
                }
            }
            if (songs.isNotEmpty()) {
                item { Text(stringResource(R.string.hub_tracks), Modifier.padding(vertical = 12.dp), style = MaterialTheme.typography.titleMedium) }
                items(songs.size, key = { "track:${songs[it].song.videoId}" }) { index ->
                    val match = songs[index]
                    val artist = match.song.artist
                    val detail = if (match.offline) artist + " · " + stringResource(R.string.hub_available) else artist
                    ResultRow(match.song.title, detail, match.song.thumbnailUrl) {
                        close()
                        onPlay(songs.map { it.song }, index)
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultRow(title: String, subtitle: String, url: String?, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Cover(url, Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)))
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
            if (subtitle.isNotBlank()) Text(subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
