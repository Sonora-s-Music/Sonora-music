package moe.susil.sonora.data.lyrics

import kotlinx.serialization.Serializable
import okhttp3.HttpUrl.Companion.toHttpUrl

internal object LastwaveLyrics {
    private const val ENDPOINT = "https://clashgram.org/v1/lyrics"
    private val youtubeId = Regex("[A-Za-z0-9_-]{11}")

    fun lyrics(
        videoId: String,
        title: String,
        artist: String,
        durationMs: Long,
        album: String?,
        isrc: String?,
    ): List<LyricLine>? {
        val request = ENDPOINT.toHttpUrl().newBuilder()
        mapOf(
            "yt_id" to videoId.takeIf(youtubeId::matches),
            "title" to title,
            "artist" to artist,
            "duration_ms" to durationMs.takeIf { it > 0 }?.toString(),
            "album" to album,
            "isrc" to isrc,
        ).forEach { (name, value) ->
            if (!value.isNullOrBlank()) request.addQueryParameter(name, value)
        }
        return lyricsGet(request.build().toString())?.let(::parse)
    }

    internal fun parse(body: String): List<LyricLine>? {
        val response = runCatching { lyricsJson.decodeFromString<Response>(body) }.getOrNull() ?: return null
        val lines = response.lines.sortedBy { it.start }.map { row ->
            val words = row.words.orEmpty()
            var offset = 0
            val runs = words.mapIndexed { index, word ->
                val end = word.end ?: words.getOrNull(index + 1)?.start ?: row.end ?: word.start
                // LastWave can keep spaces between timed spans only in the line text.
                val text = word.text.trim()
                val startChar = row.text.indexOf(text, offset)
                val spaced = startChar > 0 && row.text[startChar - 1].isWhitespace()
                if (startChar >= 0) offset = startChar + text.length
                TimedRun(word.start, end, if (spaced) " ${word.text}" else word.text)
            }
            LyricLine(
                timeMs = row.start,
                text = row.text.trim(),
                words = wordsFromRuns(runs),
                sungUntilMs = row.end,
                alignment = if (row.vocalist == "v2") LyricAlignment.End else LyricAlignment.Start,
            )
        }
        return lines.takeIf { rows -> rows.any { !it.isGap } }?.withInstrumentalGaps()
    }

    @Serializable
    private data class Response(val lines: List<Row>)

    @Serializable
    private data class Row(
        val start: Long,
        val end: Long? = null,
        val text: String,
        val vocalist: String? = null,
        val words: List<Word>? = null,
    )

    @Serializable
    private data class Word(val start: Long, val end: Long? = null, val text: String)
}
