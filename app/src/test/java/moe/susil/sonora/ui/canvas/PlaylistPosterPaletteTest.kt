package moe.susil.sonora.ui.canvas

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistPosterPaletteTest {

    private val darkArtwork = ExtractedArtworkColors(
        dominant = 0xFF1F2A44.toInt(),
        vibrant = 0xFFE64833.toInt(),
        muted = 0xFF536079.toInt(),
        darkMuted = 0xFF111622.toInt(),
        lightVibrant = 0xFFFF9885.toInt(),
        isLightArtwork = false,
    )

    private val lightArtwork = ExtractedArtworkColors(
        dominant = 0xFFE8DFD5.toInt(),
        vibrant = 0xFFC2593F.toInt(),
        muted = 0xFF9C9187.toInt(),
        darkMuted = 0xFF3E3731.toInt(),
        lightVibrant = 0xFFF7C9B6.toInt(),
        isLightArtwork = true,
    )

    @Test
    fun allStylesAndColorModesGuaranteeTextContrast() {
        val artworks = listOf(darkArtwork, lightArtwork)
        val appThemes = listOf(true, false)

        for (extracted in artworks) {
            for (style in PlaylistPosterStyle.entries) {
                for (mode in PlaylistColorMode.entries) {
                    for (appDark in appThemes) {
                        val palette = buildPosterPalette(
                            extracted = extracted,
                            style = style,
                            colorMode = mode,
                            appDarkTheme = appDark,
                            customColorArgb = 0xFFFACC15.toInt(),
                        )
                        val midBg = blendArgb(palette.ambientMid, palette.ambientBottom, 0.45f)
                        val primaryRatio = contrastRatio(palette.primaryText, midBg)
                        val secondaryRatio = contrastRatio(palette.secondaryText, midBg)
                        val mutedRatio = contrastRatio(palette.mutedText, midBg)

                        assertTrue(
                            "Primary contrast too low ($primaryRatio) for $style / $mode / dark=$appDark",
                            primaryRatio >= 6.5,
                        )
                        assertTrue(
                            "Secondary contrast too low ($secondaryRatio) for $style / $mode / dark=$appDark",
                            secondaryRatio >= 4.4,
                        )
                        assertTrue(
                            "Muted contrast too low ($mutedRatio) for $style / $mode / dark=$appDark",
                            mutedRatio >= 4.3,
                        )
                    }
                }
            }
        }
    }

    @Test
    fun darkAndLightModesSelectMatchingBrandingContrast() {
        val dark = buildPosterPalette(
            extracted = darkArtwork,
            style = PlaylistPosterStyle.CINEMATIC,
            colorMode = PlaylistColorMode.DARK,
            appDarkTheme = false,
        )
        assertTrue(dark.isDarkBackground)
        assertTrue(dark.useLightLogo)

        val light = buildPosterPalette(
            extracted = lightArtwork,
            style = PlaylistPosterStyle.MINIMAL,
            colorMode = PlaylistColorMode.LIGHT,
            appDarkTheme = true,
        )
        assertFalse(light.isDarkBackground)
        assertFalse(light.useLightLogo)
    }
}
