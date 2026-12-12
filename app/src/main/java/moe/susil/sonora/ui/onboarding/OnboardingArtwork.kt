package moe.susil.sonora.ui.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.isActive

private const val AuroraCycleMillis = 32_000

private class AuroraLight(
    val brush: Brush,
    val driftX: Float,
    val driftY: Float,
    val shift: Float,
    val alpha: Float,
    val swing: Float,
)

/**
 * Slow, seamless aurora. Everything that moves is read in the draw phase only, so the static ticket
 * content above never recomposes because of it. Gradient brushes are built once per size and
 * translated per frame, so no allocation happens while it runs. The cycle only uses whole
 * harmonics of the phase, so the 1 -> 0 reset is invisible.
 */
@Composable
internal fun OnboardingAuroraBackground(
    running: Boolean,
    reduceMotion: Boolean,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    val phase = remember { Animatable(0f) }
    LaunchedEffect(running, reduceMotion) {
        if (!running || reduceMotion) return@LaunchedEffect
        while (isActive) {
            phase.animateTo(
                1f, tween((AuroraCycleMillis * (1f - phase.value)).roundToInt().coerceAtLeast(1), easing = LinearEasing),
            )
            phase.snapTo(0f)
        }
    }
    Box(
        modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val reach = size.maxDimension.coerceAtLeast(1f)
            val base = Brush.verticalGradient(
                listOf(OnboardingColors.MidnightPlum, OnboardingColors.MidnightPurple, OnboardingColors.WineBlack),
            )
            fun light(color: Color, x: Float, y: Float, radius: Float, drift: Float, shift: Float, alpha: Float): AuroraLight {
                val stops = arrayOf(
                    0f to color,
                    0.30f to color.copy(alpha = 0.62f),
                    0.60f to color.copy(alpha = 0.22f),
                    0.85f to color.copy(alpha = 0.05f),
                    1f to color.copy(alpha = 0f),
                )
                return AuroraLight(
                    Brush.radialGradient(*stops, center = Offset(w * x, h * y), radius = reach * radius),
                    driftX = reach * drift, driftY = reach * drift * 0.8f, shift = shift, alpha = alpha, swing = 0.05f,
                )
            }
            val lights = arrayOf(
                light(OnboardingColors.DeepCherryBg, 0.18f, 0.20f, 0.78f, 0.09f, 0.00f, 0.95f),
                light(OnboardingColors.Burgundy, 0.86f, 0.30f, 0.62f, 0.08f, 0.33f, 0.70f),
                light(OnboardingColors.DarkRaspberry, 0.16f, 0.74f, 0.66f, 0.10f, 0.58f, 0.78f),
                light(OnboardingColors.MidnightPurple, 0.80f, 0.80f, 0.80f, 0.09f, 0.80f, 0.95f),
                light(OnboardingColors.WarmAmber, 0.58f, 0.98f, 0.52f, 0.06f, 0.15f, 0.38f),
            )
            val margin = reach * 0.2f
            onDrawBehind {
                val turn = phase.value * 2f * PI.toFloat()
                drawRect(base)
                for (light in lights) {
                    val angle = turn + light.shift * 2f * PI.toFloat()
                    withTransform({ translate(sin(angle) * light.driftX, cos(angle) * light.driftY) }) {
                        drawRect(
                            light.brush,
                            topLeft = Offset(-margin, -margin),
                            size = Size(w + margin * 2f, h + margin * 2f),
                            alpha = (light.alpha + light.swing * cos(angle * 2f)).coerceIn(0f, 1f),
                        )
                    }
                }
            }
        },
        content = { content() },
    )
}

/** Vinyl artwork geometry shared by the draw code and the entrance pivot. */
private fun vinylCenter(size: Size, diameter: Float, density: Density): Offset {
    val radius = diameter / 2f
    return Offset(size.width - radius + diameter * 0.38f, radius - with(density) { 8.dp.toPx() })
}

/**
 * A partly visible record printed on the sleeve. It is painted behind the headline without taking
 * layout space, so it never makes the ticket taller; the ticket's own clip trims the overflow.
 */
@Composable
internal fun VinylRecordArtwork(
    diameter: Dp,
    progress: () -> Float,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .graphicsLayer {
                val p = progress()
                val center = vinylCenter(size, diameter.toPx(), this)
                transformOrigin = TransformOrigin(
                    (center.x / size.width.coerceAtLeast(1f)), (center.y / size.height.coerceAtLeast(1f)),
                )
                rotationZ = -25f * (1f - p)
                alpha = p
            }
            .drawWithCache {
                val d = diameter.toPx()
                val r = d / 2f
                val c = vinylCenter(size, d, this)
                // Slightly uneven groove spacing, as on a pressed record.
                val grooves = floatArrayOf(0.94f, 0.88f, 0.83f, 0.77f, 0.73f, 0.67f, 0.62f, 0.55f, 0.49f, 0.43f, 0.37f)
                val labelRadius = r * 0.27f
                val hairline = 0.8.dp.toPx()
                onDrawBehind {
                    val ink = OnboardingColors.Cherry
                    drawCircle(ink, r, c, alpha = 0.18f, style = Stroke(1.2.dp.toPx()))
                    grooves.forEachIndexed { index, fraction ->
                        drawCircle(
                            ink, r * fraction, c,
                            alpha = if (index % 3 == 0) 0.17f else 0.11f, style = Stroke(hairline),
                        )
                    }
                    drawCircle(ink, labelRadius, c, alpha = 0.26f)
                    drawCircle(OnboardingColors.Paper, labelRadius * 0.82f, c, alpha = 0.35f, style = Stroke(hairline))
                    // A small mark on the label so the settling rotation reads.
                    drawLine(
                        OnboardingColors.Paper, c + Offset(labelRadius * 0.45f, 0f), c + Offset(labelRadius * 0.78f, 0f),
                        strokeWidth = hairline * 1.4f, cap = StrokeCap.Round, alpha = 0.7f,
                    )
                    drawCircle(OnboardingColors.Paper, r * 0.04f, c)
                }
            },
    )
}

private val WaveformBars = intArrayOf(
    3, 5, 8, 6, 11, 14, 9, 6, 12, 17, 20, 15, 9, 6, 11, 16,
    18, 13, 7, 10, 15, 19, 14, 8, 5, 9, 12, 7, 5, 4, 6, 3,
)

/** Static track amplitude. Deliberately not animated: it is an ornament, not a player. */
@Composable
internal fun DecorativeAudioWaveform(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(20.dp)) {
        val pitch = size.width / WaveformBars.size
        val stroke = (pitch * 0.34f).coerceAtMost(2.5.dp.toPx())
        WaveformBars.forEachIndexed { index, bar ->
            val x = (index + 0.5f) * pitch
            val half = bar.dp.toPx() / 2f
            drawLine(
                OnboardingColors.Cherry, Offset(x, center.y - half), Offset(x, center.y + half),
                strokeWidth = stroke, cap = StrokeCap.Round, alpha = 0.25f,
            )
        }
    }
}

/** One deterministic grain tile per density, shared by every surface instead of one per measure. */
private object GrainTile {
    private var density = 0f
    private var path: Path? = null

    @Synchronized
    fun get(density: Float): Path {
        path?.let { if (this.density == density) return it }
        val tile = Path()
        repeat(420) { index ->
            val x = ((index * 863 + 27) % 997) / 997f * 440f * density
            val y = ((index * 571 + 91) % 991) / 991f * 560f * density
            val radius = (0.35f + (index % 4) * 0.12f) * density
            tile.addOval(Rect(Offset(x, y), radius))
        }
        this.density = density
        path = tile
        return tile
    }
}

/** Clean ~2% grain, only noticeable up close. Must sit after the surface's own clip. */
internal fun Modifier.paperGrain() = drawWithCache {
    val tile = GrainTile.get(density)
    onDrawBehind { drawPath(tile, OnboardingColors.Ink, alpha = 0.02f) }
}
