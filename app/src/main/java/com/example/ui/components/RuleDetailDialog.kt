package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.qurancore.model.TajweedRule
import com.example.ui.theme.AmiriQuranFontFamily

/**
 * Interactive detail dialog shown when the user taps a colored Tajweed letter in the Mushaf
 * or selects a rule from the Legend/Ayah inspector.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RuleDetailDialog(
    rule: TajweedRule,
    liveColor: Color,
    matchedExcerpt: String? = null,
    onDismiss: () -> Unit,
) {
    val palette = SkySanctuaryTokens.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.pearlCardBg,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(liveColor)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = rule.arabicName,
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.inkPrimary,
                    )
                    Text(
                        text = rule.englishName,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.inkSubtitle,
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        color = liveColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = rule.maddDuration,
                            style = MaterialTheme.typography.labelMedium,
                            color = liveColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Surface(
                        color = palette.icyBadgeBg,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = rule.contextType.arabicLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.inkSubtitle,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                if (!matchedExcerpt.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = liveColor.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, liveColor.copy(alpha = 0.3f)),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "الموضع المختار في الآية:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = matchedExcerpt,
                                fontFamily = AmiriQuranFontFamily,
                                fontSize = 24.sp,
                                color = liveColor,
                            )
                        }
                    }
                }

                Text(
                    text = rule.detailedExplanation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "أمثلة قرآنية موثقة (${rule.exampleSurahAyah}):",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = rule.exampleText,
                            fontFamily = AmiriQuranFontFamily,
                            fontSize = 20.sp,
                            color = liveColor,
                        )
                    }
                }

                Text(
                    text = "المصدر: ${rule.referenceSource}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Text("حسناً", color = palette.sapphireDeepAccent)
            }
        },
    )
}
