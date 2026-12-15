package com.iccardwallet.app.update

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

data class GitHubReleaseInfo(
    val tagName: String,
    val versionName: String,
    val title: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?,
    val apkFileName: String?,
    val apkSizeBytes: Long?,
)

object OtaUpdateLogic {

    const val LATEST_RELEASE_API_URL =
        "https://api.github.com/repos/InnerKobold/ic-card-wallet/releases/latest"

    fun parseVersionParts(raw: String): List<Int> {
        val cleaned = raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
        if (cleaned.isEmpty()) return emptyList()
        return cleaned.split('.').map { segment ->
            segment.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
        }
    }

    fun isNewerVersion(currentVersion: String, latestVersionOrTag: String): Boolean {
        val currentParts = parseVersionParts(currentVersion)
        val latestParts = parseVersionParts(latestVersionOrTag)
        if (currentParts.isEmpty() || latestParts.isEmpty()) return false

        val maxLen = maxOf(currentParts.size, latestParts.size)
        for (i in 0 until maxLen) {
            val cur = currentParts.getOrElse(i) { 0 }
            val lat = latestParts.getOrElse(i) { 0 }
            if (lat > cur) return true
            if (lat < cur) return false
        }

        // Equal numeric core: a non-prerelease tag (e.g. 1.3.0) is newer than a prerelease (e.g. 1.3.0-beta1)
        val currentHasSuffix = currentVersion.contains('-')
        val latestHasSuffix = latestVersionOrTag.contains('-')
        return currentHasSuffix && !latestHasSuffix
    }

    fun parseLatestReleaseJson(jsonText: String): GitHubReleaseInfo? {
        if (jsonText.isBlank()) return null
        return runCatching {
            val obj = JSONObject(jsonText)
            if (obj.optBoolean("draft", false)) return@runCatching null

            val tagName = obj.optString("tag_name", "").trim()
            if (tagName.isEmpty()) return@runCatching null

            val versionName = tagName.removePrefix("v").removePrefix("V")
            val title = obj.optString("name", "").trim().ifEmpty { "Version $versionName" }
            val releaseNotes = obj.optString("body", "").trim()
            val htmlUrl = obj.optString("html_url", "").trim()
                .ifEmpty { "https://github.com/InnerKobold/ic-card-wallet/releases/tag/$tagName" }

            val assets = obj.optJSONArray("assets") ?: JSONArray()
            var apkDownloadUrl: String? = null
            var apkFileName: String? = null
            var apkSizeBytes: Long? = null

            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "")
                val downloadUrl = asset.optString("browser_download_url", "")
                if (name.endsWith(".apk", ignoreCase = true) && downloadUrl.isNotBlank()) {
                    apkFileName = name
                    apkDownloadUrl = downloadUrl
                    val size = asset.optLong("size", -1L)
                    apkSizeBytes = if (size > 0L) size else null
                    break
                }
            }

            GitHubReleaseInfo(
                tagName = tagName,
                versionName = versionName,
                title = title,
                releaseNotes = releaseNotes,
                htmlUrl = htmlUrl,
                apkDownloadUrl = apkDownloadUrl,
                apkFileName = apkFileName,
                apkSizeBytes = apkSizeBytes,
            )
        }.getOrNull()
    }

    fun formatFileSize(bytes: Long?): String? {
        if (bytes == null || bytes <= 0L) return null
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return if (mb >= 1.0) {
            String.format(Locale.US, "%.1f MB", mb)
        } else {
            String.format(Locale.US, "%.0f KB", kb)
        }
    }
}
