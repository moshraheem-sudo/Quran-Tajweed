package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.preferences.ReadingSettings
import com.example.data.preferences.ReadingThemeMode
import com.example.data.preferences.ScreenOrientationPref
import com.example.data.remote.AppReleaseInfo
import com.example.data.remote.AppUpdateManager
import com.example.qurancore.engine.TajweedEngine
import com.example.qurancore.model.ReciterInfo
import com.example.qurancore.model.TajweedFamily
import com.example.qurancore.model.TajweedRule
import com.example.ui.components.AdaptiveButton
import com.example.ui.components.AdaptiveScreenContainer
import com.example.ui.components.ExpandableSettingsCard
import com.example.ui.components.ResponsiveText
import com.example.ui.components.SkyHeroStatPill
import com.example.ui.components.SkySanctuarySectionHeader
import com.example.ui.components.SkySanctuaryTokens
import com.example.ui.components.SkySapphireHeroCard
import com.example.ui.components.SkySectionLabelRow
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.mushafPaletteFor
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: ReadingSettings,
    rules: List<TajweedRule>,
    reciters: List<ReciterInfo>,
    onThemeChange: (ReadingThemeMode) -> Unit,
    onTajweedToggle: (Boolean) -> Unit,
    onOrnamentsToggle: (Boolean) -> Unit,
    onPageScaleChange: (Float) -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onKeepScreenOnToggle: (Boolean) -> Unit,
    onAutoHideToolbarToggle: (Boolean) -> Unit,
    onOrientationChange: (ScreenOrientationPref) -> Unit,
    onReciterChange: (String) -> Unit,
    onFamilyToggle: (TajweedFamily, Boolean) -> Unit,
    onCustomRuleColorChange: (String, Long) -> Unit,
    onResetColors: () -> Unit,
    onResetAll: () -> Unit,
    onBack: () -> Unit,
) {
    val palette = SkySanctuaryTokens.current
    var ruleToRecolor by remember { mutableStateOf<TajweedRule?>(null) }
    val activeReciter = remember(reciters, settings.selectedReciterId) {
        reciters.firstOrNull { it.id == settings.selectedReciterId }
    }

    var expandedThemes by rememberSaveable { mutableStateOf(true) }
    var expandedDisplay by rememberSaveable { mutableStateOf(false) }
    var expandedTajweed by rememberSaveable { mutableStateOf(false) }
    var expandedReciter by rememberSaveable { mutableStateOf(false) }
    var expandedReset by rememberSaveable { mutableStateOf(false) }
    var expandedAbout by rememberSaveable { mutableStateOf(true) }

    Scaffold(
        containerColor = palette.pageContainerBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        AdaptiveScreenContainer(
            modifier = Modifier.padding(innerPadding),
            showBottomLattice = true,
            showStatusBarScrim = true,
            applyHorizontalSafeDrawing = true,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("settings_lazy_column"),
                contentPadding = PaddingValues(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item(key = "settings_sky_header") {
                    SkySanctuarySectionHeader(
                        title = "إعدادات القراءة والتلاوة",
                        subtitle = "المظهر • التجويد • التلاوة والتحديثات",
                        onBack = onBack,
                        backTestTag = "settings_back_btn",
                    )
                }

                item(key = "settings_hero_overview") {
                    SkySapphireHeroCard(cornerRadius = 22.dp, shadowElevation = 6.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.20f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Tune,
                                        contentDescription = null,
                                        tint = palette.goldHighlight,
                                        modifier = Modifier.size(23.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "تخصيص تجربة المصحف والتلاوة",
                                        fontFamily = CairoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        lineHeight = 22.sp,
                                        color = Color.White,
                                        softWrap = true,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${settings.themeMode.arabicName} • ${activeReciter?.arabicName ?: "القارئ الافتراضي"}",
                                        fontFamily = CairoFontFamily,
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp,
                                        color = Color.White.copy(alpha = 0.92f),
                                        softWrap = true,
                                    )
                                }
                            }

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SkyHeroStatPill(
                                    text = settings.themeMode.arabicName,
                                    icon = Icons.Filled.Palette,
                                    modifier = Modifier
                                        .widthIn(min = 76.dp)
                                        .testTag("settings_hero_theme_pill"),
                                )
                                SkyHeroStatPill(
                                    text = if (settings.tajweedEnabled) "التجويد مفعّل" else "التجويد غير مفعّل",
                                    icon = Icons.Filled.AutoAwesome,
                                    modifier = Modifier
                                        .widthIn(min = 84.dp)
                                        .testTag("settings_hero_tajweed_pill"),
                                )
                                SkyHeroStatPill(
                                    text = "تكبير ${TajweedEngine.toArabicDigits((settings.pageScale * 100).toInt())}٪",
                                    icon = Icons.Filled.ZoomIn,
                                    modifier = Modifier
                                        .widthIn(min = 80.dp)
                                        .testTag("settings_hero_zoom_pill"),
                                )
                            }
                        }
                    }
                }

                item(key = "settings_sections_label") {
                    SkySectionLabelRow(
                        title = "أقسام الإعدادات",
                        badgeText = "٦ أقسام",
                    )
                }

                // 1. Reading Themes (All 5 live-applied themes)
                item(key = "settings_section_themes") {
                    ExpandableSettingsCard(
                        title = "أنماط القراءة والثيمات",
                        subtitle = settings.themeMode.arabicName,
                        icon = Icons.Filled.Palette,
                        expanded = expandedThemes,
                        onToggleExpand = { expandedThemes = !expandedThemes },
                        testTagName = "settings_section_card_themes",
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ReadingThemeMode.entries.forEach { mode ->
                                val previewPalette = mushafPaletteFor(mode)
                                val selected = settings.themeMode == mode
                                Surface(
                                    onClick = { onThemeChange(mode) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("settings_theme_${mode.name}"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) palette.icyChipBg else palette.icyInsetBg,
                                    border = BorderStroke(
                                        width = if (selected) 1.6.dp else 1.dp,
                                        color = if (selected) palette.sapphireAccent else palette.pearlCardBorder,
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(previewPalette.pageBackground)
                                                .border(2.dp, previewPalette.ornamentGold, CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = "مختار",
                                                    tint = previewPalette.ornamentPrimary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            ResponsiveText(
                                                text = mode.arabicName,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.5.sp,
                                                color = palette.inkPrimary,
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            ResponsiveText(
                                                text = mode.subtitle,
                                                fontSize = 11.5.sp,
                                                color = palette.inkSubtitle,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Display & Reading Behavior
                item(key = "settings_section_display") {
                    ExpandableSettingsCard(
                        title = "خيارات العرض والقراءة",
                        subtitle = "التجويد • الزخارف • التكبير والسطوع",
                        icon = Icons.Filled.Tune,
                        expanded = expandedDisplay,
                        onToggleExpand = { expandedDisplay = !expandedDisplay },
                        testTagName = "settings_section_card_display",
                    ) {
                        SettingSwitchRow(
                            title = "تفعيل ألوان أحكام التجويد",
                            subtitle = "تلوين الحروف وفق المصدر المعتمد دون تعديل النص القرآني",
                            checked = settings.tajweedEnabled,
                            testTag = "settings_tajweed_switch",
                            onCheckedChange = onTajweedToggle,
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp),
                            color = palette.pearlCardBorder,
                        )
                        SettingSwitchRow(
                            title = "إظهار الإطارات والزخارف الإسلامية",
                            subtitle = "إطار المصحف وزخارف رؤوس السور وأرقام الصفحات",
                            checked = settings.ornamentsEnabled,
                            testTag = "settings_ornaments_switch",
                            onCheckedChange = onOrnamentsToggle,
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp),
                            color = palette.pearlCardBorder,
                        )
                        SettingSwitchRow(
                            title = "إبقاء الشاشة مضاءة أثناء القراءة",
                            subtitle = "منع انطفاء الشاشة تلقائياً داخل المصحف",
                            checked = settings.keepScreenOn,
                            testTag = "settings_keep_screen_on_switch",
                            onCheckedChange = onKeepScreenOnToggle,
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp),
                            color = palette.pearlCardBorder,
                        )
                        SettingSwitchRow(
                            title = "إخفاء شريط الأدوات تلقائياً",
                            subtitle = "القراءة بملء الشاشة مع إمكانية الاستعادة بلمسة",
                            checked = settings.autoHideToolbar,
                            testTag = "settings_autohide_switch",
                            onCheckedChange = onAutoHideToolbarToggle,
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        ResponsiveText(
                            text = "تكبير صفحة المصحف: ${(settings.pageScale * 100).toInt()}%",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = palette.inkPrimary,
                        )
                        Slider(
                            value = settings.pageScale,
                            onValueChange = onPageScaleChange,
                            valueRange = 0.85f..1.6f,
                            modifier = Modifier.testTag("settings_zoom_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = palette.sapphireDeepAccent,
                                activeTrackColor = palette.sapphireAccent,
                                inactiveTrackColor = palette.icyBadgeBg,
                            ),
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        val brightnessLabel = if (settings.brightness < 0f) {
                            "سطوع النظام التلقائي"
                        } else {
                            "${(settings.brightness * 100).toInt()}%"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ResponsiveText(
                                text = "سطوع القراءة: $brightnessLabel",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = palette.inkPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            if (settings.brightness >= 0f) {
                                TextButton(
                                    onClick = { onBrightnessChange(-1f) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Text(
                                        text = "تلقائي",
                                        fontFamily = CairoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.sapphireDeepAccent,
                                    )
                                }
                            }
                        }
                        Slider(
                            value = if (settings.brightness < 0f) 0.5f else settings.brightness,
                            onValueChange = { onBrightnessChange(it.coerceIn(0.1f, 1.0f)) },
                            valueRange = 0.1f..1.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = palette.sapphireDeepAccent,
                                activeTrackColor = palette.sapphireAccent,
                                inactiveTrackColor = palette.icyBadgeBg,
                            ),
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        ResponsiveText(
                            text = "اتجاه الشاشة",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = palette.inkPrimary,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        val fontScale = LocalDensity.current.fontScale
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val columns = if (maxWidth >= 320.dp && fontScale <= 1.35f) 3 else 1
                            val itemWidth = if (columns == 3) (maxWidth - 16.dp) / 3 else maxWidth
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ScreenOrientationPref.entries.forEach { orient ->
                                    val selected = settings.orientation == orient
                                    SkyToggleGridButton(
                                        label = orient.arabicName,
                                        selected = selected,
                                        onClick = { onOrientationChange(orient) },
                                        modifier = Modifier.width(itemWidth),
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Tajweed Families & Color Customization
                item(key = "settings_section_tajweed") {
                    ExpandableSettingsCard(
                        title = "تخصيص عائلات وألوان التجويد",
                        subtitle = "تفعيل الأحكام وتعديل ألوانها",
                        icon = Icons.Filled.ColorLens,
                        expanded = expandedTajweed,
                        onToggleExpand = { expandedTajweed = !expandedTajweed },
                        testTagName = "settings_section_card_tajweed",
                    ) {
                        ResponsiveText(
                            text = "تفعيل أو إيقاف عائلات الأحكام:",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = palette.inkPrimary,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        val fontScale = LocalDensity.current.fontScale
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val columns = if (maxWidth >= 290.dp && fontScale <= 1.45f) 2 else 1
                            val itemWidth = if (columns == 2) (maxWidth - 8.dp) / 2 else maxWidth
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                TajweedFamily.entries.forEach { family ->
                                    val isEnabled = family !in settings.disabledFamilies
                                    SkyToggleGridButton(
                                        label = family.arabicLabel,
                                        selected = isEnabled,
                                        onClick = { onFamilyToggle(family, !isEnabled) },
                                        modifier = Modifier.width(itemWidth),
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        ResponsiveText(
                            text = "اضغط على أي حكم لتخصيص لونه في المصحف والدليل:",
                            fontSize = 12.sp,
                            color = palette.inkSubtitle,
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            rules.forEach { rule ->
                                val activeArgb = settings.customRuleColors[rule.code] ?: rule.defaultColorArgb
                                Surface(
                                    onClick = { ruleToRecolor = rule },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = palette.icyInsetBg,
                                    border = BorderStroke(1.dp, palette.pearlCardBorder),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 10.dp, horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(activeArgb))
                                                    .border(1.5.dp, palette.pearlCardStrongBorder, CircleShape),
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            ResponsiveText(
                                                text = rule.arabicName,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp,
                                                color = palette.inkPrimary,
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "تغيير اللون",
                                            fontFamily = CairoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp,
                                            color = palette.sapphireDeepAccent,
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        AdaptiveButton(
                            text = "إعادة ألوان التجويد الافتراضية",
                            icon = Icons.Filled.RestartAlt,
                            isPrimary = false,
                            onClick = onResetColors,
                            testTagName = "settings_reset_tajweed_colors_btn",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // 4. Default Reciter
                item(key = "settings_section_reciter") {
                    ExpandableSettingsCard(
                        title = "القارئ الافتراضي للتلاوة",
                        subtitle = activeReciter?.arabicName ?: "اختيار القارئ",
                        icon = Icons.Filled.RecordVoiceOver,
                        expanded = expandedReciter,
                        onToggleExpand = { expandedReciter = !expandedReciter },
                        testTagName = "settings_section_card_reciter",
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            reciters.forEach { reciter ->
                                val selected = settings.selectedReciterId == reciter.id
                                Surface(
                                    onClick = { onReciterChange(reciter.id) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) palette.icyChipBg else palette.icyInsetBg,
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) palette.sapphireAccent else palette.pearlCardBorder,
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            ResponsiveText(
                                                text = reciter.arabicName,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.5.sp,
                                                color = palette.inkPrimary,
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            ResponsiveText(
                                                text = "${reciter.style} • ${reciter.bitrate}",
                                                fontSize = 11.5.sp,
                                                color = palette.inkSubtitle,
                                            )
                                        }
                                        if (selected) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(palette.sapphireAccent),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = "القارئ المختار",
                                                    tint = if (palette.isDark) palette.pageContainerBg else Color.White,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Reset All Settings
                item(key = "settings_section_reset") {
                    ExpandableSettingsCard(
                        title = "إعادة ضبط الإعدادات",
                        subtitle = "استعادة القيم الافتراضية للتطبيق",
                        icon = Icons.Filled.RestartAlt,
                        iconTint = palette.dangerRed,
                        iconBg = palette.dangerRed.copy(alpha = 0.14f),
                        expanded = expandedReset,
                        onToggleExpand = { expandedReset = !expandedReset },
                        testTagName = "settings_section_card_reset",
                    ) {
                        OutlinedButton(
                            onClick = onResetAll,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.dangerRed),
                            border = BorderStroke(1.dp, palette.dangerRed.copy(alpha = 0.50f)),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 50.dp)
                                .testTag("settings_reset_all_btn"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Filled.RestartAlt, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "استعادة جميع الإعدادات الافتراضية",
                                fontFamily = CairoFontFamily,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                softWrap = true,
                            )
                        }
                    }
                }

                // 6. About & Official Updates Section (zero "GitHub" visible strings; full update flow intact)
                item(key = "settings_section_about") {
                    val context = LocalContext.current
                    val scope = rememberCoroutineScope()
                    var isCheckingUpdate by remember { mutableStateOf(false) }
                    var checkedRelease by remember { mutableStateOf<AppReleaseInfo?>(null) }
                    var updateError by remember { mutableStateOf<String?>(null) }

                    ExpandableSettingsCard(
                        title = "حول التطبيق والتحديثات",
                        subtitle = "صوت القرآن • الإصدار ${AppUpdateManager.CURRENT_VERSION}",
                        icon = Icons.Filled.SystemUpdate,
                        iconTint = palette.goldTextAccent,
                        iconBg = palette.goldOrnament.copy(alpha = 0.18f),
                        borderColor = palette.goldOrnament.copy(alpha = 0.62f),
                        expanded = expandedAbout,
                        onToggleExpand = { expandedAbout = !expandedAbout },
                        testTagName = "settings_section_card_about",
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = palette.icyInsetBg,
                                border = BorderStroke(1.5.dp, palette.goldOrnament.copy(alpha = 0.72f)),
                                shadowElevation = 3.dp,
                                modifier = Modifier.size(72.dp),
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.icon),
                                    contentDescription = "شعار صوت القرآن",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(20.dp)),
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            ResponsiveText(
                                text = "صوت القرآن",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = palette.inkPrimary,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            ResponsiveText(
                                text = "الإصدار الحالي: ${AppUpdateManager.CURRENT_VERSION} • مصحف المدينة المنورة",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                                color = palette.inkSubtitle,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                onClick = {
                                    AppUpdateManager.openUrlInBrowser(context, AppUpdateManager.REPO_URL)
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_official_updates_link_btn"),
                                shape = RoundedCornerShape(14.dp),
                                color = palette.icyBadgeBg,
                                border = BorderStroke(1.dp, palette.icyChipBorder),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = palette.sapphireDeepAccent,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    ResponsiveText(
                                        text = "الموقع الرسمي للتحديثات",
                                        fontSize = 12.5.sp,
                                        color = palette.inkPrimary,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                onClick = {
                                    if (!isCheckingUpdate) {
                                        isCheckingUpdate = true
                                        updateError = null
                                        scope.launch {
                                            val res = AppUpdateManager.checkForUpdate()
                                            isCheckingUpdate = false
                                            res.onSuccess { info ->
                                                checkedRelease = info
                                            }.onFailure { err ->
                                                updateError = err.localizedMessage ?: "تعذر التحقق من التحديثات حالياً"
                                            }
                                        }
                                    }
                                },
                                enabled = !isCheckingUpdate,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 50.dp)
                                    .testTag("settings_check_update_btn"),
                                shape = RoundedCornerShape(14.dp),
                                color = Color.Transparent,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.horizontalGradient(colors = palette.sapphireButtonGradient),
                                        )
                                        .padding(vertical = 13.dp, horizontal = 16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                    ) {
                                        if (isCheckingUpdate) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = Color.White,
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "جاري التحقق من التحديثات...",
                                                fontFamily = CairoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.5.sp,
                                                color = Color.White,
                                                textAlign = TextAlign.Center,
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Filled.SystemUpdate,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                                tint = palette.goldHighlight,
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "التحقق من وجود تحديثات",
                                                fontFamily = CairoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.5.sp,
                                                color = Color.White,
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                    }
                                }
                            }

                            updateError?.let { err ->
                                Spacer(modifier = Modifier.height(10.dp))
                                ResponsiveText(
                                    text = err,
                                    fontSize = 12.sp,
                                    color = palette.dangerRed,
                                    textAlign = TextAlign.Center,
                                )
                            }

                            checkedRelease?.let { info ->
                                Spacer(modifier = Modifier.height(12.dp))
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = palette.icyInsetBg,
                                    border = BorderStroke(
                                        1.dp,
                                        palette.sapphireAccent.copy(alpha = 0.35f),
                                    ),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        ResponsiveText(
                                            text = if (info.isNewerAvailable) {
                                                "يتوفر إصدار جديد: ${info.tagName}"
                                            } else {
                                                "التطبيق محدث بأحدث إصدار (${info.tagName})"
                                            },
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            color = palette.inkPrimary,
                                        )
                                        ResponsiveText(
                                            text = info.releaseNotes,
                                            fontSize = 12.sp,
                                            color = palette.inkBody,
                                        )
                                        if (info.isNewerAvailable) {
                                            FlowRow(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Button(
                                                    onClick = {
                                                        AppUpdateManager.openUrlInBrowser(context, info.downloadUrl)
                                                    },
                                                    modifier = Modifier.heightIn(min = 48.dp),
                                                    shape = RoundedCornerShape(12.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = palette.sapphireButtonGradient.first(),
                                                        contentColor = Color.White,
                                                    ),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Download,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "تحميل التحديث",
                                                        fontFamily = CairoFontFamily,
                                                        fontSize = 12.5.sp,
                                                    )
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        AppUpdateManager.openUrlInBrowser(context, info.htmlUrl)
                                                    },
                                                    modifier = Modifier.heightIn(min = 48.dp),
                                                    shape = RoundedCornerShape(12.dp),
                                                    border = BorderStroke(1.dp, palette.sapphireAccent),
                                                    colors = ButtonDefaults.outlinedButtonColors(
                                                        contentColor = palette.inkPrimary,
                                                    ),
                                                ) {
                                                    Text(
                                                        text = "صفحة الإصدار",
                                                        fontFamily = CairoFontFamily,
                                                        fontSize = 12.5.sp,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "settings_bottom_safe_spacer") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Spacer(modifier = Modifier.height(20.dp))
                        Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.safeDrawing))
                    }
                }
            }
        }
    }

    ruleToRecolor?.let { rule ->
        val swatches = listOf(
            0xFFB71C1CL, 0xFFD32F2FL, 0xFFE65100L, 0xFFF57C00L,
            0xFFC88A1EL, 0xFF2E7D32L, 0xFF00897BL, 0xFF00838FL,
            0xFF1565C0L, 0xFF6A1B9AL, 0xFF8E24AAL, 0xFF5E35B1L,
            0xFF78909CL, 0xFFAD1457L, 0xFF4E342EL, 0xFF176B50L,
        )
        AlertDialog(
            onDismissRequest = { ruleToRecolor = null },
            containerColor = palette.pearlCardBg,
            title = {
                Text(
                    text = "اختر لون: ${rule.arabicName}",
                    fontFamily = CairoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = palette.inkPrimary,
                )
            },
            text = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    swatches.forEach { argb ->
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(2.dp, palette.goldOrnament, CircleShape)
                                .clickable {
                                    onCustomRuleColorChange(rule.code, argb)
                                    ruleToRecolor = null
                                },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCustomRuleColorChange(rule.code, rule.defaultColorArgb)
                        ruleToRecolor = null
                    },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Text(
                        text = "الافتراضي",
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = palette.sapphireDeepAccent,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { ruleToRecolor = null },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Text(
                        text = "إلغاء",
                        fontFamily = CairoFontFamily,
                        color = palette.inkSubtitle,
                    )
                }
            },
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    val palette = SkySanctuaryTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            ResponsiveText(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                color = palette.inkPrimary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            ResponsiveText(
                text = subtitle,
                fontSize = 11.5.sp,
                color = palette.inkSubtitle,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = if (palette.isDark) palette.pageContainerBg else Color.White,
                checkedTrackColor = palette.sapphireAccent,
                checkedBorderColor = palette.sapphireDeepAccent,
                uncheckedThumbColor = palette.inkSubtitle,
                uncheckedTrackColor = palette.icyBadgeBg,
                uncheckedBorderColor = palette.pearlCardStrongBorder,
            ),
        )
    }
}

@Composable
private fun SkyToggleGridButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = SkySanctuaryTokens.current
    Surface(
        onClick = onClick,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) palette.icyChipBg else palette.icyInsetBg,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) palette.sapphireAccent else palette.pearlCardBorder,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(if (selected) palette.sapphireAccent else Color.Transparent)
                    .border(
                        width = if (selected) 0.dp else 1.4.dp,
                        color = if (selected) Color.Transparent else palette.pearlCardStrongBorder,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = if (palette.isDark) palette.pageContainerBg else Color.White,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                fontFamily = CairoFontFamily,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                color = if (selected) palette.inkPrimary else palette.inkSubtitle,
                textAlign = TextAlign.Center,
                maxLines = 3,
                softWrap = true,
            )
        }
    }
}
