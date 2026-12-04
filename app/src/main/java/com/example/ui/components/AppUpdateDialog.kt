package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.remote.AppReleaseInfo
import com.example.data.remote.AppUpdateManager
import com.example.ui.theme.CairoFontFamily
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppUpdateDialog(
    releaseInfo: AppReleaseInfo,
    onDismiss: () -> Unit,
    onPostpone: () -> Unit,
) {
    val context = LocalContext.current
    val palette = SkySanctuaryTokens.current
    val cleanTag = releaseInfo.tagName.trim().removePrefix("v").removePrefix("V")
    val sizeLabel = if (releaseInfo.assetSizeBytes > 0L) {
        String.format(Locale.US, " (%.1f MB)", releaseInfo.assetSizeBytes / (1024f * 1024f))
    } else {
        ""
    }

    Dialog(
        onDismissRequest = onPostpone,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f),
            shape = RoundedCornerShape(24.dp),
            color = palette.pearlCardBg,
            tonalElevation = 8.dp,
            border = BorderStroke(1.5.dp, palette.goldOrnament.copy(alpha = 0.7f)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.icyInsetBg,
                    border = BorderStroke(1.5.dp, palette.goldOrnament.copy(alpha = 0.65f)),
                    modifier = Modifier.size(68.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.icon),
                        contentDescription = "شعار صوت القرآن",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape),
                    )
                }

                Text(
                    text = "تحديث جديد متوفر للتطبيق",
                    fontFamily = CairoFontFamily,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.inkPrimary,
                    textAlign = TextAlign.Center,
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.icyChipBg,
                    border = BorderStroke(1.dp, palette.icyChipBorder),
                ) {
                    Text(
                        text = "${releaseInfo.appName} • v$cleanTag (الحالي: ${AppUpdateManager.CURRENT_VERSION})",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        fontFamily = CairoFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.inkPrimary,
                        textAlign = TextAlign.Center,
                    )
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = palette.icyInsetBg,
                    ),
                    border = BorderStroke(1.dp, palette.pearlCardBorder),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "ملاحظات الإصدار (${releaseInfo.releaseName}):",
                            fontFamily = CairoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.sapphireDeepAccent,
                        )
                        Text(
                            text = releaseInfo.releaseNotes,
                            fontFamily = CairoFontFamily,
                            fontSize = 13.sp,
                            color = palette.inkBody,
                            lineHeight = 20.sp,
                        )
                    }
                }

                Button(
                    onClick = {
                        AppUpdateManager.openUrlInBrowser(context, releaseInfo.downloadUrl)
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.sapphireButtonGradient.first(),
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 12.dp, horizontal = 14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "تحميل التحديث$sizeLabel",
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            AppUpdateManager.openUrlInBrowser(context, releaseInfo.htmlUrl)
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.pearlCardStrongBorder),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            tint = palette.sapphireDeepAccent,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "صفحة الإصدار",
                            fontFamily = CairoFontFamily,
                            fontSize = 12.5.sp,
                            color = palette.inkPrimary,
                        )
                    }
                    TextButton(
                        onClick = onPostpone,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(
                            text = "تأجيل التحديث",
                            fontFamily = CairoFontFamily,
                            fontSize = 12.5.sp,
                            color = palette.inkSubtitle,
                        )
                    }
                }
            }
        }
    }
}

