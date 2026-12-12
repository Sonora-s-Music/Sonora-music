package moe.susil.sonora.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.IdentityHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.susil.sonora.R
import moe.susil.sonora.data.model.*
import moe.susil.sonora.data.spotify.LocalPlaylistStore
import moe.susil.sonora.download.Downloads
import moe.susil.sonora.ui.theme.ArtworkPalette
import org.json.JSONArray
import org.json.JSONObject

class ReleaseActions(
    val liked: (Song) -> Boolean,
    val toggle: () -> Unit,
    val retry: () -> Unit,
    val refresh: ((Boolean) -> Unit) -> Unit,
    val poster: () -> Unit,
    val enqueue: (List<Song>) -> Unit,
    val download: (List<Song>, Boolean) -> Unit,
    val add: (List<Song>) -> Unit,
    val canRemove: Boolean,
    val remove: (List<Song>, Set<Int>, (Boolean) -> Unit) -> Unit,
)

internal enum class ReleaseFilter(val label: Int) {
    ALL(R.string.release_all), DOWNLOADED(R.string.downloaded), CACHED(R.string.cached_songs),
    LIKED(R.string.release_liked), DUPLICATES(R.string.release_duplicates), UNAVAILABLE(R.string.release_unavailable),
}

internal enum class ExtraOrder(val label: Int) {
    NORMAL(R.string.release_normal), ARTIST(R.string.release_artist), LENGTH(R.string.release_length),
    NEWEST(R.string.release_newest), OLDEST(R.string.release_oldest),
}

internal fun List<Song>.extraOrder(order: ExtraOrder): List<Song> = when (order) {
    ExtraOrder.NORMAL -> this
    ExtraOrder.ARTIST -> sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.artist })
    ExtraOrder.LENGTH -> sortedByDescending { it.durationMillis() }
    ExtraOrder.NEWEST -> sortedByDescending { it.localDateAddedSeconds ?: Long.MIN_VALUE }
    ExtraOrder.OLDEST -> sortedBy { it.localDateAddedSeconds ?: Long.MAX_VALUE }
}

// Sorting keeps references. Two entries may share both a video ID and every metadata field.
internal fun releasePositions(raw: List<Song>, sorted: List<Song>): List<Int> {
    val positions = IdentityHashMap<Song, ArrayDeque<Int>>()
    raw.forEachIndexed { i, song -> positions.getOrPut(song) { ArrayDeque() }.addLast(i) }
    return sorted.map { positions[it]?.removeFirstOrNull() ?: -1 }
}

internal fun releaseDuplicates(songs: List<Song>): Set<String> =
    songs.filterNot { it.isUnresolvedSpotify }.groupingBy { it.localUri ?: it.videoId }
        .eachCount().filterValues { it > 1 }.keys

internal class ReleaseSelection {
    var active by mutableStateOf(false)
    var chosen by mutableStateOf(emptySet<Int>())
    var saving by mutableStateOf(false)
    fun toggle(index: Int) {
        if (saving || index < 0) return
        chosen = if (index in chosen) chosen - index else chosen + index
    }
    fun clear() {
        if (saving) return
        active = false
        chosen = emptySet()
    }
}

@Composable
internal fun ReleaseControls(
    page: DetailPage, raw: List<Song>, positions: List<Int>, queue: List<Song>,
    selection: ReleaseSelection, actions: ReleaseActions, palette: ArtworkPalette,
    filter: ReleaseFilter, order: ExtraOrder, downloaded: Int, duplicates: Int,
    onFilter: (ReleaseFilter) -> Unit, onOrder: (ExtraOrder) -> Unit,
    reset: () -> Unit, onRemove: (Set<Int>) -> Unit, onCover: (String?) -> Unit,
) {
    var sortMenu by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    val playlist = page.type == BrowseType.PLAYLIST
    val selected = positions.filter { it in selection.chosen }
    val chosen = selected.mapNotNull(raw::getOrNull)
    val playable = chosen.filterNot { it.isUnresolvedSpotify }
    val active by Downloads.active.collectAsStateWithLifecycle()
    val downloading = raw.any { it.videoId in active }
    val online = queue.filter { it.localUri == null && !it.isUnresolvedSpotify }
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Text(
            stringResource(R.string.release_stats, queue.size, raw.size, downloaded, duplicates),
            Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            color = palette.onBackgroundVariant, style = MaterialTheme.typography.bodySmall,
        )
        if (selection.active) {
            ReleaseStrip {
                TextButton(onClick = selection::clear, enabled = !selection.saving) { Text(stringResource(R.string.cancel)) }
                TextButton(onClick = { selection.chosen = positions.filter { it >= 0 }.toSet() }, enabled = !selection.saving) {
                    Text(stringResource(R.string.select_all))
                }
                Text(stringResource(R.string.release_selected, chosen.size), color = palette.onBackground)
                Button(onClick = { actions.enqueue(playable); selection.clear() }, enabled = playable.isNotEmpty() && !selection.saving) {
                    Text(stringResource(R.string.release_queue))
                }
                if (playable.isNotEmpty() && (playable.all { it.localUri == null } || playable.all { it.localUri != null })) {
                    Button(onClick = { actions.add(playable); selection.clear() }, enabled = !selection.saving) {
                        Text(stringResource(R.string.add_to_playlist))
                    }
                }
                val remote = playable.filter { it.localUri == null }
                if (remote.isNotEmpty()) Button(onClick = { actions.download(remote, false); selection.clear() }, enabled = !selection.saving) {
                    Text(stringResource(R.string.download))
                }
                if (playlist && actions.canRemove) Button(
                    onClick = { confirm = true },
                    enabled = chosen.isNotEmpty() && !selection.saving &&
                        (page.browseId.startsWith("local:") || chosen.all { it.setVideoId != null }),
                ) { Text(stringResource(R.string.remove)) }
            }
        } else {
            ReleaseStrip {
                Button(onClick = { selection.active = true }, enabled = queue.isNotEmpty()) { Text(stringResource(R.string.release_select)) }
                Box {
                    FilledTonalButton(onClick = { sortMenu = true }) { Text(stringResource(order.label)) }
                    DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                        ExtraOrder.entries.forEach { option ->
                            if (option !in listOf(ExtraOrder.NEWEST, ExtraOrder.OLDEST) || raw.any { it.localDateAddedSeconds != null }) {
                                DropdownMenuItem(text = { Text(stringResource(option.label)) },
                                    onClick = { sortMenu = false; onOrder(option) })
                            }
                        }
                    }
                }
                if (online.isNotEmpty()) FilledTonalButton(
                    onClick = { actions.download(online, online.size == raw.size && page.continuation == null) },
                    enabled = !downloading && online.any { it.videoId !in Downloads.saved.value },
                ) {
                    if (downloading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text(stringResource(R.string.download))
                }
                if (playlist) {
                    FilledTonalButton(onClick = actions.poster) { Text(stringResource(R.string.release_poster)) }
                    ReleaseFiles(page, raw, onCover)
                }
            }
            ReleaseStrip {
                ReleaseFilter.entries.forEach { option ->
                    FilterChip(selected = option == filter, onClick = { onFilter(option) },
                        label = { Text(stringResource(option.label)) },
                        colors = FilterChipDefaults.filterChipColors(labelColor = palette.onBackground))
                }
            }
            if (queue.size != raw.size || filter != ReleaseFilter.ALL) {
                TextButton(onClick = reset, modifier = Modifier.padding(horizontal = 12.dp)) {
                    Text(stringResource(R.string.release_reset), color = palette.onBackground)
                }
            }
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text(stringResource(R.string.release_confirm, chosen.size)) },
        text = { Text(stringResource(R.string.release_remove_note)) },
        confirmButton = {
            TextButton(onClick = {
                confirm = false
                onRemove(selected.toSet())
            }) { Text(stringResource(R.string.remove)) }
        },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun ReleaseStrip(body: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
        content = body)
}

private val portableId = Regex("[a-zA-Z0-9_-]{11}")

@Composable
private fun ReleaseFiles(page: DetailPage, songs: List<Song>, onCover: (String?) -> Unit) {
    val context = LocalContext.current
    val resolver = context.contentResolver
    val scope = rememberCoroutineScope()
    var menu by remember { mutableStateOf(false) }
    fun notice(res: Int) = Toast.makeText(context, res, Toast.LENGTH_SHORT).show()
    val cover = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) try {
            resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            onCover(uri.toString())
        } catch (_: Exception) { notice(R.string.release_failed) }
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val tracks = JSONArray()
                    songs.forEach { song ->
                        tracks.put(JSONObject().put("videoId", song.videoId).put("title", song.title).put("artist", song.artist))
                    }
                    val body = JSONObject().put("title", page.title).put("tracks", tracks).toString()
                    require(body.toByteArray().size <= 2_000_000)
                    requireNotNull(resolver.openOutputStream(uri, "wt")).bufferedWriter().use { it.write(body) }
                }
                notice(R.string.release_exported)
            } catch (e: CancellationException) { throw e } catch (_: Exception) { notice(R.string.release_failed) }
        }
    }
    val importFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            try {
                val (title, tracks) = withContext(Dispatchers.IO) {
                    val bytes = requireNotNull(resolver.openInputStream(uri)).use { input ->
                        val buffer = ByteArray(2_000_001)
                        var n = 0
                        while (n < buffer.size) {
                            val count = input.read(buffer, n, buffer.size - n)
                            if (count <= 0) break
                            n += count
                        }
                        require(n < buffer.size)
                        buffer.decodeToString(0, n)
                    }
                    val json = JSONObject(bytes)
                    val array = json.getJSONArray("tracks")
                    require(array.length() in 1..5000)
                    val name = json.getString("title").trim().take(150)
                    require(name.isNotBlank())
                    name to List(array.length()) { i ->
                        val entry = array.getJSONObject(i)
                        val id = entry.getString("videoId")
                        require(portableId.matches(id))
                        Song(id, entry.optString("title").take(300).ifBlank { id },
                            entry.optString("artist").take(300), "https://i.ytimg.com/vi/$id/hqdefault.jpg")
                    }
                }
                LocalPlaylistStore.savePlaylist(title, tracks)
                notice(R.string.release_imported)
            } catch (e: CancellationException) { throw e } catch (_: Exception) { notice(R.string.release_invalid) }
        }
    }
    Box {
        FilledTonalButton(onClick = { menu = true }) { Text(stringResource(R.string.release_tools)) }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(text = { Text(stringResource(R.string.release_cover)) },
                onClick = { menu = false; cover.launch(arrayOf("image/*")) })
            DropdownMenuItem(text = { Text(stringResource(R.string.release_restore)) },
                onClick = { menu = false; onCover(null) })
            DropdownMenuItem(text = { Text(stringResource(R.string.release_export)) },
                enabled = page.continuation == null && songs.size in 1..5000 &&
                    songs.all { portableId.matches(it.videoId) && !it.isUnresolvedSpotify },
                onClick = { menu = false; export.launch("Sonora-playlist.json") })
            DropdownMenuItem(text = { Text(stringResource(R.string.release_import)) },
                onClick = { menu = false; importFile.launch(arrayOf("application/json", "text/plain")) })
        }
    }
}
