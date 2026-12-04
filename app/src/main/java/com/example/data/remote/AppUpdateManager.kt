package com.example.data.remote

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AppReleaseInfo(
    val appName: String,
    val tagName: String,
    val releaseName: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val htmlUrl: String,
    val publishedAt: String,
    val assetSizeBytes: Long,
    val isNewerAvailable: Boolean,
)

/**
 * Checks for application updates directly from the official GitHub repository:
 * https://github.com/moshraheem-sudo/Sawt-Al-Quran-
 */
object AppUpdateManager {
    const val APP_NAME = "صوت القرآن"
    val CURRENT_VERSION: String = "v${BuildConfig.VERSION_NAME}"
    const val REPO_URL = "https://github.com/moshraheem-sudo/Sawt-Al-Quran-"
    const val RELEASES_API_URL =
        "https://api.github.com/repos/moshraheem-sudo/Sawt-Al-Quran-/releases/latest"
    const val RELEASES_PAGE_URL =
        "https://github.com/moshraheem-sudo/Sawt-Al-Quran-/releases/latest"

    private const val PREFS_NAME = "sawt_alquran_update_prefs"
    private const val KEY_POSTPONED_VERSION = "postponed_release_tag"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .protocols(listOf(Protocol.HTTP_1_1))
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    fun isVersionPostponed(context: Context, versionTag: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val postponed = prefs.getString(KEY_POSTPONED_VERSION, "").orEmpty()
        return postponed.isNotBlank() && postponed == versionTag
    }

    fun postponeVersion(context: Context, versionTag: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_POSTPONED_VERSION, versionTag).apply()
    }

    suspend fun checkForUpdate(): Result<AppReleaseInfo> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(RELEASES_API_URL)
                .header("User-Agent", "SawtAlQuran/${BuildConfig.VERSION_NAME}")
                .header("Accept", "application/vnd.github.v3+json")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("تعذر الوصول إلى خادم التحديثات (HTTP ${response.code})")
                    )
                }

                val bodyStr = response.body?.string().orEmpty()
                if (bodyStr.isBlank()) {
                    return@withContext Result.failure(
                        IllegalStateException("استجابة فارغة من مستودع التحديثات")
                    )
                }

                val json = JSONObject(bodyStr)
                val tagName = json.optString("tag_name", CURRENT_VERSION).trim()
                val releaseName = json.optString("name", "").trim()
                    .ifBlank { "إصدار صوت القرآن $tagName" }
                val releaseNotes = json.optString("body", "").trim()
                    .ifBlank { "يتضمن هذا التحديث تحسينات في الأداء وإصلاحات عامة لتطبيق صوت القرآن." }
                val htmlUrl = json.optString("html_url", RELEASES_PAGE_URL)
                    .ifBlank { RELEASES_PAGE_URL }
                val publishedAt = json.optString("published_at", "").take(10)

                var downloadUrl = ""
                var assetSizeBytes = 0L
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val assetUrl = asset.optString("browser_download_url", "")
                        if (assetUrl.contains(".apk", ignoreCase = true)) {
                            downloadUrl = assetUrl
                            assetSizeBytes = asset.optLong("size", 0L)
                            break
                        }
                    }
                }
                if (downloadUrl.isBlank()) {
                    downloadUrl = htmlUrl
                }

                val isNewer = isVersionNewer(tagName, CURRENT_VERSION)
                Result.success(
                    AppReleaseInfo(
                        appName = APP_NAME,
                        tagName = tagName,
                        releaseName = releaseName,
                        releaseNotes = releaseNotes,
                        downloadUrl = downloadUrl,
                        htmlUrl = htmlUrl,
                        publishedAt = publishedAt,
                        assetSizeBytes = assetSizeBytes,
                        isNewerAvailable = isNewer,
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun isVersionNewer(newVer: String, currentVer: String): Boolean {
        val cleanNew = newVer.trim().removePrefix("v").removePrefix("V")
        val cleanCurrent = currentVer.trim().removePrefix("v").removePrefix("V")
        if (cleanNew.isBlank() || cleanNew == cleanCurrent) return false

        val newParts = cleanNew.split(".", "-", "+")
            .mapNotNull { it.takeWhile { ch -> ch.isDigit() }.toIntOrNull() }
        val currentParts = cleanCurrent.split(".", "-", "+")
            .mapNotNull { it.takeWhile { ch -> ch.isDigit() }.toIntOrNull() }

        if (newParts.isEmpty() || currentParts.isEmpty()) return cleanNew != cleanCurrent

        val maxLen = maxOf(newParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val pNew = newParts.getOrElse(i) { 0 }
            val pCurr = currentParts.getOrElse(i) { 0 }
            if (pNew > pCurr) return true
            if (pNew < pCurr) return false
        }
        return false
    }

    fun openUrlInBrowser(context: Context, url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(
                context,
                "تعذر فتح الرابط. يرجى التحقق من وجود متصفح على الجهاز.",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
}
