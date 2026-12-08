package moe.susil.sonora.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import moe.susil.sonora.ui.theme.AccentRed
import kotlin.math.cos
import kotlin.math.sin

/**
 * Four little level bars. Sonora's one recurring flourish: it sits under the
 * About hero, ends the page like the last bar of a track, and idles on the
 * mixtape. Static when [animate] is false (reduce motion).
 */
@Composable
internal fun MiniEqualizer(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    animate: Boolean = true,
    bars: Int = 4,
) {
    val levels: List<State<Float>> = if (animate) {
        val transition = rememberInfiniteTransition(label = "miniEq")
        List(bars) { i ->
            transition.animateFloat(
                initialValue = 0.2f + 0.05f * i,
                targetValue = 1f - 0.08f * i,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 480 + i * 140, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "miniEqBar$i",
            )
        }
    } else {
        val still = remember(bars) { List(bars) { i -> mutableFloatStateOf(0.35f + 0.18f * ((i * 3) % 4)) } }
        still
    }
    Canvas(modifier.size(width = (bars * 5 - 2).dp, height = 14.dp)) {
        val gap = 2.dp.toPx()
        val barW = (size.width - gap * (bars - 1)) / bars
        levels.forEachIndexed { i, level ->
            val barH = size.height * level.value.coerceIn(0.1f, 1f)
            drawRoundRect(
                color = color,
                topLeft = Offset(i * (barW + gap), size.height - barH),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW / 2f),
            )
        }
    }
}

/** Soft red bloom behind a hero element. Tinted, never loud, works on light and dark. */
internal fun Modifier.sonoraGlow(alpha: Float = 0.18f): Modifier = drawBehind {
    val radius = size.minDimension * 0.9f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(AccentRed.copy(alpha = alpha), Color.Transparent),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}

/** Thin red rule beside a block of text, like a margin note in liner notes. */
@Composable
internal fun LinerNote(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Row(modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .clip(CircleShape)
                .drawBehind { drawRect(AccentRed) },
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) { content() }
    }
}

/**
 * A cassette that spins its reels. The track sits on the label; [spinning]
 * runs the reels slowly, [fast] while a track is being found.
 */
@Composable
internal fun CassetteCard(
    sideLabel: String,
    title: String,
    artist: String?,
    artworkUrl: String?,
    spinning: Boolean,
    fast: Boolean,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val body = colors.surfaceVariant
    val edge = colors.outline
    val label = colors.onSurface.copy(alpha = 0.07f)
    val windowColor = colors.background
    val ink = colors.onSurfaceVariant

    val angle: State<Float> = if (spinning && !reduceMotion) {
        val transition = rememberInfiniteTransition(label = "reels")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (fast) 900 else 4200, easing = LinearEasing),
            ),
            label = "reelAngle",
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth().aspectRatio(1.7f)) {
        val labelTop = maxHeight * 0.09f
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val corner = 16.dp.toPx()
            drawRoundRect(color = body, cornerRadius = CornerRadius(corner))
            drawRoundRect(
                color = edge,
                cornerRadius = CornerRadius(corner),
                style = Stroke(width = 1.dp.toPx()),
            )

            val lx = w * 0.06f
            val ly = h * 0.09f
            val lw = w * 0.88f
            val lh = h * 0.47f
            drawRoundRect(
                color = label,
                topLeft = Offset(lx, ly),
                size = Size(lw, lh),
                cornerRadius = CornerRadius(8.dp.toPx()),
            )
            drawRoundRect(
                color = AccentRed,
                topLeft = Offset(lx + 14.dp.toPx(), ly + lh - 10.dp.toPx()),
                size = Size(lw * 0.22f, 3.dp.toPx()),
                cornerRadius = CornerRadius(1.5.dp.toPx()),
            )

            val winX = w * 0.2f
            val winY = h * 0.64f
            val winW = w * 0.6f
            val winH = h * 0.26f
            drawRoundRect(
                color = windowColor,
                topLeft = Offset(winX, winY),
                size = Size(winW, winH),
                cornerRadius = CornerRadius(winH / 2f),
            )
            val cy = winY + winH / 2f
            drawReel(Offset(winX + winH * 0.5f, cy), winH * 0.48f, winH * 0.3f, angle.value, ink)
            drawReel(Offset(winX + winW - winH * 0.5f, cy), winH * 0.38f, winH * 0.3f, -angle.value, ink)

            drawRoundRect(
                color = windowColor,
                topLeft = Offset(w * 0.32f, h * 0.93f),
                size = Size(w * 0.36f, h * 0.07f),
                cornerRadius = CornerRadius(4.dp.toPx()),
            )
            val screw = 2.dp.toPx()
            drawCircle(color = edge, radius = screw, center = Offset(w * 0.03f, h * 0.05f))
            drawCircle(color = edge, radius = screw, center = Offset(w * 0.97f, h * 0.05f))
            drawCircle(color = edge, radius = screw, center = Offset(w * 0.03f, h * 0.95f))
            drawCircle(color = edge, radius = screw, center = Offset(w * 0.97f, h * 0.95f))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 22.dp, end = 22.dp, top = labelTop + 10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = sideLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontStyle = FontStyle.Italic,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (artist != null) {
                    Text(
                        text = artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (artworkUrl != null) {
                AsyncImage(
                    model = artworkUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(6.dp)),
                )
            }
        }
    }
}

private fun DrawScope.drawReel(center: Offset, tapeRadius: Float, hubRadius: Float, degrees: Float, ink: Color) {
    drawCircle(color = ink.copy(alpha = 0.18f), radius = tapeRadius, center = center)
    drawCircle(color = ink.copy(alpha = 0.55f), radius = hubRadius, center = center, style = Stroke(1.2.dp.toPx()))
    rotate(degrees = degrees, pivot = center) {
        for (k in 0 until 6) {
            val a = Math.toRadians(k * 60.0)
            val inner = hubRadius * 0.45f
            val outer = hubRadius * 0.92f
            drawLine(
                color = ink.copy(alpha = 0.8f),
                start = Offset(center.x + (cos(a) * inner).toFloat(), center.y + (sin(a) * inner).toFloat()),
                end = Offset(center.x + (cos(a) * outer).toFloat(), center.y + (sin(a) * outer).toFloat()),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}
