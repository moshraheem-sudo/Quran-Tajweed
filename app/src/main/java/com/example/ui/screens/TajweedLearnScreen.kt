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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.qurancore.engine.TajweedEngine
import com.example.qurancore.engine.TajweedRenderConfig
import com.example.qurancore.model.TajweedFamily
import com.example.qurancore.model.TajweedRule
import com.example.ui.components.SkyHeroStatPill
import com.example.ui.components.SkySanctuaryPageScaffoldBox
import com.example.ui.components.SkySanctuarySectionHeader
import com.example.ui.components.SkySanctuaryTokens
import com.example.ui.components.SkySapphireHeroCard
import com.example.ui.components.SkySectionLabelRow
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.KfgqpcUthmanicFontFamily

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TajweedLearnScreen(
    rules: List<TajweedRule>,
    tajweedEngine: TajweedEngine,
    renderConfig: TajweedRenderConfig,
    onBack: () -> Unit,
) {
    var selectedFamily by remember { mutableStateOf<TajweedFamily?>(null) }
    val filteredRules = remember(rules, selectedFamily) {
        if (selectedFamily == null) rules else rules.filter { it.family == selectedFamily }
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
                item(key = "tajweed_sky_header") {
                    SkySanctuarySectionHeader(
                        title = "تعلم أحكام التجويد",
                        subtitle = "دليل تفاعلي بالألوان والأمثلة القرآنية",
                        onBack = onBack,
                        backTestTag = "learn_tajweed_back_btn",
                    )
                }

                // Royal Sapphire Overview Hero Card
                item(key = "tajweed_hero_card") {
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
                                                .size(42.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.20f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.School,
                                                contentDescription = null,
                                                tint = SkySanctuaryTokens.GoldHighlight,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = "أحكام التجويد المصوّرة",
                                                fontFamily = CairoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 17.5.sp,
                                                color = Color.White,
                                            )
                                            Text(
                                                text = "مرتبطة تلقائياً بألوان مصحف التجويد",
                                                fontFamily = CairoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = SkySanctuaryTokens.GoldHighlight,
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "استعرض أحكام النون والميم والمدود والقلقلة واللامات برواية حفص عن عاصم مع شواهد قرآنية موثقة.",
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
                                        .width(92.dp)
                                        .height(80.dp),
                                )
                            }

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SkyHeroStatPill(
                                    text = "${TajweedEngine.toArabicDigits(rules.size)} حكماً",
                                    icon = Icons.Filled.Palette,
                                    modifier = Modifier.widthIn(min = 96.dp),
                                )
                                SkyHeroStatPill(
                                    text = "${TajweedEngine.toArabicDigits(TajweedFamily.entries.size)} أبواب",
                                    icon = Icons.Filled.Category,
                                    modifier = Modifier.widthIn(min = 96.dp),
                                )
                                SkyHeroStatPill(
                                    text = "أمثلة موثقة",
                                    icon = Icons.AutoMirrored.Filled.MenuBook,
                                    modifier = Modifier.widthIn(min = 104.dp),
                                )
                            }
                        }
                    }
                }

                // Family filter strip (Frosted Pearl & Royal Sapphire gradient pills)
                item(key = "tajweed_family_filters") {
                    LazyRow(
                        modifier = Modifier
                            .widthIn(max = SkySanctuaryTokens.MaxContentWidth)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item(key = "filter_all") {
                            TajweedFilterPill(
                                label = "الكل (${TajweedEngine.toArabicDigits(rules.size)})",
                                selected = selectedFamily == null,
                                onClick = { selectedFamily = null },
                            )
                        }
                        items(TajweedFamily.entries, key = { it.name }) { family ->
                            TajweedFilterPill(
                                label = family.arabicLabel,
                                selected = selectedFamily == family,
                                onClick = { selectedFamily = family },
                            )
                        }
                    }
                }

                item(key = "tajweed_section_label") {
                    SkySectionLabelRow(
                        title = selectedFamily?.arabicLabel ?: "جميع أحكام التجويد",
                        badgeText = "${TajweedEngine.toArabicDigits(filteredRules.size)} حكم",
                    )
                }

                items(filteredRules, key = { it.code }) { rule ->
                    val liveColor = tajweedEngine.resolveColor(rule.code, renderConfig)
                        ?: Color(rule.defaultColorArgb)
                    Surface(
                        modifier = Modifier
                            .widthIn(max = SkySanctuaryTokens.MaxContentWidth)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("learn_rule_card_${rule.code}"),
                        shape = RoundedCornerShape(20.dp),
                        color = SkySanctuaryTokens.PearlCardBg,
                        border = BorderStroke(1.2.dp, liveColor.copy(alpha = 0.45f)),
                        shadowElevation = 3.dp,
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(liveColor.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(liveColor),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = rule.arabicName,
                                            fontFamily = CairoFontFamily,
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SkySanctuaryTokens.InkPrimary,
                                        )
                                        Text(
                                            text = rule.englishName,
                                            fontFamily = CairoFontFamily,
                                            fontSize = 11.sp,
                                            color = SkySanctuaryTokens.InkSubtitle,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    color = liveColor.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, liveColor.copy(alpha = 0.25f)),
                                ) {
                                    Text(
                                        text = rule.maddDuration,
                                        fontFamily = CairoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = liveColor,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    color = SkySanctuaryTokens.IcyBadgeBg,
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text(
                                        text = rule.contextType.arabicLabel,
                                        fontFamily = CairoFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SkySanctuaryTokens.InkPrimary,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    )
                                }
                                Surface(
                                    color = SkySanctuaryTokens.IcyBadgeBg,
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text(
                                        text = "${TajweedEngine.toArabicDigits(rule.occurrences)} موضع في المصحف",
                                        fontFamily = CairoFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SkySanctuaryTokens.SapphireAccent,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = rule.detailedExplanation,
                                fontFamily = CairoFontFamily,
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                                color = SkySanctuaryTokens.InkBody,
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = liveColor.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, liveColor.copy(alpha = 0.26f)),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "أمثلة قرآنية موثقة (${rule.exampleSurahAyah}):",
                                        fontFamily = CairoFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SkySanctuaryTokens.InkSubtitle,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = rule.exampleText,
                                        fontFamily = KfgqpcUthmanicFontFamily,
                                        fontSize = 21.sp,
                                        color = liveColor,
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "المرجع: ${rule.referenceSource}",
                                fontFamily = CairoFontFamily,
                                fontSize = 11.sp,
                                color = SkySanctuaryTokens.InkSubtitle,
                            )
                        }
                    }
                }

                item(key = "tajweed_learn_bottom_safe") {
                    Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.safeDrawing))
                }
            }
        }
    }
}

@Composable
private fun TajweedFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) Color.Transparent else SkySanctuaryTokens.PearlCardBg,
        border = BorderStroke(
            1.dp,
            if (selected) Color.Transparent else SkySanctuaryTokens.PearlCardStrongBorder,
        ),
        shadowElevation = if (selected) 3.dp else 1.5.dp,
        modifier = Modifier.heightIn(min = 40.dp),
    ) {
        Box(
            modifier = Modifier
                .then(
                    if (selected) {
                        Modifier.background(
                            Brush.horizontalGradient(
                                colors = SkySanctuaryTokens.SapphireButtonGradient,
                            ),
                        )
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = 14.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                fontFamily = CairoFontFamily,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 12.sp,
                color = if (selected) Color.White else SkySanctuaryTokens.InkPrimary,
            )
        }
    }
}
