package com.luctify.android.ui.screens

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min

class KaraokeColorsTest {
    @Test
    fun darkArtworkCannotMakeKaraokeTextBlackOnBlack() {
        val artwork = darkColorScheme(
            primary = Color.Black,
            onPrimary = Color.Black,
            onSurface = Color.Black,
            surface = Color.Black,
            surfaceContainerHigh = Color.Black,
            primaryContainer = Color.Black,
            onPrimaryContainer = Color.Black,
            secondaryContainer = Color.Black,
            onSecondaryContainer = Color.Black,
        )

        val colors = karaokeColorScheme(artwork, dark = true)

        assertReadable(colors.onSurface, colors.surface)
        assertReadable(colors.onSurface, colors.surfaceContainerHigh)
        assertReadable(colors.onSurfaceVariant, colors.surfaceContainerLow)
        assertReadable(colors.onPrimary, colors.primary)
        assertReadable(colors.onPrimaryContainer, colors.primaryContainer)
        assertReadable(colors.onSecondaryContainer, colors.secondaryContainer)
    }

    @Test
    fun legibleArtworkAccentRemainsVisibleInLightMode() {
        val accent = Color(0xFF4B386F)
        val artwork = lightColorScheme(primary = accent, onPrimary = Color.White)

        val colors = karaokeColorScheme(artwork, dark = false)

        assertEquals(accent, colors.primary)
        assertReadable(colors.primary, colors.surfaceContainerHigh)
        assertReadable(colors.onSurface, colors.surface)
        assertReadable(colors.onSurfaceVariant, colors.surfaceContainerLow)
    }

    private fun assertReadable(foreground: Color, background: Color) {
        val a = foreground.luminance()
        val b = background.luminance()
        val ratio = (max(a, b) + 0.05f) / (min(a, b) + 0.05f)
        assertTrue("Expected 4.5:1 contrast, got $ratio", ratio >= 4.5f)
    }
}
