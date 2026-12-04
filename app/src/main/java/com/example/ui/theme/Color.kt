package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.data.preferences.ReadingThemeMode

// Official Noor Al-Atra Exact Theme Tokens — Icy Blue & Royal Dark (Obsidian)
val NoorPrimaryNavy = Color(0xFF1B3A57)
val NoorSkySecondary = Color(0xFF0284C7)
val NoorIcyBg = Color(0xFFEAF4FB)
val NoorIcySurfaceVariant = Color(0xFFF0F7FD)
val NoorIcyOutline = Color(0xFFD0E6F7)

val NoorGoldVibrant = Color(0xFFFBBF24)
val NoorGoldDark = Color(0xFFD97706)

val NoorRoyalPrimary = Color(0xFF38BDF8)
val NoorRoyalSecondary = Color(0xFF60A5FA)
val NoorRoyalBg = Color(0xFF0B1120)
val NoorRoyalCard = Color(0xFF1E293B)
val NoorRoyalSurfaceVariant = Color(0xFF162235)
val NoorRoyalOutline = Color(0xFF334155)

// Unified Sky-Azure & Royal Sapphire Identity Tokens (aligned with Noor Al-Atra Icy Blue)
val SapphireDeep = NoorPrimaryNavy
val SapphirePrimary = NoorSkySecondary
val SkyLuminous = Color(0xFF38BDF8)
val SkyMistTop = Color(0xFFC8E6FB)
val SkyMistMid = NoorIcyBg
val SkyMistBottom = Color(0xFFF3F9FE)
val SkySoftTint = NoorIcySurfaceVariant
val SkyBorder = NoorIcyOutline
val PearlCard = Color(0xFFFFFFFF)
val SapphireInk = NoorPrimaryNavy
val SapphireMuted = Color(0xFF4F6B85)

// Dome Gold Accents
val GoldAccent = Color(0xFFC9A24B)
val GoldDomeBright = NoorGoldVibrant
val GoldSoft = Color(0xFFF6EEDB)
val GoldDark = Color(0xFF9A762F)

// Celestial Royal Dark Aliases (aligned with Noor Al-Atra Royal Dark)
val NightBackground = NoorRoyalBg
val NightSurface = NoorRoyalCard
val NightCardSurface = NoorRoyalSurfaceVariant
val NightText = Color(0xFFF1F5F9)
val NightMuted = Color(0xFF94A3B8)

// Authentic Mushaf Reading Paper Tokens (Traditional Ivory, Sepia, Day White)
val EmeraldDeep = Color(0xFF104C3B)
val EmeraldPrimary = Color(0xFF176B50)
val EmeraldSoft = Color(0xFFE7F3EE)
val EmeraldObsidianDeep = Color(0xFF061B16)
val EmeraldObsidianOuter = Color(0xFF04120E)
val EmeraldSurfaceCard = Color(0xFF0B2B22)
val EmeraldSurfaceVariant = Color(0xFF10382C)
val EmeraldOutlineDark = Color(0xFF215E4B)
val EmeraldMintPrimary = Color(0xFF4BE0A8)
val EmeraldMintSecondary = Color(0xFF34D399)
val EmeraldGoldBright = Color(0xFFEBC351)
val IvoryPaper = Color(0xFFFDF8E9)
val IvoryCard = Color(0xFFFFFCF3)
val InkDark = Color(0xFF171711)
val InkMuted = Color(0xFF5A5B52)
val SepiaPaper = Color(0xFFF4ECD8)
val SepiaSurface = Color(0xFFECE2C8)
val SepiaInk = Color(0xFF2B2118)
val DayBackground = Color(0xFFFFFFFF)
val DaySurface = NoorIcySurfaceVariant

/**
 * Decoupled Mushaf surface, ornament, toolbar, and bottom audio-player palette
 * for all 5 themes (Traditional Ivory, Noor Al-Atra Icy Blue, Emerald Dark, Royal Dark Obsidian, & Sepia Paper).
 * Tajweed rule colors are intentionally kept independent in TajweedEngine.
 */
@Immutable
data class MushafPalette(
    val pageBackground: Color,
    val pageOuterBackground: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val ornamentPrimary: Color,
    val ornamentGold: Color,
    val surahBannerBg: Color,
    val surahBannerBorder: Color,
    val surahBannerText: Color,
    val surahWingBg: Color,
    val surahWingText: Color,
    val ayahNumberAccent: Color,
    val ayahHighlightBg: Color,
    val toolbarContainer: Color,
    val toolbarContent: Color,
    val appHeaderContainer: Color,
    val appHeaderContent: Color,
    val audioCardContainer: Color,
    val audioCardContent: Color,
    val audioCardSecondary: Color,
    val audioCardBorder: Color,
    val audioCardControlBg: Color,
    val audioCardPlayBg: Color,
    val audioCardPlayIcon: Color,
    val isDark: Boolean,
)

fun mushafPaletteFor(mode: ReadingThemeMode): MushafPalette = when (mode) {
    ReadingThemeMode.TRADITIONAL_MUSHAF -> MushafPalette(
        pageBackground = Color(0xFFFFFDF5),
        pageOuterBackground = Color(0xFFF6EFE0),
        textPrimary = Color(0xFF000000),
        textSecondary = Color(0xFF5B4320),
        ornamentPrimary = Color(0xFF1B5E3A),
        ornamentGold = GoldAccent,
        surahBannerBg = Color(0xFFF4ECDA),
        surahBannerBorder = Color(0xFF1B5E3A),
        surahBannerText = Color(0xFF171711),
        surahWingBg = Color(0xFF1B5E3A),
        surahWingText = Color(0xFFFFFDF5),
        ayahNumberAccent = Color(0xFF56A977),
        ayahHighlightBg = Color(0x3DC6A45D),
        toolbarContainer = Color(0xFFD6EEFD),
        toolbarContent = Color(0xFF0E3B63),
        appHeaderContainer = NoorPrimaryNavy,
        appHeaderContent = Color.White,
        audioCardContainer = Color(0xFFFAF3DF),
        audioCardContent = Color(0xFF1D1A12),
        audioCardSecondary = Color(0xFF1B5E3A),
        audioCardBorder = Color(0xFFC49E48),
        audioCardControlBg = Color(0xFFEDE2C4),
        audioCardPlayBg = Color(0xFF1B5E3A),
        audioCardPlayIcon = Color(0xFFFFFDF5),
        isDark = false,
    )

    // Noor Al-Atra Signature Theme 1: Icy Blue (#1B3A57, #0284C7, #EAF4FB, #FFFFFF)
    ReadingThemeMode.DAY_LIGHT -> MushafPalette(
        pageBackground = DayBackground,
        pageOuterBackground = NoorIcyBg,
        textPrimary = NoorPrimaryNavy,
        textSecondary = SapphireMuted,
        ornamentPrimary = NoorSkySecondary,
        ornamentGold = GoldAccent,
        surahBannerBg = NoorIcySurfaceVariant,
        surahBannerBorder = NoorSkySecondary,
        surahBannerText = NoorPrimaryNavy,
        surahWingBg = Color(0xFFDDEEFB),
        surahWingText = NoorPrimaryNavy,
        ayahNumberAccent = NoorSkySecondary,
        ayahHighlightBg = Color(0x300284C7),
        toolbarContainer = Color(0xFFD6EEFD),
        toolbarContent = Color(0xFF0E3B63),
        appHeaderContainer = NoorPrimaryNavy,
        appHeaderContent = Color.White,
        audioCardContainer = PearlCard,
        audioCardContent = NoorPrimaryNavy,
        audioCardSecondary = NoorSkySecondary,
        audioCardBorder = NoorIcyOutline,
        audioCardControlBg = NoorIcyBg,
        audioCardPlayBg = NoorPrimaryNavy,
        audioCardPlayIcon = Color.White,
        isDark = false,
    )

    // Signature Theme 2: Emerald Dark (الأخضر الزمردي الليلي)
    ReadingThemeMode.EMERALD_DARK -> MushafPalette(
        pageBackground = EmeraldObsidianDeep,
        pageOuterBackground = EmeraldObsidianOuter,
        textPrimary = Color(0xFFECFDF5),
        textSecondary = Color(0xFFA7D7C5),
        ornamentPrimary = EmeraldMintPrimary,
        ornamentGold = EmeraldGoldBright,
        surahBannerBg = EmeraldSurfaceCard,
        surahBannerBorder = EmeraldMintSecondary,
        surahBannerText = Color(0xFFD1FAE5),
        surahWingBg = Color(0xFF0E3429),
        surahWingText = Color(0xFFECFDF5),
        ayahNumberAccent = EmeraldGoldBright,
        ayahHighlightBg = Color(0x3834D399),
        toolbarContainer = EmeraldSurfaceCard,
        toolbarContent = Color(0xFFECFDF5),
        appHeaderContainer = EmeraldSurfaceCard,
        appHeaderContent = Color(0xFFECFDF5),
        audioCardContainer = EmeraldSurfaceCard,
        audioCardContent = Color(0xFFECFDF5),
        audioCardSecondary = EmeraldMintPrimary,
        audioCardBorder = EmeraldOutlineDark,
        audioCardControlBg = EmeraldSurfaceVariant,
        audioCardPlayBg = EmeraldMintPrimary,
        audioCardPlayIcon = EmeraldObsidianDeep,
        isDark = true,
    )

    // Noor Al-Atra Signature Theme 3: Royal Dark Obsidian (#0B1120, #1E293B, #38BDF8, #60A5FA)
    ReadingThemeMode.NIGHT_DARK -> MushafPalette(
        pageBackground = NoorRoyalBg,
        pageOuterBackground = Color(0xFF060A14),
        textPrimary = Color(0xFFF1F5F9),
        textSecondary = Color(0xFF94A3B8),
        ornamentPrimary = NoorRoyalPrimary,
        ornamentGold = NoorGoldVibrant,
        surahBannerBg = NoorRoyalCard,
        surahBannerBorder = NoorRoyalPrimary,
        surahBannerText = Color(0xFFE0F2FE),
        surahWingBg = Color(0xFF162235),
        surahWingText = Color(0xFFF1F5F9),
        ayahNumberAccent = NoorRoyalPrimary,
        ayahHighlightBg = Color(0x3838BDF8),
        toolbarContainer = Color(0xFF0F2138),
        toolbarContent = Color(0xFFF1F5F9),
        appHeaderContainer = NoorRoyalCard,
        appHeaderContent = Color.White,
        audioCardContainer = NoorRoyalCard,
        audioCardContent = Color(0xFFF1F5F9),
        audioCardSecondary = NoorRoyalPrimary,
        audioCardBorder = NoorRoyalOutline,
        audioCardControlBg = NoorRoyalSurfaceVariant,
        audioCardPlayBg = NoorRoyalPrimary,
        audioCardPlayIcon = NoorRoyalBg,
        isDark = true,
    )

    ReadingThemeMode.SEPIA_PAPER -> MushafPalette(
        pageBackground = SepiaPaper,
        pageOuterBackground = Color(0xFFE6DAC0),
        textPrimary = SepiaInk,
        textSecondary = Color(0xFF6B5946),
        ornamentPrimary = Color(0xFF6A4F33),
        ornamentGold = Color(0xFFB58E49),
        surahBannerBg = Color(0xFFE9DEC5),
        surahBannerBorder = Color(0xFF8C6B43),
        surahBannerText = Color(0xFF3E2D1C),
        surahWingBg = Color(0xFFDFCFAF),
        surahWingText = SepiaInk,
        ayahNumberAccent = Color(0xFF7D5C34),
        ayahHighlightBg = Color(0x38B58E49),
        toolbarContainer = Color(0xFFE9DBBF),
        toolbarContent = Color(0xFF3E2D1C),
        appHeaderContainer = Color(0xFF4E3822),
        appHeaderContent = SepiaPaper,
        audioCardContainer = Color(0xFFEDE1C7),
        audioCardContent = SepiaInk,
        audioCardSecondary = Color(0xFF6A4F33),
        audioCardBorder = Color(0xFFB58E49),
        audioCardControlBg = Color(0xFFE0D0AE),
        audioCardPlayBg = Color(0xFF6A4F33),
        audioCardPlayIcon = SepiaPaper,
        isDark = false,
    )
}
