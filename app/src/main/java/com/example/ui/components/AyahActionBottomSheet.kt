package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.qurancore.engine.TajweedEngine
import com.example.qurancore.engine.TajweedRenderConfig
import com.example.qurancore.model.Ayah
import com.example.qurancore.model.Surah
import com.example.qurancore.model.TajweedRule
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.KfgqpcUthmanicFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AyahActionBottomSheet(
    ayah: Ayah,
    surah: Surah,
    isFavorite: Boolean,
    isBookmarked: Boolean = false,
    tajweedEngine: TajweedEngine,
    renderConfig: TajweedRenderConfig,
    onPlayAyah: () -> Unit,
    onRepeatAyah: () -> Unit,
    onCopyAyah: () -> Unit,
    onShareText: () -> Unit,
    onShareImage: () -> Unit,
    onShareAudio: () -> Unit = {},
    onToggleFavorite: () -> Unit,
    onSaveBookmark: () -> Unit,
    onInspectRule: (TajweedRule) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val palette = SkySanctuaryTokens.current
    // Always display vivid Tajweed colors inside the Ayah inspector preview to match the rules list below
    val inspectorConfig = remember(renderConfig) {
        renderConfig.copy(enabled = true)
    }
    val styledAyah = remember(ayah.globalId, inspectorConfig) {
        tajweedEngine.buildStyledAyahText(ayah, inspectorConfig)
    }
    val ayahRules = remember(ayah.globalId) {
        tajweedEngine.analyzeAyahRules(ayah)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.pearlCardBg,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 22.dp),
        ) {
            // Surah & Ayah Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${surah.name} — الآية ${TajweedEngine.toArabicDigits(ayah.ayahNumber)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = palette.goldOrnament.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = "ص ${TajweedEngine.toArabicDigits(ayah.page)} • ج ${TajweedEngine.toArabicDigits(ayah.juz)} • ح ${TajweedEngine.toArabicDigits(ayah.hizbNumber)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            if (ayah.hasSajda) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = palette.goldOrnament.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = "۩ موضع سجدة تلاوة",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Authentic KFGQPC Uthmani Ayah Preview Box with live Tajweed colors
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, palette.goldOrnament.copy(alpha = 0.45f)),
            ) {
                UthmaniAyahWithMedallion(
                    ayahText = ayah.uthmaniText,
                    ayahNumber = ayah.ayahNumber,
                    styledAyahText = styledAyah,
                    hasSajda = ayah.hasSajda,
                    fontSize = 22.sp,
                    lineHeight = 40.sp,
                    textColor = MaterialTheme.colorScheme.onSurface,
                    medallionTint = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Edge-to-edge full-width justified action button rows (flush on both right & left edges)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Row 1 (2 equal-width stretched primary recitation actions)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AyahJustifiedActionButton(
                        icon = Icons.Filled.PlayArrow,
                        label = "تشغيل التلاوة",
                        accent = MaterialTheme.colorScheme.primary,
                        isPrimaryFilled = true,
                        testTag = "ayah_action_play",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onPlayAyah()
                            onDismiss()
                        },
                    )
                    AyahJustifiedActionButton(
                        icon = Icons.Filled.RepeatOne,
                        label = "تكرار الآية",
                        accent = MaterialTheme.colorScheme.tertiary,
                        isPrimaryFilled = false,
                        testTag = "ayah_action_repeat",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onRepeatAyah()
                            onDismiss()
                        },
                    )
                }

                // Row 2 (3 equal-width stretched copy & share actions)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AyahJustifiedActionButton(
                        icon = Icons.Filled.ContentCopy,
                        label = "نسخ الآية",
                        accent = MaterialTheme.colorScheme.primary,
                        isCompact = true,
                        testTag = "ayah_action_copy",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onCopyAyah()
                            onDismiss()
                        },
                    )
                    AyahJustifiedActionButton(
                        icon = Icons.Filled.Share,
                        label = "مشاركة نص",
                        accent = MaterialTheme.colorScheme.primary,
                        isCompact = true,
                        testTag = "ayah_action_share_text",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onShareText()
                            onDismiss()
                        },
                    )
                    AyahJustifiedActionButton(
                        icon = Icons.Filled.Image,
                        label = "مشاركة صورة",
                        accent = palette.goldOrnament,
                        isCompact = true,
                        labelFontSizeSp = 9.5f,
                        testTag = "ayah_action_share_image",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onShareImage()
                            onDismiss()
                        },
                    )
                }

                // Row 3 (3 equal-width stretched actions: Share Audio, Favorite, Unified Bookmark)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AyahJustifiedActionButton(
                        icon = Icons.Filled.AudioFile,
                        label = "مشاركة صوت",
                        accent = MaterialTheme.colorScheme.primary,
                        isCompact = true,
                        testTag = "ayah_action_share_audio",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onShareAudio()
                            onDismiss()
                        },
                    )
                    AyahJustifiedActionButton(
                        icon = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        label = if (isFavorite) "في المفضلة" else "المفضلة",
                        accent = if (isFavorite) palette.dangerRed else MaterialTheme.colorScheme.primary,
                        isCompact = true,
                        testTag = "ayah_action_favorite",
                        modifier = Modifier.weight(1f),
                        onClick = onToggleFavorite,
                    )
                    AyahJustifiedActionButton(
                        icon = if (isBookmarked) Icons.Filled.BookmarkAdded else Icons.Filled.BookmarkAdd,
                        label = if (isBookmarked) "محفوظة" else "علامة مرجعية",
                        accent = palette.emeraldSuccess,
                        isPrimaryFilled = isBookmarked,
                        isCompact = true,
                        testTag = "ayah_action_bookmark",
                        modifier = Modifier.weight(1f),
                        onClick = onSaveBookmark,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            // Tajweed rules inside this Ayah
            Text(
                text = "أحكام التجويد في هذه الآية (${TajweedEngine.toArabicDigits(ayahRules.size)})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (ayahRules.isEmpty()) {
                Text(
                    text = "لا توجد مواضع ملونة مسجلة في هذه الآية وفق المصدر المعتمد.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                ayahRules.forEach { (rule, excerpts) ->
                    val liveColor = tajweedEngine.resolveColor(rule.code, inspectorConfig)
                        ?: Color(rule.defaultColorArgb)
                    Surface(
                        onClick = { onInspectRule(rule) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        border = BorderStroke(1.dp, liveColor.copy(alpha = 0.35f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(liveColor)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${rule.arabicName} (${TajweedEngine.toArabicDigits(excerpts.size)})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = excerpts.take(3).joinToString("  •  "),
                                    fontFamily = KfgqpcUthmanicFontFamily,
                                    fontSize = 16.sp,
                                    color = liveColor,
                                )
                            }
                            Text(
                                text = rule.maddDuration,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AyahJustifiedActionButton(
    icon: ImageVector,
    label: String,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    isPrimaryFilled: Boolean = false,
    isCompact: Boolean = false,
    labelFontSizeSp: Float = if (isCompact) 10.2f else 12f,
    onClick: () -> Unit,
) {
    val containerColor = if (isPrimaryFilled) accent else accent.copy(alpha = 0.11f)
    val contentColor = if (isPrimaryFilled) Color.White else MaterialTheme.colorScheme.onSurface
    val iconTint = if (isPrimaryFilled) Color.White else accent
    val borderColor = if (isPrimaryFilled) accent else accent.copy(alpha = 0.35f)

    Surface(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (isCompact) 5.dp else 8.dp,
                    vertical = if (isCompact) 8.dp else 10.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(if (isCompact) 15.dp else 17.dp),
            )
            Spacer(modifier = Modifier.width(if (isCompact) 4.dp else 5.dp))
            Text(
                text = label,
                fontFamily = CairoFontFamily,
                fontSize = labelFontSizeSp.sp,
                lineHeight = (labelFontSizeSp + 3f).sp,
                fontWeight = if (isPrimaryFilled) FontWeight.Bold else FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                softWrap = false,
            )
        }
    }
}
