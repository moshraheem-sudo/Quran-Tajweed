package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioPlaybackState
import com.example.audio.RepeatModeState
import com.example.qurancore.engine.TajweedEngine
import com.example.qurancore.model.ReciterInfo
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.LocalMushafPalette
import kotlin.math.abs

/**
 * Shared Collapsible / Side-Dockable Reciter Audio Player used by both
 * MushafReaderScreen (604-page Medina Mushaf) and ClassicMushafScreen (Classic Surah Mushaf).
 * Dynamically matches the active Mushaf theme palette.
 */
@Composable
fun CollapsibleMushafAudioPlayer(
    state: AudioPlaybackState,
    isCollapsed: Boolean,
    onSetCollapsed: (Boolean) -> Unit,
    onOpenReciterPicker: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevAyah: () -> Unit,
    onNextAyah: () -> Unit,
    onCycleRepeat: () -> Unit,
    onCycleSpeed: () -> Unit,
    onClose: () -> Unit,
) {
    val palette = LocalMushafPalette.current
    val cardBg = palette.audioCardContainer
    val cardText = palette.audioCardContent
    val cardAccent = palette.audioCardSecondary
    val cardBorder = palette.audioCardBorder
    val controlBg = palette.audioCardControlBg
    val playBg = palette.audioCardPlayBg
    val playIcon = palette.audioCardPlayIcon

    AnimatedContent(
        targetState = isCollapsed,
        transitionSpec = {
            (slideInHorizontally { -it } + fadeIn()) togetherWith (slideOutHorizontally { -it } + fadeOut())
        },
        label = "collapsible_audio_player",
    ) { collapsed ->
        if (collapsed) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                contentAlignment = Alignment.BottomEnd,
            ) {
                Surface(
                    shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp, topEnd = 0.dp, bottomEnd = 0.dp),
                    color = cardBg.copy(alpha = 0.96f),
                    border = BorderStroke(1.2.dp, cardBorder),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .pointerInput(Unit) {
                            var dragSum = 0f
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (abs(dragSum) > 30f) onSetCollapsed(false)
                                    dragSum = 0f
                                },
                                onHorizontalDrag = { _, amount -> dragSum += amount },
                            )
                        }
                        .testTag("audio_player_collapsed_tab"),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 8.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        IconButton(
                            onClick = { onSetCollapsed(false) },
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("audio_player_expand_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "توسيع شريط القارئ",
                                tint = cardAccent,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Surface(
                            onClick = onTogglePlayPause,
                            color = playBg,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("audio_collapsed_play_pause_btn"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (state.isBuffering) {
                                    CircularProgressIndicator(
                                        color = playIcon,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp),
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = if (state.isPlaying) "إيقاف مؤقت" else "تشغيل",
                                        tint = playIcon,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .pointerInput(Unit) {
                        var dragSum = 0f
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (abs(dragSum) > 55f) onSetCollapsed(true)
                                dragSum = 0f
                            },
                            onHorizontalDrag = { _, amount -> dragSum += amount },
                        )
                    }
                    .testTag("audio_player_expanded_card"),
                shape = RoundedCornerShape(20.dp),
                color = cardBg.copy(alpha = 0.97f),
                border = BorderStroke(1.2.dp, cardBorder),
                shadowElevation = 8.dp,
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${state.currentSurahName} • آية ${TajweedEngine.toArabicDigits(state.currentAyah?.ayahNumber ?: 1)}",
                                fontFamily = CairoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = cardText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                onClick = onOpenReciterPicker,
                                color = controlBg,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(0.8.dp, cardBorder.copy(alpha = 0.65f)),
                                modifier = Modifier.testTag("audio_reciter_picker_btn"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.RecordVoiceOver,
                                        contentDescription = "تغيير القارئ",
                                        tint = cardAccent,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = buildString {
                                            append(state.reciter?.arabicName ?: "اختر القارئ")
                                            if (state.playingFromOfflineFile) append(" • محلي")
                                        },
                                        fontFamily = CairoFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.5.sp,
                                        color = cardAccent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.KeyboardArrowDown,
                                        contentDescription = "عرض قائمة القراء",
                                        tint = cardAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                onClick = { onSetCollapsed(true) },
                                color = controlBg,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(0.8.dp, cardBorder.copy(alpha = 0.55f)),
                                modifier = Modifier.testTag("audio_player_collapse_btn"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "طي",
                                        fontFamily = CairoFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp,
                                        color = cardAccent,
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "طي بطاقة القارئ جانباً",
                                        tint = cardAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("audio_player_close_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "إغلاق المشغل",
                                    tint = cardText.copy(alpha = 0.78f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    if (state.errorMessage != null) {
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = SkySanctuaryTokens.DangerRed,
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            onClick = onCycleSpeed,
                            color = controlBg,
                            shape = RoundedCornerShape(9.dp),
                            border = BorderStroke(0.8.dp, cardBorder.copy(alpha = 0.5f)),
                        ) {
                            Text(
                                text = "${state.playbackSpeed}x",
                                fontFamily = CairoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = cardText,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onPrevAyah) {
                                Icon(
                                    imageVector = Icons.Filled.SkipNext,
                                    contentDescription = "الآية السابقة",
                                    tint = cardText,
                                )
                            }
                            Surface(
                                onClick = onTogglePlayPause,
                                color = playBg,
                                shape = CircleShape,
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .size(42.dp)
                                    .testTag("audio_play_pause_btn"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (state.isBuffering) {
                                        CircularProgressIndicator(
                                            color = playIcon,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = if (state.isPlaying) "إيقاف مؤقت" else "تشغيل",
                                            tint = playIcon,
                                        )
                                    }
                                }
                            }
                            IconButton(onClick = onNextAyah) {
                                Icon(
                                    imageVector = Icons.Filled.SkipPrevious,
                                    contentDescription = "الآية التالية",
                                    tint = cardText,
                                )
                            }
                        }

                        IconButton(onClick = onCycleRepeat) {
                            Icon(
                                imageVector = if (state.repeatMode == RepeatModeState.REPEAT_AYAH) {
                                    Icons.Filled.RepeatOne
                                } else {
                                    Icons.Filled.Repeat
                                },
                                contentDescription = state.repeatMode.arabicLabel,
                                tint = if (state.repeatMode == RepeatModeState.OFF) {
                                    cardText.copy(alpha = 0.58f)
                                } else {
                                    cardAccent
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReciterPickerBottomSheet(
    reciters: List<ReciterInfo>,
    selectedReciterId: String,
    downloadedSurahCountsByReciter: Map<String, Int> = emptyMap(),
    onSelectReciter: (ReciterInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sanctuaryPalette = SkySanctuaryTokens.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sanctuaryPalette.pearlCardBg,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .size(width = 44.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(sanctuaryPalette.goldOrnament.copy(alpha = 0.65f))
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 18.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.RecordVoiceOver,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "اختيار القارئ",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "اضغط على أي قارئ للتبديل الفوري مع استمرار التلاوة",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(reciters, key = { it.id }) { reciter ->
                    val isSelected = reciter.id == selectedReciterId
                    val offlineCount = downloadedSurahCountsByReciter[reciter.id] ?: 0
                    Surface(
                        onClick = { onSelectReciter(reciter) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reciter_picker_item_${reciter.id}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Surface(
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier.size(38.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.VolumeUp,
                                            contentDescription = null,
                                            tint = if (isSelected) Color.White else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = reciter.arabicName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = buildString {
                                            append("${reciter.style} • ${reciter.bitrate}")
                                            if (offlineCount > 0) {
                                                append(" • محمل ${TajweedEngine.toArabicDigits(offlineCount)} سورة")
                                            }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (offlineCount > 0) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "القارئ المختار",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
