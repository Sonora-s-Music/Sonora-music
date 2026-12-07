package moe.susil.sonora.ui.screens

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** A cropped record pressed into the trailing edge of a Sonora surface. */
internal fun Modifier.recordGrooves(ink: Color, accent: Color, intensity: Float = 1f): Modifier = drawWithCache {
    val right = layoutDirection == LayoutDirection.Ltr
    val radius = (size.height * 0.72f).coerceAtMost(size.width * 0.48f)
    val spindle = Offset(if (right) size.width * 0.94f else size.width * 0.06f, size.height * 0.42f)
    val label = Brush.radialGradient(
        colors = listOf(accent.copy(alpha = 0.24f * intensity), accent.copy(alpha = 0f)),
        center = spindle,
        radius = radius.coerceAtLeast(1f),
    )
    val stroke = Stroke(width = 1.dp.toPx())
    onDrawBehind {
        drawCircle(label, radius = radius, center = spindle)
        for (groove in 3..10) {
            drawCircle(
                color = ink.copy(alpha = intensity * if (groove == 3 || groove == 10) 0.14f else 0.08f),
                radius = radius * groove / 10f,
                center = spindle,
                style = stroke,
            )
        }
        drawCircle(ink.copy(alpha = 0.22f * intensity), radius = 2.dp.toPx(), center = spindle)
    }
}

internal fun Modifier.drawRecordFace(ink: Color, accent: Color): Modifier = drawWithCache {
    val radius = size.minDimension / 2f
    val stroke = Stroke(width = 1.dp.toPx())
    onDrawBehind {
        for (groove in 4..11) {
            drawCircle(ink.copy(alpha = 0.13f), radius * groove / 12f, style = stroke)
        }
        drawCircle(accent.copy(alpha = 0.23f), radius * 0.27f)
        drawCircle(ink.copy(alpha = 0.36f), radius * 0.035f)
    }
}
