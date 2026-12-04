package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.preferences.ReadingThemeMode
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.EmeraldGoldBright
import com.example.ui.theme.EmeraldMintPrimary
import com.example.ui.theme.EmeraldOutlineDark
import com.example.ui.theme.EmeraldSurfaceCard
import com.example.ui.theme.EmeraldSurfaceVariant
import com.example.ui.theme.LocalReadingThemeMode
import com.example.ui.theme.MushafPalette
import com.example.ui.theme.mushafPaletteFor

/**
 * Single source of truth for spacing, typography sizing, touch targets,
 * and 5-theme Mushaf toolbar palettes.
 */
object DesignTokens {
    val SpaceXs = 4.dp
    val SpaceSm = 8.dp
    val SpaceMd = 12.dp
    val SpaceLg = 16.dp
    val SpaceXl = 24.dp

    val RadiusPill = 14.dp
    val RadiusButton = 18.dp
    val RadiusCard = 20.dp
    val RadiusHero = 24.dp

    val MinTouchTarget = 48.dp
    val MaxContentWidth = 680.dp
}

@Immutable
data class MushafToolbarPalette(
    val skyTop: Color,
    val skyBottom: Color,
    val borderColor: Color,
    val secondaryStripBg: Color,
    val iconChipBg: Color,
    val pillBg: Color,
    val pillBorder: Color,
    val accentColor: Color,
    val goldHighlight: Color,
    val contentColor: Color,
    val headerImageAlpha: Float,
    val headerColorFilter: ColorFilter?,
)

/**
 * Centralized theme coordinator connecting [ReadingThemeMode], [SkySanctuaryPalette],
 * [MushafPalette], [MushafToolbarPalette], and localized artwork [ColorFilter]s
 * so switching any of the 5 themes updates the entire app cohesively without cyan/blue bleed.
 */
object GlobalThemeManager {
    val currentMode: ReadingThemeMode
        @Composable get() = LocalReadingThemeMode.current

    fun skyPalette(mode: ReadingThemeMode): SkySanctuaryPalette = skySanctuaryPaletteFor(mode)

    fun mushafPalette(mode: ReadingThemeMode): MushafPalette = mushafPaletteFor(mode)

    fun isDark(mode: ReadingThemeMode): Boolean =
        mode == ReadingThemeMode.NIGHT_DARK || mode == ReadingThemeMode.EMERALD_DARK

    fun toolbarPalette(mode: ReadingThemeMode): MushafToolbarPalette {
        val base = mushafPaletteFor(mode)
        return when (mode) {
            ReadingThemeMode.TRADITIONAL_MUSHAF -> MushafToolbarPalette(
                skyTop = Color(0xFFF3EAD4),
                skyBottom = Color(0xFFFCF7E8),
                borderColor = Color(0xFFDECBA2),
                secondaryStripBg = Color(0xFFFFFDF7).copy(alpha = 0.96f),
                iconChipBg = Color(0xFFFFFDF6).copy(alpha = 0.92f),
                pillBg = Color(0xFFF3EAD4),
                pillBorder = Color(0xFFD8C394),
                accentColor = Color(0xFF176B50),
                goldHighlight = Color(0xFFB8862B),
                contentColor = Color(0xFF173A2C),
                headerImageAlpha = 0.24f,
                headerColorFilter = headerColorFilter(mode),
            )

            ReadingThemeMode.DAY_LIGHT -> MushafToolbarPalette(
                skyTop = Color(0xFFCDEAFD),
                skyBottom = Color(0xFFE8F5FE),
                borderColor = Color(0xFFBBDDF5),
                secondaryStripBg = Color(0xFFF6FBFF).copy(alpha = 0.96f),
                iconChipBg = Color.White.copy(alpha = 0.88f),
                pillBg = Color(0xFFE5F3FD),
                pillBorder = Color(0xFFC3E1F7),
                accentColor = Color(0xFF1267A8),
                goldHighlight = Color(0xFFC08420),
                contentColor = base.toolbarContent,
                headerImageAlpha = 0.28f,
                headerColorFilter = null,
            )

            ReadingThemeMode.EMERALD_DARK -> MushafToolbarPalette(
                skyTop = Color(0xFF061E18),
                skyBottom = EmeraldSurfaceCard,
                borderColor = EmeraldOutlineDark,
                secondaryStripBg = Color(0xFF08221B).copy(alpha = 0.96f),
                iconChipBg = EmeraldSurfaceVariant.copy(alpha = 0.92f),
                pillBg = EmeraldSurfaceVariant,
                pillBorder = Color(0xFF286E58),
                accentColor = EmeraldMintPrimary,
                goldHighlight = EmeraldGoldBright,
                contentColor = Color(0xFFECFDF5),
                headerImageAlpha = 0.16f,
                headerColorFilter = headerColorFilter(mode),
            )

            ReadingThemeMode.NIGHT_DARK -> MushafToolbarPalette(
                skyTop = Color(0xFF0B1C31),
                skyBottom = Color(0xFF152A44),
                borderColor = Color(0xFF2B4668),
                secondaryStripBg = Color(0xFF0E1D30).copy(alpha = 0.96f),
                iconChipBg = Color(0xFF1A3352).copy(alpha = 0.90f),
                pillBg = Color(0xFF19304C),
                pillBorder = Color(0xFF2F4E73),
                accentColor = Color(0xFF7CC8FA),
                goldHighlight = Color(0xFFFBBF24),
                contentColor = base.toolbarContent,
                headerImageAlpha = 0.14f,
                headerColorFilter = null,
            )

            ReadingThemeMode.SEPIA_PAPER -> MushafToolbarPalette(
                skyTop = Color(0xFFE6D5B7),
                skyBottom = Color(0xFFF3E9D4),
                borderColor = Color(0xFFD4BF9B),
                secondaryStripBg = Color(0xFFFAF3E4).copy(alpha = 0.96f),
                iconChipBg = Color(0xFFFCF7EC).copy(alpha = 0.92f),
                pillBg = Color(0xFFEDE0C7),
                pillBorder = Color(0xFFD4BE96),
                accentColor = Color(0xFF7D5D33),
                goldHighlight = Color(0xFF9E702B),
                contentColor = base.toolbarContent,
                headerImageAlpha = 0.18f,
                headerColorFilter = headerColorFilter(mode),
            )
        }
    }

    /**
     * Recolors cyan raster dome/header artwork so Traditional, Emerald Dark, and Sepia
     * headers harmonize organically instead of showing mismatched bright blue tones.
     */
    fun headerColorFilter(mode: ReadingThemeMode): ColorFilter? = when (mode) {
        ReadingThemeMode.DAY_LIGHT, ReadingThemeMode.NIGHT_DARK -> null
        ReadingThemeMode.TRADITIONAL_MUSHAF -> tintedDesaturatedFilter(
            target = Color(0xFFE7DFC7),
            saturation = 0.30f,
            brightness = 0.98f,
            strength = 0.45f,
        )
        ReadingThemeMode.EMERALD_DARK -> tintedDesaturatedFilter(
            target = Color(0xFF145C46),
            saturation = 0.16f,
            brightness = 0.84f,
            strength = 0.80f,
        )
        ReadingThemeMode.SEPIA_PAPER -> tintedDesaturatedFilter(
            target = Color(0xFFD8BC92),
            saturation = 0.18f,
            brightness = 0.92f,
            strength = 0.72f,
        )
    }

    /**
     * Recolors the sapphire geometric texture inside hero cards (`bg_quran_card`) so emerald,
     * traditional sanctuary, obsidian royal night, and warm sepia cards preserve pattern depth
     * without bright cyan/blue bleed.
     */
    fun heroCardColorFilter(mode: ReadingThemeMode): ColorFilter? = when (mode) {
        ReadingThemeMode.DAY_LIGHT -> null
        ReadingThemeMode.TRADITIONAL_MUSHAF -> tintedDesaturatedFilter(
            target = Color(0xFF115842),
            saturation = 0.12f,
            brightness = 0.78f,
            strength = 0.88f,
        )
        ReadingThemeMode.EMERALD_DARK -> tintedDesaturatedFilter(
            target = Color(0xFF0A4D38),
            saturation = 0.10f,
            brightness = 0.70f,
            strength = 0.92f,
        )
        ReadingThemeMode.NIGHT_DARK -> tintedDesaturatedFilter(
            target = Color(0xFF102A4B),
            saturation = 0.32f,
            brightness = 0.76f,
            strength = 0.72f,
        )
        ReadingThemeMode.SEPIA_PAPER -> tintedDesaturatedFilter(
            target = Color(0xFF6B4925),
            saturation = 0.10f,
            brightness = 0.78f,
            strength = 0.90f,
        )
    }

    /**
     * Neutralizes/re-tints the bottom geometric corner lattice artwork (`bg_downloads_page`)
     * to prevent blue wash on warm/emerald/night surfaces.
     */
    fun bottomLatticeColorFilter(mode: ReadingThemeMode): ColorFilter? = when (mode) {
        ReadingThemeMode.DAY_LIGHT -> null
        ReadingThemeMode.TRADITIONAL_MUSHAF -> tintedDesaturatedFilter(
            target = Color(0xFFD9C598),
            saturation = 0.14f,
            brightness = 0.94f,
            strength = 0.75f,
        )
        ReadingThemeMode.EMERALD_DARK -> tintedDesaturatedFilter(
            target = Color(0xFF175E47),
            saturation = 0.14f,
            brightness = 0.75f,
            strength = 0.85f,
        )
        ReadingThemeMode.NIGHT_DARK -> tintedDesaturatedFilter(
            target = Color(0xFF1D4168),
            saturation = 0.30f,
            brightness = 0.82f,
            strength = 0.65f,
        )
        ReadingThemeMode.SEPIA_PAPER -> tintedDesaturatedFilter(
            target = Color(0xFFC5A87E),
            saturation = 0.12f,
            brightness = 0.90f,
            strength = 0.82f,
        )
    }

    private fun tintedDesaturatedFilter(
        target: Color,
        saturation: Float,
        brightness: Float,
        strength: Float,
    ): ColorFilter {
        val sat = ColorMatrix().apply { setToSaturation(saturation) }.values
        val keep = 1f - strength
        val rFactor = (keep + strength * target.red * 1.15f) * brightness
        val gFactor = (keep + strength * target.green * 1.15f) * brightness
        val bFactor = (keep + strength * target.blue * 1.15f) * brightness
        val tint = floatArrayOf(
            rFactor, 0f, 0f, 0f, target.red * strength * 36f,
            0f, gFactor, 0f, 0f, target.green * strength * 36f,
            0f, 0f, bFactor, 0f, target.blue * strength * 36f,
            0f, 0f, 0f, 1f, 0f,
        )
        return ColorFilter.colorMatrix(multiplyColorMatrices(tint, sat))
    }

    private fun multiplyColorMatrices(a: FloatArray, b: FloatArray): ColorMatrix {
        val out = FloatArray(20)
        for (row in 0 until 4) {
            val rOff = row * 5
            for (col in 0 until 4) {
                out[rOff + col] =
                    a[rOff + 0] * b[0 + col] +
                    a[rOff + 1] * b[5 + col] +
                    a[rOff + 2] * b[10 + col] +
                    a[rOff + 3] * b[15 + col]
            }
            out[rOff + 4] =
                a[rOff + 0] * b[4] +
                a[rOff + 1] * b[9] +
                a[rOff + 2] * b[14] +
                a[rOff + 3] * b[19] +
                a[rOff + 4]
        }
        return ColorMatrix(out)
    }
}

/**
 * Smoothly feathers the top edge of bottom-anchored raster backgrounds so there is never
 * an abrupt horizontal seam across viewports of any aspect ratio.
 */
fun Modifier.verticalEdgeFadeMask(
    fadeStartFraction: Float = 0.0f,
    solidAtFraction: Float = 0.62f,
): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        drawRect(
            brush = Brush.verticalGradient(
                fadeStartFraction to Color.Transparent,
                (solidAtFraction * 0.48f) to Color.Black.copy(alpha = 0.45f),
                solidAtFraction to Color.Black,
                1f to Color.Black,
            ),
            blendMode = BlendMode.DstIn,
        )
    }

/**
 * Smoothly feathers the bottom edge of top header photography into any surface.
 */
fun Modifier.headerBottomFeatherMask(
    featherStartFraction: Float = 0.62f,
): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Black,
                featherStartFraction to Color.Black,
                1f to Color.Transparent,
            ),
            blendMode = BlendMode.DstIn,
        )
    }

/**
 * Computes consistent bottom content padding that respects both system navigation / cutouts
 * and an optional floating mini-player bar without double-adding consumed insets.
 */
@Composable
fun rememberSafeBottomPadding(extraBottom: Dp = 20.dp): Dp {
    val safeBottom = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)
        .asPaddingValues()
        .calculateBottomPadding()
    return safeBottom + extraBottom
}

/**
 * Adaptive screen shell providing:
 * 1) Full-bleed theme gradient canvas.
 * 2) Feathered & theme-harmonized bottom lattice artwork with zero horizontal seam.
 * 3) Safe horizontal cutout padding so landscape/notch devices never clip controls.
 * 4) Pinned top frosted status-bar gradient scrim so scrolled list cards never collide with system icons.
 */
@Composable
fun AdaptiveScreenContainer(
    modifier: Modifier = Modifier,
    showBottomLattice: Boolean = true,
    showStatusBarScrim: Boolean = true,
    applyHorizontalSafeDrawing: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val mode = LocalReadingThemeMode.current
    val palette = skySanctuaryPaletteFor(mode)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors = palette.pageGradientColors)),
    ) {
        if (showBottomLattice) {
            Image(
                painter = painterResource(id = R.drawable.bg_downloads_page),
                contentDescription = null,
                contentScale = ContentScale.FillWidth,
                alignment = Alignment.BottomCenter,
                colorFilter = GlobalThemeManager.bottomLatticeColorFilter(mode),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .verticalEdgeFadeMask(fadeStartFraction = 0.0f, solidAtFraction = 0.68f)
                    .alpha(palette.bottomLatticeAlpha),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (applyHorizontalSafeDrawing) {
                        Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    } else {
                        Modifier
                    },
                ),
            content = content,
        )

        if (showStatusBarScrim) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsTopHeight(WindowInsets.statusBars)
                        .background(palette.pageGradientColors.first().copy(alpha = 0.88f)),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    palette.pageGradientColors.first().copy(alpha = 0.72f),
                                    Color.Transparent,
                                ),
                            ),
                        ),
                )
            }
        }
    }
}

/**
 * Wrapping-first text component without forced single-line ellipsis truncation.
 */
@Composable
fun ResponsiveText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SkySanctuaryTokens.InkPrimary,
    fontSize: TextUnit = 14.sp,
    lineHeight: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight = FontWeight.Normal,
    fontFamily: FontFamily = CairoFontFamily,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = if (maxLines == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis,
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        lineHeight = if (lineHeight == TextUnit.Unspecified) fontSize * 1.4f else lineHeight,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = overflow,
        softWrap = true,
    )
}

/**
 * Accessible >= 48.dp button supporting multiline text at large font scales.
 */
@Composable
fun AdaptiveButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    isPrimary: Boolean = true,
    testTagName: String? = null,
) {
    val palette = SkySanctuaryTokens.current
    val tagModifier = if (testTagName != null) Modifier.testTag(testTagName) else Modifier

    if (isPrimary) {
        Surface(
            onClick = { if (enabled) onClick() },
            enabled = enabled,
            shape = RoundedCornerShape(DesignTokens.RadiusButton),
            color = Color.Transparent,
            border = BorderStroke(1.dp, palette.sapphireHeroBorder.copy(alpha = 0.65f)),
            shadowElevation = if (enabled) 3.dp else 0.dp,
            modifier = modifier
                .minimumInteractiveComponentSize()
                .heightIn(min = DesignTokens.MinTouchTarget)
                .then(tagModifier),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = if (enabled) {
                                palette.sapphireButtonGradient
                            } else {
                                palette.sapphireButtonGradient.map { it.copy(alpha = 0.5f) }
                            },
                        ),
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    fontFamily = CairoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    softWrap = true,
                )
            }
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            shape = RoundedCornerShape(DesignTokens.RadiusButton),
            border = BorderStroke(1.2.dp, palette.pearlCardStrongBorder),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            modifier = modifier
                .minimumInteractiveComponentSize()
                .heightIn(min = DesignTokens.MinTouchTarget)
                .then(tagModifier),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                fontFamily = CairoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                color = palette.inkPrimary,
                textAlign = TextAlign.Center,
                softWrap = true,
            )
        }
    }
}

@Composable
fun ThemedCard(
    modifier: Modifier = Modifier,
    borderColor: Color = SkySanctuaryTokens.PearlCardBorder,
    containerColor: Color = SkySanctuaryTokens.PearlCardBg,
    cornerRadius: Dp = DesignTokens.RadiusCard,
    shadowElevation: Dp = 3.dp,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier
            .widthIn(max = DesignTokens.MaxContentWidth)
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = shadowElevation,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content,
        )
    }
}

/**
 * Reusable expandable accordion card with natural wrapping for both title and subtitle
 * across narrow phones and large accessibility font scales.
 */
@Composable
fun ExpandableSettingsCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    testTagName: String,
    modifier: Modifier = Modifier,
    iconTint: Color = SkySanctuaryTokens.SapphireDeepAccent,
    iconBg: Color = SkySanctuaryTokens.IcyBadgeBg,
    borderColor: Color = SkySanctuaryTokens.PearlCardBorder,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = SkySanctuaryTokens.current
    Surface(
        modifier = modifier
            .widthIn(max = DesignTokens.MaxContentWidth)
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(DesignTokens.RadiusCard),
        color = palette.pearlCardBg,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 3.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 14.dp, vertical = 13.dp)
                    .testTag(testTagName),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        lineHeight = 20.sp,
                        color = palette.inkPrimary,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontFamily = CairoFontFamily,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = palette.inkSubtitle,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(palette.icyBadgeBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                        contentDescription = if (expanded) "طي القسم" else "توسيع القسم",
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(palette.pearlCardBorder),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        content = content,
                    )
                }
            }
        }
    }
}
