package moe.susil.sonora.ui.screens

import moe.susil.sonora.data.model.inPlaylistOrder

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.Normalizer
import java.util.Locale
import moe.susil.sonora.data.YtMusicRepository
import moe.susil.sonora.data.model.BrowseItem
import moe.susil.sonora.data.model.BrowseType
import moe.susil.sonora.data.model.HomeShelf
import moe.susil.sonora.data.model.LibraryPage
import moe.susil.sonora.data.model.ShelfItem
import moe.susil.sonora.data.model.UiState
import moe.susil.sonora.data.settings.LibrarySort
import moe.susil.sonora.data.settings.LibraryViewType
import moe.susil.sonora.sharedui.resources.*
import moe.susil.sonora.ui.AppUi
import moe.susil.sonora.ui.components.LIBRARY_GRID_SPACING
import moe.susil.sonora.ui.components.MessageState
import moe.susil.sonora.ui.components.PAGE_GUTTER
import moe.susil.sonora.ui.components.PullToRefresh
import moe.susil.sonora.ui.components.SHELF_CARD_WIDTH
import moe.susil.sonora.ui.components.ShelfRow
import moe.susil.sonora.ui.components.libraryGrid
import moe.susil.sonora.ui.components.librarySkeleton
import moe.susil.sonora.ui.icons.SonoraIcons
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The signed-in library: the saved collections, as shelves of cards.
 *
 * Deliberately only the collections. This page used to end with two runs of
 * track rows — "Liked Music" and "Songs" — which are two overlapping answers
 * to the same question and read as one list that couldn't make up its mind: a
 * track that stopped being liked didn't leave the page, it moved down it, into
 * a section most people had taken for more of the same. Liked Music is a
 * playlist, and it is reached the way every other playlist here is, by opening
 * its card.
 *
 * The liked list is still fetched — it is what the rest of the app reads a
 * track's rating off (see MainViewModel's `likeStatuses`); it just isn't a
 * second place to browse it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    signedIn: Boolean,
    state: UiState<LibraryPage>,
    listState: LazyListState,
    onShelfItemClick: (ShelfItem) -> Unit,
    onShelfItemLongPress: (ShelfItem) -> Unit,
    onNewPlaylist: () -> Unit,
    onImportSpotifyPlaylist: (() -> Unit)? = null,
    /**
     * A shelf's "Show all" — every shelf's row here stops at five cards (see
     * [LibraryGridShelf]), so this is the only way to reach whatever didn't
     * fit.
     */
    onShowAll: (HomeShelf) -> Unit,
    /**
     * The way in to Replay at the head of the page — the row of Replay cards,
     * their placeholders while the history is read, or nothing at all.
     */
    replay: @Composable () -> Unit,
    onSignIn: () -> Unit,
    onRetry: () -> Unit,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    pullState: PullToRefreshState,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
    /**
     * The device's folders — downloads, local files, the remote libraries this
     * build supports — drawn as a list under the Replay cards. Built by the
     * app, since which of those exist is the platform's business.
     */
    links: List<LibraryLink>,
    /**
     * The "On device" shelf under that list: the releases kept on this device
     * whole. Left off the page entirely while there are none.
     */
    deviceItems: List<ShelfItem>,
    /** The big "Library" heading; the desktop's pages carry none. */
    showTitle: Boolean = true,
    customPlaylistIds: List<String>? = null,
    dashboard: (@Composable (List<LibraryLink>) -> Unit)? = null,
) {
    val pinnedPlaylists by AppUi.host.pinnedPlaylists.collectAsStateWithLifecycle()
    val onDevice = stringResource(Res.string.on_device)
    val shelves = (state as? UiState.Success)?.data?.shelves.orEmpty()
    val shelfKeys = remember(shelves) {
        val occurrences = HashMap<String, Int>()
        shelves.map { shelf ->
            val occurrence = occurrences.getOrDefault(shelf.title, 0)
            occurrences[shelf.title] = occurrence + 1
            "library-shelf:$occurrence:${shelf.title}"
        }
    }
    PullToRefresh(
        refreshing = refreshing,
        onRefresh = onRefresh,
        state = pullState,
        modifier = modifier,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
        ) {
            if (dashboard != null) {
                item(key = "library-dashboard") { dashboard(links) }
            }
            if (showTitle && dashboard == null) {
                item {
                    Text(
                        text = stringResource(Res.string.library),
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = PAGE_GUTTER, vertical = 8.dp),
                    )
                }
            }
            if (dashboard == null && links.isNotEmpty()) {
                item(key = "links") { LibraryLinkList(links = links, onClick = onShelfItemClick) }
            }
            if (deviceItems.isNotEmpty()) {
                item(key = "library-on-device") {
                    val onDeviceShelf = HomeShelf(title = onDevice, items = deviceItems)
                    LibraryGridShelf(
                        shelf = onDeviceShelf,
                        onItemClick = onShelfItemClick,
                        onItemLongPress = onShelfItemLongPress,
                        onShowAll = { onShowAll(onDeviceShelf) },
                    )
                }
            }
            item(key = "replay") { replay() }
            if (!signedIn) {
                item(key = "sign_in_prompt") {
                    MessageState(
                        message = stringResource(Res.string.library_sign_in_description),
                        actionLabel = stringResource(Res.string.sign_in),
                        onAction = onSignIn,
                    )
                }
                return@LazyColumn
            }
            when (state) {
                is UiState.Loading -> librarySkeleton()
                is UiState.Error -> item {
                    MessageState(state.message, actionLabel = stringResource(Res.string.retry), onAction = onRetry)
                }
                is UiState.Success -> {
                    // A fresh account has no Playlists shelf at all, and that
                    // is exactly the account most in need of the button that
                    // makes one — so the row is drawn either way, empty but
                    // for the tile that creates the first playlist.
                    if (shelves.none { it.title == PLAYLISTS }) {
                        item(key = "library-empty-playlists") {
                            val emptyPlaylists = HomeShelf(PLAYLISTS, emptyList())
                            PlaylistShelf(
                                shelf = emptyPlaylists,
                                onItemClick = onShelfItemClick,
                                onItemLongPress = onShelfItemLongPress,
                                onNewPlaylist = onNewPlaylist,
                                onImportSpotifyPlaylist = onImportSpotifyPlaylist,
                                onShowAll = { onShowAll(emptyPlaylists) },
                            )
                        }
                    }
                    shelves.forEachIndexed { index, shelf ->
                        item(key = shelfKeys[index]) {
                            if (shelf.title == PLAYLISTS) {
                                val displayed = remember(shelf, pinnedPlaylists, customPlaylistIds) {
                                    if (customPlaylistIds == null) shelf.pinnedFirst(pinnedPlaylists)
                                    else shelf.copy(items = shelf.items.inPlaylistOrder(customPlaylistIds))
                                }
                                PlaylistShelf(
                                    shelf = displayed,
                                    onItemClick = onShelfItemClick,
                                    onItemLongPress = onShelfItemLongPress,
                                    onNewPlaylist = onNewPlaylist,
                                    onImportSpotifyPlaylist = onImportSpotifyPlaylist,
                                    onShowAll = { onShowAll(displayed) },
                                    pinnedPlaylists = pinnedPlaylists,
                                )
                            } else {
                                LibraryGridShelf(
                                    shelf = shelf,
                                    onItemClick = onShelfItemClick,
                                    onItemLongPress = onShelfItemLongPress,
                                    onShowAll = { onShowAll(shelf) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** One of the Library's folder rows: the page [item] opens, behind [icon]. */
/** [logo], when set, is drawn in place of [icon] — a service's own mark. */
data class LibraryLink(val item: ShelfItem, val icon: ImageVector, val logo: DrawableResource? = null)

/**
 * The folders as a plain list — icon, name, chevron, hairlines between — the
 * way a music app's library has always opened, rather than as cards that all
 * look alike because none of them has artwork.
 */
@Composable
private fun LibraryLinkList(links: List<LibraryLink>, onClick: (ShelfItem) -> Unit) {
    Column(Modifier.padding(top = 4.dp, bottom = 22.dp)) {
        links.forEachIndexed { index, link ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .clickable { onClick(link.item) }
                    .padding(horizontal = PAGE_GUTTER),
            ) {
                if (link.logo != null) {
                    // A mark, not a glyph: white on dark, black on light, with
                    // its cut-outs left clear.
                    Icon(
                        painter = painterResource(link.logo),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(LINK_ICON_SIZE),
                    )
                } else {
                    Icon(
                        imageVector = link.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(LINK_ICON_SIZE),
                    )
                }
                Spacer(Modifier.width(LINK_ICON_GAP))
                Text(
                    text = link.item.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = SonoraIcons.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .6f),
                    modifier = Modifier.size(20.dp),
                )
            }
            if (index < links.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = PAGE_GUTTER + LINK_ICON_SIZE + LINK_ICON_GAP),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
        }
    }
}

private val LINK_ICON_SIZE = 24.dp
private val LINK_ICON_GAP = 16.dp

/**
 * The one shelf on this page that can be written to: it leads with the tile
 * that creates a playlist, and holding a card gets rename and delete on top of
 * the queue actions every other shelf's menu offers.
 */
@Composable
private fun PlaylistShelf(
    shelf: HomeShelf,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: (ShelfItem) -> Unit,
    onNewPlaylist: () -> Unit,
    onImportSpotifyPlaylist: (() -> Unit)? = null,
    onShowAll: () -> Unit,
    pinnedPlaylists: List<String> = emptyList(),
) {
    val hasPlaylists = shelf.items.isNotEmpty()
    val creationCards: @Composable () -> Unit = {
        Row(horizontalArrangement = Arrangement.spacedBy(LIBRARY_GRID_SPACING)) {
            NewShelfCard(
                icon = SonoraIcons.Plus,
                label = stringResource(Res.string.new_playlist),
                subtitle = stringResource(Res.string.saved_to_youtube_music),
                onClick = onNewPlaylist,
            )
            if (onImportSpotifyPlaylist != null) {
                NewShelfCard(
                    icon = SonoraIcons.Download,
                    label = stringResource(Res.string.import_spotify),
                    subtitle = stringResource(Res.string.import_spotify_subtitle),
                    onClick = onImportSpotifyPlaylist,
                    logo = Res.drawable.spotify_logo,
                )
            }
        }
    }

    if (hasPlaylists) {
        Column(Modifier.padding(bottom = 26.dp)) {
            SectionHeader(
                title = shelf.title,
                subtitle = shelf.subtitle,
                onShowAll = onShowAll.takeIf { shelf.items.size > LIBRARY_ROW_MAX_ITEMS },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = PAGE_GUTTER)
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlaylistActionPill(
                    label = stringResource(Res.string.new_playlist),
                    icon = SonoraIcons.Plus,
                    onClick = onNewPlaylist,
                )
                if (onImportSpotifyPlaylist != null) {
                    PlaylistActionPill(
                        label = stringResource(Res.string.import_spotify),
                        logo = Res.drawable.spotify_logo,
                        onClick = onImportSpotifyPlaylist,
                    )
                }
            }
            val visibleItems = shelf.items.take(LIBRARY_ROW_MAX_ITEMS)
            val cardKeys = remember(visibleItems) { shelfCardKeys(visibleItems) }
            ShelfRow(
                contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
                horizontalArrangement = Arrangement.spacedBy(LIBRARY_GRID_SPACING),
                flingBehavior = ScrollableDefaults.flingBehavior(),
            ) {
                items(visibleItems.size, key = { cardKeys[it] }) { index ->
                    val item = visibleItems[index]
                    ShelfCard(
                        item = item,
                        onClick = { onItemClick(item) },
                        onLongPress = { onItemLongPress(item) },
                        isPinned = item.browseId != null && item.browseId in pinnedPlaylists,
                    )
                }
            }
        }
    } else {
        LibraryGridShelf(
            shelf = shelf,
            onItemClick = onItemClick,
            onItemLongPress = onItemLongPress,
            onShowAll = onShowAll,
            pinnedPlaylists = pinnedPlaylists,
            leadingCard = creationCards,
        )
    }
}

@Composable
private fun PlaylistActionPill(
    label: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    logo: DrawableResource? = null,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            when {
                logo != null -> Icon(
                    painter = painterResource(logo),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(15.dp),
                )
                icon != null -> Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
            )
        }
    }
}

/** A Library shelf's preview row never swipes past this many cards. */
private const val LIBRARY_ROW_MAX_ITEMS = 5

/**
 * A Library shelf: a sideways-scrolling row of [SHELF_CARD_WIDTH] cards, the
 * same as every other shelf, but stopped at [LIBRARY_ROW_MAX_ITEMS] rather
 * than left to run the shelf's whole length — with a "Show all" beside the
 * title whenever there's more than that, opening the rest as a
 * vertically-scrolling grid instead. See [LibraryGridPage].
 *
 * [leadingCard], if given, occupies the first slot and counts against that
 * cap — see [PlaylistShelf].
 */
@Composable
internal fun LibraryGridShelf(
    shelf: HomeShelf,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: (ShelfItem) -> Unit,
    onShowAll: () -> Unit,
    leadingCard: (@Composable () -> Unit)? = null,
    trailingCard: (@Composable () -> Unit)? = null,
    pinnedPlaylists: List<String> = emptyList(),
) {
    val extraCount = (if (leadingCard != null) 1 else 0) + (if (trailingCard != null) 1 else 0)
    val visibleItems = shelf.items.take((LIBRARY_ROW_MAX_ITEMS - extraCount).coerceAtLeast(0))
    val cardKeys = remember(visibleItems) { shelfCardKeys(visibleItems) }
    Column(Modifier.padding(bottom = 26.dp)) {
        SectionHeader(
            title = shelf.title,
            subtitle = shelf.subtitle,
            onShowAll = onShowAll.takeIf { shelf.items.size + extraCount > LIBRARY_ROW_MAX_ITEMS },
        )
        ShelfRow(
            contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
            horizontalArrangement = Arrangement.spacedBy(LIBRARY_GRID_SPACING),
            flingBehavior = ScrollableDefaults.flingBehavior(),
        ) {
            leadingCard?.let { card -> item(key = "leading") { card() } }
            items(visibleItems.size, key = { cardKeys[it] }) { index ->
                val item = visibleItems[index]
                ShelfCard(
                    item = item,
                    onClick = { onItemClick(item) },
                    onLongPress = { onItemLongPress(item) },
                    isPinned = item.browseId != null && item.browseId in pinnedPlaylists,
                )
            }
            trailingCard?.let { card -> item(key = "trailing") { card() } }
        }
    }
}

/**
 * One key per card in a shelf row, unique however the cards repeat. A lazy row
 * throws on a key it has seen twice, and two cards can share a browse id (a
 * shelf that lists one twice) or, with none, a title. Prefixed so no card's
 * key can be the row's "leading" or "trailing" card's.
 */
internal fun shelfCardKeys(items: List<ShelfItem>): List<String> {
    val seen = HashMap<String, Int>()
    return items.map { item ->
        val base = "card:" + (item.browseId ?: item.videoId ?: item.title)
        val count = (seen[base] ?: 0) + 1
        seen[base] = count
        if (count == 1) base else "$base#$count"
    }
}

enum class PlaylistFilterChip {
    ALL, PINNED, DOWNLOADED, ON_DEVICE;

    fun available(hasPinned: Boolean, hasDownloaded: Boolean, hasOnDevice: Boolean): Boolean = when (this) {
        ALL -> true
        PINNED -> hasPinned
        DOWNLOADED -> hasDownloaded
        ON_DEVICE -> hasOnDevice
    }
}

/**
 * Everything a Library shelf's "Show all" opens onto. Playlists can switch
 * between the shelf's cards and compact rows, filter by name, and narrow down
 * to pinned, downloaded or on-device collections.
 */
@Composable
fun LibraryGridPage(
    shelf: HomeShelf,
    gridState: LazyGridState,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: (ShelfItem) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    onNewPlaylist: (() -> Unit)? = null,
    onImportSpotifyPlaylist: (() -> Unit)? = null,
    downloadedIds: Set<String> = emptySet(),
    viewType: LibraryViewType = LibraryViewType.GRID,
    initialChip: PlaylistFilterChip = PlaylistFilterChip.ALL,
    onChipChange: (PlaylistFilterChip) -> Unit = {},
    customPlaylistIds: List<String>? = null,
) {
    // Re-read live rather than trusting [shelf] to already be sorted: this page
    // is opened from a snapshot (see `AppRoute.LibraryShowAll`), and a
    // pin toggled from this page's own long-press menu must move the card
    // immediately rather than waiting for the row underneath to be revisited.
    val pinnedPlaylists by AppUi.host.pinnedPlaylists.collectAsStateWithLifecycle()
    val librarySort by AppUi.host.librarySort.collectAsStateWithLifecycle()
    val isPlaylistsPage = onNewPlaylist != null
    var query by rememberSaveable(shelf.title) { mutableStateOf("") }
    var requested by rememberSaveable(shelf.title, initialChip) { mutableStateOf(initialChip) }

    val hasPinned = remember(shelf.items, pinnedPlaylists) {
        shelf.items.any { it.browseId != null && it.browseId in pinnedPlaylists }
    }
    val hasDownloaded = remember(shelf.items, downloadedIds) {
        shelf.items.any { it.browseId != null && it.browseId in downloadedIds }
    }
    val hasOnDevice = remember(shelf.items) {
        shelf.items.any { it.browseId?.startsWith("local:") == true }
    }

    val available = requested.available(hasPinned, hasDownloaded, hasOnDevice)
    val activeFilter = if (isPlaylistsPage && available) requested else PlaylistFilterChip.ALL
    // A disappearing last pin/download must never leave a hidden active filter.
    LaunchedEffect(requested, available, shelf.items.isEmpty()) {
        if (!available && shelf.items.isNotEmpty()) {
            requested = PlaylistFilterChip.ALL
            onChipChange(PlaylistFilterChip.ALL)
        }
    }
    // Pinning wins over the default order, but an explicit sort is a stronger,
    // more deliberate signal than a pin and is left to reorder the whole grid,
    // pinned cards included.
    val sortedShelf = remember(shelf, pinnedPlaylists, librarySort, customPlaylistIds) {
        shelf.inLibraryOrder(pinnedPlaylists, librarySort, customPlaylistIds)
    }
    val byChip = remember(sortedShelf, activeFilter, pinnedPlaylists, downloadedIds) {
        when (activeFilter) {
            PlaylistFilterChip.ALL -> sortedShelf.items
            PlaylistFilterChip.PINNED -> sortedShelf.items.filter { it.browseId != null && it.browseId in pinnedPlaylists }
            PlaylistFilterChip.DOWNLOADED -> sortedShelf.items.filter { it.browseId != null && it.browseId in downloadedIds }
            PlaylistFilterChip.ON_DEVICE -> sortedShelf.items.filter { it.browseId?.startsWith("local:") == true }
        }
    }
    val searchIndex = remember(byChip) {
        lazy { byChip.map { foldFilterText("${it.title} ${it.subtitle}") } }
    }
    val filteredItems = remember(byChip, searchIndex, query) {
        val words = foldFilterText(query).split(filterWhitespace).filter { it.isNotEmpty() }
        if (words.isEmpty()) byChip else byChip.filterIndexed { i, _ -> words.all { it in searchIndex.value[i] } }
    }

    val showPinnedSections = isPlaylistsPage &&
        customPlaylistIds == null &&
        librarySort == LibrarySort.DEFAULT &&
        query.isBlank() &&
        activeFilter == PlaylistFilterChip.ALL &&
        filteredItems.any { it.browseId != null && it.browseId in pinnedPlaylists } &&
        filteredItems.any { it.browseId == null || it.browseId !in pinnedPlaylists }

    val (pinnedItems, regularItems) = remember(filteredItems, pinnedPlaylists, showPinnedSections) {
        if (showPinnedSections) {
            filteredItems.withIndex().partition { (_, item) ->
                item.browseId?.let { it in pinnedPlaylists } == true
            }
        } else {
            emptyList<IndexedValue<ShelfItem>>() to filteredItems.withIndex().toList()
        }
    }

    val rowKeys = remember(filteredItems) {
        val occurrences = mutableMapOf<String, Int>()
        filteredItems.map { item ->
            val identity = item.browseId?.let { "id:$it" } ?: "title:${item.title}"
            val occurrence = occurrences.getOrDefault(identity, 0)
            occurrences[identity] = occurrence + 1
            "row:$occurrence:$identity"
        }
    }
    val gridView = viewType == LibraryViewType.GRID
    val showSearch = isPlaylistsPage || shelf.items.size > 6 || query.isNotEmpty()

    BoxWithConstraints(modifier.fillMaxSize()) {
        val grid = libraryGrid(maxWidth - PAGE_GUTTER * 2)
        LazyVerticalGrid(
            columns = GridCells.Fixed(if (gridView) grid.columns else 1),
            state = gridState,
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(LIBRARY_GRID_SPACING),
            verticalArrangement = Arrangement.spacedBy(if (gridView) 20.dp else 0.dp),
            modifier = if (gridView) Modifier.padding(horizontal = PAGE_GUTTER) else Modifier,
        ) {
            if (onNewPlaylist != null) {
                item(key = "actions", span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(
                                horizontal = if (gridView) 0.dp else PAGE_GUTTER,
                                vertical = 6.dp,
                            ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PlaylistActionPill(
                            label = stringResource(Res.string.new_playlist),
                            icon = SonoraIcons.Plus,
                            onClick = onNewPlaylist,
                        )
                        if (onImportSpotifyPlaylist != null) {
                            PlaylistActionPill(
                                label = stringResource(Res.string.import_spotify),
                                logo = Res.drawable.spotify_logo,
                                onClick = onImportSpotifyPlaylist,
                            )
                        }
                    }
                }
            }
            if (showSearch && (shelf.items.isNotEmpty() || query.isNotEmpty())) {
                item(key = "search", span = { GridItemSpan(maxLineSpan) }) {
                    LibraryFilterField(
                        query = query,
                        onQueryChange = { query = it },
                        playlists = isPlaylistsPage,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (gridView) 0.dp else PAGE_GUTTER)
                            .padding(top = 2.dp, bottom = if (isPlaylistsPage) 4.dp else 8.dp),
                    )
                }
            }
            if (isPlaylistsPage && (hasPinned || hasDownloaded || hasOnDevice)) {
                item(key = "chips", span = { GridItemSpan(maxLineSpan) }) {
                    val chips = listOfNotNull(
                        PlaylistFilterChip.ALL to stringResource(Res.string.filter_all),
                        (PlaylistFilterChip.PINNED to stringResource(Res.string.pinned))
                            .takeIf { hasPinned || activeFilter == PlaylistFilterChip.PINNED },
                        (PlaylistFilterChip.DOWNLOADED to stringResource(Res.string.downloaded))
                            .takeIf { hasDownloaded || activeFilter == PlaylistFilterChip.DOWNLOADED },
                        (PlaylistFilterChip.ON_DEVICE to stringResource(Res.string.on_device))
                            .takeIf { hasOnDevice || activeFilter == PlaylistFilterChip.ON_DEVICE },
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = if (gridView) 0.dp else PAGE_GUTTER)
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        chips.forEach { (chip, label) ->
                            val isSelected = activeFilter == chip
                            val fill by animateColorAsState(
                                if (isSelected) MaterialTheme.colorScheme.onBackground
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                tween(220), label = "Library filter",
                            )
                            val ink by animateColorAsState(
                                if (isSelected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurfaceVariant,
                                tween(220), label = "Library filter text",
                            )
                            Surface(
                                onClick = { requested = chip; onChipChange(chip) },
                                modifier = Modifier.semantics { selected = isSelected },
                                shape = CircleShape,
                                color = fill,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ink,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                }
            }
            if (filteredItems.isEmpty()) {
                item(key = "empty-filter", span = { GridItemSpan(maxLineSpan) }) {
                    MessageState(
                        message = when {
                            query.isNotBlank() -> stringResource(
                                if (isPlaylistsPage) Res.string.no_playlists_match else Res.string.library_collection_no_results, query,
                            )
                            !isPlaylistsPage -> stringResource(Res.string.library_collection_empty)
                            shelf.items.isEmpty() -> stringResource(Res.string.library_create_hint)
                            else -> stringResource(Res.string.no_playlists_in_filter)
                        },
                    )
                }
            }
            if (showPinnedSections) {
                item(key = "header-pinned", span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = stringResource(Res.string.pinned_section_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(
                            horizontal = if (gridView) 0.dp else PAGE_GUTTER,
                            vertical = 4.dp,
                        ),
                    )
                }
                items(
                    count = pinnedItems.size,
                    key = { rowKeys[pinnedItems[it].index] },
                ) { index ->
                    val item = pinnedItems[index].value
                    LibraryGridEntry(
                        item = item,
                        modifier = Modifier.animateItem(placementSpec = tween(280)),
                        gridView = gridView,
                        isPinned = true,
                        onClick = { onItemClick(item) },
                        onLongPress = { onItemLongPress(item) },
                    )
                }
                item(key = "header-all", span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = stringResource(Res.string.all_playlists_section_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(horizontal = if (gridView) 0.dp else PAGE_GUTTER)
                            .padding(top = if (gridView) 4.dp else 10.dp, bottom = 4.dp),
                    )
                }
                items(
                    count = regularItems.size,
                    key = { rowKeys[regularItems[it].index] },
                ) { index ->
                    val item = regularItems[index].value
                    LibraryGridEntry(
                        item = item,
                        modifier = Modifier.animateItem(placementSpec = tween(280)),
                        gridView = gridView,
                        isPinned = false,
                        onClick = { onItemClick(item) },
                        onLongPress = { onItemLongPress(item) },
                    )
                }
            } else {
                items(
                    count = regularItems.size,
                    key = { rowKeys[regularItems[it].index] },
                ) { index ->
                    val item = regularItems[index].value
                    val isPinned = item.browseId != null && item.browseId in pinnedPlaylists
                    LibraryGridEntry(
                        item = item,
                        modifier = Modifier.animateItem(placementSpec = tween(280)),
                        gridView = gridView,
                        isPinned = isPinned,
                        onClick = { onItemClick(item) },
                        onLongPress = { onItemLongPress(item) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryGridEntry(
    item: ShelfItem,
    modifier: Modifier,
    gridView: Boolean,
    isPinned: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
) {
    Box(modifier.fillMaxWidth()) {
        if (gridView) {
            ShelfCard(
                item = item,
                onClick = onClick,
                onLongPress = onLongPress,
                modifier = Modifier.fillMaxWidth(),
                isPinned = isPinned,
            )
        } else {
            BrowseRow(
                item = BrowseItem(
                    browseId = item.browseId.orEmpty(),
                    title = item.title,
                    subtitle = item.subtitle,
                    thumbnailUrl = item.thumbnailUrl,
                    type = BrowseType.PLAYLIST,
                ),
                onClick = onClick,
                onLongPress = onLongPress,
                isPinned = isPinned,
            )
        }
    }
}

@Composable
private fun LibraryFilterField(
    query: String,
    onQueryChange: (String) -> Unit,
    playlists: Boolean,
    modifier: Modifier = Modifier,
) {
    val hint = stringResource(if (playlists) Res.string.filter_playlists_hint else Res.string.library_filter_collection)
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
            .border(
                0.5.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                RoundedCornerShape(12.dp),
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = SonoraIcons.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onBackground,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = hint },
            )
        }
        if (query.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable { onQueryChange("") },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(Res.string.clear_search),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

private val filterMarks = Regex("\\p{M}+")
private val filterWhitespace = Regex("\\s+")

fun foldFilterText(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFKD).replace(filterMarks, "").lowercase(Locale.ROOT)


/**
 * Moves whichever of this shelf's cards are in [pinned] to the front, in the
 * order they were pinned, leaving everything else in its existing order behind
 * them.
 *
 * A no-op on any shelf that isn't Playlists: [pinned] only ever holds playlist
 * browse ids, so an album or artist shelf never has a card that matches.
 */
private fun HomeShelf.pinnedFirst(pinned: List<String>): HomeShelf {
    if (pinned.isEmpty()) return this
    val byId = items.filter { it.browseId != null }.associateBy { it.browseId }
    val pinnedItems = pinned.mapNotNull { byId[it] }
    if (pinnedItems.isEmpty()) return this
    val pinnedSet = pinnedItems.toSet()
    return copy(items = pinnedItems + items.filter { it !in pinnedSet })
}

/**
 * A card's title is all a Library shelf carries, so [LibrarySort.DEFAULT] is
 * the only option that isn't alphabetical — everything else sorts on it.
 */
fun HomeShelf.inLibraryOrder(
    pinned: List<String>,
    sort: LibrarySort,
    customPlaylistIds: List<String>?,
): HomeShelf = if (customPlaylistIds == null) pinnedFirst(pinned).sortedForLibrary(sort)
else copy(items = items.inPlaylistOrder(customPlaylistIds))

private fun HomeShelf.sortedForLibrary(sort: LibrarySort): HomeShelf = when (sort) {
    LibrarySort.DEFAULT -> this
    LibrarySort.TITLE_ASC -> copy(items = items.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title }))
    LibrarySort.TITLE_DESC -> copy(
        items = items.sortedWith(compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.title }),
    )
}

/** The library feed whose cards are the account's own — see [PlaylistShelf]. */
private const val PLAYLISTS = YtMusicRepository.PLAYLISTS_SHELF
