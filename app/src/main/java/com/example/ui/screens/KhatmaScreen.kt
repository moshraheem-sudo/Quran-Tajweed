package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.qurancore.engine.TajweedEngine
import com.example.qurancore.model.JuzKhatmaProgress
import com.example.qurancore.model.KhatmaJuzMeta
import com.example.qurancore.model.KhatmaJuzStatus
import com.example.ui.components.SkyHeroStatPill
import com.example.ui.components.SkySanctuaryPageScaffoldBox
import com.example.ui.components.SkySanctuarySectionHeader
import com.example.ui.components.SkySanctuaryTokens
import com.example.ui.components.SkySapphireHeroCard
import com.example.ui.components.SkySectionLabelRow
import com.example.ui.theme.CairoFontFamily

/**
 * 30-Juz Quran Khatmah Tracker styled with the exact Sky-Azure, Royal-Sapphire,
 * Frosted-Pearl, and Gold-Ornament materials of the Downloads Center ("التلاوات المحملة").
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun KhatmaScreen(
    juzMetas: List<KhatmaJuzMeta>,
    progressMap: Map<Int, JuzKhatmaProgress>,
    onOpenPage: (Int) -> Unit,
    onToggleJuzCompleted: (KhatmaJuzMeta) -> Unit,
    onResetJuz: (Int) -> Unit,
    onResetAll: () -> Unit,
    onBack: () -> Unit,
) {
    var showResetAllDialog by remember { mutableStateOf(false) }
    var juzToReset by remember { mutableStateOf<KhatmaJuzMeta?>(null) }

    val completedCount = remember(juzMetas, progressMap) {
        juzMetas.count { progressMap[it.juzNumber]?.isCompleted == true }
    }
    val inProgressCount = remember(juzMetas, progressMap) {
        juzMetas.count { meta ->
            val p = progressMap[meta.juzNumber]
            p != null && p.status(meta) == KhatmaJuzStatus.IN_PROGRESS
        }
    }
    val remainingCount = (30 - completedCount).coerceAtLeast(0)
    val overallProgress = (completedCount / 30f).coerceIn(0f, 1f)

    // Latest active Khatma position (most recently read uncompleted Juz, or first uncompleted Juz)
    val resumeTarget = remember(juzMetas, progressMap) {
        val latestInProgress = progressMap.values
            .filter { !it.isCompleted && it.lastReadPage != null }
            .maxByOrNull { it.updatedAtMs }
        if (latestInProgress != null) {
            val meta = juzMetas.firstOrNull { it.juzNumber == latestInProgress.juzNumber }
            if (meta != null) meta to (latestInProgress.lastReadPage ?: meta.startPage) else null
        } else {
            val nextUncompleted = juzMetas.firstOrNull { progressMap[it.juzNumber]?.isCompleted != true }
            nextUncompleted?.let { it to it.startPage }
        }
    }

    Scaffold(
        containerColor = SkySanctuaryTokens.PageContainerBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        SkySanctuaryPageScaffoldBox(
            modifier = Modifier.padding(innerPadding),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item(key = "khatma_sky_header") {
                    SkySanctuarySectionHeader(
                        title = "الختمة القرآنية",
                        subtitle = "متابعة يومية • ٣٠ جزءاً مستقلة",
                        onBack = onBack,
                        backTestTag = "khatma_back_btn",
                        trailingActionIcon = Icons.Filled.Refresh,
                        trailingActionDescription = "بدء ختمة جديدة",
                        trailingActionTestTag = "khatma_reset_all_btn",
                        onTrailingAction = { showResetAllDialog = true },
                    )
                }

                // Overall Khatmah Progress Royal Sapphire Hero Card
                item(key = "khatma_hero_card") {
                    SkySapphireHeroCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.20f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "${TajweedEngine.toArabicDigits((overallProgress * 100).toInt())}٪",
                                                fontFamily = CairoFontFamily,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 13.sp,
                                                color = SkySanctuaryTokens.GoldHighlight,
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = "تقدم الختمة الحالية",
                                                fontFamily = CairoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 18.sp,
                                                color = Color.White,
                                            )
                                            Text(
                                                text = "مكتمل ${TajweedEngine.toArabicDigits(completedCount)} من ٣٠ جزءاً",
                                                fontFamily = CairoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.5.sp,
                                                color = SkySanctuaryTokens.GoldHighlight,
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (completedCount == 30) {
                                            "مبارك! أتممت قراءة القرآن الكريم كاملاً بفضل الله."
                                        } else {
                                            "قراءة الختمة منفصلة تماماً عن المصحف والفهرس — يُحفظ تقدمك بدقة عند القراءة من هذه الشاشة."
                                        },
                                        fontFamily = CairoFontFamily,
                                        fontSize = 11.5.sp,
                                        lineHeight = 17.sp,
                                        color = Color.White.copy(alpha = 0.92f),
                                    )
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                Image(
                                    painter = painterResource(id = R.drawable.img_quran_rehal),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .width(96.dp)
                                        .height(82.dp),
                                )
                            }

                            LinearProgressIndicator(
                                progress = { overallProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = SkySanctuaryTokens.GoldHighlight,
                                trackColor = Color.White.copy(alpha = 0.24f),
                                strokeCap = StrokeCap.Round,
                            )

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SkyHeroStatPill(
                                    text = "${TajweedEngine.toArabicDigits(completedCount)} مكتمل",
                                    icon = Icons.Filled.CheckCircle,
                                    modifier = Modifier.widthIn(min = 96.dp),
                                )
                                SkyHeroStatPill(
                                    text = "${TajweedEngine.toArabicDigits(inProgressCount)} قيد القراءة",
                                    icon = Icons.Filled.Schedule,
                                    modifier = Modifier.widthIn(min = 104.dp),
                                )
                                SkyHeroStatPill(
                                    text = "${TajweedEngine.toArabicDigits(remainingCount)} متبقي",
                                    icon = Icons.Filled.Layers,
                                    modifier = Modifier.widthIn(min = 96.dp),
                                )
                            }

                            if (resumeTarget != null) {
                                val (resumeMeta, resumePage) = resumeTarget
                                val hasStarted = progressMap[resumeMeta.juzNumber]?.lastReadPage != null
                                Surface(
                                    onClick = { onOpenPage(resumePage) },
                                    shape = RoundedCornerShape(22.dp),
                                    color = Color.Transparent,
                                    border = BorderStroke(1.dp, SkySanctuaryTokens.HeroCtaBorder),
                                    shadowElevation = 4.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("khatma_resume_exact_btn"),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                Brush.horizontalGradient(
                                                    colors = SkySanctuaryTokens.HeroCtaGradient,
                                                ),
                                            )
                                            .padding(horizontal = 16.dp, vertical = 11.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                            contentDescription = null,
                                            tint = SkySanctuaryTokens.HeroPillText,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (hasStarted) {
                                                "متابعة الختمة: ${resumeMeta.arabicName} • صفحة ${TajweedEngine.toArabicDigits(resumePage)}"
                                            } else {
                                                "بدء الختمة: ${resumeMeta.arabicName} • صفحة ${TajweedEngine.toArabicDigits(resumePage)}"
                                            },
                                            fontFamily = CairoFontFamily,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SkySanctuaryTokens.HeroPillText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Filled.ChevronLeft,
                                            contentDescription = null,
                                            tint = SkySanctuaryTokens.HeroPillIconTint,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "khatma_section_label") {
                    SkySectionLabelRow(
                        title = "أجزاء الختمة الشريفة",
                        badgeText = "${TajweedEngine.toArabicDigits(completedCount)} / ٣٠ مكتمل",
                    )
                }

                // 30 Juz Frosted Pearl Cards
                items(juzMetas, key = { it.juzNumber }) { meta ->
                    val progress = progressMap[meta.juzNumber] ?: JuzKhatmaProgress(meta.juzNumber)
                    val status = progress.status(meta)
                    val pct = progress.progressPercentInt(meta)
                    val targetPage = progress.lastReadPage ?: meta.startPage

                    val statusLabel = when (status) {
                        KhatmaJuzStatus.COMPLETED -> "مكتمل"
                        KhatmaJuzStatus.IN_PROGRESS -> "قيد القراءة ${TajweedEngine.toArabicDigits(pct)}٪"
                        KhatmaJuzStatus.NOT_STARTED -> "لم يبدأ"
                    }
                    val statusColor = when (status) {
                        KhatmaJuzStatus.COMPLETED -> SkySanctuaryTokens.EmeraldSuccess
                        KhatmaJuzStatus.IN_PROGRESS -> SkySanctuaryTokens.SapphireAccent
                        KhatmaJuzStatus.NOT_STARTED -> SkySanctuaryTokens.InkSubtitle
                    }

                    Surface(
                        onClick = { onOpenPage(targetPage) },
                        modifier = Modifier
                            .widthIn(max = SkySanctuaryTokens.MaxContentWidth)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("khatma_juz_card_${meta.juzNumber}"),
                        shape = RoundedCornerShape(18.dp),
                        color = SkySanctuaryTokens.PearlCardBg,
                        border = BorderStroke(
                            width = if (status == KhatmaJuzStatus.COMPLETED) 1.3.dp else 1.dp,
                            color = if (status == KhatmaJuzStatus.COMPLETED) {
                                SkySanctuaryTokens.EmeraldSuccess.copy(alpha = 0.45f)
                            } else {
                                SkySanctuaryTokens.PearlCardBorder
                            },
                        ),
                        shadowElevation = 3.dp,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (status == KhatmaJuzStatus.COMPLETED) {
                                                SkySanctuaryTokens.EmeraldSuccess
                                            } else {
                                                SkySanctuaryTokens.IcyBadgeBg
                                            },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = TajweedEngine.toArabicDigits(meta.juzNumber),
                                        fontFamily = CairoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = if (status == KhatmaJuzStatus.COMPLETED) {
                                            Color.White
                                        } else {
                                            SkySanctuaryTokens.InkPrimary
                                        },
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = meta.arabicName,
                                            fontFamily = CairoFontFamily,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SkySanctuaryTokens.InkPrimary,
                                        )
                                        Surface(
                                            color = statusColor.copy(alpha = 0.13f),
                                            shape = RoundedCornerShape(10.dp),
                                        ) {
                                            Text(
                                                text = statusLabel,
                                                fontFamily = CairoFontFamily,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = statusColor,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = progress.locationDescription(meta),
                                        fontFamily = CairoFontFamily,
                                        fontSize = 11.5.sp,
                                        color = SkySanctuaryTokens.SapphireAccent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (status != KhatmaJuzStatus.NOT_STARTED) {
                                    IconButton(
                                        onClick = { juzToReset = meta },
                                        modifier = Modifier.size(40.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Refresh,
                                            contentDescription = "إعادة ضبط الجزء",
                                            tint = SkySanctuaryTokens.InkSubtitle,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onToggleJuzCompleted(meta) },
                                    modifier = Modifier.size(42.dp),
                                ) {
                                    Icon(
                                        imageVector = if (status == KhatmaJuzStatus.COMPLETED) {
                                            Icons.Filled.CheckCircle
                                        } else {
                                            Icons.Filled.RadioButtonUnchecked
                                        },
                                        contentDescription = "تحديد كمكتمل",
                                        tint = if (status == KhatmaJuzStatus.COMPLETED) {
                                            SkySanctuaryTokens.EmeraldSuccess
                                        } else {
                                            SkySanctuaryTokens.GoldOrnament
                                        },
                                    )
                                }
                            }

                            if (status == KhatmaJuzStatus.IN_PROGRESS) {
                                LinearProgressIndicator(
                                    progress = { progress.progressRatio(meta) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = SkySanctuaryTokens.SapphireAccent,
                                    trackColor = SkySanctuaryTokens.IcyBadgeBg,
                                    strokeCap = StrokeCap.Round,
                                )
                            }
                        }
                    }
                }

                item(key = "khatma_bottom_safe") {
                    Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.safeDrawing))
                }
            }
        }
    }

    if (showResetAllDialog) {
        AlertDialog(
            onDismissRequest = { showResetAllDialog = false },
            containerColor = SkySanctuaryTokens.PearlCardBg,
            icon = {
                Icon(
                    imageVector = Icons.Filled.MenuBook,
                    contentDescription = null,
                    tint = SkySanctuaryTokens.SapphireAccent,
                )
            },
            title = {
                Text(
                    text = "بدء ختمة جديدة",
                    fontFamily = CairoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = SkySanctuaryTokens.InkPrimary,
                )
            },
            text = {
                Text(
                    text = "هل أنت متأكد من رغبتك في تصفير تقدم جميع الأجزاء والبدء في ختمة قرآنية جديدة من البداية؟",
                    fontFamily = CairoFontFamily,
                    color = SkySanctuaryTokens.InkBody,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetAll()
                        showResetAllDialog = false
                    },
                ) {
                    Text(
                        text = "بدء من جديد",
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = SkySanctuaryTokens.SapphireAccent,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetAllDialog = false }) {
                    Text(
                        text = "إلغاء",
                        fontFamily = CairoFontFamily,
                        color = SkySanctuaryTokens.InkSubtitle,
                    )
                }
            },
        )
    }

    juzToReset?.let { meta ->
        AlertDialog(
            onDismissRequest = { juzToReset = null },
            containerColor = SkySanctuaryTokens.PearlCardBg,
            title = {
                Text(
                    text = "إعادة ضبط ${meta.arabicName}",
                    fontFamily = CairoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = SkySanctuaryTokens.InkPrimary,
                )
            },
            text = {
                Text(
                    text = "هل ترغب في إعادة تعيين تقدم هذا الجزء والبدء فيه من جديد؟",
                    fontFamily = CairoFontFamily,
                    color = SkySanctuaryTokens.InkBody,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetJuz(meta.juzNumber)
                        juzToReset = null
                    },
                ) {
                    Text(
                        text = "إعادة ضبط",
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = SkySanctuaryTokens.SapphireAccent,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { juzToReset = null }) {
                    Text(
                        text = "إلغاء",
                        fontFamily = CairoFontFamily,
                        color = SkySanctuaryTokens.InkSubtitle,
                    )
                }
            },
        )
    }
}
