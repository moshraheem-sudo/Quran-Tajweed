import 'dart:math' as math;
import 'package:flutter/material.dart';
import '../data/quran_repository.dart';
import '../engine/tajweed_engine.dart';
import '../fonts/qcf_font_manager.dart';
import '../models/quran_models.dart';
import '../theme/mushaf_theme.dart';
import 'ayah_uthmani_text.dart';
import 'mushaf_page_renderer.dart';

class _MushafWordToken {
  const _MushafWordToken({required this.pageNumber, required this.word});

  final int pageNumber;
  final MushafWord word;
}

/// Pulls and renders the EXACT Mushaf word sequence, QCF V4 COLRv0/CPAL Tajweed colors,
/// and ornate circular Ayah-end medallion straight from the fixed Madinah Mushaf layout
/// (with 1:1 offline KFGQPC Tajweed + circular medallion parity when QCF isn't cached yet).
class MushafExactAyahView extends StatefulWidget {
  const MushafExactAyahView({
    super.key,
    required this.surahNumber,
    required this.ayahNumber,
    required this.startPage,
    required this.fallbackText,
    required this.repository,
    required this.qcfFontManager,
    required this.renderConfig,
    required this.palette,
    required this.fallbackMedallionTint,
  });

  final int surahNumber;
  final int ayahNumber;
  final int startPage;
  final String fallbackText;
  final QuranRepository repository;
  final QcfFontManager? qcfFontManager;
  final TajweedRenderConfig renderConfig;
  final MushafPalette palette;
  final Color fallbackMedallionTint;

  @override
  State<MushafExactAyahView> createState() => _MushafExactAyahViewState();
}

class _MushafExactAyahViewState extends State<MushafExactAyahView> {
  List<_MushafWordToken> _tokens = const [];

  QcfPaletteVariant get _paletteVariant {
    if (widget.renderConfig.enabled && widget.palette.isDark) {
      return QcfPaletteVariant.darkTajweed;
    } else if (widget.renderConfig.enabled && !widget.palette.isDark) {
      return QcfPaletteVariant.paperTajweed;
    } else if (!widget.renderConfig.enabled && widget.palette.isDark) {
      return QcfPaletteVariant.darkClassic;
    } else {
      return QcfPaletteVariant.paperClassic;
    }
  }

  @override
  void initState() {
    super.initState();
    _resolveTokensAndLoadFonts();
  }

  @override
  void didUpdateWidget(covariant MushafExactAyahView oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.surahNumber != widget.surahNumber ||
        oldWidget.ayahNumber != widget.ayahNumber ||
        oldWidget.startPage != widget.startPage ||
        oldWidget.renderConfig.enabled != widget.renderConfig.enabled ||
        oldWidget.palette.isDark != widget.palette.isDark ||
        oldWidget.qcfFontManager != widget.qcfFontManager) {
      _resolveTokensAndLoadFonts();
    }
  }

  void _resolveTokensAndLoadFonts() {
    final liveAyah = widget.repository.getAyah(widget.surahNumber, widget.ayahNumber);
    final firstPage = (liveAyah?.page ?? widget.startPage).clamp(1, QuranRepository.totalPages);
    final lastCandidate = math.min(QuranRepository.totalPages, firstPage + 2);

    final collected = <_MushafWordToken>[];
    for (int pageNum = firstPage; pageNum <= lastCandidate; pageNum++) {
      final fixed = widget.repository.getFixedPage(pageNum);
      for (final line in fixed.lines) {
        for (final word in line.words) {
          if (word.surahNumber == widget.surahNumber &&
              word.ayahNumber == widget.ayahNumber) {
            collected.add(_MushafWordToken(pageNumber: pageNum, word: word));
          }
        }
      }
      if (collected.any((t) => t.word.isAyahEnd)) break;
    }
    _tokens = collected;

    final fontMgr = widget.qcfFontManager;
    if (fontMgr != null && collected.isNotEmpty) {
      final variant = _paletteVariant;
      final pages = collected.map((t) => t.pageNumber).toSet();
      for (final p in pages) {
        fontMgr.loadQcfFontFamily(p, variant);
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    final liveAyah = widget.repository.getAyah(widget.surahNumber, widget.ayahNumber);
    final fontMgr = widget.qcfFontManager;

    if (_tokens.isEmpty || fontMgr == null) {
      return Container(
        width: double.infinity,
        padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
        decoration: BoxDecoration(
          color: widget.palette.pageBackground,
          borderRadius: BorderRadius.circular(10),
          border: Border.all(
            color: widget.palette.ornamentGold.withValues(alpha: 0.25),
          ),
        ),
        child: UthmaniAyahWithMedallion(
          ayahText: liveAyah?.uthmaniText.isNotEmpty == true
              ? liveAyah!.uthmaniText
              : widget.fallbackText,
          ayahNumber: widget.ayahNumber,
          ayah: liveAyah,
          tajweedEngine: widget.repository.tajweedEngine,
          renderConfig: widget.renderConfig,
          hasSajda: liveAyah?.hasSajda ?? false,
          fontSize: 20,
          lineHeight: 1.85,
          textColor: widget.palette.textPrimary,
          medallionTint: widget.fallbackMedallionTint,
        ),
      );
    }

    return ListenableBuilder(
      listenable: fontMgr,
      builder: (context, _) {
        final variant = _paletteVariant;
        return Container(
          width: double.infinity,
          padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
          decoration: BoxDecoration(
            color: widget.palette.pageBackground,
            borderRadius: BorderRadius.circular(10),
            border: Border.all(
              color: widget.palette.ornamentGold.withValues(alpha: 0.25),
            ),
          ),
          child: Directionality(
            textDirection: TextDirection.rtl,
            child: Wrap(
              textDirection: TextDirection.rtl,
              alignment: WrapAlignment.start,
              crossAxisAlignment: WrapCrossAlignment.center,
              spacing: 4,
              runSpacing: 6,
              children: _tokens.map((token) {
                final qcfFamily = fontMgr.getLoadedFontFamily(token.pageNumber, variant);
                if (qcfFamily != null) {
                  return Text(
                    token.word.glyphCodeV2,
                    textDirection: TextDirection.rtl,
                    style: TextStyle(
                      fontFamily: qcfFamily,
                      fontSize: 24,
                      color: widget.palette.textPrimary,
                      height: 1.35,
                    ),
                  );
                }
                if (token.word.isAyahEnd) {
                  return OfflineAyahMedallion(
                    ayahNumber: token.word.ayahNumber,
                    diameter: 26,
                    isDark: widget.palette.isDark,
                  );
                }
                return RichText(
                  textDirection: TextDirection.rtl,
                  text: buildOfflineMushafWordSpan(
                    word: token.word,
                    fontFamily: 'KFGQPCUthmanicHafs',
                    fontSize: 22,
                    palette: widget.palette,
                    ayahsByKey: widget.repository.ayahsByKey,
                    tajweedEngine: widget.repository.tajweedEngine,
                    renderConfig: widget.renderConfig,
                    height: 1.45,
                  ),
                );
              }).toList(growable: false),
            ),
          ),
        );
      },
    );
  }
}
