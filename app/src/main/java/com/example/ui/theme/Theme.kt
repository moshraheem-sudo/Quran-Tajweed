package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat
import com.example.data.preferences.ReadingThemeMode

val LocalMushafPalette = staticCompositionLocalOf {
    mushafPaletteFor(ReadingThemeMode.TRADITIONAL_MUSHAF)
}

val LocalReadingThemeMode = staticCompositionLocalOf {
    ReadingThemeMode.TRADITIONAL_MUSHAF
}

// Traditional Mushaf Ivory & Emerald-Gold Material 3 Scheme
private val TraditionalMushafColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3F2EB),
    onPrimaryContainer = EmeraldDeep,
    secondary = GoldDark,
    onSecondary = Color.White,
    secondaryContainer = GoldSoft,
    onSecondaryContainer = Color(0xFF4A3712),
    tertiary = NoorPrimaryNavy,
    onTertiary = Color.White,
    background = IvoryPaper,
    onBackground = InkDark,
    surface = IvoryCard,
    onSurface = InkDark,
    surfaceVariant = Color(0xFFF5EFE0),
    onSurfaceVariant = InkMuted,
    outline = Color(0xFFCBBBA0),
    outlineVariant = Color(0xFFE5DAC2),
)

// Noor Al-Atra Exact Theme 1: Icy Blue (#1B3A57, #0284C7, #EAF4FB, #FFFFFF, #F0F7FD, #D0E6F7)
private val NoorIcyBlueColorScheme = lightColorScheme(
    primary = NoorPrimaryNavy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9EEFC),
    onPrimaryContainer = NoorPrimaryNavy,
    secondary = NoorSkySecondary,
    onSecondary = Color.White,
    secondaryContainer = GoldSoft,
    onSecondaryContainer = Color(0xFF4A3712),
    tertiary = NoorSkySecondary,
    onTertiary = Color.White,
    background = NoorIcyBg,
    onBackground = NoorPrimaryNavy,
    surface = PearlCard,
    onSurface = NoorPrimaryNavy,
    surfaceVariant = NoorIcySurfaceVariant,
    onSurfaceVariant = SapphireMuted,
    outline = Color(0xFF9AC4E2),
    outlineVariant = NoorIcyOutline,
)

// Emerald Night Dark Theme (الأخضر الزمردي الليلي)
private val EmeraldDarkColorScheme = darkColorScheme(
    primary = EmeraldMintPrimary,
    onPrimary = EmeraldObsidianDeep,
    primaryContainer = Color(0xFF134E3D),
    onPrimaryContainer = Color(0xFFD1FAE5),
    secondary = EmeraldMintSecondary,
    onSecondary = EmeraldObsidianDeep,
    secondaryContainer = Color(0xFF174538),
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = EmeraldGoldBright,
    onTertiary = EmeraldObsidianDeep,
    background = EmeraldObsidianDeep,
    onBackground = Color(0xFFECFDF5),
    surface = EmeraldSurfaceCard,
    onSurface = Color(0xFFECFDF5),
    surfaceVariant = EmeraldSurfaceVariant,
    onSurfaceVariant = Color(0xFFA7D7C5),
    outline = Color(0xFF2D7A62),
    outlineVariant = EmeraldOutlineDark,
)

// Noor Al-Atra Exact Theme 2: Royal Dark Obsidian (#0B1120, #1E293B, #38BDF8, #60A5FA, #334155)
private val NoorRoyalDarkColorScheme = darkColorScheme(
    primary = NoorRoyalPrimary,
    onPrimary = Color(0xFF06131F),
    primaryContainer = Color(0xFF16324F),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = NoorRoyalSecondary,
    onSecondary = Color(0xFF071629),
    secondaryContainer = Color(0xFF1E2F49),
    onSecondaryContainer = Color(0xFFDBEAFE),
    tertiary = NoorGoldVibrant,
    onTertiary = NoorRoyalBg,
    background = NoorRoyalBg,
    onBackground = Color(0xFFF1F5F9),
    surface = NoorRoyalCard,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = NoorRoyalSurfaceVariant,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF475569),
    outlineVariant = NoorRoyalOutline,
)

private val SepiaColorScheme = lightColorScheme(
    primary = Color(0xFF6A4F33),
    onPrimary = SepiaPaper,
    primaryContainer = Color(0xFFE5D7BC),
    onPrimaryContainer = Color(0xFF3A2817),
    secondary = Color(0xFFB58E49),
    onSecondary = SepiaInk,
    secondaryContainer = Color(0xFFEDE1C5),
    onSecondaryContainer = Color(0xFF443115),
    tertiary = Color(0xFF4E3822),
    onTertiary = SepiaPaper,
    background = SepiaPaper,
    onBackground = SepiaInk,
    surface = Color(0xFFF8F2E4),
    onSurface = SepiaInk,
    surfaceVariant = SepiaSurface,
    onSurfaceVariant = Color(0xFF6B5946),
    outline = Color(0xFFCBBBA0),
    outlineVariant = Color(0xFFDFD3BC),
)

@Composable
fun TajweedQuranTheme(
    themeMode: ReadingThemeMode = ReadingThemeMode.TRADITIONAL_MUSHAF,
    content: @Composable () -> Unit,
) {
    val colorScheme = when (themeMode) {
        ReadingThemeMode.TRADITIONAL_MUSHAF -> TraditionalMushafColorScheme
        ReadingThemeMode.DAY_LIGHT -> NoorIcyBlueColorScheme
        ReadingThemeMode.EMERALD_DARK -> EmeraldDarkColorScheme
        ReadingThemeMode.NIGHT_DARK -> NoorRoyalDarkColorScheme
        ReadingThemeMode.SEPIA_PAPER -> SepiaColorScheme
    }
    val palette = mushafPaletteFor(themeMode)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !palette.isDark
                controller.isAppearanceLightNavigationBars = !palette.isDark
            }
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalMushafPalette provides palette,
        LocalReadingThemeMode provides themeMode,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}
