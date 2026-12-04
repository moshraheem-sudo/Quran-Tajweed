package com.example.qurancore.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.ForegroundColorSpan
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.qurancore.engine.TajweedEngine
import com.example.qurancore.engine.TajweedRenderConfig
import com.example.qurancore.model.Ayah
import com.example.qurancore.model.Surah
import java.io.File
import java.io.FileOutputStream

/**
 * Renders a shareable Ayah card Bitmap directly from the real Uthmani Quran text, bundled
 * Amiri Quran typeface, and active Tajweed colors (NEVER uses AI image generation).
 */
object AyahImageRenderer {

    fun renderAndSaveShareUri(
        context: Context,
        ayah: Ayah,
        surah: Surah,
        tajweedEngine: TajweedEngine,
        config: TajweedRenderConfig,
    ): Uri {
        val width = 1080
        val padding = 96f
        val contentWidth = (width - padding * 2).toInt()

        val quranTypeface = ResourcesCompat.getFont(context, R.font.kfgqpc_uthmanic_hafs)
            ?: ResourcesCompat.getFont(context, R.font.amiri_quran)
        val uiTypeface = ResourcesCompat.getFont(context, R.font.cairo)

        val spannable = buildAyahSpannableWithMedallion(
            ayah = ayah,
            tajweedEngine = tajweedEngine,
            config = config,
            uiTypeface = uiTypeface,
            ringColorArgb = 0xFF104C3B.toInt(),
            textColorArgb = 0xFF171711.toInt(),
            roseColorArgb = 0xFFD52B5E.toInt(),
        )

        val ayahTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF171711.toInt()
            textSize = 54f
            typeface = quranTypeface
        }

        val staticLayout = StaticLayout.Builder
            .obtain(spannable, 0, spannable.length, ayahTextPaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(22f, 1.25f)
            .setIncludePad(true)
            .build()

        val headerHeight = 160f
        val footerHeight = 140f
        val height = (headerHeight + staticLayout.height + footerHeight + padding * 2).toInt()
            .coerceAtLeast(720)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Ivory Mushaf background
        canvas.drawColor(0xFFFDF8E9.toInt())

        // Outer emerald frame
        val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 8f
            color = 0xFF104C3B.toInt()
        }
        canvas.drawRoundRect(
            RectF(36f, 36f, width - 36f, height - 36f),
            24f,
            24f,
            outerPaint,
        )

        // Inner gold hairline
        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = 0xFFC6A45D.toInt()
        }
        canvas.drawRoundRect(
            RectF(52f, 52f, width - 52f, height - 52f),
            18f,
            18f,
            innerPaint,
        )

        // Header cartouche
        val cartoucheFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = 0xFF104C3B.toInt()
        }
        val cartoucheRect = RectF(width * 0.22f, 84f, width * 0.78f, 166f)
        canvas.drawRoundRect(cartoucheRect, 40f, 40f, cartoucheFill)
        canvas.drawRoundRect(cartoucheRect, 40f, 40f, innerPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFDF8E9.toInt()
            textSize = 36f
            textAlign = Paint.Align.CENTER
            typeface = uiTypeface
        }
        canvas.drawText(
            "${surah.name} • آية ${TajweedEngine.toArabicDigits(ayah.ayahNumber)}",
            width / 2f,
            138f,
            titlePaint,
        )

        // Draw Ayah body
        canvas.save()
        canvas.translate(padding, headerHeight + padding * 0.6f)
        staticLayout.draw(canvas)
        canvas.restore()

        // Footer metadata
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF176B50.toInt()
            textSize = 28f
            textAlign = Paint.Align.CENTER
            typeface = uiTypeface
        }
        canvas.drawText(
            "صوت القرءان • الجزء ${TajweedEngine.toArabicDigits(ayah.juz)} • صفحة ${TajweedEngine.toArabicDigits(ayah.page)}",
            width / 2f,
            height - 76f,
            footerPaint,
        )

        val dir = File(context.cacheDir, "ayah_cards").apply { mkdirs() }
        val file = File(dir, "ayah_${ayah.surahNumber}_${ayah.ayahNumber}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()

        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
    }

    /**
     * Renders a luxury customizable Verse Share Card matching Noor Al-Atra's QuranVerseShareSheet:
     * 8 themes, 6 aspect ratios (auto, 9:16, 4:5, 1:1, 3:4, 16:9), Basmala toggle, Sadaqallah toggle,
     * optional Tajweed colors, gilded ornamental double border, and corner arcs.
     */
    fun renderLuxuryCardAndSaveShareUri(
        context: Context,
        ayah: Ayah,
        surah: Surah,
        tajweedEngine: TajweedEngine,
        tajweedConfig: TajweedRenderConfig,
        shareConfig: com.example.qurancore.model.VerseCardShareConfig,
    ): Uri {
        val theme = shareConfig.theme
        val ratio = shareConfig.aspectRatio.ratio
        val isWide = ratio != null && ratio > 1.3f

        // Exact high-resolution canvas dimensions per selected aspect ratio
        val width = if (isWide) 1920 else 1080
        val padding = if (isWide) 136f else 108f
        val contentWidth = (width - padding * 2).toInt()

        val quranTypeface = ResourcesCompat.getFont(context, R.font.kfgqpc_uthmanic_hafs)
            ?: ResourcesCompat.getFont(context, R.font.amiri_quran)
        val amiriTypeface = ResourcesCompat.getFont(context, R.font.amiri_quran) ?: quranTypeface
        val uiTypeface = ResourcesCompat.getFont(context, R.font.cairo)

        fun androidx.compose.ui.graphics.Color.toArgbInt(): Int = android.graphics.Color.argb(
            (alpha * 255f).toInt().coerceIn(0, 255),
            (red * 255f).toInt().coerceIn(0, 255),
            (green * 255f).toInt().coerceIn(0, 255),
            (blue * 255f).toInt().coerceIn(0, 255),
        )

        val activeCfg = tajweedConfig.copy(
            enabled = shareConfig.showTajweedColors,
            isDarkSurface = theme.isDark,
        )
        val spannable = buildAyahSpannableWithMedallion(
            ayah = ayah,
            tajweedEngine = tajweedEngine,
            config = activeCfg,
            uiTypeface = uiTypeface,
            ringColorArgb = theme.goldColor.toArgbInt(),
            textColorArgb = theme.textColor.toArgbInt(),
            roseColorArgb = if (theme.isDark) 0xFFE36B8B.toInt() else 0xFFD52B5E.toInt(),
        )

        val scaleFactor = (shareConfig.fontSizeSp / 22f).coerceIn(0.75f, 1.55f)
        val basmalaBlockH = if (shareConfig.showBasmala && surah.number != 9) 88f else 0f
        val sadaqaBlockH = if (shareConfig.showSadaqallah) 78f else 0f
        val headerBlockH = 128f
        val footerBlockH = 104f

        val fixedHeight = if (ratio != null && ratio > 0f) {
            (width / ratio).toInt().coerceIn(720, 2200)
        } else null

        val maxAyahHeight = if (fixedHeight != null) {
            (fixedHeight - padding * 2f - headerBlockH - basmalaBlockH - sadaqaBlockH - footerBlockH)
                .coerceAtLeast(180f)
        } else Float.MAX_VALUE

        // Auto-fit Ayah typography cleanly inside fixed ratios so the aspect ratio stays exact and no text clips
        var currentTextSize = (if (isWide) 64f else 56f) * scaleFactor
        var staticLayout: StaticLayout
        while (true) {
            val ayahTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.textColor.toArgbInt()
                textSize = currentTextSize
                typeface = quranTypeface
            }
            staticLayout = StaticLayout.Builder
                .obtain(spannable, 0, spannable.length, ayahTextPaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(20f, 1.24f)
                .setIncludePad(true)
                .build()
            if (staticLayout.height <= maxAyahHeight || currentTextSize <= 28f) break
            currentTextSize -= 3f
        }

        val naturalHeight = (headerBlockH + basmalaBlockH + staticLayout.height + sadaqaBlockH + footerBlockH + padding * 2f)
            .toInt()
            .coerceAtLeast(820)
        val height = fixedHeight ?: naturalHeight

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Vertical luxury gradient background covering entire canvas
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                theme.bgTop.toArgbInt(),
                theme.bgBottom.toArgbInt(),
                android.graphics.Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // 2. Soft center radial golden sanctuary illumination
        val goldInt = theme.goldColor.toArgbInt()
        val borderInt = theme.borderColor.toArgbInt()
        val glowAlpha = if (theme.isDark) 26 else 20
        val glowColor = android.graphics.Color.argb(
            glowAlpha,
            android.graphics.Color.red(goldInt),
            android.graphics.Color.green(goldInt),
            android.graphics.Color.blue(goldInt),
        )
        val glowRadius = maxOf(width, height) * 0.52f
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.RadialGradient(
                width / 2f, height / 2f, glowRadius,
                glowColor, android.graphics.Color.TRANSPARENT,
                android.graphics.Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(width / 2f, height / 2f, glowRadius, glowPaint)

        // 3. Single unified outer border & gilded inner frame hugging ALL 4 canvas edges uniformly
        val outerFrame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = borderInt
        }
        canvas.drawRoundRect(RectF(36f, 36f, width - 36f, height - 36f), 28f, 28f, outerFrame)

        val gildedFrame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = goldInt
        }
        canvas.drawRoundRect(RectF(56f, 56f, width - 56f, height - 56f), 22f, 22f, gildedFrame)

        // 4. Ornamental golden corner medallions
        val cornerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = goldInt
        }
        listOf(
            56f to 56f,
            (width - 56f) to 56f,
            56f to (height - 56f),
            (width - 56f) to (height - 56f),
        ).forEach { (cx, cy) ->
            canvas.drawCircle(cx, cy, 8f, cornerPaint)
        }

        // 5. Balanced top / center / bottom layout across full frame height
        val topY = padding
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.titleColor.toArgbInt()
            textSize = if (isWide) 40f else 36f
            textAlign = Paint.Align.CENTER
            typeface = uiTypeface
        }
        val titleText = "${surah.name} • الآية ${TajweedEngine.toArabicDigits(ayah.ayahNumber)}"
        canvas.drawText(titleText, width / 2f, topY + 44f, titlePaint)

        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldInt
            strokeWidth = 2.5f
        }
        canvas.drawLine(width * 0.24f, topY + 72f, width * 0.76f, topY + 72f, dividerPaint)

        var headerBottomY = topY + headerBlockH
        if (shareConfig.showBasmala && surah.number != 9) {
            val basmalaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.basmalaColor.toArgbInt()
                textSize = if (isWide) 48f else 44f
                textAlign = Paint.Align.CENTER
                typeface = amiriTypeface
            }
            canvas.drawText("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", width / 2f, headerBottomY + 28f, basmalaPaint)
            headerBottomY += basmalaBlockH
        }

        val footerTopY = height - padding - footerBlockH
        val sadaqaTopY = if (shareConfig.showSadaqallah) footerTopY - sadaqaBlockH else footerTopY
        val ayahAreaTop = headerBottomY
        val ayahAreaHeight = (sadaqaTopY - ayahAreaTop).coerceAtLeast(staticLayout.height.toFloat())
        val ayahY = ayahAreaTop + ((ayahAreaHeight - staticLayout.height) / 2f).coerceAtLeast(0f)

        // Authentic Uthmani Ayah centered inside the unified frame
        canvas.save()
        canvas.translate(padding, ayahY)
        staticLayout.draw(canvas)
        canvas.restore()

        // Optional Sadaqallah above footer
        if (shareConfig.showSadaqallah) {
            val sadaqaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.basmalaColor.toArgbInt()
                textSize = if (isWide) 38f else 34f
                textAlign = Paint.Align.CENTER
                typeface = amiriTypeface
            }
            canvas.drawText("صَدَقَ اللَّهُ العَلِيُّ العَظِيمُ", width / 2f, sadaqaTopY + 44f, sadaqaPaint)
        }

        // Footer metadata ("صوت القرءان")
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.footerColor.toArgbInt()
            textSize = if (isWide) 30f else 26f
            textAlign = Paint.Align.CENTER
            typeface = uiTypeface
        }
        canvas.drawText(
            "صوت القرءان • الجزء ${TajweedEngine.toArabicDigits(ayah.juz)} • صفحة ${TajweedEngine.toArabicDigits(ayah.page)}",
            width / 2f,
            height - 82f,
            footerPaint,
        )

        val dir = File(context.cacheDir, "ayah_cards").apply { mkdirs() }
        val file = File(dir, "ayah_${ayah.surahNumber}_${ayah.ayahNumber}_${theme.id}_${shareConfig.aspectRatio.id}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()

        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
    }

    private fun buildAyahSpannableWithMedallion(
        ayah: Ayah,
        tajweedEngine: TajweedEngine,
        config: TajweedRenderConfig,
        uiTypeface: android.graphics.Typeface?,
        ringColorArgb: Int,
        textColorArgb: Int,
        roseColorArgb: Int,
    ): SpannableStringBuilder {
        val sajdaSuffix = if (ayah.hasSajda) " ۩" else ""
        val markerPlaceholder = " ◯"
        val fullString = "${ayah.uthmaniText}$sajdaSuffix$markerPlaceholder"
        val spannable = SpannableStringBuilder(fullString)

        if (config.enabled) {
            val textLen = ayah.uthmaniText.length
            for (span in ayah.tajweedSpans) {
                if (span.start < 0 || span.end > textLen || span.start >= span.end) continue
                val color = tajweedEngine.resolveColor(span.ruleCode, config) ?: continue
                val argb = android.graphics.Color.argb(
                    (color.alpha * 255).toInt().coerceIn(0, 255),
                    (color.red * 255).toInt().coerceIn(0, 255),
                    (color.green * 255).toInt().coerceIn(0, 255),
                    (color.blue * 255).toInt().coerceIn(0, 255),
                )
                spannable.setSpan(
                    ForegroundColorSpan(argb),
                    span.start,
                    span.end,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
            }
        }

        val spanStart = fullString.length - 1
        spannable.setSpan(
            AyahMedallionReplacementSpan(
                digits = TajweedEngine.toArabicDigits(ayah.ayahNumber),
                uiTypeface = uiTypeface,
                ringColorArgb = ringColorArgb,
                textColorArgb = textColorArgb,
                roseColorArgb = roseColorArgb,
            ),
            spanStart,
            fullString.length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
        )
        return spannable
    }

    private class AyahMedallionReplacementSpan(
        private val digits: String,
        private val uiTypeface: android.graphics.Typeface?,
        private val ringColorArgb: Int,
        private val textColorArgb: Int,
        private val roseColorArgb: Int,
    ) : android.text.style.ReplacementSpan() {
        override fun getSize(
            paint: Paint,
            text: CharSequence?,
            start: Int,
            end: Int,
            fm: Paint.FontMetricsInt?,
        ): Int {
            val factor = when {
                digits.length >= 3 -> 1.58f
                digits.length == 2 -> 1.38f
                else -> 1.24f
            }
            return (paint.textSize * factor).toInt().coerceAtLeast(24)
        }

        override fun draw(
            canvas: Canvas,
            text: CharSequence?,
            start: Int,
            end: Int,
            x: Float,
            top: Int,
            y: Int,
            bottom: Int,
            paint: Paint,
        ) {
            val width = getSize(paint, text, start, end, null).toFloat()
            val centerX = x + width / 2f
            val centerY = y - paint.textSize * 0.28f
            val radius = (paint.textSize * 0.54f).coerceAtLeast(10f)

            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ringColorArgb
                style = Paint.Style.STROKE
                strokeWidth = (radius * 0.14f).coerceAtLeast(2f)
            }
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = roseColorArgb
                style = Paint.Style.FILL
            }
            val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textColorArgb
                typeface = uiTypeface
                isFakeBoldText = true
                textAlign = Paint.Align.CENTER
                textSize = radius * (if (digits.length >= 3) 0.92f else 1.12f)
            }

            canvas.drawCircle(centerX, centerY, radius, ringPaint)
            canvas.drawCircle(centerX, centerY - radius, radius * 0.18f, dotPaint)
            canvas.drawCircle(centerX, centerY + radius, radius * 0.18f, dotPaint)

            val numFm = numPaint.fontMetrics
            val numY = centerY - (numFm.ascent + numFm.descent) / 2f
            canvas.drawText(digits, centerX, numY, numPaint)
        }
    }
}

