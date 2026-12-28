package com.example.update

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val versionTag: String,
    val versionCode: Int,
    val downloadUrl: String
)

object AppUpdateChecker {
    private const val TAG = "AppUpdateChecker"
    private const val REPO_PREFIX = "https://github.com/SilentGhostExe1/ClearSpend/"
    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/SilentGhostExe1/ClearSpend/releases/latest"

    suspend fun checkForUpdate(): AppUpdateInfo? = withContext(Dispatchers.IO) {
        val currentCode = BuildConfig.VERSION_CODE
        // Skip checks on local dev builds that do not carry a CI release versionCode.
        if (currentCode <= 1) return@withContext null

        var connection: HttpURLConnection? = null
        try {
            connection = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "ClearSpend-Android/${BuildConfig.VERSION_NAME}")
            }
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext null
            }

            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tagName = json.optString("tag_name").trim()
            val remoteCode = parseVersionCode(tagName) ?: return@withContext null
            if (remoteCode <= currentCode) return@withContext null

            val apkUrl = findApkDownloadUrl(json)
            val fallbackUrl = json.optString("html_url").trim()
            val downloadUrl = apkUrl ?: fallbackUrl
            if (!downloadUrl.startsWith(REPO_PREFIX)) return@withContext null

            AppUpdateInfo(
                versionTag = tagName,
                versionCode = remoteCode,
                downloadUrl = downloadUrl
            )
        } catch (e: Exception) {
            Log.d(TAG, "Update check skipped: ${e.message}")
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun parseVersionCode(tag: String): Int? {
        // Matches tags like "v1.0.15" or "1.0.15" -> returns trailing build number 15.
        val cleaned = tag.removePrefix("v").removePrefix("V").trim()
        val lastSegment = cleaned.substringAfterLast('.', missingDelimiterValue = "")
        return lastSegment.toIntOrNull()?.takeIf { it > 0 }
    }

    private fun findApkDownloadUrl(releaseJson: JSONObject): String? {
        val assets = releaseJson.optJSONArray("assets") ?: return null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name")
            if (name.endsWith(".apk", ignoreCase = true)) {
                val url = asset.optString("browser_download_url").trim()
                if (url.startsWith(REPO_PREFIX)) return url
            }
        }
        return null
    }
}
