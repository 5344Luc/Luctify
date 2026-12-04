package com.metrolist.shared.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class LuctifyAccent(
    val color: Color,
    val onColor: Color,
    val containerDark: Color,
    val onContainerDark: Color,
) {
    GREEN(
        color = Color(0xFF22C55E),
        onColor = Color(0xFF042211),
        containerDark = Color(0xFF14532D),
        onContainerDark = Color(0xFFDCFCE7),
    ),
    AMBER(
        color = Color(0xFFF5A30A),
        onColor = Color(0xFF1A1200),
        containerDark = Color(0xFF78350F),
        onContainerDark = Color(0xFFFEF3C7),
    ),
    CYAN(
        color = Color(0xFF06B6D4),
        onColor = Color(0xFF042F2E),
        containerDark = Color(0xFF164E63),
        onContainerDark = Color(0xFFCFFAFE),
    ),
    VIOLET(
        color = Color(0xFFA855F7),
        onColor = Color(0xFF1E0533),
        containerDark = Color(0xFF581C87),
        onContainerDark = Color(0xFFF3E8FF),
    ),
    ROSE(
        color = Color(0xFFF43F5E),
        onColor = Color(0xFF2D0610),
        containerDark = Color(0xFF881337),
        onContainerDark = Color(0xFFFFE4E6),
    ),
    SKY(
        color = Color(0xFF38BDF8),
        onColor = Color(0xFF082F49),
        containerDark = Color(0xFF0C4A6E),
        onContainerDark = Color(0xFFE0F2FE),
    ),
    LIME(
        color = Color(0xFF84CC16),
        onColor = Color(0xFF1A2E05),
        containerDark = Color(0xFF365314),
        onContainerDark = Color(0xFFECFCCB),
    ),
    CORAL(
        color = Color(0xFFFB923C),
        onColor = Color(0xFF2B1103),
        containerDark = Color(0xFF7C2D12),
        onContainerDark = Color(0xFFFFEDD5),
    ),
}

enum class LuctifyDarkTheme(
    val background: Color,
    val surface: Color,
    val surfaceContainerLowest: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val outlineVariant: Color,
) {
    // DaisyUI Night
    NIGHT(
        background = Color(0xFF0F172A),
        surface = Color(0xFF0F172A),
        surfaceContainerLowest = Color(0xFF0B1120),
        surfaceContainerLow = Color(0xFF151F34),
        surfaceContainer = Color(0xFF1E293B),
        surfaceContainerHigh = Color(0xFF27354A),
        surfaceContainerHighest = Color(0xFF334155),
        onSurface = Color(0xFFE2E8F0),
        onSurfaceVariant = Color(0xFF94A3B8),
        outline = Color(0xFF475569),
        outlineVariant = Color(0xFF334155),
    ),

    // DaisyUI Dim
    DIM(
        background = Color(0xFF2A303C),
        surface = Color(0xFF2A303C),
        surfaceContainerLowest = Color(0xFF20252F),
        surfaceContainerLow = Color(0xFF242933),
        surfaceContainer = Color(0xFF2E3542),
        surfaceContainerHigh = Color(0xFF363E4D),
        surfaceContainerHighest = Color(0xFF40495B),
        onSurface = Color(0xFFDCE2EC),
        onSurfaceVariant = Color(0xFF9CA6B8),
        outline = Color(0xFF566075),
        outlineVariant = Color(0xFF414A5C),
    ),

    // DaisyUI Forest
    FOREST(
        background = Color(0xFF171212),
        surface = Color(0xFF171212),
        surfaceContainerLowest = Color(0xFF110D0D),
        surfaceContainerLow = Color(0xFF1D1717),
        surfaceContainer = Color(0xFF241D1D),
        surfaceContainerHigh = Color(0xFF2E2525),
        surfaceContainerHighest = Color(0xFF3A2F2F),
        onSurface = Color(0xFFE7E5E4),
        onSurfaceVariant = Color(0xFFA8A29E),
        outline = Color(0xFF574C4C),
        outlineVariant = Color(0xFF3D3434),
    ),

    // DaisyUI Dracula
    DRACULA(
        background = Color(0xFF282A36),
        surface = Color(0xFF282A36),
        surfaceContainerLowest = Color(0xFF1E2029),
        surfaceContainerLow = Color(0xFF232530),
        surfaceContainer = Color(0xFF303341),
        surfaceContainerHigh = Color(0xFF383C4D),
        surfaceContainerHighest = Color(0xFF44475A),
        onSurface = Color(0xFFF8F8F2),
        onSurfaceVariant = Color(0xFFBDC3D6),
        outline = Color(0xFF6272A4),
        outlineVariant = Color(0xFF4D5166),
    ),

    // DaisyUI Sunset
    SUNSET(
        background = Color(0xFF121C22),
        surface = Color(0xFF121C22),
        surfaceContainerLowest = Color(0xFF0D151A),
        surfaceContainerLow = Color(0xFF16222A),
        surfaceContainer = Color(0xFF1C2A34),
        surfaceContainerHigh = Color(0xFF233440),
        surfaceContainerHighest = Color(0xFF2C404E),
        onSurface = Color(0xFFD9E4EC),
        onSurfaceVariant = Color(0xFF94A8B8),
        outline = Color(0xFF476072),
        outlineVariant = Color(0xFF304554),
    ),

    // DaisyUI Abyss
    ABYSS(
        background = Color(0xFF00141A),
        surface = Color(0xFF00141A),
        surfaceContainerLowest = Color(0xFF000E12),
        surfaceContainerLow = Color(0xFF031D25),
        surfaceContainer = Color(0xFF072630),
        surfaceContainerHigh = Color(0xFF0D313D),
        surfaceContainerHighest = Color(0xFF143E4C),
        onSurface = Color(0xFFD8F3DC),
        onSurfaceVariant = Color(0xFF8FB9A8),
        outline = Color(0xFF255C6E),
        outlineVariant = Color(0xFF184757),
    ),
}

@Immutable
data class LuctifyAccentPalette(
    val accent: Color = LuctifyAccent.AMBER.color,
    val onAccent: Color = LuctifyAccent.AMBER.onColor,
)

val LocalLuctifyAccent = staticCompositionLocalOf { LuctifyAccentPalette() }

@Composable
fun luctifyAccent(): Color = LocalLuctifyAccent.current.accent

@Composable
fun luctifyOnAccent(): Color = LocalLuctifyAccent.current.onAccent

fun ColorScheme.withDaisyDarkTheme(
    darkTheme: LuctifyDarkTheme,
    accent: LuctifyAccent?,
    pureBlack: Boolean = false,
): ColorScheme {
    val withSurfaces =
        copy(
            secondaryContainer = darkTheme.surfaceContainerHigh,
            onSecondaryContainer = darkTheme.onSurface,
            background = darkTheme.background,
            onBackground = darkTheme.onSurface,
            surface = darkTheme.surface,
            onSurface = darkTheme.onSurface,
            surfaceVariant = darkTheme.surfaceContainer,
            onSurfaceVariant = darkTheme.onSurfaceVariant,
            surfaceContainerLowest = darkTheme.surfaceContainerLowest,
            surfaceContainerLow = darkTheme.surfaceContainerLow,
            surfaceContainer = darkTheme.surfaceContainer,
            surfaceContainerHigh = darkTheme.surfaceContainerHigh,
            surfaceContainerHighest = darkTheme.surfaceContainerHighest,
            outline = darkTheme.outline,
            outlineVariant = darkTheme.outlineVariant,
        )
    val styled =
        if (accent != null) {
            withSurfaces.copy(
                primary = accent.color,
                onPrimary = accent.onColor,
                primaryContainer = accent.containerDark,
                onPrimaryContainer = accent.onContainerDark,
                secondary = accent.color.copy(alpha = 0.85f),
                onSecondary = accent.onColor,
            )
        } else {
            withSurfaces
        }
    return if (pureBlack) styled.pureBlack() else styled
}
