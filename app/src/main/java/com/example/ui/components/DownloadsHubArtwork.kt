package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Celestial mosque dome, clouds, and golden arch filigree header backdrop
 * matched to the signature Sky-Azure & Gold Download Center design (with Dark/Emerald/Sepia variants).
 */
@Composable
fun DownloadsHubTopSkyBanner(
    isDark: Boolean,
    isEmeraldDark: Boolean,
    isSepia: Boolean,
    modifier: Modifier = Modifier,
) {
    val skyTop = when {
        isEmeraldDark -> Color(0xFF06291A)
        isDark -> Color(0xFF0E2138)
        isSepia -> Color(0xFFE1D0B0)
        else -> Color(0xFFB5DEF8)
    }
    val skyMid = when {
        isEmeraldDark -> Color(0xFF0A3925)
        isDark -> Color(0xFF152E4D)
        isSepia -> Color(0xFFECE0C8)
        else -> Color(0xFFD9EEFC)
    }
    val skyFade = when {
        isEmeraldDark -> Color(0xFF04140D)
        isDark -> Color(0xFF0B1120)
        isSepia -> Color(0xFFF4ECD8)
        else -> Color(0xFFEAF5FD)
    }
    val domePrimary = when {
        isEmeraldDark -> Color(0xFF10B981).copy(alpha = 0.34f)
        isDark -> Color(0xFF38BDF8).copy(alpha = 0.28f)
        isSepia -> Color(0xFF9D7D50).copy(alpha = 0.36f)
        else -> Color(0xFF2896D3)
    }
    val domeSecondary = when {
        isEmeraldDark -> Color(0xFF0D7A54).copy(alpha = 0.42f)
        isDark -> Color(0xFF1E5F96).copy(alpha = 0.42f)
        isSepia -> Color(0xFFC3A576).copy(alpha = 0.42f)
        else -> Color(0xFF69BEEA)
    }
    val domeMist = when {
        isEmeraldDark -> Color(0xFF082216).copy(alpha = 0.85f)
        isDark -> Color(0xFF16273E).copy(alpha = 0.85f)
        isSepia -> Color(0xFFF4ECD8).copy(alpha = 0.88f)
        else -> Color(0xFFF5FAFE).copy(alpha = 0.88f)
    }
    val goldFiligree = when {
        isEmeraldDark -> Color(0xFFFBBF24).copy(alpha = 0.55f)
        isDark -> Color(0xFFFBBF24).copy(alpha = 0.50f)
        isSepia -> Color(0xFFA67C37).copy(alpha = 0.55f)
        else -> Color(0xFFD6AE5C).copy(alpha = 0.72f)
    }

    Canvas(
        modifier = modifier.background(
            Brush.verticalGradient(colors = listOf(skyTop, skyMid, skyFade)),
        ),
    ) {
        val w = size.width
        val h = size.height

        // Soft luminous cloud puffs across the sky
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = if (isDark || isEmeraldDark) 0.10f else 0.55f), Color.Transparent),
                center = Offset(w * 0.48f, h * 0.32f),
                radius = w * 0.36f,
            ),
            radius = w * 0.36f,
            center = Offset(w * 0.48f, h * 0.32f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = if (isDark || isEmeraldDark) 0.08f else 0.48f), Color.Transparent),
                center = Offset(w * 0.28f, h * 0.18f),
                radius = w * 0.28f,
            ),
            radius = w * 0.28f,
            center = Offset(w * 0.28f, h * 0.18f),
        )

        // Top-left arched filigree frame (subtle geometric spandrel)
        val archPath = Path().apply {
            moveTo(0f, h * 0.84f)
            cubicTo(w * 0.03f, h * 0.36f, w * 0.14f, h * 0.08f, w * 0.34f, 0f)
        }
        drawPath(path = archPath, color = Color.White.copy(alpha = if (isDark || isEmeraldDark) 0.18f else 0.65f), style = Stroke(width = 7f))
        drawPath(path = archPath, color = goldFiligree, style = Stroke(width = 2.2f))

        val innerArch = Path().apply {
            moveTo(0f, h * 0.70f)
            cubicTo(w * 0.02f, h * 0.32f, w * 0.11f, h * 0.08f, w * 0.28f, 0f)
        }
        drawPath(path = innerArch, color = goldFiligree.copy(alpha = 0.55f), style = Stroke(width = 1.4f))

        // Corner rosette filigree rings in top-left corner
        for (i in 1..4) {
            drawCircle(
                color = goldFiligree.copy(alpha = 0.26f),
                radius = i * 18f,
                center = Offset(w * 0.05f, h * 0.10f),
                style = Stroke(width = 1.2f),
            )
        }

        // Majestic Mosque Silhouette on the left half of the banner
        val mosqueCenterX = w * 0.23f
        val baseY = h * 0.90f
        val domeRadius = (w * 0.135f).coerceAtMost(h * 0.50f)

        // Soft glowing mist behind mosque
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(domeSecondary.copy(alpha = 0.35f), Color.Transparent),
                center = Offset(mosqueCenterX, baseY - domeRadius * 0.7f),
                radius = domeRadius * 2.1f,
            ),
            radius = domeRadius * 2.1f,
            center = Offset(mosqueCenterX, baseY - domeRadius * 0.7f),
        )

        // Left & Right tall slender minarets
        val minaretOffsets = listOf(-domeRadius * 1.65f to 1.85f, domeRadius * 1.48f to 1.55f, domeRadius * 2.05f to 1.28f)
        minaretOffsets.forEach { (dx, heightScale) ->
            val mx = mosqueCenterX + dx
            val topY = baseY - domeRadius * heightScale
            val mw = domeRadius * 0.16f
            // Shaft
            drawRect(
                color = domeSecondary,
                topLeft = Offset(mx - mw * 0.5f, topY + domeRadius * 0.28f),
                size = Size(mw, baseY - (topY + domeRadius * 0.28f)),
            )
            // Balcony ring
            drawRect(
                color = domePrimary,
                topLeft = Offset(mx - mw * 0.78f, topY + domeRadius * 0.34f),
                size = Size(mw * 1.56f, 4f),
            )
            // Pointed cap
            val cap = Path().apply {
                moveTo(mx - mw * 0.6f, topY + domeRadius * 0.28f)
                quadraticTo(mx, topY + domeRadius * 0.04f, mx, topY)
                quadraticTo(mx, topY + domeRadius * 0.04f, mx + mw * 0.6f, topY + domeRadius * 0.28f)
                close()
            }
            drawPath(path = cap, color = domePrimary)
            // Spire
            drawLine(
                color = domePrimary,
                start = Offset(mx, topY),
                end = Offset(mx, topY - 12f),
                strokeWidth = 2.2f,
                cap = StrokeCap.Round,
            )
        }

        // Main Grand Mosque Dome
        val domePath = Path().apply {
            moveTo(mosqueCenterX - domeRadius, baseY - domeRadius * 0.42f)
            cubicTo(
                mosqueCenterX - domeRadius * 1.05f, baseY - domeRadius * 1.15f,
                mosqueCenterX - domeRadius * 0.38f, baseY - domeRadius * 1.45f,
                mosqueCenterX, baseY - domeRadius * 1.68f,
            )
            cubicTo(
                mosqueCenterX + domeRadius * 0.38f, baseY - domeRadius * 1.45f,
                mosqueCenterX + domeRadius * 1.05f, baseY - domeRadius * 1.15f,
                mosqueCenterX + domeRadius, baseY - domeRadius * 0.42f,
            )
            close()
        }
        drawPath(
            path = domePath,
            brush = Brush.verticalGradient(
                colors = listOf(domePrimary, domeSecondary),
                startY = baseY - domeRadius * 1.68f,
                endY = baseY - domeRadius * 0.42f,
            ),
        )
        // Dome ribs & finial crescent spire
        drawLine(
            color = domePrimary,
            start = Offset(mosqueCenterX, baseY - domeRadius * 1.68f),
            end = Offset(mosqueCenterX, baseY - domeRadius * 1.98f),
            strokeWidth = 2.8f,
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = Color.White.copy(alpha = if (isDark || isEmeraldDark) 0.30f else 0.75f),
            radius = 3.2f,
            center = Offset(mosqueCenterX, baseY - domeRadius * 1.80f),
        )

        // Mosque Facade Drum & Arched Colonnade
        val facadeLeft = mosqueCenterX - domeRadius * 1.45f
        val facadeTop = baseY - domeRadius * 0.44f
        val facadeWidth = domeRadius * 2.90f
        val facadeHeight = baseY - facadeTop
        drawRect(
            color = domeSecondary.copy(alpha = 0.72f),
            topLeft = Offset(facadeLeft, facadeTop),
            size = Size(facadeWidth, facadeHeight),
        )
        // Small arched windows along facade
        val archCount = 7
        val step = facadeWidth / (archCount + 1)
        for (i in 1..archCount) {
            val ax = facadeLeft + step * i
            val archW = step * 0.56f
            val archH = facadeHeight * 0.55f
            val aTop = facadeTop + facadeHeight * 0.25f
            val win = Path().apply {
                moveTo(ax - archW * 0.5f, aTop + archH)
                lineTo(ax - archW * 0.5f, aTop + archH * 0.45f)
                quadraticTo(ax, aTop, ax + archW * 0.5f, aTop + archH * 0.45f)
                lineTo(ax + archW * 0.5f, aTop + archH)
                close()
            }
            drawPath(path = win, color = Color.White.copy(alpha = if (isDark || isEmeraldDark) 0.14f else 0.55f))
        }

        // Bottom atmospheric cloud blend so the mosque merges gently into the card mist
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, domeMist),
                startY = h * 0.62f,
                endY = h,
            ),
            topLeft = Offset(0f, h * 0.62f),
            size = Size(w, h * 0.38f),
        )
    }
}

/**
 * Tapered golden divider with a central 8-pointed Islamic rosette medallion.
 */
@Composable
fun GoldRosetteOrnamentDivider(
    width: Dp = 156.dp,
    goldColor: Color = Color(0xFFD9A343),
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.width(width),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(2.dp),
        ) {
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, goldColor),
                ),
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 2.4f,
                cap = StrokeCap.Round,
            )
        }
        Box(
            modifier = Modifier.size(22.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension * 0.36f
                for (i in 0 until 8) {
                    rotate(degrees = i * 45f, pivot = c) {
                        drawOval(
                            color = goldColor,
                            topLeft = Offset(c.x - r * 0.28f, c.y - r),
                            size = Size(r * 0.56f, r * 0.88f),
                        )
                    }
                }
                drawCircle(color = Color(0xFFFFF4D2), radius = r * 0.34f, center = c)
                drawCircle(color = goldColor, radius = r * 0.16f, center = c)
            }
        }
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(2.dp),
        ) {
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(goldColor, Color.Transparent),
                ),
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 2.4f,
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * Custom crisp vector illustration of an open illuminated Mushaf resting on a golden wooden Rehal stand
 * with a glowing luminous halo — matches the featured card illustration in the reference UI.
 */
@Composable
fun OpenMushafRehalIllustration(
    glowColor: Color = Color(0xFF90D5FF),
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.50f
        val cy = h * 0.48f

        // Radiant glow behind the open Mushaf
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.52f),
                    glowColor.copy(alpha = 0.28f),
                    Color.Transparent,
                ),
                center = Offset(cx, cy * 0.90f),
                radius = w * 0.56f,
            ),
            radius = w * 0.56f,
            center = Offset(cx, cy * 0.90f),
        )

        // Sun-ray beams subtly radiating behind the pages
        for (idx in -2..2) {
            val angle = (-90 + idx * 18) * (PI / 180.0)
            drawLine(
                color = Color.White.copy(alpha = 0.14f),
                start = Offset(cx, cy * 0.95f),
                end = Offset(
                    cx + (cos(angle) * w * 0.45f).toFloat(),
                    cy + (sin(angle) * h * 0.48f).toFloat(),
                ),
                strokeWidth = 5f,
                cap = StrokeCap.Round,
            )
        }

        // Wooden X-frame Rehal Stand
        val woodLight = Color(0xFFDCB06B)
        val woodDark = Color(0xFF9E6B2E)
        val legLeft = Path().apply {
            moveTo(cx - w * 0.27f, h * 0.89f)
            lineTo(cx - w * 0.17f, h * 0.92f)
            lineTo(cx + w * 0.14f, h * 0.58f)
            lineTo(cx + w * 0.06f, h * 0.55f)
            close()
        }
        val legRight = Path().apply {
            moveTo(cx + w * 0.27f, h * 0.89f)
            lineTo(cx + w * 0.17f, h * 0.92f)
            lineTo(cx - w * 0.14f, h * 0.58f)
            lineTo(cx - w * 0.06f, h * 0.55f)
            close()
        }
        drawPath(path = legLeft, color = woodDark)
        drawPath(path = legRight, brush = Brush.linearGradient(listOf(woodLight, woodDark)))

        // Book outer sapphire leather cover
        val outerBook = Path().apply {
            moveTo(cx, h * 0.69f)
            lineTo(cx - w * 0.38f, h * 0.49f)
            lineTo(cx - w * 0.30f, h * 0.17f)
            lineTo(cx, h * 0.30f)
            lineTo(cx + w * 0.30f, h * 0.17f)
            lineTo(cx + w * 0.38f, h * 0.49f)
            close()
        }
        drawPath(path = outerBook, color = Color(0xFF0A3967))
        drawPath(path = outerBook, color = Color(0xFFE7BD5D), style = Stroke(width = 2.4f, join = StrokeJoin.Round))

        // Left Open Ivory Page
        val leftPage = Path().apply {
            moveTo(cx, h * 0.64f)
            cubicTo(cx - w * 0.14f, h * 0.61f, cx - w * 0.26f, h * 0.54f, cx - w * 0.34f, h * 0.47f)
            lineTo(cx - w * 0.27f, h * 0.19f)
            cubicTo(cx - w * 0.18f, h * 0.24f, cx - w * 0.09f, h * 0.29f, cx, h * 0.32f)
            close()
        }
        drawPath(
            path = leftPage,
            brush = Brush.horizontalGradient(listOf(Color(0xFFFAF3DF), Color(0xFFF3E6C9))),
        )
        drawPath(path = leftPage, color = Color(0xFF1F6FB8), style = Stroke(width = 2.0f, join = StrokeJoin.Round))

        // Right Open Ivory Page
        val rightPage = Path().apply {
            moveTo(cx, h * 0.64f)
            cubicTo(cx + w * 0.14f, h * 0.61f, cx + w * 0.26f, h * 0.54f, cx + w * 0.34f, h * 0.47f)
            lineTo(cx + w * 0.27f, h * 0.19f)
            cubicTo(cx + w * 0.18f, h * 0.24f, cx + w * 0.09f, h * 0.29f, cx, h * 0.32f)
            close()
        }
        drawPath(
            path = rightPage,
            brush = Brush.horizontalGradient(listOf(Color(0xFFEADABA), Color(0xFFFCF6E6))),
        )
        drawPath(path = rightPage, color = Color(0xFF1F6FB8), style = Stroke(width = 2.0f, join = StrokeJoin.Round))

        // Center Spine crease
        drawLine(
            color = Color(0xFF967543).copy(alpha = 0.55f),
            start = Offset(cx, h * 0.32f),
            end = Offset(cx, h * 0.64f),
            strokeWidth = 2.2f,
        )

        // Miniature gold & azure illuminated page medallions & script lines
        val scriptColor = Color(0xFF285884).copy(alpha = 0.65f)
        val goldTrim = Color(0xFFD6A03E)
        // Left page oval medallion + lines
        drawOval(
            color = Color(0xFF1A68AE).copy(alpha = 0.22f),
            topLeft = Offset(cx - w * 0.24f, h * 0.28f),
            size = Size(w * 0.16f, h * 0.14f),
        )
        drawOval(
            color = goldTrim,
            topLeft = Offset(cx - w * 0.24f, h * 0.28f),
            size = Size(w * 0.16f, h * 0.14f),
            style = Stroke(width = 1.4f),
        )
        for (lineIdx in 0..3) {
            val ly = h * (0.45f + lineIdx * 0.036f)
            drawLine(
                color = scriptColor,
                start = Offset(cx - w * 0.25f, ly - h * 0.03f),
                end = Offset(cx - w * 0.06f, ly),
                strokeWidth = 1.6f,
                cap = StrokeCap.Round,
            )
        }
        // Right page oval medallion + lines
        drawOval(
            color = Color(0xFF1A68AE).copy(alpha = 0.22f),
            topLeft = Offset(cx + w * 0.08f, h * 0.28f),
            size = Size(w * 0.16f, h * 0.14f),
        )
        drawOval(
            color = goldTrim,
            topLeft = Offset(cx + w * 0.08f, h * 0.28f),
            size = Size(w * 0.16f, h * 0.14f),
            style = Stroke(width = 1.4f),
        )
        for (lineIdx in 0..3) {
            val ly = h * (0.45f + lineIdx * 0.036f)
            drawLine(
                color = scriptColor,
                start = Offset(cx + w * 0.06f, ly),
                end = Offset(cx + w * 0.25f, ly - h * 0.03f),
                strokeWidth = 1.6f,
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * Subtle corner Islamic star & arabesque filigree watermark used inside cards and background corners.
 */
@Composable
fun GeometricCornerLatticeOverlay(
    strokeColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val origin = Offset(0f, h)
        for (r in 1..4) {
            drawCircle(
                color = strokeColor,
                radius = r * 26f,
                center = origin,
                style = Stroke(width = 1.3f),
            )
        }
        for (deg in 0 until 90 step 15) {
            val rad = deg * (PI / 180.0)
            drawLine(
                color = strokeColor.copy(alpha = strokeColor.alpha * 0.7f),
                start = origin,
                end = Offset(
                    (cos(rad) * 108f).toFloat(),
                    h - (sin(rad) * 108f).toFloat(),
                ),
                strokeWidth = 1.0f,
            )
        }
        // Soft matching lattice hint on top-left corner
        for (r in 1..2) {
            drawCircle(
                color = strokeColor.copy(alpha = strokeColor.alpha * 0.65f),
                radius = r * 22f,
                center = Offset(w, 0f),
                style = Stroke(width = 1.1f),
            )
        }
    }
}

/**
 * Bottom Mosque Skyline silhouette with curved golden horizon trim matching the footer of the reference mockup.
 */
@Composable
fun DownloadsHubBottomSkyline(
    isDark: Boolean,
    isEmeraldDark: Boolean,
    isSepia: Boolean,
    modifier: Modifier = Modifier,
) {
    val silhouetteColor = when {
        isEmeraldDark -> Color(0xFF10B981).copy(alpha = 0.22f)
        isDark -> Color(0xFF38BDF8).copy(alpha = 0.20f)
        isSepia -> Color(0xFFB58E49).copy(alpha = 0.26f)
        else -> Color(0xFF8ECAF0).copy(alpha = 0.58f)
    }
    val latticeColor = when {
        isEmeraldDark -> Color(0xFF10B981).copy(alpha = 0.14f)
        isDark -> Color(0xFF38BDF8).copy(alpha = 0.12f)
        isSepia -> Color(0xFFB58E49).copy(alpha = 0.16f)
        else -> Color(0xFF9CD4F6).copy(alpha = 0.45f)
    }
    val goldCurveColor = when {
        isEmeraldDark -> Color(0xFFFBBF24).copy(alpha = 0.48f)
        isDark -> Color(0xFFFBBF24).copy(alpha = 0.42f)
        isSepia -> Color(0xFF9E7432).copy(alpha = 0.55f)
        else -> Color(0xFFD6AC57).copy(alpha = 0.75f)
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val baseY = h

        // Corner subtle arabesque arcs left and right
        for (i in 1..4) {
            drawCircle(
                color = latticeColor,
                radius = i * 24f,
                center = Offset(0f, baseY),
                style = Stroke(width = 1.2f),
            )
            drawCircle(
                color = latticeColor,
                radius = i * 24f,
                center = Offset(w, baseY),
                style = Stroke(width = 1.2f),
            )
        }

        // Skyline base plinth
        drawRect(
            color = silhouetteColor,
            topLeft = Offset(cx - w * 0.28f, baseY - h * 0.34f),
            size = Size(w * 0.56f, h * 0.34f),
        )

        // Central grand silhouette dome
        val domeR = (h * 0.48f).coerceAtMost(w * 0.10f)
        val dome = Path().apply {
            moveTo(cx - domeR, baseY - h * 0.34f)
            cubicTo(
                cx - domeR, baseY - h * 0.72f,
                cx - domeR * 0.35f, baseY - h * 0.85f,
                cx, baseY - h * 0.94f,
            )
            cubicTo(
                cx + domeR * 0.35f, baseY - h * 0.85f,
                cx + domeR, baseY - h * 0.72f,
                cx + domeR, baseY - h * 0.34f,
            )
            close()
        }
        drawPath(path = dome, color = silhouetteColor)
        drawLine(
            color = silhouetteColor,
            start = Offset(cx, baseY - h * 0.94f),
            end = Offset(cx, baseY - h * 1.02f),
            strokeWidth = 2.2f,
            cap = StrokeCap.Round,
        )

        // Side small domes & minarets
        val sideDomes = listOf(-w * 0.13f, w * 0.13f)
        sideDomes.forEach { dx ->
            val sx = cx + dx
            val sr = domeR * 0.62f
            drawCircle(
                color = silhouetteColor,
                radius = sr,
                center = Offset(sx, baseY - h * 0.34f),
            )
        }
        val minarets = listOf(-w * 0.21f, w * 0.21f)
        minarets.forEach { dx ->
            val mx = cx + dx
            drawRoundRect(
                color = silhouetteColor,
                topLeft = Offset(mx - 4f, baseY - h * 0.86f),
                size = Size(8f, h * 0.86f),
                cornerRadius = CornerRadius(4f, 4f),
            )
        }

        // Delicate sweeping golden bottom horizon curve
        val goldCurve = Path().apply {
            moveTo(0f, baseY - h * 0.45f)
            quadraticTo(cx, baseY + h * 0.30f, w, baseY - h * 0.45f)
        }
        drawPath(path = goldCurve, color = goldCurveColor, style = Stroke(width = 2.0f))
    }
}
