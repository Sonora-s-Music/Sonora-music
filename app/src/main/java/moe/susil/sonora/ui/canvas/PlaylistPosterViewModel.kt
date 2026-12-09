package moe.susil.sonora.ui.canvas

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import moe.susil.sonora.data.model.Song
import moe.susil.sonora.data.settings.AppSettings

class PlaylistPosterViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val exportMutex = Mutex()

    private val _config = MutableStateFlow(
        PlaylistPosterConfig.fromJson(AppSettings.sonoraCanvasConfigJson.value),
    )
    val config: StateFlow<PlaylistPosterConfig> = _config.asStateFlow()

    private val _previewBitmap = MutableStateFlow<Bitmap?>(null)
    val previewBitmap: StateFlow<Bitmap?> = _previewBitmap.asStateFlow()

    private val _palette = MutableStateFlow(
        buildPosterPalette(
            extracted = extractArtworkColors(null),
            style = _config.value.style,
            colorMode = _config.value.colorMode,
            appDarkTheme = true,
            customColorArgb = _config.value.customColorArgb,
        ),
    )
    val palette: StateFlow<PlaylistPosterPalette> = _palette.asStateFlow()

    private val _extractedColors = MutableStateFlow(extractArtworkColors(null))
    val extractedColors: StateFlow<ExtractedArtworkColors> = _extractedColors.asStateFlow()

    private val _selectedTrackKeys = MutableStateFlow<List<String>?>(null)
    val selectedTrackKeys: StateFlow<List<String>?> = _selectedTrackKeys.asStateFlow()

    private val _isLoadingArtwork = MutableStateFlow(false)
    val isLoadingArtwork: StateFlow<Boolean> = _isLoadingArtwork.asStateFlow()

    private val _isRenderingPreview = MutableStateFlow(false)
    val isRenderingPreview: StateFlow<Boolean> = _isRenderingPreview.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    private val _savedToGallery = MutableStateFlow(false)
    val savedToGallery: StateFlow<Boolean> = _savedToGallery.asStateFlow()

    private val _maxFittingTracks = MutableStateFlow(PlaylistPosterRatio.PORTRAIT.maxAutoTracks)
    val maxFittingTracks: StateFlow<Int> = _maxFittingTracks.asStateFlow()

    private val _shareAvailability = MutableStateFlow<ShareLinkAvailability>(
        ShareLinkAvailability.Unavailable(QrUnavailableReason.NO_LINK),
    )
    val shareAvailability: StateFlow<ShareLinkAvailability> = _shareAvailability.asStateFlow()

    private var boundBrowseId: String? = null
    private var currentData: PlaylistPosterData? = null
    private var currentAppDarkTheme: Boolean = true
    private var artworkCache: Map<String, Bitmap?> = emptyMap()
    private var loadedArtSignature: String? = null
    private var artworkJob: Job? = null
    private var previewJob: Job? = null

    fun bind(data: PlaylistPosterData, appDarkTheme: Boolean) {
        val isNewPlaylist = boundBrowseId != data.browseId
        boundBrowseId = data.browseId
        currentData = data
        currentAppDarkTheme = appDarkTheme

        if (isNewPlaylist) {
            _selectedTrackKeys.value = null
            _savedToGallery.value = false
            artworkCache = emptyMap()
            loadedArtSignature = null
        }

        val availability = ShareableLinkResolver.resolve(data.browseId, data.subtitle)
        _shareAvailability.value = availability
        if (availability !is ShareLinkAvailability.Available && _config.value.visibility.showQrCode) {
            updateConfig(debounceMs = 0L) {
                it.copy(visibility = it.visibility.copy(showQrCode = false))
            }
        }

        scheduleArtworkLoad(data)
        schedulePreviewRender(debounceMs = 0L)
    }

    fun updateAppTheme(appDarkTheme: Boolean) {
        if (currentAppDarkTheme == appDarkTheme) return
        currentAppDarkTheme = appDarkTheme
        schedulePreviewRender(debounceMs = 0L)
    }

    fun updateConfig(debounceMs: Long = 0L, transform: (PlaylistPosterConfig) -> PlaylistPosterConfig) {
        val updated = transform(_config.value).validated()
        if (updated == _config.value) return
        _config.value = updated
        _savedToGallery.value = false
        AppSettings.setSonoraCanvasConfigJson(updated.toJson())
        schedulePreviewRender(debounceMs = debounceMs)
    }

    fun toggleTrackSelection(key: String) {
        val data = currentData ?: return
        val current = _selectedTrackKeys.value ?: data.trackEntries.take(maxFittingTracks.value).map { it.key }
        val next = if (key in current) current - key else current + key
        _selectedTrackKeys.value = next
        if (_config.value.trackCountMode != PosterTrackCountMode.CUSTOM) {
            updateConfig(debounceMs = 0L) { it.copy(trackCountMode = PosterTrackCountMode.CUSTOM) }
        } else {
            _savedToGallery.value = false
            schedulePreviewRender(debounceMs = 0L)
        }
    }

    fun selectFirstTracks(count: Int) {
        val data = currentData ?: return
        val keys = data.trackEntries.take(count.coerceAtLeast(0)).map { it.key }
        _selectedTrackKeys.value = keys
        updateConfig(debounceMs = 0L) { it.copy(trackCountMode = PosterTrackCountMode.CUSTOM) }
    }

    fun clearTrackSelection() {
        _selectedTrackKeys.value = emptyList()
        if (_config.value.trackCountMode != PosterTrackCountMode.CUSTOM) {
            updateConfig(debounceMs = 0L) { it.copy(trackCountMode = PosterTrackCountMode.CUSTOM) }
        } else {
            _savedToGallery.value = false
            schedulePreviewRender(debounceMs = 0L)
        }
    }

    fun restoreOriginalTrackOrder() {
        _selectedTrackKeys.value = null
        updateConfig(debounceMs = 0L) { it.copy(trackCountMode = PosterTrackCountMode.AUTO) }
    }

    fun moveSelectedTrack(fromIndex: Int, toIndex: Int) {
        val data = currentData ?: return
        val current = (_selectedTrackKeys.value ?: data.trackEntries.map { it.key }).toMutableList()
        if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) return
        val item = current.removeAt(fromIndex)
        current.add(toIndex, item)
        _selectedTrackKeys.value = current
        if (_config.value.trackCountMode != PosterTrackCountMode.CUSTOM) {
            updateConfig(debounceMs = 0L) { it.copy(trackCountMode = PosterTrackCountMode.CUSTOM) }
        } else {
            _savedToGallery.value = false
            schedulePreviewRender(debounceMs = 0L)
        }
    }

    fun resetToDefaults() {
        _selectedTrackKeys.value = null
        val fresh = PlaylistPosterConfig()
        _config.value = fresh
        _savedToGallery.value = false
        AppSettings.setSonoraCanvasConfigJson(fresh.toJson())
        schedulePreviewRender(debounceMs = 0L)
    }

    fun markSavedToGallery() {
        _savedToGallery.value = true
    }

    suspend fun exportFullResolutionBitmap(): Bitmap? = exportMutex.withLock {
        val data = currentData ?: return@withLock null
        _isExporting.value = true
        try {
            artworkJob?.join()
            val cfg = _config.value
            val tracks = resolveSelectedTracks(data, cfg)
            val missingUrls = data.collectArtUrls(tracks).filter { url -> artworkCache[url] == null }
            if (missingUrls.isNotEmpty()) {
                val extra = PlaylistArtworkLoader.loadArtworks(appContext, data.coverUrl, tracks)
                artworkCache = artworkCache + extra
            }
            val coverBmp = PlaylistArtworkLoader.resolveOrBuildCover(data.coverUrl, data.tracks, artworkCache)
            val extracted = extractArtworkColors(coverBmp, cacheKey = data.coverUrl ?: data.browseId)
            val posterPalette = buildPosterPalette(
                extracted = extracted,
                style = cfg.style,
                colorMode = cfg.colorMode,
                appDarkTheme = currentAppDarkTheme,
                customColorArgb = cfg.customColorArgb,
            )
            val shareUrl = (_shareAvailability.value as? ShareLinkAvailability.Available)?.url
            withContext(Dispatchers.Default) {
                PlaylistPosterRenderer.render(
                    context = appContext,
                    data = data,
                    config = cfg,
                    selectedTracks = tracks,
                    artworks = artworkCache,
                    palette = posterPalette,
                    shareUrl = shareUrl,
                    scale = 1f,
                ).first
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            null
        } finally {
            _isExporting.value = false
        }
    }

    private fun resolveSelectedTracks(data: PlaylistPosterData, cfg: PlaylistPosterConfig): List<Song> {
        val entries = data.trackEntries
        val keys = _selectedTrackKeys.value
        return if (cfg.trackCountMode == PosterTrackCountMode.CUSTOM && keys != null) {
            val byKey = entries.associateBy { it.key }
            keys.mapNotNull { byKey[it]?.song }
        } else {
            data.tracks
        }
    }

    private fun scheduleArtworkLoad(data: PlaylistPosterData) {
        val signature = "${data.browseId}|${data.coverUrl}|${data.tracks.take(12).joinToString(",") { it.videoId }}"
        if (signature == loadedArtSignature && artworkCache.isNotEmpty()) return
        loadedArtSignature = signature
        artworkJob?.cancel()
        artworkJob = viewModelScope.launch {
            _isLoadingArtwork.value = true
            try {
                val tracksForArt = data.tracks.take(16)
                val loaded = PlaylistArtworkLoader.loadArtworks(appContext, data.coverUrl, tracksForArt)
                artworkCache = artworkCache + loaded
                schedulePreviewRender(debounceMs = 0L)
            } finally {
                _isLoadingArtwork.value = false
            }
        }
    }

    private fun schedulePreviewRender(debounceMs: Long) {
        val data = currentData ?: return
        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            if (debounceMs > 0L) delay(debounceMs)
            _isRenderingPreview.value = true
            try {
                val cfg = _config.value
                val tracks = resolveSelectedTracks(data, cfg)
                val missing = tracks.filter { t ->
                    val u = t.thumbnailUrl
                    !u.isNullOrBlank() && u !in artworkCache
                }
                if (missing.isNotEmpty()) {
                    val extra = PlaylistArtworkLoader.loadArtworks(appContext, null, missing.take(12))
                    artworkCache = artworkCache + extra
                }

                val coverBmp = PlaylistArtworkLoader.resolveOrBuildCover(data.coverUrl, data.tracks, artworkCache)
                val extracted = extractArtworkColors(coverBmp, cacheKey = data.coverUrl ?: data.browseId)
                val posterPalette = buildPosterPalette(
                    extracted = extracted,
                    style = cfg.style,
                    colorMode = cfg.colorMode,
                    appDarkTheme = currentAppDarkTheme,
                    customColorArgb = cfg.customColorArgb,
                )
                _extractedColors.value = extracted
                _palette.value = posterPalette

                val shareUrl = (_shareAvailability.value as? ShareLinkAvailability.Available)?.url
                val (bmp, plan) = withContext(Dispatchers.Default) {
                    PlaylistPosterRenderer.render(
                        context = appContext,
                        data = data,
                        config = cfg,
                        selectedTracks = tracks,
                        artworks = artworkCache,
                        palette = posterPalette,
                        shareUrl = shareUrl,
                        scale = cfg.ratio.previewScale(),
                    )
                }
                _maxFittingTracks.value = plan.maxFittingTracks.coerceAtLeast(1)
                _previewBitmap.value = bmp
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                // Keep previous preview intact if an unexpected transient error happens.
            } finally {
                _isRenderingPreview.value = false
            }
        }
    }

    override fun onCleared() {
        artworkJob?.cancel()
        previewJob?.cancel()
        PlaylistPosterExportManager.cleanupTempFiles(appContext)
        super.onCleared()
    }
}
