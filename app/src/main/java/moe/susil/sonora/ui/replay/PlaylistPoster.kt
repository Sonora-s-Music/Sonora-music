package moe.susil.sonora.ui.replay

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.graphics.ColorUtils
import moe.susil.sonora.R
import moe.susil.sonora.data.model.Song

internal const val PLAYLIST_PREVIEW_TRACKS = 4
internal const val PLAYLIST_POSTER_RATIO = 4f / 5f
private const val WIDTH = 1080
private const val HEIGHT = 1350
private const val GUTTER = 64f
private const val RIGHT = WIDTH - GUTTER
private const val CONTENT_WIDTH = WIDTH - GUTTER * 2
private const val SECONDARY = 0xFFD7CFD3.toInt()

internal data class PlaylistPosterData(
    val title: String,
    val author: String?,
    val description: String?,
    val coverUrl: String?,
    val trackCount: Int,
    val countIsComplete: Boolean,
    val tracks: List<Song>,
) {
    val artUrls: List<String>
        get() = (listOf(coverUrl) + tracks.map { it.thumbnailUrl })
            .filterNotNull().filter { it.isNotBlank() }.distinct()
}

internal fun playlistTrackLabel(context: Context, data: PlaylistPosterData): String =
    if (data.countIsComplete) {
        context.resources.getQuantityString(R.plurals.track_count_plural, data.trackCount, data.trackCount)
    } else {
        context.resources.getQuantityString(R.plurals.playlist_tracks_loaded, data.trackCount, data.trackCount)
    }

internal fun drawPlaylistPoster(
    context: Context,
    data: PlaylistPosterData,
    artwork: Map<String, Bitmap?>,
): Bitmap {
    val image = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(image)
    val type = Fonts(context)
    val cover = artwork[data.coverUrl]
    val ink = Color.rgb(17, 12, 16)
    val hue = paletteOf(cover).first()
    val accent = ColorUtils.blendARGB(hue, Color.WHITE, 0.48f)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            WIDTH * 0.28f, 0f, WIDTH * 0.72f, HEIGHT.toFloat(),
            intArrayOf(ColorUtils.blendARGB(hue, ink, 0.68f), ink, Color.BLACK),
            floatArrayOf(0f, 0.62f, 1f), Shader.TileMode.CLAMP,
        )
    }
    canvas.drawPaint(paint)
    paint.shader = null
    paint.color = accent
    canvas.drawRoundRect(GUTTER, 52f, GUTTER + 86f, 61f, 5f, 5f, paint)

    val coverSize = 218f
    val coverTop = 100f
    drawArtwork(canvas, cover, data.title, GUTTER, coverTop, coverSize, circular = false)
    val titleX = GUTTER + coverSize + 34f
    val headingWidth = RIGHT - titleX
    var y = coverTop + canvas.block(data.title, type.heading(54f, Color.WHITE), titleX, coverTop, headingWidth, 2)
    val byline = data.author?.let { context.getString(R.string.playlist_share_byline, it) }
        ?: context.getString(R.string.playlist_share_unknown_author)
    y += 10 + canvas.block(byline, type.body(31f, SECONDARY), titleX, y + 10, headingWidth, 1)
    canvas.block(
        playlistTrackLabel(context, data),
        type.label(26f, accent, tracking = 0.025f),
        titleX, y + 12, headingWidth, 1,
    )

    y = maxOf(coverTop + coverSize + 32f, y + 64f)
    data.description?.takeIf { it.isNotBlank() }?.let {
        y += canvas.block(it, type.body(33f, SECONDARY), GUTTER, y, CONTENT_WIDTH, 3) + 26f
    }
    if (data.tracks.isNotEmpty()) {
        paint.color = ColorUtils.setAlphaComponent(Color.WHITE, 40)
        canvas.drawRect(GUTTER, y, RIGHT, y + 2, paint)
        y += 28
    }
    for (track in data.tracks.take(PLAYLIST_PREVIEW_TRACKS)) {
        drawArtwork(canvas, artwork[track.thumbnailUrl], track.title, GUTTER, y, 94f, circular = false)
        val x = GUTTER + 122
        canvas.block(track.title, type.body(37f, Color.WHITE, bold = true), x, y + 4, RIGHT - x, 1)
        canvas.block(track.artist, type.body(29f, SECONDARY), x, y + 51, RIGHT - x, 1)
        y += 129f
    }
    val brand = context.getString(R.string.app_name)
    val brandPaint = type.body(30f, Color.WHITE, bold = true).apply { textAlign = Paint.Align.RIGHT }
    canvas.drawText(brand, RIGHT - 64f, HEIGHT - 73f, brandPaint)
    drawLogo(canvas, context, RIGHT, HEIGHT - 58f)
    return image
}

private fun Canvas.block(
    text: String,
    paint: Paint,
    x: Float,
    top: Float,
    width: Float,
    maxLines: Int,
): Int {
    val layout = StaticLayout.Builder.obtain(text, 0, text.length, TextPaint(paint), width.toInt())
        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .setIncludePad(false)
        .setMaxLines(maxLines)
        .setEllipsize(TextUtils.TruncateAt.END)
        .build()
    val checkpoint = save()
    translate(x, top)
    layout.draw(this)
    restoreToCount(checkpoint)
    return layout.height
}
