package moe.susil.sonora.data.sources

import android.content.res.AssetManager
import java.util.Base64
import kotlinx.coroutines.CancellationException
import moe.susil.sonora.data.model.Song
import moe.susil.sonora.data.sources.module.BundledAudioExtension
import moe.susil.sonora.data.sources.module.ModuleSandboxPolicy
import moe.susil.sonora.data.sources.module.SandboxDns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

internal class BundledExtensionSource(
    override val config: SourceConfig,
    assets: AssetManager,
) : MusicSource, SourceRegistry.ConfigBacked {
    override val configId get() = config.id
    override val kind get() = config.kind
    override val displayName get() = config.displayName

    private val mornye = kind == SourceKind.MORNYE_JIOSAAVN
    private val extension = BundledAudioExtension(
        assets,
        filename = when (kind) {
            SourceKind.QOBUZ_EXTENSION -> "qobuz.zip"
            SourceKind.LOSSLESS_FLAC_EXTENSION -> "lossless-flac.zip"
            SourceKind.MORNYE_JIOSAAVN -> "mornye-jiosaavn.sflx"
            else -> error("No bundled audio extension for $kind")
        },
        mornye = mornye,
    )

    override suspend fun health(): SourceHealth = try {
        if (extension.call("probe", JSONArray()) == "true") SourceHealth.Ok()
        else SourceHealth.Rejected("The audio hook is missing")
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        SourceHealth.Rejected("The bundled extension could not start")
    }

    override suspend fun search(
        query: String,
        limit: Int,
        waitForAll: Boolean,
        request: StreamRequest?,
        target: TrackMatcher.Target?,
    ): List<Song> {
        if (query.isBlank() || limit <= 0) return emptyList()
        if (mornye) {
            if (request == StreamRequest.Lossless) return emptyList()
            val rows = JSONArray(extension.call("searchTracks", JSONArray().put(query).put(limit.coerceAtMost(30))))
            return (0 until rows.length()).mapNotNull { rows.optJSONObject(it)?.toSaavnSong() }.take(limit)
        }

        // MySpoti provides a recording lookup hook, not a free-text catalogue.
        val track = target ?: return emptyList()
        if (track.title.isBlank() || track.artist.isBlank()) return emptyList()
        val metadata = JSONObject().put("title", track.title).put("artist", track.artist)
            .put("artists", JSONArray().put(track.artist)).put("album", track.album.orEmpty())
            .put("durationMs", track.durationSec?.times(1_000L) ?: 0L).put("ahead", false)
        val reference = Base64.getUrlEncoder().withoutPadding().encodeToString(metadata.toString().encodeToByteArray())
        return listOf(
            Song(
                videoId = SourceRegistry.trackKey(configId, reference),
                title = track.title,
                artist = track.artist,
                thumbnailUrl = null,
                albumName = track.album,
                durationText = track.durationSec?.toDurationText(),
                isExplicit = track.isExplicit,
            ),
        )
    }

    override suspend fun stream(trackId: String, request: StreamRequest): SourceStream? = withContext(Dispatchers.IO) {
        val rate = if (mornye) saavnRate(request) ?: return@withContext null else null
        val args = if (rate != null) {
            JSONArray().put(trackId).put("AAC_$rate")
        } else {
            if (trackId.length > 12_000) return@withContext null
            val metadata = JSONObject(Base64.getUrlDecoder().decode(trackId).decodeToString())
                .put("id", trackId).put("uri", "")
            JSONArray().put(metadata)
        }
        val raw = extension.call(if (mornye) "getDownloadUrl" else "audio-source", args)
        if (raw == "null" || raw == "undefined") return@withContext null
        val result = JSONObject(raw)
        if (mornye && !result.optBoolean("success")) return@withContext null
        if (result.has("outcome") || result.has("transform") || result.has("manifest")) return@withContext null
        val url = result.optString("url").toHttpUrlOrNull() ?: return@withContext null
        if (url.scheme != "https" || url.username.isNotEmpty() || url.password.isNotEmpty() ||
            !ModuleSandboxPolicy.allowsDestination(url.toString(), "https://example.com")
        ) return@withContext null
        SandboxDns(allowPrivate = false).lookup(url.host)

        val format = StreamFormat(
            codec = if (mornye) "aac" else codecOf(result, url.encodedPath),
            kbps = rate ?: result.optInt("bitrateKbps").takeIf { it > 0 },
            bitDepth = result.optInt("bitDepth").takeIf { it in 8..32 },
            sampleRateHz = result.optInt("sampleRate").takeIf { it in 8_000..768_000 },
        )
        when (request) {
            StreamRequest.Lossless -> if (format.isLossless != true) return@withContext null
            is StreamRequest.Capped -> {
                val kbps = format.kbps ?: return@withContext null
                if (format.isLossless == true || kbps > request.maxKbps) return@withContext null
            }
            StreamRequest.Best -> Unit
        }
        val durationMs = result.optLong("durationMs").takeIf { it > 0 }
            ?: result.optJSONObject("track")?.optLong("duration_ms")?.takeIf { it > 0 }
        SourceStream(
            url = url.toString(),
            format = format,
            durationSec = durationMs?.div(1_000)?.toInt()?.takeIf { it > 0 },
            headers = streamHeaders(result.optJSONObject("headers")),
        )
    }

    private fun JSONObject.toSaavnSong(): Song? {
        val id = optString("id").takeIf { it.isNotBlank() } ?: return null
        val title = optString("name").ifBlank { optString("title") }.takeIf { it.isNotBlank() } ?: return null
        return Song(
            videoId = SourceRegistry.trackKey(configId, id),
            title = title,
            artist = optString("artists"),
            albumName = optString("album_name").ifBlank { null },
            thumbnailUrl = optString("cover_url").ifBlank { null },
            durationText = optLong("duration_ms").div(1_000).toInt().takeIf { it > 0 }?.toDurationText(),
        )
    }

    private fun Int.toDurationText(): String = "%d:%02d".format(Locale.ROOT, this / 60, this % 60)

    private fun saavnRate(request: StreamRequest): Int? = when (request) {
        StreamRequest.Lossless -> null
        StreamRequest.Best -> 320
        is StreamRequest.Capped -> listOf(320, 160, 96, 48, 12).firstOrNull { it <= request.maxKbps }
    }

    private fun codecOf(result: JSONObject, path: String): String? {
        val label = result.optString("codec").ifBlank { result.optString("mimeType") }.lowercase()
        return when {
            "flac" in label || path.endsWith(".flac", ignoreCase = true) -> "flac"
            "aac" in label || "mp4" in label || "m4a" in label -> "aac"
            "opus" in label -> "opus"
            "mpeg" in label || "mp3" in label -> "mp3"
            else -> null
        }
    }

    private fun streamHeaders(headers: JSONObject?): Map<String, String> = buildMap {
        if (headers == null) return@buildMap
        for (key in headers.keys()) {
            val value = headers.optString(key)
            if (key.lowercase() in ALLOWED_MEDIA_HEADERS && value.length <= 2_000 &&
                value.none { it == '\r' || it == '\n' }
            ) put(key, value)
        }
    }

    private companion object {
        val ALLOWED_MEDIA_HEADERS = setOf("user-agent", "referer", "origin", "accept")
    }
}
