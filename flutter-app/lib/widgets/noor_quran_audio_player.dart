import 'package:flutter/material.dart';
import '../audio/quran_audio_manager.dart';
import '../data/quran_repository.dart';
import '../engine/tajweed_engine.dart';
import '../theme/mushaf_theme.dart';
import 'sky_sanctuary_chrome.dart';

/// Formats milliseconds as MM:SS or HH:MM:SS (identical to Android NoorQuranAudioPlayer.kt).
String formatAudioDurationMs(int ms) {
  final safeSec = (ms / 1000).floor().clamp(0, 1 << 30);
  final hours = safeSec ~/ 3600;
  final minutes = (safeSec % 3600) ~/ 60;
  final seconds = safeSec % 60;
  final mm = minutes.toString().padLeft(2, '0');
  final ss = seconds.toString().padLeft(2, '0');
  return hours > 0 ? '$hours:$mm:$ss' : '$mm:$ss';
}

/// Reusable circular download progress ring with an integrated center cancel (×) button
/// (1:1 parity with Android CircularDownloadCancelButton in NoorQuranAudioPlayer.kt).
class CircularDownloadCancelButton extends StatelessWidget {
  const CircularDownloadCancelButton({
    super.key,
    required this.progress,
    required this.onCancel,
    this.size = 38.0,
    this.activeColor,
    this.cancelColor,
  });

  final double progress;
  final VoidCallback onCancel;
  final double size;
  final Color? activeColor;
  final Color? cancelColor;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final ringColor = activeColor ?? theme.colorScheme.primary;
    final xColor = cancelColor ?? theme.colorScheme.error;
    final clamped = progress.clamp(0.03, 1.0);
    return Tooltip(
      message: 'إلغاء التحميل (${(clamped * 100).round()}%)',
      child: InkWell(
        onTap: onCancel,
        borderRadius: BorderRadius.circular(size),
        child: SizedBox(
          width: size,
          height: size,
          child: Stack(
            alignment: Alignment.center,
            children: [
              SizedBox(
                width: size - 4,
                height: size - 4,
                child: CircularProgressIndicator(
                  value: clamped,
                  strokeWidth: 3.0,
                  backgroundColor: ringColor.withValues(alpha: 0.22),
                  valueColor: AlwaysStoppedAnimation<Color>(ringColor),
                ),
              ),
              Container(
                width: size - 14,
                height: size - 14,
                decoration: BoxDecoration(
                  color: xColor.withValues(alpha: 0.12),
                  shape: BoxShape.circle,
                ),
                alignment: Alignment.center,
                child: Icon(
                  Icons.close_rounded,
                  size: (size * 0.42).clamp(13.0, 20.0),
                  color: xColor,
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

/// Docked Mini Quran Audio Player modeled 1:1 after Noor Al-Atra's Quran Mini Audio Player
/// & Android NoorQuranMiniAudioPlayer.
class NoorQuranMiniAudioPlayer extends StatelessWidget {
  const NoorQuranMiniAudioPlayer({
    super.key,
    required this.state,
    required this.onExpand,
    required this.onTogglePlayPause,
    required this.onStop,
  });

  final ReciterSurahPlayerState state;
  final VoidCallback onExpand;
  final VoidCallback onTogglePlayPause;
  final VoidCallback onStop;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final progress = state.durationMs > 0
        ? (state.positionMs / state.durationMs).clamp(0.0, 1.0)
        : 0.0;

    return Directionality(
      textDirection: TextDirection.rtl,
      child: Material(
        color: theme.colorScheme.surface,
        elevation: 10,
        child: SafeArea(
          top: false,
          child: InkWell(
            onTap: onExpand,
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                // Thin live progress bar along the top edge
                LinearProgressIndicator(
                  value: state.isBuffering ? null : progress,
                  minHeight: 3,
                  backgroundColor: theme.colorScheme.primaryContainer.withValues(alpha: 0.4),
                  valueColor: AlwaysStoppedAnimation<Color>(theme.colorScheme.primary),
                ),
                Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 9),
                  child: Row(
                    children: [
                      // Quran emblem badge
                      Container(
                        width: 42,
                        height: 42,
                        decoration: BoxDecoration(
                          borderRadius: BorderRadius.circular(12),
                          gradient: LinearGradient(
                            begin: Alignment.topCenter,
                            end: Alignment.bottomCenter,
                            colors: [
                              theme.colorScheme.primary,
                              theme.colorScheme.primary.withValues(alpha: 0.78),
                            ],
                          ),
                        ),
                        alignment: Alignment.center,
                        child: const Icon(
                          Icons.menu_book_rounded,
                          color: Colors.white,
                          size: 21,
                        ),
                      ),
                      const SizedBox(width: 10),
                      // Surah title + Reciter name & live MM:SS / MM:SS
                      Expanded(
                        child: Column(
                          mainAxisSize: MainAxisSize.min,
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Text(
                              '${state.surahName}${state.isOffline ? " • محلي" : ""}',
                              maxLines: 1,
                              overflow: TextOverflow.ellipsis,
                              style: const TextStyle(
                                fontFamily: 'Amiri',
                                fontWeight: FontWeight.bold,
                                fontSize: 16,
                              ),
                            ),
                            Text(
                              state.durationMs > 0
                                  ? '${state.reciter?.arabicName ?? ""} • ${formatAudioDurationMs(state.positionMs)} / ${formatAudioDurationMs(state.durationMs)}'
                                  : '${state.reciter?.arabicName ?? ""} • ${state.style?.displayName ?? ""}',
                              maxLines: 1,
                              overflow: TextOverflow.ellipsis,
                              style: TextStyle(
                                fontSize: 11.5,
                                color: theme.colorScheme.onSurfaceVariant,
                              ),
                            ),
                          ],
                        ),
                      ),
                      IconButton(
                        tooltip: 'فتح مشغل القرآن الكامل',
                        onPressed: onExpand,
                        icon: Icon(
                          Icons.keyboard_arrow_up_rounded,
                          color: theme.colorScheme.primary,
                        ),
                      ),
                      InkWell(
                        onTap: onTogglePlayPause,
                        borderRadius: BorderRadius.circular(24),
                        child: Container(
                          width: 40,
                          height: 40,
                          decoration: BoxDecoration(
                            color: theme.colorScheme.primary,
                            shape: BoxShape.circle,
                          ),
                          alignment: Alignment.center,
                          child: state.isBuffering
                              ? SizedBox(
                                  width: 18,
                                  height: 18,
                                  child: CircularProgressIndicator(
                                    strokeWidth: 2,
                                    color: theme.colorScheme.onPrimary,
                                  ),
                                )
                              : Icon(
                                  state.isPlaying
                                      ? Icons.pause_rounded
                                      : Icons.play_arrow_rounded,
                                  color: theme.colorScheme.onPrimary,
                                ),
                        ),
                      ),
                      IconButton(
                        tooltip: 'إيقاف المشغل',
                        onPressed: onStop,
                        icon: Icon(
                          Icons.close_rounded,
                          color: theme.colorScheme.onSurfaceVariant,
                          size: 20,
                        ),
                      ),
                    ],
                  ),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}

/// Full-Screen Expandable "مشغل القرآن" Modal Bottom Sheet matching Noor Al-Atra's exact Quran Audio Player.
void showNoorQuranFullAudioPlayerSheet({
  required BuildContext context,
  required QuranRepository repository,
  required QuranAudioManager audioManager,
}) {
  showModalBottomSheet<void>(
    context: context,
    isScrollControlled: true,
    backgroundColor: Colors.transparent,
    builder: (ctx) => _NoorQuranFullAudioPlayerContent(
      repository: repository,
      audioManager: audioManager,
    ),
  );
}

class _NoorQuranFullAudioPlayerContent extends StatefulWidget {
  const _NoorQuranFullAudioPlayerContent({
    required this.repository,
    required this.audioManager,
  });

  final QuranRepository repository;
  final QuranAudioManager audioManager;

  @override
  State<_NoorQuranFullAudioPlayerContent> createState() =>
      _NoorQuranFullAudioPlayerContentState();
}

class _NoorQuranFullAudioPlayerContentState
    extends State<_NoorQuranFullAudioPlayerContent> {
  double? _draggingValueMs;

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: Listenable.merge([widget.repository, widget.audioManager]),
      builder: (context, _) {
        final theme = Theme.of(context);
        final state = widget.audioManager.reciterSurahState;

        if (!state.isActive) {
          WidgetsBinding.instance.addPostFrameCallback((_) {
            if (mounted && Navigator.canPop(context)) Navigator.pop(context);
          });
          return const SizedBox.shrink();
        }

        final rec = state.reciter;
        final style = state.style;
        final downloadProgress = rec != null && style != null
            ? widget.audioManager.singleSurahDownloadProgress[
                QuranAudioManager.singleDownloadKey(
                  rec.id,
                  style.id,
                  state.surahNumber,
                ),
              ]
            : null;
        final isBookmarked = rec != null &&
            style != null &&
            widget.repository.isReciterSurahBookmarked(
              rec.id,
              style.id,
              state.surahNumber,
            );

        final maxMs = state.durationMs > 0 ? state.durationMs.toDouble() : 1.0;
        final currentMs = (_draggingValueMs ?? state.positionMs.toDouble())
            .clamp(0.0, maxMs);

        return Directionality(
          textDirection: TextDirection.rtl,
          child: Container(
            decoration: BoxDecoration(
              color: theme.colorScheme.surface,
              borderRadius: const BorderRadius.vertical(top: Radius.circular(28)),
            ),
            child: SafeArea(
              top: false,
              child: SingleChildScrollView(
                padding: const EdgeInsets.fromLTRB(20, 10, 20, 24),
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    // Drag handle
                    Container(
                      width: 44,
                      height: 4,
                      margin: const EdgeInsets.only(bottom: 10),
                      decoration: BoxDecoration(
                        color: kGoldAccent.withValues(alpha: 0.65),
                        borderRadius: BorderRadius.circular(2),
                      ),
                    ),

                    // Top bar: Collapse down, centered "مشغل القرآن", StopCircle stop
                    Row(
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: [
                        IconButton(
                          tooltip: 'تصغير',
                          onPressed: () => Navigator.pop(context),
                          icon: const Icon(Icons.keyboard_arrow_down_rounded, size: 28),
                        ),
                        const Text(
                          'مشغل القرآن',
                          style: TextStyle(
                            fontSize: 17,
                            fontWeight: FontWeight.bold,
                          ),
                        ),
                        IconButton(
                          tooltip: 'إيقاف وإغلاق المشغل',
                          onPressed: () {
                            widget.audioManager.stopReciterSurahMp3();
                            Navigator.pop(context);
                          },
                          icon: Icon(
                            Icons.stop_circle_outlined,
                            color: theme.colorScheme.error,
                            size: 26,
                          ),
                        ),
                      ],
                    ),

                    const SizedBox(height: 14),

                    // 144dp Rounded Gradient Artwork Card (MenuBook + "القرآن الكريم")
                    Container(
                      width: 148,
                      height: 148,
                      decoration: BoxDecoration(
                        borderRadius: BorderRadius.circular(28),
                        gradient: LinearGradient(
                          begin: Alignment.topLeft,
                          end: Alignment.bottomRight,
                          colors: [
                            theme.colorScheme.primary,
                            theme.colorScheme.primary.withValues(alpha: 0.72),
                          ],
                        ),
                        border: Border.all(
                          color: kGoldAccent.withValues(alpha: 0.75),
                          width: 2,
                        ),
                        boxShadow: [
                          BoxShadow(
                            color: theme.colorScheme.primary.withValues(alpha: 0.28),
                            blurRadius: 18,
                            offset: const Offset(0, 8),
                          ),
                        ],
                      ),
                      child: const Column(
                        mainAxisAlignment: MainAxisAlignment.center,
                        children: [
                          Icon(
                            Icons.menu_book_rounded,
                            color: kGoldDomeBright,
                            size: 54,
                          ),
                          SizedBox(height: 8),
                          Text(
                            'القرآن الكريم',
                            style: TextStyle(
                              fontFamily: 'Amiri',
                              fontSize: 20,
                              fontWeight: FontWeight.bold,
                              color: Colors.white,
                            ),
                          ),
                        ],
                      ),
                    ),

                    const SizedBox(height: 18),

                    // Surah Title & Reciter / Riwayah Subtitle
                    Text(
                      state.surahName,
                      textAlign: TextAlign.center,
                      style: const TextStyle(
                        fontFamily: 'Amiri',
                        fontSize: 28,
                        fontWeight: FontWeight.bold,
                      ),
                    ),
                    const SizedBox(height: 4),
                    Text(
                      '${rec?.arabicName ?? ""} • ${style?.displayName ?? ""}',
                      textAlign: TextAlign.center,
                      style: TextStyle(
                        fontSize: 13.5,
                        color: theme.colorScheme.onSurfaceVariant,
                      ),
                    ),
                    if (state.isOffline) ...[
                      const SizedBox(height: 8),
                      Container(
                        padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 3),
                        decoration: BoxDecoration(
                          color: const Color(0xFF1B7A4A).withValues(alpha: 0.14),
                          borderRadius: BorderRadius.circular(12),
                        ),
                        child: const Text(
                          'تلاوة محملة — تشغيل دون إنترنت',
                          style: TextStyle(
                            fontSize: 11.5,
                            fontWeight: FontWeight.bold,
                            color: Color(0xFF1B7A4A),
                          ),
                        ),
                      ),
                    ],
                    if (state.errorMessage != null) ...[
                      const SizedBox(height: 8),
                      Text(
                        state.errorMessage!,
                        textAlign: TextAlign.center,
                        style: TextStyle(
                          fontSize: 12,
                          color: theme.colorScheme.error,
                        ),
                      ),
                    ],

                    const SizedBox(height: 18),

                    // Interactive Seekable Slider + Live Timestamps
                    Directionality(
                      textDirection: TextDirection.ltr,
                      child: Column(
                        children: [
                          Slider(
                            value: currentMs,
                            min: 0.0,
                            max: maxMs,
                            onChanged: state.durationMs > 0
                                ? (v) => setState(() => _draggingValueMs = v)
                                : null,
                            onChangeEnd: state.durationMs > 0
                                ? (v) {
                                    setState(() => _draggingValueMs = null);
                                    widget.audioManager.seekReciterSurahTo(v.round());
                                  }
                                : null,
                          ),
                          Padding(
                            padding: const EdgeInsets.symmetric(horizontal: 12),
                            child: Row(
                              mainAxisAlignment: MainAxisAlignment.spaceBetween,
                              children: [
                                Text(
                                  formatAudioDurationMs(currentMs.round()),
                                  style: TextStyle(
                                    fontSize: 12,
                                    fontWeight: FontWeight.w600,
                                    color: theme.colorScheme.onSurfaceVariant,
                                  ),
                                ),
                                Text(
                                  formatAudioDurationMs(state.durationMs),
                                  style: TextStyle(
                                    fontSize: 12,
                                    fontWeight: FontWeight.w600,
                                    color: theme.colorScheme.onSurfaceVariant,
                                  ),
                                ),
                              ],
                            ),
                          ),
                        ],
                      ),
                    ),

                    const SizedBox(height: 14),

                    // Primary Transport Controls (Prev Surah, -10s, Big Play/Pause, +10s, Next Surah)
                    Directionality(
                      textDirection: TextDirection.ltr,
                      child: Row(
                        mainAxisAlignment: MainAxisAlignment.spaceEvenly,
                        children: [
                          IconButton(
                            tooltip: 'السورة السابقة',
                            onPressed: widget.audioManager.playPreviousReciterSurah,
                            icon: const Icon(Icons.skip_previous_rounded, size: 30),
                          ),
                          IconButton(
                            tooltip: 'تراجع ١٠ ثوانٍ',
                            onPressed: () =>
                                widget.audioManager.skipReciterSurahBy(-10000),
                            icon: const Icon(Icons.replay_10_rounded, size: 30),
                          ),
                          InkWell(
                            onTap: widget.audioManager.toggleReciterSurahPlayPause,
                            borderRadius: BorderRadius.circular(36),
                            child: Container(
                              width: 64,
                              height: 64,
                              decoration: BoxDecoration(
                                color: theme.colorScheme.primary,
                                shape: BoxShape.circle,
                                boxShadow: [
                                  BoxShadow(
                                    color: theme.colorScheme.primary.withValues(alpha: 0.32),
                                    blurRadius: 12,
                                    offset: const Offset(0, 4),
                                  ),
                                ],
                              ),
                              alignment: Alignment.center,
                              child: state.isBuffering
                                  ? SizedBox(
                                      width: 26,
                                      height: 26,
                                      child: CircularProgressIndicator(
                                        strokeWidth: 2.5,
                                        color: theme.colorScheme.onPrimary,
                                      ),
                                    )
                                  : Icon(
                                      state.isPlaying
                                          ? Icons.pause_rounded
                                          : Icons.play_arrow_rounded,
                                      color: theme.colorScheme.onPrimary,
                                      size: 36,
                                    ),
                            ),
                          ),
                          IconButton(
                            tooltip: 'تقديم ١٠ ثوانٍ',
                            onPressed: () =>
                                widget.audioManager.skipReciterSurahBy(10000),
                            icon: const Icon(Icons.forward_10_rounded, size: 30),
                          ),
                          IconButton(
                            tooltip: 'السورة التالية',
                            onPressed: widget.audioManager.playNextReciterSurah,
                            icon: const Icon(Icons.skip_next_rounded, size: 30),
                          ),
                        ],
                      ),
                    ),

                    const SizedBox(height: 14),

                    // Auto-advance next surah toggle pill ("الانتقال التلقائي للسورة التالية")
                    InkWell(
                      onTap: widget.audioManager.toggleReciterSurahAutoPlayNext,
                      borderRadius: BorderRadius.circular(14),
                      child: Container(
                        width: double.infinity,
                        padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 9),
                        decoration: BoxDecoration(
                          color: state.autoPlayNext && !state.repeatSurah
                              ? theme.colorScheme.primaryContainer.withValues(alpha: 0.72)
                              : theme.colorScheme.surfaceContainerHighest.withValues(alpha: 0.5),
                          borderRadius: BorderRadius.circular(14),
                          border: Border.all(
                            color: state.autoPlayNext && !state.repeatSurah
                                ? theme.colorScheme.primary.withValues(alpha: 0.5)
                                : theme.colorScheme.outlineVariant,
                          ),
                        ),
                        child: Row(
                          mainAxisAlignment: MainAxisAlignment.spaceBetween,
                          children: [
                            Row(
                              mainAxisSize: MainAxisSize.min,
                              children: [
                                Icon(
                                  Icons.playlist_play_rounded,
                                  size: 20,
                                  color: state.autoPlayNext
                                      ? theme.colorScheme.primary
                                      : theme.colorScheme.onSurfaceVariant,
                                ),
                                const SizedBox(width: 8),
                                const Text(
                                  'الانتقال تلقائياً للسورة التالية عند الانتهاء',
                                  style: TextStyle(
                                    fontSize: 12,
                                    fontWeight: FontWeight.w600,
                                  ),
                                ),
                              ],
                            ),
                            Text(
                              state.autoPlayNext ? 'مفعّل' : 'متوقف',
                              style: TextStyle(
                                fontSize: 11.5,
                                fontWeight: FontWeight.bold,
                                color: state.autoPlayNext
                                    ? theme.colorScheme.primary
                                    : theme.colorScheme.onSurfaceVariant,
                              ),
                            ),
                          ],
                        ),
                      ),
                    ),

                    const SizedBox(height: 12),
                    Divider(color: theme.colorScheme.outlineVariant),
                    const SizedBox(height: 8),

                    // Utility Controls Row: Speed, Repeat Surah, Bookmark, Download, Share MP3
                    Row(
                      mainAxisAlignment: MainAxisAlignment.spaceAround,
                      children: [
                        _UtilityAction(
                          icon: Icons.speed_rounded,
                          label: '${state.playbackSpeed}x',
                          active: state.playbackSpeed != 1.0,
                          onTap: widget.audioManager.cycleReciterSurahSpeed,
                        ),
                        _UtilityAction(
                          icon: state.repeatSurah
                              ? Icons.repeat_one_on_rounded
                              : Icons.repeat_rounded,
                          label: 'تكرار',
                          active: state.repeatSurah,
                          onTap: widget.audioManager.toggleReciterSurahRepeat,
                        ),
                        _UtilityAction(
                          icon: isBookmarked
                              ? Icons.bookmark_added_rounded
                              : Icons.bookmark_add_outlined,
                          label: 'علامة',
                          active: isBookmarked,
                          onTap: () async {
                            if (rec == null || style == null) return;
                            final surah = widget.repository.getSurah(state.surahNumber);
                            if (surah == null) return;
                            final added = await widget.repository
                                .toggleReciterSurahBookmark(rec, style, surah);
                            if (context.mounted) {
                              ScaffoldMessenger.of(context).showSnackBar(
                                SnackBar(
                                  content: Text(
                                    added
                                        ? 'تم حفظ السورة في علامات القراء'
                                        : 'تمت إزالة العلامة',
                                  ),
                                ),
                              );
                            }
                          },
                        ),
                        if (downloadProgress != null && rec != null && style != null)
                          Padding(
                            padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 2),
                            child: Column(
                              mainAxisSize: MainAxisSize.min,
                              children: [
                                CircularDownloadCancelButton(
                                  progress: downloadProgress,
                                  size: 34,
                                  onCancel: () {
                                    widget.audioManager.cancelSingleReciterSurahDownload(
                                      rec.id,
                                      style.id,
                                      state.surahNumber,
                                    );
                                  },
                                ),
                                const SizedBox(height: 2),
                                Text(
                                  '${TajweedEngine.toArabicDigits((downloadProgress * 100).round())}٪',
                                  style: TextStyle(
                                    fontSize: 10.5,
                                    fontWeight: FontWeight.bold,
                                    color: theme.colorScheme.error,
                                  ),
                                ),
                              ],
                            ),
                          )
                        else
                          _UtilityAction(
                            icon: state.isOffline
                                ? Icons.download_done_rounded
                                : Icons.download_rounded,
                            label: state.isOffline ? 'محملة' : 'تنزيل',
                            active: state.isOffline,
                            onTap: () async {
                              if (rec == null || style == null) return;
                              final err = await widget.audioManager
                                  .downloadSingleReciterSurahMp3(
                                rec,
                                style,
                                state.surahNumber,
                              );
                              if (context.mounted) {
                                ScaffoldMessenger.of(context).showSnackBar(
                                  SnackBar(
                                    content: Text(
                                      err ??
                                          'تم تنزيل ${state.surahName} بنجاح للاستماع دون إنترنت',
                                    ),
                                  ),
                                );
                              }
                            },
                          ),
                        _UtilityAction(
                          icon: Icons.share_rounded,
                          label: 'مشاركة',
                          active: false,
                          onTap: () async {
                            if (rec == null || style == null) return;
                            final surah = widget.repository.getSurah(state.surahNumber);
                            if (surah == null) return;
                            ScaffoldMessenger.of(context).showSnackBar(
                              const SnackBar(
                                content: Text('جاري تجهيز ملف السورة للمشاركة...'),
                              ),
                            );
                            final err = await widget.audioManager
                                .shareReciterSurahMp3(rec, style, surah);
                            if (err != null && context.mounted) {
                              ScaffoldMessenger.of(context)
                                  .showSnackBar(SnackBar(content: Text(err)));
                            }
                          },
                        ),
                      ],
                    ),
                  ],
                ),
              ),
            ),
          ),
        );
      },
    );
  }
}

class _UtilityAction extends StatelessWidget {
  const _UtilityAction({
    required this.icon,
    required this.label,
    required this.active,
    required this.onTap,
  });

  final IconData icon;
  final String label;
  final bool active;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final color = active ? theme.colorScheme.primary : theme.colorScheme.onSurfaceVariant;
    return InkWell(
      onTap: onTap,
      borderRadius: BorderRadius.circular(12),
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(icon, color: color, size: 22),
            const SizedBox(height: 4),
            Text(
              label,
              style: TextStyle(
                fontSize: 11,
                fontWeight: active ? FontWeight.bold : FontWeight.w500,
                color: color,
              ),
            ),
          ],
        ),
      ),
    );
  }
}

/// Prominent "آخر تلاوة وصلت إليها" Resume Card shown at the top of RecitersScreen
/// using SkySapphireHeroCard (1:1 mirror of Android RecitersScreen.kt).
class LastRecitationResumeCard extends StatelessWidget {
  const LastRecitationResumeCard({
    super.key,
    required this.last,
    required this.isCurrentlyPlaying,
    required this.onResume,
    required this.onOpenReciter,
  });

  final LastReciterPlayback last;
  final bool isCurrentlyPlaying;
  final VoidCallback onResume;
  final VoidCallback onOpenReciter;

  @override
  Widget build(BuildContext context) {
    final p = SkySanctuaryPalette.of(context);
    return SkySapphireHeroCard(
      borderRadius: 22,
      child: Material(
        color: Colors.transparent,
        child: InkWell(
          onTap: onResume,
          borderRadius: BorderRadius.circular(22),
          child: Padding(
            padding: const EdgeInsets.all(16),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Container(
                      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                      decoration: BoxDecoration(
                        color: Colors.white.withValues(alpha: 0.18),
                        borderRadius: BorderRadius.circular(14),
                        border: Border.all(
                          color: Colors.white.withValues(alpha: 0.28),
                        ),
                      ),
                      child: Row(
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          Icon(
                            Icons.history_rounded,
                            size: 15,
                            color: p.goldHighlight,
                          ),
                          const SizedBox(width: 5),
                          Text(
                            'آخر تلاوة وصلت إليها',
                            style: TextStyle(
                              fontFamily: 'Cairo',
                              fontSize: 11.5,
                              fontWeight: FontWeight.bold,
                              color: p.goldHighlight,
                            ),
                          ),
                        ],
                      ),
                    ),
                    Material(
                      color: Colors.white.withValues(alpha: 0.16),
                      shape: RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(14),
                        side: BorderSide(
                          color: Colors.white.withValues(alpha: 0.28),
                        ),
                      ),
                      child: InkWell(
                        onTap: onOpenReciter,
                        borderRadius: BorderRadius.circular(14),
                        child: const Padding(
                          padding: EdgeInsets.symmetric(horizontal: 9, vertical: 4),
                          child: Row(
                            mainAxisSize: MainAxisSize.min,
                            children: [
                              Text(
                                'صفحة القارئ',
                                style: TextStyle(
                                  fontFamily: 'Cairo',
                                  fontSize: 11,
                                  color: Colors.white,
                                  fontWeight: FontWeight.w600,
                                ),
                              ),
                              Icon(
                                Icons.chevron_left_rounded,
                                size: 15,
                                color: Colors.white,
                              ),
                            ],
                          ),
                        ),
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 10),
                Row(
                  children: [
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            last.surahName,
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            style: const TextStyle(
                              fontFamily: 'Amiri',
                              fontSize: 23,
                              fontWeight: FontWeight.bold,
                              color: Colors.white,
                            ),
                          ),
                          Text(
                            '${last.reciterName} • ${last.styleName}',
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            style: TextStyle(
                              fontFamily: 'Cairo',
                              fontSize: 12,
                              color: Colors.white.withValues(alpha: 0.88),
                            ),
                          ),
                          if (last.durationMs > 0) ...[
                            const SizedBox(height: 3),
                            Text(
                              '${formatAudioDurationMs(last.positionMs)} / ${formatAudioDurationMs(last.durationMs)}',
                              style: TextStyle(
                                fontFamily: 'Cairo',
                                fontSize: 11,
                                color: p.goldHighlight,
                                fontWeight: FontWeight.w600,
                              ),
                            ),
                          ],
                        ],
                      ),
                    ),
                    const SizedBox(width: 10),
                    Material(
                      color: p.heroPillBg,
                      shape: RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(16),
                        side: BorderSide(color: p.heroPillBorder),
                      ),
                      elevation: 3,
                      child: InkWell(
                        onTap: onResume,
                        borderRadius: BorderRadius.circular(16),
                        child: Padding(
                          padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
                          child: Row(
                            mainAxisSize: MainAxisSize.min,
                            children: [
                              Icon(
                                isCurrentlyPlaying
                                    ? Icons.pause_rounded
                                    : Icons.play_arrow_rounded,
                                size: 18,
                                color: p.heroPillIconTint,
                              ),
                              const SizedBox(width: 4),
                              Text(
                                isCurrentlyPlaying ? 'المشغل' : 'متابعة',
                                style: TextStyle(
                                  fontFamily: 'Cairo',
                                  fontWeight: FontWeight.w800,
                                  fontSize: 12.5,
                                  color: p.heroPillText,
                                ),
                              ),
                            ],
                          ),
                        ),
                      ),
                    ),
                  ],
                ),
                if (last.durationMs > 0) ...[
                  const SizedBox(height: 10),
                  ClipRRect(
                    borderRadius: BorderRadius.circular(4),
                    child: LinearProgressIndicator(
                      value: last.progressRatio,
                      minHeight: 5,
                      backgroundColor: Colors.white.withValues(alpha: 0.24),
                      valueColor: AlwaysStoppedAnimation<Color>(p.goldHighlight),
                    ),
                  ),
                ],
              ],
            ),
          ),
        ),
      ),
    );
  }
}
