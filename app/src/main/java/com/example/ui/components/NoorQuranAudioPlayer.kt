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
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.ReciterSurahPlayerState
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.LocalMushafPalette

fun formatAudioDurationMs(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L).toInt()
    val hours = totalSec / 3600
    val minutes = (totalSec % 3600) / 60
    val seconds = totalSec % 60
    return if (hours > 0) {
        String.format(java.util.Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(java.util.Locale.US, "%02d:%02d", minutes, seconds)
    }
}

/**
 * Exact Noor Al-Atra style Mini Quran Audio Player docked at the bottom of the Reciters screens.
 * Tapping the bar expands the Full Quran Audio Player Sheet ("مشغل القرآن").
 */
@Composable
fun NoorQuranMiniAudioPlayer(
    state: ReciterSurahPlayerState,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!state.isActive) return
    val palette = LocalMushafPalette.current
    val progress = if (state.durationMs > 0L) {
        (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onExpand)
            .testTag("noor_mini_audio_player"),
        shape = RoundedCornerShape(18.dp),
        color = palette.audioCardContainer,
        border = BorderStroke(1.2.dp, palette.audioCardBorder),
        shadowElevation = 8.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Live slim progress bar along the top edge
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                color = palette.audioCardPlayBg,
                trackColor = palette.audioCardControlBg,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Iconic Quran Emblem Badge
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.audioCardControlBg,
                    border = BorderStroke(0.8.dp, palette.audioCardBorder.copy(alpha = 0.6f)),
                    modifier = Modifier.size(42.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = "مشغل القرآن",
                            tint = palette.audioCardPlayBg,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.surahName,
                        fontFamily = AmiriFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.audioCardContent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = buildString {
                            append(state.reciterName)
                            if (state.durationMs > 0L) {
                                append(" • ")
                                append(formatAudioDurationMs(state.positionMs))
                                append(" / ")
                                append(formatAudioDurationMs(state.durationMs))
                            } else if (state.isOffline) {
                                append(" • دون إنترنت")
                            }
                        },
                        fontFamily = CairoFontFamily,
                        fontSize = 11.sp,
                        color = palette.audioCardSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Expand chevron indicator
                IconButton(
                    onClick = onExpand,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("noor_mini_expand_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowUp,
                        contentDescription = "فتح مشغل القرآن الكامل",
                        tint = palette.audioCardSecondary,
                    )
                }

                // Play / Pause circle
                Surface(
                    onClick = onTogglePlayPause,
                    shape = CircleShape,
                    color = palette.audioCardPlayBg,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("noor_mini_play_pause_btn"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (state.isBuffering) {
                            CircularProgressIndicator(
                                color = palette.audioCardPlayIcon,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (state.isPlaying) "إيقاف مؤقت" else "تشغيل",
                                tint = palette.audioCardPlayIcon,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(2.dp))

                IconButton(
                    onClick = onStop,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("noor_mini_stop_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "إيقاف الصوت",
                        tint = palette.audioCardContent.copy(alpha = 0.75f),
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }
}

/**
 * Circular download progress ring with an integrated Cancel ('×') icon in the center.
 * Used across ReciterDetailScreen, NoorQuranFullAudioPlayerSheet, and DownloadsScreen.
 */
@Composable
fun CircularDownloadCancelButton(
    progress: Float, // 0f..1f determinate, < 0f indeterminate
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 42.dp,
    ringColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.primaryContainer,
) {
    Surface(
        onClick = onCancel,
        shape = CircleShape,
        color = trackColor.copy(alpha = 0.45f),
        modifier = modifier
            .size(size)
            .testTag("circular_download_cancel_btn"),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (progress < 0f) {
                CircularProgressIndicator(
                    modifier = Modifier.size(size - 4.dp),
                    strokeWidth = 3.dp,
                    color = ringColor,
                    trackColor = trackColor,
                )
            } else {
                CircularProgressIndicator(
                    progress = { progress.coerceIn(0.03f, 1f) },
                    modifier = Modifier.size(size - 4.dp),
                    strokeWidth = 3.dp,
                    color = ringColor,
                    trackColor = trackColor,
                )
            }
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "إلغاء التنزيل",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/**
 * Exact Noor Al-Atra Full Audio Player Sheet ("مشغل القرآن"):
 * - Top bar: Stop audio button, centered "مشغل القرآن", collapse down chevron
 * - 140dp rounded-24dp gradient Quran artwork card ("القرآن الكريم")
 * - Surah title + Reciter & Riwayah subtitle + live offline indicator
 * - Interactive seekable Slider with MM:SS elapsed / total timestamps
 * - Transport controls: Prev Surah, -10s, big Play/Pause, +10s, Next Surah
 * - Utility row: Speed (0.75x..1.5x), Repeat Surah, Bookmark, Download (with circular progress + cancel), Share MP3
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoorQuranFullAudioPlayerSheet(
    state: ReciterSurahPlayerState,
    isBookmarked: Boolean,
    isDownloaded: Boolean,
    downloadProgress: Float? = null,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipBackward10: () -> Unit,
    onSkipForward10: () -> Unit,
    onPrevSurah: () -> Unit,
    onNextSurah: () -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleRepeat: () -> Unit,
    onToggleAutoPlayNext: () -> Unit = {},
    onToggleBookmark: () -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit = {},
    onShare: () -> Unit,
    onStopAndClose: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalMushafPalette.current
    val sanctuaryPalette = SkySanctuaryTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }

    val liveFraction = if (state.durationMs > 0L) {
        (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val sliderValue = if (isScrubbing) scrubFraction else liveFraction
    val displayPosMs = if (isScrubbing && state.durationMs > 0L) {
        (scrubFraction * state.durationMs).toLong()
    } else {
        state.positionMs
    }

    val artworkGradient = if (palette.isDark) {
        Brush.linearGradient(
            colors = listOf(
                palette.audioCardContainer,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                sanctuaryPalette.pageGradientColors.first(),
                sanctuaryPalette.icyChipBg,
            )
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sanctuaryPalette.pearlCardBg,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .size(width = 44.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top Bar: Stop Audio | "مشغل القرآن" | Collapse Down
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        onStopAndClose()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("noor_full_stop_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.StopCircle,
                        contentDescription = "إيقاف الصوت",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(26.dp),
                    )
                }

                Text(
                    text = "مشغل القرآن",
                    fontFamily = CairoFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("noor_full_collapse_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = "تصغير المشغل",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Iconic Noor Al-Atra 140dp Gradient Quran Artwork Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                shadowElevation = 6.dp,
                modifier = Modifier.size(144.dp),
            ) {
                Box(
                    modifier = Modifier
                        .background(artworkGradient),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = "القرآن الكريم",
                            tint = if (palette.isDark) sanctuaryPalette.goldOrnament else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(50.dp),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "القرآن الكريم",
                            fontFamily = AmiriFontFamily,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (palette.isDark) Color.White else MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Surah Name + Reciter & Riwayah
            Text(
                text = state.surahName,
                fontFamily = AmiriFontFamily,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${state.reciterName} • ${state.styleName}",
                fontFamily = CairoFontFamily,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (state.isOffline || isDownloaded) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = sanctuaryPalette.emeraldSuccess.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(0.8.dp, sanctuaryPalette.emeraldSuccess.copy(alpha = 0.4f)),
                ) {
                    Text(
                        text = "متوفر دون إنترنت",
                        fontFamily = CairoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = sanctuaryPalette.emeraldSuccess,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                }
            }

            if (state.errorMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = state.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Seek Slider & Elapsed / Total Timestamps
            Slider(
                value = sliderValue,
                onValueChange = { value ->
                    isScrubbing = true
                    scrubFraction = value
                },
                onValueChangeFinished = {
                    if (state.durationMs > 0L) {
                        onSeekTo((scrubFraction * state.durationMs).toLong())
                    }
                    isScrubbing = false
                },
                enabled = state.durationMs > 0L,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("noor_full_seek_slider"),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatAudioDurationMs(displayPosMs),
                    fontFamily = CairoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = if (state.durationMs > 0L) formatAudioDurationMs(state.durationMs) else "--:--",
                    fontFamily = CairoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Main Transport Controls: Prev Surah, -10s, Big Play/Pause, +10s, Next Surah
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onPrevSurah,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("noor_full_prev_surah_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext, // RTL visual previous
                        contentDescription = "السورة السابقة",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(30.dp),
                    )
                }

                IconButton(
                    onClick = onSkipBackward10,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("noor_full_replay10_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Replay10,
                        contentDescription = "رجوع ١٠ ثوانٍ",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(28.dp),
                    )
                }

                Surface(
                    onClick = onTogglePlayPause,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .size(66.dp)
                        .testTag("noor_full_play_pause_btn"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (state.isBuffering) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(28.dp),
                            )
                        } else {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (state.isPlaying) "إيقاف مؤقت" else "تشغيل",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onSkipForward10,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("noor_full_forward10_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Forward10,
                        contentDescription = "تقديم ١٠ ثوانٍ",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(28.dp),
                    )
                }

                IconButton(
                    onClick = onNextSurah,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("noor_full_next_surah_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipPrevious, // RTL visual next
                        contentDescription = "السورة التالية",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Auto-advance next surah status & toggle pill ("الانتقال التلقائي للسورة التالية")
            Surface(
                onClick = onToggleAutoPlayNext,
                shape = RoundedCornerShape(14.dp),
                color = if (state.autoPlayNext && !state.repeatSurah) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = if (state.autoPlayNext && !state.repeatSurah) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("noor_full_autoplay_next_toggle"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                            contentDescription = "الانتقال التلقائي للسورة التالية",
                            tint = if (state.autoPlayNext) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "الانتقال تلقائياً للسورة التالية عند الانتهاء",
                            fontFamily = CairoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (state.autoPlayNext) "مفعّل" else "متوقف",
                        fontFamily = CairoFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (state.autoPlayNext) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Utility Actions Row: Speed, Repeat, Bookmark, Download, Share
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PlayerSheetActionPill(
                    label = "${state.playbackSpeed}x",
                    icon = null,
                    isActive = state.playbackSpeed != 1.0f,
                    modifier = Modifier.weight(1f),
                    onClick = onCycleSpeed,
                )
                PlayerSheetActionPill(
                    label = "تكرار",
                    icon = if (state.repeatSurah) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                    isActive = state.repeatSurah,
                    modifier = Modifier.weight(1f),
                    onClick = onToggleRepeat,
                )
                PlayerSheetActionPill(
                    label = if (isBookmarked) "محفوظة" else "حفظ",
                    icon = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    isActive = isBookmarked,
                    modifier = Modifier.weight(1f),
                    onClick = onToggleBookmark,
                )
                if (downloadProgress != null) {
                    val pctLabel = if (downloadProgress >= 0f) {
                        "${(downloadProgress * 100f).toInt().coerceIn(1, 99)}%"
                    } else {
                        "إلغاء"
                    }
                    Surface(
                        onClick = onCancelDownload,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 54.dp)
                            .testTag("noor_full_cancel_download_btn"),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                        ) {
                            Box(
                                modifier = Modifier.size(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (downloadProgress < 0f) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        strokeWidth = 2.4.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                } else {
                                    CircularProgressIndicator(
                                        progress = { downloadProgress.coerceIn(0.03f, 1f) },
                                        modifier = Modifier.size(24.dp),
                                        strokeWidth = 2.4.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.outlineVariant,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "إلغاء التنزيل",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = pctLabel,
                                fontFamily = CairoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                } else {
                    PlayerSheetActionPill(
                        label = if (isDownloaded) "محملة" else "تنزيل",
                        icon = if (isDownloaded) Icons.Filled.CheckCircle else Icons.Filled.Download,
                        isActive = isDownloaded,
                        modifier = Modifier.weight(1f),
                        onClick = onDownload,
                    )
                }
                PlayerSheetActionPill(
                    label = "مشاركة",
                    icon = Icons.Filled.Share,
                    isActive = false,
                    modifier = Modifier.weight(1f),
                    onClick = onShare,
                )
            }
        }
    }
}

@Composable
private fun PlayerSheetActionPill(
    label: String,
    icon: ImageVector?,
    isActive: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val bg = if (isActive) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }
    val fg = if (isActive) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 54.dp),
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(
            width = if (isActive) 1.2.dp else 0.8.dp,
            color = if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
            else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = fg,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.height(2.dp))
            }
            Text(
                text = label,
                fontFamily = CairoFontFamily,
                fontSize = if (icon == null) 13.sp else 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = fg,
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
