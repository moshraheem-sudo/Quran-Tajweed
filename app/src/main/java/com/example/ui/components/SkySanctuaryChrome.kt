package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.preferences.ReadingThemeMode
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.LocalReadingThemeMode

@Immutable
data class SkySanctuaryPalette(
    val isDark: Boolean,
    val pageContainerBg: Color,
    val pageGradientColors: List<Color>,
    val inkPrimary: Color,
    val inkSubtitle: Color,
    val inkBody: Color,
    val inkMuted: Color,
    val sapphireHeroBase: Color,
    val sapphireHeroBorder: Color,
    val sapphireAccent: Color,
    val sapphireDeepAccent: Color,
    val sapphireIconTint: Color,
    val sapphireButtonGradient: List<Color>,
    val skyPillGradient: List<Color>,
    val skyPillBorder: Color,
    val pearlCardBg: Color,
    val pearlCardBorder: Color,
    val pearlCardStrongBorder: Color,
    val frostedButtonBg: Color,
    val frostedButtonBorder: Color,
    val icyBadgeBg: Color,
    val icyChipBg: Color,
    val icyChipBorder: Color,
    val icyInsetBg: Color,
    val goldOrnament: Color,
    val goldHighlight: Color,
    val goldTextAccent: Color,
    val emeraldSuccess: Color,
    val dangerRed: Color,
    val heroPillBg: Color,
    val heroPillBorder: Color,
    val heroPillText: Color,
    val heroPillIconTint: Color,
    val heroCtaGradient: List<Color>,
    val heroCtaBorder: Color,
    val headerImageAlpha: Float,
    val headerScrimColor: Color,
    val headerBottomFade: Color,
    val bottomLatticeAlpha: Float,
    val heroCardScrimColor: Color,
)

private val TraditionalMushafSkyPalette = SkySanctuaryPalette(
    isDark = false,
    pageContainerBg = Color(0xFFF6F1E3),
    pageGradientColors = listOf(Color(0xFFEFE6CE), Color(0xFFF5EFE0), Color(0xFFFCF8ED)),
    inkPrimary = Color(0xFF173A2C),
    inkSubtitle = Color(0xFF5A5B4C),
    inkBody = Color(0xFF2C4237),
    inkMuted = Color(0xFF6B6A5A),
    sapphireHeroBase = Color(0xFF124D3C),
    sapphireHeroBorder = Color(0xFFD8C292),
    sapphireAccent = Color(0xFF176B50),
    sapphireDeepAccent = Color(0xFF104C3B),
    sapphireIconTint = Color(0xFF176B50),
    sapphireButtonGradient = listOf(Color(0xFF197557), Color(0xFF0E4B39)),
    skyPillGradient = listOf(Color(0xFFF6ECD1), Color(0xFFE7D3A3)),
    skyPillBorder = Color(0xFFD5BC84),
    pearlCardBg = Color(0xFFFFFDF7).copy(alpha = 0.97f),
    pearlCardBorder = Color(0xFFE6D9BC),
    pearlCardStrongBorder = Color(0xFFD8C59B),
    frostedButtonBg = Color(0xFFFFFDF7).copy(alpha = 0.92f),
    frostedButtonBorder = Color(0xFFDECBA0),
    icyBadgeBg = Color(0xFFEAF4EE),
    icyChipBg = Color(0xFFE7F3EC).copy(alpha = 0.94f),
    icyChipBorder = Color(0xFFC4DFCF),
    icyInsetBg = Color(0xFFFBF6E9),
    goldOrnament = Color(0xFFC99B3B),
    goldHighlight = Color(0xFFF4CA64),
    goldTextAccent = Color(0xFF8C6419),
    emeraldSuccess = Color(0xFF16876B),
    dangerRed = Color(0xFFB71C1C),
    heroPillBg = Color(0xFFFFFDF6).copy(alpha = 0.95f),
    heroPillBorder = Color(0xFFE9D8AE),
    heroPillText = Color(0xFF173A2C),
    heroPillIconTint = Color(0xFF176B50),
    heroCtaGradient = listOf(Color(0xFFFFFDF7), Color(0xFFF3E9D0)),
    heroCtaBorder = Color(0xFFE9D8AE),
    headerImageAlpha = 0.85f,
    headerScrimColor = Color(0xFFF6EFDB).copy(alpha = 0.24f),
    headerBottomFade = Color(0xFFF5EFE0),
    bottomLatticeAlpha = 0.42f,
    heroCardScrimColor = Color(0xFF0F3D2F).copy(alpha = 0.36f),
)

private val DayLightSkyPalette = SkySanctuaryPalette(
    isDark = false,
    pageContainerBg = Color(0xFFEAF6FD),
    pageGradientColors = listOf(Color(0xFFDCF0FC), Color(0xFFEDF7FE), Color(0xFFF6FBFF)),
    inkPrimary = Color(0xFF0E3B63),
    inkSubtitle = Color(0xFF47637B),
    inkBody = Color(0xFF2B4964),
    inkMuted = Color(0xFF5A7691),
    sapphireHeroBase = Color(0xFF0D5A9A),
    sapphireHeroBorder = Color(0xFFB3DCF6),
    sapphireAccent = Color(0xFF1577BE),
    sapphireDeepAccent = Color(0xFF1267A8),
    sapphireIconTint = Color(0xFF1162A3),
    sapphireButtonGradient = listOf(Color(0xFF1469AC), Color(0xFF0B4374)),
    skyPillGradient = listOf(Color(0xFFCFE8FA), Color(0xFF9FD1F4)),
    skyPillBorder = Color(0xFFB3D8F3),
    pearlCardBg = Color.White.copy(alpha = 0.96f),
    pearlCardBorder = Color(0xFFD6E9F8),
    pearlCardStrongBorder = Color(0xFFC4DFF2),
    frostedButtonBg = Color.White.copy(alpha = 0.88f),
    frostedButtonBorder = Color(0xFFC5E3F6),
    icyBadgeBg = Color(0xFFE4F2FC),
    icyChipBg = Color(0xFFD6ECFB).copy(alpha = 0.92f),
    icyChipBorder = Color(0xFFBAE0F7),
    icyInsetBg = Color(0xFFF6FBFF),
    goldOrnament = Color(0xFFD6A44C),
    goldHighlight = Color(0xFFF4CA64),
    goldTextAccent = Color(0xFF946610),
    emeraldSuccess = Color(0xFF16876B),
    dangerRed = Color(0xFFB71C1C),
    heroPillBg = Color.White.copy(alpha = 0.93f),
    heroPillBorder = Color.White.copy(alpha = 0.82f),
    heroPillText = Color(0xFF0E3B63),
    heroPillIconTint = Color(0xFF1162A3),
    heroCtaGradient = listOf(Color.White, Color(0xFFDFF1FD)),
    heroCtaBorder = Color.White,
    headerImageAlpha = 1f,
    headerScrimColor = Color.Transparent,
    headerBottomFade = Color(0xFFEDF7FE),
    bottomLatticeAlpha = 0.84f,
    heroCardScrimColor = Color.Transparent,
)

private val EmeraldDarkSkyPalette = SkySanctuaryPalette(
    isDark = true,
    pageContainerBg = Color(0xFF061B16),
    pageGradientColors = listOf(Color(0xFF06231C), Color(0xFF08271E), Color(0xFF041410)),
    inkPrimary = Color(0xFFECFDF5),
    inkSubtitle = Color(0xFFA7D7C5),
    inkBody = Color(0xFFD1FAE5),
    inkMuted = Color(0xFF7CBBA5),
    sapphireHeroBase = Color(0xFF0A3D2E),
    sapphireHeroBorder = Color(0xFF28725A),
    sapphireAccent = Color(0xFF4BE0A8),
    sapphireDeepAccent = Color(0xFF34D399),
    sapphireIconTint = Color(0xFF6EE7B7),
    sapphireButtonGradient = listOf(Color(0xFF177E5B), Color(0xFF0D523B)),
    skyPillGradient = listOf(Color(0xFF144B3A), Color(0xFF0C3428)),
    skyPillBorder = Color(0xFF28735A),
    pearlCardBg = Color(0xFF0B2B22).copy(alpha = 0.96f),
    pearlCardBorder = Color(0xFF1D5443),
    pearlCardStrongBorder = Color(0xFF2B6F5A),
    frostedButtonBg = Color(0xFF0E352A).copy(alpha = 0.90f),
    frostedButtonBorder = Color(0xFF286C56),
    icyBadgeBg = Color(0xFF123F32),
    icyChipBg = Color(0xFF10382C).copy(alpha = 0.95f),
    icyChipBorder = Color(0xFF256550),
    icyInsetBg = Color(0xFF08221B),
    goldOrnament = Color(0xFFEBC351),
    goldHighlight = Color(0xFFF6D878),
    goldTextAccent = Color(0xFFEBC351),
    emeraldSuccess = Color(0xFF34D399),
    dangerRed = Color(0xFFF87171),
    heroPillBg = Color(0xFF0A2E24).copy(alpha = 0.93f),
    heroPillBorder = Color(0xFFEBC351).copy(alpha = 0.45f),
    heroPillText = Color(0xFFECFDF5),
    heroPillIconTint = Color(0xFFEBC351),
    heroCtaGradient = listOf(Color(0xFF155743), Color(0xFF0E3B2E)),
    heroCtaBorder = Color(0xFF4BE0A8).copy(alpha = 0.50f),
    headerImageAlpha = 0.36f,
    headerScrimColor = Color(0xFF061E18).copy(alpha = 0.60f),
    headerBottomFade = Color(0xFF08271E),
    bottomLatticeAlpha = 0.18f,
    heroCardScrimColor = Color(0xFF06271E).copy(alpha = 0.44f),
)

private val NightDarkSkyPalette = SkySanctuaryPalette(
    isDark = true,
    pageContainerBg = Color(0xFF0B1120),
    pageGradientColors = listOf(Color(0xFF0E2138), Color(0xFF111C2E), Color(0xFF0B1120)),
    inkPrimary = Color(0xFFF1F5F9),
    inkSubtitle = Color(0xFFA9C2D9),
    inkBody = Color(0xFFDCEBF8),
    inkMuted = Color(0xFF8CA5BE),
    sapphireHeroBase = Color(0xFF0E2A47),
    sapphireHeroBorder = Color(0xFF2D5580),
    sapphireAccent = Color(0xFF38BDF8),
    sapphireDeepAccent = Color(0xFF7CC8FA),
    sapphireIconTint = Color(0xFF7CC8FA),
    sapphireButtonGradient = listOf(Color(0xFF1E77BA), Color(0xFF114B7F)),
    skyPillGradient = listOf(Color(0xFF1E3A5C), Color(0xFF152C47)),
    skyPillBorder = Color(0xFF355982),
    pearlCardBg = Color(0xFF15263B).copy(alpha = 0.96f),
    pearlCardBorder = Color(0xFF27405E),
    pearlCardStrongBorder = Color(0xFF335276),
    frostedButtonBg = Color(0xFF172B44).copy(alpha = 0.88f),
    frostedButtonBorder = Color(0xFF334E70),
    icyBadgeBg = Color(0xFF1E3755),
    icyChipBg = Color(0xFF1A3350).copy(alpha = 0.94f),
    icyChipBorder = Color(0xFF31537A),
    icyInsetBg = Color(0xFF101F33),
    goldOrnament = Color(0xFFFBBF24),
    goldHighlight = Color(0xFFFCD34D),
    goldTextAccent = Color(0xFFFBBF24),
    emeraldSuccess = Color(0xFF34D399),
    dangerRed = Color(0xFFF87171),
    heroPillBg = Color(0xFF13263E).copy(alpha = 0.92f),
    heroPillBorder = Color(0xFF38BDF8).copy(alpha = 0.42f),
    heroPillText = Color(0xFFF1F5F9),
    heroPillIconTint = Color(0xFF7CC8FA),
    heroCtaGradient = listOf(Color(0xFF1E3E66), Color(0xFF142D4C)),
    heroCtaBorder = Color(0xFF4FB6F5).copy(alpha = 0.55f),
    headerImageAlpha = 0.34f,
    headerScrimColor = Color(0xFF0B1A2D).copy(alpha = 0.58f),
    headerBottomFade = Color(0xFF111C2E),
    bottomLatticeAlpha = 0.16f,
    heroCardScrimColor = Color(0xFF091D34).copy(alpha = 0.42f),
)

private val SepiaPaperSkyPalette = SkySanctuaryPalette(
    isDark = false,
    pageContainerBg = Color(0xFFF1E7D2),
    pageGradientColors = listOf(Color(0xFFE6D6BA), Color(0xFFF1E7D2), Color(0xFFF7F0E1)),
    inkPrimary = Color(0xFF3E2D1C),
    inkSubtitle = Color(0xFF6B5338),
    inkBody = Color(0xFF4D3924),
    inkMuted = Color(0xFF7C6449),
    sapphireHeroBase = Color(0xFF5D401E),
    sapphireHeroBorder = Color(0xFFCAAE7E),
    sapphireAccent = Color(0xFF8C6233),
    sapphireDeepAccent = Color(0xFF6F4D26),
    sapphireIconTint = Color(0xFF7D5D33),
    sapphireButtonGradient = listOf(Color(0xFF8C6536), Color(0xFF634522)),
    skyPillGradient = listOf(Color(0xFFEFE1C6), Color(0xFFDFC89F)),
    skyPillBorder = Color(0xFFCEB384),
    pearlCardBg = Color(0xFFFCF7EC).copy(alpha = 0.97f),
    pearlCardBorder = Color(0xFFDCCCAE),
    pearlCardStrongBorder = Color(0xFFCBB68E),
    frostedButtonBg = Color(0xFFFAF4E6).copy(alpha = 0.90f),
    frostedButtonBorder = Color(0xFFD6C4A3),
    icyBadgeBg = Color(0xFFEDE0C7),
    icyChipBg = Color(0xFFEADBC0).copy(alpha = 0.94f),
    icyChipBorder = Color(0xFFD4BE96),
    icyInsetBg = Color(0xFFF4EBD8),
    goldOrnament = Color(0xFFA87D38),
    goldHighlight = Color(0xFFF4CA64),
    goldTextAccent = Color(0xFF805B1E),
    emeraldSuccess = Color(0xFF2B6F56),
    dangerRed = Color(0xFFA32626),
    heroPillBg = Color(0xFFFCF7EC).copy(alpha = 0.94f),
    heroPillBorder = Color(0xFFD9C39B),
    heroPillText = Color(0xFF3E2D1C),
    heroPillIconTint = Color(0xFF7D5D33),
    heroCtaGradient = listOf(Color(0xFFFFFAF0), Color(0xFFEDE0C7)),
    heroCtaBorder = Color(0xFFE2CCA4),
    headerImageAlpha = 0.54f,
    headerScrimColor = Color(0xFFEBDCC2).copy(alpha = 0.44f),
    headerBottomFade = Color(0xFFF1E7D2),
    bottomLatticeAlpha = 0.30f,
    heroCardScrimColor = Color(0xFF5D401E).copy(alpha = 0.46f),
)

fun skySanctuaryPaletteFor(mode: ReadingThemeMode): SkySanctuaryPalette = when (mode) {
    ReadingThemeMode.TRADITIONAL_MUSHAF -> TraditionalMushafSkyPalette
    ReadingThemeMode.DAY_LIGHT -> DayLightSkyPalette
    ReadingThemeMode.EMERALD_DARK -> EmeraldDarkSkyPalette
    ReadingThemeMode.NIGHT_DARK -> NightDarkSkyPalette
    ReadingThemeMode.SEPIA_PAPER -> SepiaPaperSkyPalette
}

/**
 * Theme-reactive design tokens powering all Sky-Sanctuary windows
 * (Downloads, Settings, Khatma, Search, Index, Saved Ayahs, Reciters, Learn Tajweed).
 * Reads `LocalReadingThemeMode.current` dynamically so switching themes updates every screen live.
 */
object SkySanctuaryTokens {
    val current: SkySanctuaryPalette
        @Composable get() = skySanctuaryPaletteFor(LocalReadingThemeMode.current)

    val IsDark: Boolean @Composable get() = current.isDark
    val PageContainerBg: Color @Composable get() = current.pageContainerBg
    val PageGradientColors: List<Color> @Composable get() = current.pageGradientColors

    val InkPrimary: Color @Composable get() = current.inkPrimary
    val InkSubtitle: Color @Composable get() = current.inkSubtitle
    val InkBody: Color @Composable get() = current.inkBody
    val InkMuted: Color @Composable get() = current.inkMuted

    val SapphireHeroBase: Color @Composable get() = current.sapphireHeroBase
    val SapphireHeroBorder: Color @Composable get() = current.sapphireHeroBorder
    val SapphireAccent: Color @Composable get() = current.sapphireAccent
    val SapphireDeepAccent: Color @Composable get() = current.sapphireDeepAccent
    val SapphireIconTint: Color @Composable get() = current.sapphireIconTint

    val SapphireButtonGradient: List<Color> @Composable get() = current.sapphireButtonGradient
    val SkyPillGradient: List<Color> @Composable get() = current.skyPillGradient
    val SkyPillBorder: Color @Composable get() = current.skyPillBorder

    val PearlCardBg: Color @Composable get() = current.pearlCardBg
    val PearlCardBorder: Color @Composable get() = current.pearlCardBorder
    val PearlCardStrongBorder: Color @Composable get() = current.pearlCardStrongBorder
    val FrostedButtonBg: Color @Composable get() = current.frostedButtonBg
    val FrostedButtonBorder: Color @Composable get() = current.frostedButtonBorder

    val IcyBadgeBg: Color @Composable get() = current.icyBadgeBg
    val IcyChipBg: Color @Composable get() = current.icyChipBg
    val IcyChipBorder: Color @Composable get() = current.icyChipBorder
    val IcyInsetBg: Color @Composable get() = current.icyInsetBg

    val GoldOrnament: Color @Composable get() = current.goldOrnament
    val GoldHighlight: Color @Composable get() = current.goldHighlight
    val GoldTextAccent: Color @Composable get() = current.goldTextAccent
    val EmeraldSuccess: Color @Composable get() = current.emeraldSuccess
    val DangerRed: Color @Composable get() = current.dangerRed

    val HeroPillBg: Color @Composable get() = current.heroPillBg
    val HeroPillBorder: Color @Composable get() = current.heroPillBorder
    val HeroPillText: Color @Composable get() = current.heroPillText
    val HeroPillIconTint: Color @Composable get() = current.heroPillIconTint
    val HeroCtaGradient: List<Color> @Composable get() = current.heroCtaGradient
    val HeroCtaBorder: Color @Composable get() = current.heroCtaBorder

    val MaxContentWidth = 680.dp
}

/**
 * Full-bleed theme-reactive gradient canvas with seam-free feathered bottom lattice
 * and pinned top status bar scrim across all 5 themes.
 */
@Composable
fun SkySanctuaryPageScaffoldBox(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    AdaptiveScreenContainer(
        modifier = modifier,
        showBottomLattice = true,
        showStatusBarScrim = true,
        applyHorizontalSafeDrawing = false,
        content = content,
    )
}

/**
 * Responsive Sky & Mosque Dome section header with theme-aware tinting, feathered bottom blend,
 * clear text readability above the dome illustration, and full multiline title/subtitle support
 * (zero forced ellipsis clipping).
 */
@Composable
fun SkySanctuarySectionHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    backTestTag: String,
    modifier: Modifier = Modifier,
    trailingActionIcon: ImageVector? = null,
    trailingActionDescription: String? = null,
    trailingActionTestTag: String? = null,
    onTrailingAction: (() -> Unit)? = null,
) {
    val mode = LocalReadingThemeMode.current
    val palette = skySanctuaryPaletteFor(mode)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 176.dp),
    ) {
        val isCompactWidth = maxWidth < 400.dp

        Box(modifier = Modifier.matchParentSize()) {
            Image(
                painter = painterResource(id = R.drawable.bg_downloads_header),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                colorFilter = GlobalThemeManager.headerColorFilter(mode),
                modifier = Modifier
                    .fillMaxSize()
                    .headerBottomFeatherMask(featherStartFraction = 0.65f)
                    .alpha(palette.headerImageAlpha),
            )
            if (palette.headerScrimColor != Color.Transparent) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.headerScrimColor),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, palette.headerBottomFade),
                        ),
                    ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = palette.frostedButtonBg,
                    border = BorderStroke(1.dp, palette.frostedButtonBorder),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag(backTestTag),
                ) {
                    Box(
                        modifier = Modifier.size(40.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع",
                            tint = palette.inkPrimary,
                        )
                    }
                }

                if (trailingActionIcon != null && onTrailingAction != null) {
                    Surface(
                        onClick = onTrailingAction,
                        shape = CircleShape,
                        color = palette.frostedButtonBg,
                        border = BorderStroke(1.dp, palette.frostedButtonBorder),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .then(
                                if (trailingActionTestTag != null) {
                                    Modifier.testTag(trailingActionTestTag)
                                } else {
                                    Modifier
                                },
                            ),
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = trailingActionIcon,
                                contentDescription = trailingActionDescription,
                                tint = palette.inkPrimary,
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.headerBottomFade.copy(alpha = if (palette.isDark) 0.62f else 0.58f),
                border = BorderStroke(0.6.dp, palette.frostedButtonBorder.copy(alpha = 0.6f)),
                modifier = Modifier
                    .widthIn(max = SkySanctuaryTokens.MaxContentWidth)
                    .fillMaxWidth()
                    .testTag("section_header_card"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = title,
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (isCompactWidth) 20.sp else 22.sp,
                        lineHeight = if (isCompactWidth) 28.sp else 30.sp,
                        color = palette.inkPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = palette.inkSubtitle,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    GoldRosetteOrnamentDivider(
                        width = 136.dp,
                        goldColor = palette.goldOrnament,
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

/**
 * Hero card backed by the local lattice texture (`bg_quran_card`) with theme-aware tone filter & scrim
 * so Traditional, Emerald Dark, Royal Dark, Day Light, and Sepia cards all maintain cohesive colors.
 */
@Composable
fun SkySapphireHeroCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    shadowElevation: Dp = 7.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val mode = LocalReadingThemeMode.current
    val palette = skySanctuaryPaletteFor(mode)
    Surface(
        modifier = modifier
            .widthIn(max = SkySanctuaryTokens.MaxContentWidth)
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(cornerRadius),
        color = palette.sapphireHeroBase,
        border = BorderStroke(1.dp, palette.sapphireHeroBorder),
        shadowElevation = shadowElevation,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.bg_quran_card),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = GlobalThemeManager.heroCardColorFilter(mode),
                modifier = Modifier.matchParentSize(),
            )
            if (palette.heroCardScrimColor != Color.Transparent) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(palette.heroCardScrimColor),
                )
            }
            content()
        }
    }
}

/**
 * Theme-adaptive hero stat pill with guaranteed text/background contrast across all 5 themes
 * and full multiline wrapping (never clips with "...").
 */
@Composable
fun SkyHeroStatPill(
    text: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    val palette = SkySanctuaryTokens.current
    Surface(
        modifier = modifier.heightIn(min = 42.dp),
        shape = RoundedCornerShape(14.dp),
        color = palette.heroPillBg,
        border = BorderStroke(1.dp, palette.heroPillBorder),
        shadowElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.heroPillIconTint,
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = text,
                fontFamily = CairoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                color = palette.heroPillText,
                textAlign = TextAlign.Center,
                maxLines = 2,
                softWrap = true,
            )
        }
    }
}

/**
 * Right-aligned section heading paired with a theme-adaptive count pill.
 */
@Composable
fun SkySectionLabelRow(
    title: String,
    badgeText: String,
    modifier: Modifier = Modifier,
) {
    val palette = SkySanctuaryTokens.current
    Row(
        modifier = modifier
            .widthIn(max = SkySanctuaryTokens.MaxContentWidth)
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            fontFamily = CairoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = palette.inkPrimary,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = palette.icyChipBg,
            border = BorderStroke(1.dp, palette.icyChipBorder),
        ) {
            Text(
                text = badgeText,
                fontFamily = CairoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                color = palette.inkPrimary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

/**
 * Theme-adaptive Frosted Pearl search bar.
 */
@Composable
fun SkyPearlSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    testTagName: String,
    modifier: Modifier = Modifier,
) {
    val palette = SkySanctuaryTokens.current
    Surface(
        modifier = modifier
            .widthIn(max = SkySanctuaryTokens.MaxContentWidth)
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        color = palette.pearlCardBg,
        border = BorderStroke(1.dp, palette.pearlCardStrongBorder),
        shadowElevation = 3.dp,
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    fontFamily = CairoFontFamily,
                    fontSize = 13.sp,
                    color = palette.inkMuted,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = palette.sapphireDeepAccent,
                )
            },
            trailingIcon = {
                if (value.isNotEmpty()) {
                    IconButton(onClick = { onValueChange("") }) {
                        Icon(
                            imageVector = Icons.Filled.Clear,
                            contentDescription = "مسح البحث",
                            tint = palette.inkSubtitle,
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(20.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = palette.inkPrimary,
                unfocusedTextColor = palette.inkPrimary,
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedBorderColor = palette.sapphireAccent,
                unfocusedBorderColor = Color.Transparent,
                cursorColor = palette.sapphireDeepAccent,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTagName),
        )
    }
}

/**
 * Theme-adaptive gradient compact pill badge (e.g. "ص ١", "قراءة").
 */
@Composable
fun SkyGradientBadgePill(
    text: String,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    val palette = SkySanctuaryTokens.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, palette.skyPillBorder),
    ) {
        Row(
            modifier = Modifier
                .background(Brush.horizontalGradient(colors = palette.skyPillGradient))
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = text,
                fontFamily = CairoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = palette.inkPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                softWrap = true,
            )
        }
    }
}

/**
 * Frosted Pearl segmented tab capsule with gradient active pill.
 */
data class SkySegmentedTabSpec(
    val title: String,
    val icon: ImageVector,
    val testTag: String,
)

@Composable
fun SkySegmentedTabBar(
    tabs: List<SkySegmentedTabSpec>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = SkySanctuaryTokens.current
    val fontScale = LocalDensity.current.fontScale
    Surface(
        modifier = modifier
            .widthIn(max = SkySanctuaryTokens.MaxContentWidth)
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        color = palette.pearlCardBg,
        border = BorderStroke(1.dp, palette.pearlCardStrongBorder),
        shadowElevation = 4.dp,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(5.dp),
        ) {
            val useEqualRow = tabs.size <= 4 && maxWidth >= 260.dp && fontScale <= 1.35f
            val compactTabs = tabs.size >= 3
            val denseTabs = tabs.size >= 4
            val spacing = 4.dp

            if (useEqualRow) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    tabs.forEachIndexed { index, spec ->
                        SkySegmentedTabPill(
                            spec = spec,
                            isSelected = index == selectedIndex,
                            compactTabs = compactTabs,
                            denseTabs = denseTabs,
                            palette = palette,
                            onClick = { onSelect(index) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(spacing),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    tabs.forEachIndexed { index, spec ->
                        SkySegmentedTabPill(
                            spec = spec,
                            isSelected = index == selectedIndex,
                            compactTabs = compactTabs,
                            denseTabs = denseTabs,
                            palette = palette,
                            onClick = { onSelect(index) },
                            modifier = Modifier.widthIn(min = 84.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SkySegmentedTabPill(
    spec: SkySegmentedTabSpec,
    isSelected: Boolean,
    compactTabs: Boolean,
    denseTabs: Boolean,
    palette: SkySanctuaryPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(15.dp),
        color = Color.Transparent,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 46.dp)
            .testTag(spec.testTag),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(15.dp))
                .then(
                    if (isSelected) {
                        Modifier.background(
                            Brush.horizontalGradient(
                                colors = palette.sapphireButtonGradient,
                            ),
                        )
                    } else {
                        Modifier.background(Color.Transparent)
                    },
                )
                .padding(
                    horizontal = when {
                        denseTabs -> 4.dp
                        compactTabs -> 5.dp
                        else -> 10.dp
                    },
                    vertical = 8.dp,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = null,
                    tint = if (isSelected) Color.White else palette.sapphireDeepAccent,
                    modifier = Modifier.size(if (compactTabs) 14.dp else 16.dp),
                )
                Spacer(modifier = Modifier.width(if (compactTabs) 3.dp else 5.dp))
                Text(
                    text = spec.title,
                    fontFamily = CairoFontFamily,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = when {
                        denseTabs -> 10.5.sp
                        compactTabs -> 10.5.sp
                        else -> 12.sp
                    },
                    lineHeight = 13.5.sp,
                    color = if (isSelected) Color.White else palette.inkPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Clip,
                )
            }
        }
    }
}
