import 'package:flutter/material.dart';
import '../audio/quran_audio_manager.dart';
import '../data/quran_repository.dart';
import '../engine/tajweed_engine.dart';
import '../theme/mushaf_theme.dart';

/// Shared Collapsible / Side-Dockable Reciter Audio Player — dynamically themed to match the active Mushaf page.
/// Reused by both MushafReaderScreen and ClassicMushafScreen (1:1 mirror of Android MushafAudioControls.kt).
class CollapsibleMushafAudioPlayer extends StatelessWidget {
  const CollapsibleMushafAudioPlayer({
    super.key,
    required this.audioManager,
    required this.palette,
    required this.isCollapsed,
    required this.onSetCollapsed,
    required this.onOpenReciterPicker,
  });

  final QuranAudioManager audioManager;
  final MushafPalette palette;
  final bool isCollapsed;
  final ValueChanged<bool> onSetCollapsed;
  final VoidCallback onOpenReciterPicker;

  @override
  Widget build(BuildContext context) {
    return AnimatedSwitcher(
      duration: const Duration(milliseconds: 240),
      child: isCollapsed ? _buildCollapsedTab() : _buildExpandedCard(),
    );
  }

  Widget _buildCollapsedTab() {
    return Align(
      key: const ValueKey('collapsed_audio_tab'),
      alignment: AlignmentDirectional.bottomEnd,
      child: GestureDetector(
        onHorizontalDragEnd: (_) => onSetCollapsed(false),
        child: Container(
          margin: const EdgeInsets.only(bottom: 10),
          padding: const EdgeInsetsDirectional.fromSTEB(8, 6, 6, 6),
          decoration: BoxDecoration(
            color: palette.audioCardContainer.withValues(alpha: 0.96),
            borderRadius: const BorderRadiusDirectional.only(
              topStart: Radius.circular(24),
              bottomStart: Radius.circular(24),
            ),
            border: Border.all(color: palette.audioCardBorder, width: 1.2),
            boxShadow: const [BoxShadow(color: Colors.black26, blurRadius: 8)],
          ),
          child: Row(
            mainAxisSize: MainAxisSize.min,
            children: [
              IconButton(
                constraints: const BoxConstraints(minWidth: 34, minHeight: 34),
                padding: EdgeInsets.zero,
                onPressed: () => onSetCollapsed(false),
                icon: Icon(
                  Icons.chevron_left_rounded,
                  color: palette.audioCardSecondary,
                  size: 22,
                ),
                tooltip: 'توسيع شريط القارئ',
              ),
              const SizedBox(width: 4),
              InkWell(
                onTap: audioManager.togglePlayPause,
                borderRadius: BorderRadius.circular(20),
                child: Container(
                  width: 34,
                  height: 34,
                  decoration: BoxDecoration(
                    color: palette.audioCardPlayBg,
                    shape: BoxShape.circle,
                  ),
                  alignment: Alignment.center,
                  child: audioManager.isBuffering
                      ? SizedBox(
                          width: 16,
                          height: 16,
                          child: CircularProgressIndicator(
                            strokeWidth: 2,
                            color: palette.audioCardPlayIcon,
                          ),
                        )
                      : Icon(
                          audioManager.isPlaying ? Icons.pause_rounded : Icons.play_arrow_rounded,
                          color: palette.audioCardPlayIcon,
                          size: 20,
                        ),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }

  Widget _buildExpandedCard() {
    final cardBg = palette.audioCardContainer;
    final cardText = palette.audioCardContent;
    final cardAccent = palette.audioCardSecondary;
    final cardBorder = palette.audioCardBorder;
    final controlBg = palette.audioCardControlBg;

    return GestureDetector(
      key: const ValueKey('expanded_audio_card'),
      onHorizontalDragEnd: (details) {
        if ((details.primaryVelocity ?? 0).abs() > 120) {
          onSetCollapsed(true);
        }
      },
      child: Container(
        margin: const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
        padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
        decoration: BoxDecoration(
          color: cardBg.withValues(alpha: 0.97),
          borderRadius: BorderRadius.circular(20),
          border: Border.all(color: cardBorder, width: 1.2),
          boxShadow: const [BoxShadow(color: Colors.black26, blurRadius: 8)],
        ),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Row(
              children: [
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        '${audioManager.currentSurahName} • آية ${TajweedEngine.toArabicDigits(audioManager.currentAyah?.ayahNumber ?? 1)}',
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                        style: TextStyle(
                          fontWeight: FontWeight.bold,
                          fontSize: 13,
                          color: cardText,
                        ),
                      ),
                      const SizedBox(height: 4),
                      InkWell(
                        onTap: onOpenReciterPicker,
                        borderRadius: BorderRadius.circular(10),
                        child: Container(
                          padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
                          decoration: BoxDecoration(
                            color: controlBg,
                            borderRadius: BorderRadius.circular(10),
                            border: Border.all(
                              color: cardBorder.withValues(alpha: 0.65),
                              width: 0.8,
                            ),
                          ),
                          child: Row(
                            mainAxisSize: MainAxisSize.min,
                            children: [
                              Icon(Icons.record_voice_over_rounded, size: 14, color: cardAccent),
                              const SizedBox(width: 4),
                              Flexible(
                                child: Text(
                                  '${audioManager.reciter?.arabicName ?? "اختر القارئ"}${audioManager.playingFromOfflineFile ? " • محلي" : ""}',
                                  maxLines: 1,
                                  overflow: TextOverflow.ellipsis,
                                  style: TextStyle(
                                    fontSize: 11.5,
                                    fontWeight: FontWeight.w600,
                                    color: cardAccent,
                                  ),
                                ),
                              ),
                              const SizedBox(width: 2),
                              Icon(Icons.keyboard_arrow_down_rounded, size: 16, color: cardAccent),
                            ],
                          ),
                        ),
                      ),
                    ],
                  ),
                ),
                const SizedBox(width: 8),
                InkWell(
                  onTap: () => onSetCollapsed(true),
                  borderRadius: BorderRadius.circular(10),
                  child: Container(
                    padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 5),
                    decoration: BoxDecoration(
                      color: controlBg,
                      borderRadius: BorderRadius.circular(10),
                      border: Border.all(color: cardBorder.withValues(alpha: 0.55), width: 0.8),
                    ),
                    child: Row(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        Text(
                          'طي',
                          style: TextStyle(
                            fontSize: 11,
                            fontWeight: FontWeight.w600,
                            color: cardAccent,
                          ),
                        ),
                        Icon(Icons.chevron_right_rounded, size: 16, color: cardAccent),
                      ],
                    ),
                  ),
                ),
                IconButton(
                  onPressed: () {
                    onSetCollapsed(false);
                    audioManager.stopAndDismiss();
                  },
                  icon: Icon(Icons.close_rounded, color: cardText.withValues(alpha: 0.78), size: 18),
                ),
              ],
            ),
            if (audioManager.errorMessage != null)
              Padding(
                padding: const EdgeInsets.symmetric(vertical: 4),
                child: Text(
                  audioManager.errorMessage!,
                  style: TextStyle(
                    color: palette.isDark ? const Color(0xFFFFB4AB) : const Color(0xFFB3261E),
                    fontSize: 12,
                  ),
                ),
              ),
            const SizedBox(height: 6),
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                InkWell(
                  onTap: audioManager.cyclePlaybackSpeed,
                  borderRadius: BorderRadius.circular(9),
                  child: Container(
                    padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 4),
                    decoration: BoxDecoration(
                      color: controlBg,
                      borderRadius: BorderRadius.circular(9),
                      border: Border.all(color: cardBorder.withValues(alpha: 0.5), width: 0.8),
                    ),
                    child: Text(
                      '${audioManager.playbackSpeed}x',
                      style: TextStyle(
                        fontSize: 12,
                        fontWeight: FontWeight.bold,
                        color: cardText,
                      ),
                    ),
                  ),
                ),
                Row(
                  children: [
                    IconButton(
                      onPressed: audioManager.skipPreviousAyah,
                      icon: Icon(Icons.skip_next_rounded, color: cardText),
                    ),
                    InkWell(
                      onTap: audioManager.togglePlayPause,
                      borderRadius: BorderRadius.circular(24),
                      child: Container(
                        width: 42,
                        height: 42,
                        decoration: BoxDecoration(
                          color: palette.audioCardPlayBg,
                          shape: BoxShape.circle,
                        ),
                        alignment: Alignment.center,
                        child: audioManager.isBuffering
                            ? SizedBox(
                                width: 18,
                                height: 18,
                                child: CircularProgressIndicator(
                                  strokeWidth: 2,
                                  color: palette.audioCardPlayIcon,
                                ),
                              )
                            : Icon(
                                audioManager.isPlaying
                                    ? Icons.pause_rounded
                                    : Icons.play_arrow_rounded,
                                color: palette.audioCardPlayIcon,
                              ),
                      ),
                    ),
                    IconButton(
                      onPressed: audioManager.skipNextAyah,
                      icon: Icon(Icons.skip_previous_rounded, color: cardText),
                    ),
                  ],
                ),
                IconButton(
                  onPressed: audioManager.cycleRepeatMode,
                  tooltip: audioManager.repeatMode.arabicLabel,
                  icon: Icon(
                    audioManager.repeatMode == RepeatModeState.repeatAyah
                        ? Icons.repeat_one_rounded
                        : Icons.repeat_rounded,
                    color: audioManager.repeatMode == RepeatModeState.off
                        ? cardText.withValues(alpha: 0.58)
                        : cardAccent,
                  ),
                ),
              ],
            ),
          ],
        ),
      ),
    );
  }
}

/// Shared Reciter Picker Bottom Sheet used by both MushafReaderScreen and ClassicMushafScreen.
void showReciterPickerBottomSheet({
  required BuildContext context,
  required QuranRepository repository,
  required QuranAudioManager audioManager,
}) async {
  final reciters = repository.reciters;
  final selectedId = audioManager.reciter?.id ?? repository.settings.selectedReciterId;
  final stats = await audioManager.getOfflineStats(selectedId);
  if (!context.mounted) return;
  showModalBottomSheet<void>(
    context: context,
    isScrollControlled: true,
    backgroundColor: Colors.transparent,
    builder: (ctx) {
      final theme = Theme.of(ctx);
      return Directionality(
        textDirection: TextDirection.rtl,
        child: Container(
          constraints: BoxConstraints(
            maxHeight: MediaQuery.of(ctx).size.height * 0.65,
          ),
          decoration: BoxDecoration(
            color: theme.colorScheme.surface,
            borderRadius: const BorderRadius.vertical(top: Radius.circular(24)),
          ),
          padding: const EdgeInsets.fromLTRB(16, 12, 16, 20),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Container(
                width: 44,
                height: 4,
                margin: const EdgeInsets.only(bottom: 12),
                decoration: BoxDecoration(
                  color: kGoldAccent.withValues(alpha: 0.65),
                  borderRadius: BorderRadius.circular(2),
                ),
              ),
              Row(
                children: [
                  Container(
                    width: 40,
                    height: 40,
                    decoration: BoxDecoration(
                      color: theme.colorScheme.primaryContainer,
                      borderRadius: BorderRadius.circular(12),
                    ),
                    child: Icon(
                      Icons.record_voice_over_rounded,
                      color: theme.colorScheme.primary,
                    ),
                  ),
                  const SizedBox(width: 10),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        const Text(
                          'اختيار القارئ',
                          style: TextStyle(fontSize: 17, fontWeight: FontWeight.bold),
                        ),
                        Text(
                          'اضغط على أي قارئ للتبديل الفوري مع استمرار التلاوة',
                          style: TextStyle(
                            fontSize: 12,
                            color: theme.colorScheme.onSurfaceVariant,
                          ),
                        ),
                      ],
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 10),
              Divider(color: theme.colorScheme.outlineVariant),
              const SizedBox(height: 8),
              Flexible(
                child: ListView.separated(
                  shrinkWrap: true,
                  itemCount: reciters.length,
                  separatorBuilder: (_, __) => const SizedBox(height: 8),
                  itemBuilder: (_, index) {
                    final rec = reciters[index];
                    final isSelected = rec.id == selectedId;
                    return InkWell(
                      onTap: () {
                        Navigator.pop(ctx);
                        repository.updateSettings(
                          repository.settings.copyWith(selectedReciterId: rec.id),
                        );
                        final active = audioManager.currentAyah;
                        if (audioManager.isActive && active != null) {
                          audioManager.playAyah(
                            active,
                            rec,
                            repeatOnly: audioManager.repeatMode == RepeatModeState.repeatAyah,
                          );
                        }
                        if (context.mounted) {
                          ScaffoldMessenger.of(context).showSnackBar(
                            SnackBar(content: Text('تم اختيار القارئ: ${rec.arabicName}')),
                          );
                        }
                      },
                      borderRadius: BorderRadius.circular(14),
                      child: Container(
                        padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
                        decoration: BoxDecoration(
                          color: isSelected
                              ? theme.colorScheme.primaryContainer.withValues(alpha: 0.72)
                              : theme.colorScheme.surfaceContainerHighest.withValues(alpha: 0.35),
                          borderRadius: BorderRadius.circular(14),
                          border: Border.all(
                            color: isSelected
                                ? theme.colorScheme.primary
                                : theme.colorScheme.outlineVariant,
                            width: isSelected ? 1.5 : 1,
                          ),
                        ),
                        child: Row(
                          children: [
                            CircleAvatar(
                              radius: 19,
                              backgroundColor: isSelected
                                  ? theme.colorScheme.primary
                                  : theme.colorScheme.primaryContainer,
                              child: Icon(
                                Icons.volume_up_rounded,
                                size: 19,
                                color: isSelected ? Colors.white : theme.colorScheme.primary,
                              ),
                            ),
                            const SizedBox(width: 12),
                            Expanded(
                              child: Column(
                                crossAxisAlignment: CrossAxisAlignment.start,
                                children: [
                                  Text(
                                    rec.arabicName,
                                    style: const TextStyle(
                                      fontWeight: FontWeight.bold,
                                      fontSize: 14,
                                    ),
                                  ),
                                  Text(
                                    stats.reciterSurahCounts[rec.id] != null &&
                                            stats.reciterSurahCounts[rec.id]! > 0
                                        ? '${rec.style} • ${rec.bitrate} • محمل ${TajweedEngine.toArabicDigits(stats.reciterSurahCounts[rec.id]!)} سورة'
                                        : '${rec.style} • ${rec.bitrate}',
                                    style: TextStyle(
                                      fontSize: 12,
                                      color: (stats.reciterSurahCounts[rec.id] ?? 0) > 0
                                          ? theme.colorScheme.primary
                                          : theme.colorScheme.onSurfaceVariant,
                                    ),
                                  ),
                                ],
                              ),
                            ),
                            if (isSelected)
                              Icon(
                                Icons.check_circle_rounded,
                                color: theme.colorScheme.primary,
                                size: 22,
                              ),
                          ],
                        ),
                      ),
                    );
                  },
                ),
              ),
            ],
          ),
        ),
      );
    },
  );
}
