@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package moe.susil.sonora.ui.onboarding

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import moe.susil.sonora.R

/**
 * Colour tokens for "The First Track" onboarding. The pass is a fixed, printed object, so these
 * deliberately do not follow the dynamic app theme; the rest of the app is untouched.
 */
internal object OnboardingColors {
    // Ticket
    val Paper = Color(0xFFFAF5ED)
    val Stub = Color(0xFFF0E5D9)
    val Ink = Color(0xFF21191D)
    val Secondary = Color(0xFF75676D)
    // Slightly darker than the brief's #85767C so placeholder text reaches 4.5:1 on the field fill.
    val Muted = Color(0xFF7A6B71)
    val Cherry = Color(0xFF962B45)
    val DeepCherry = Color(0xFF731D34)
    val SoftCherry = Color(0xFFC76B7D)
    val Line = Color(0xFFD9C5C8)
    val Field = Color(0xFFFFF9F4)
    val FieldBorder = Color(0xFFDCCDD0)
    val ButtonText = Color(0xFFFFF7F5)
    val DisabledFill = Color(0xFFE6D8D2)
    val DisabledText = Color(0xFF88777A)
    val Perforation = Color(0xFFC6B0B2)

    // Atmosphere
    val BlackCherry = Color(0xFF240B1B)
    val DeepViolet = Color(0xFF24103D)
    val Raspberry = Color(0xFF701D40)
    val MidnightBlue = Color(0xFF15152D)
    val WarmCopper = Color(0xFF79422D)
    val DarkPlum = Color(0xFF3B1638)
    val NearBlackPurple = Color(0xFF170D26)
}

internal object OnboardingType {
    /** Fraunces Medium 500 / SemiBold 600 (soft, no wonk), instanced to static files to keep the APK small. */
    val Display = FontFamily(
        Font(R.font.pass_fraunces_medium, FontWeight.Medium, FontStyle.Normal),
        Font(R.font.pass_fraunces_semibold, FontWeight.SemiBold, FontStyle.Normal),
        Font(R.font.pass_fraunces_semibold_italic, FontWeight.SemiBold, FontStyle.Italic),
    )
    val Interface = FontFamily(
        listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold).map {
            Font(R.font.pass_jakarta, weight = it, variationSettings = FontVariation.Settings(FontVariation.weight(it.weight)))
        },
    )
    val Mono = FontFamily(
        Font(R.font.pass_space_mono_regular, FontWeight.Normal),
        Font(R.font.pass_space_mono, FontWeight.Bold),
    )

    fun display(
        size: Int,
        lineHeight: Int,
        italic: Boolean = false,
        weight: FontWeight = if (italic) FontWeight.SemiBold else FontWeight.Medium,
    ) = TextStyle(
        fontFamily = Display, fontWeight = weight,
        fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
        fontSize = size.sp, lineHeight = lineHeight.sp,
    )

    fun ui(
        size: Int,
        weight: FontWeight = FontWeight.Normal,
        lineHeight: Int = size + 5,
        letterSpacing: TextUnit = TextUnit.Unspecified,
    ) = TextStyle(
        fontFamily = Interface, fontWeight = weight, fontSize = size.sp,
        lineHeight = lineHeight.sp, letterSpacing = letterSpacing,
    )

    fun mono(size: Int, weight: FontWeight = FontWeight.Normal, letterSpacing: TextUnit = 0.8.sp) = TextStyle(
        fontFamily = Mono, fontWeight = weight, fontSize = size.sp,
        lineHeight = (size + 5).sp, letterSpacing = letterSpacing,
    )
}
