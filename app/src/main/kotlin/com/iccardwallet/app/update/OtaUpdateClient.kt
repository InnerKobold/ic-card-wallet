package com.iccardwallet.app.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

interface OtaUpdateClient {
    suspend fun fetchLatestRelease(): Result<GitHubReleaseInfo>
    suspend fun downloadApk(
        url: String,
        fileName: String,
        onProgress: (Int?) -> Unit,
    ): Result<File>
}

class NoOpOtaUpdateClient : OtaUpdateClient {
    override suspend fun fetchLatestRelease(): Result<GitHubReleaseInfo> =
        Result.failure(UnsupportedOperationException("OTA client disabled"))

    override suspend fun downloadApk(
        url: String,
        fileName: String,
        onProgress: (Int?) -> Unit,
    ): Result<File> = Result.failure(UnsupportedOperationException("OTA client disabled"))
}

class GitHubOtaUpdateClient(
    private val cacheDir: File,
) : OtaUpdateClient {

    override suspend fun fetchLatestRelease(): Result<GitHubReleaseInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = openConnectionFollowingRedirects(
                urlString = OtaUpdateLogic.LATEST_RELEASE_API_URL,
                acceptHeader = "application/vnd.github+json",
            )
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    throw IOException("GitHub API returned HTTP $code")
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                OtaUpdateLogic.parseLatestReleaseJson(body)
                    ?: throw IOException("No published GitHub release found.")
            } finally {
                conn.disconnect()
            }
        }
    }

    override suspend fun downloadApk(
        url: String,
        fileName: String,
        onProgress: (Int?) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        val updatesDir = File(cacheDir, "updates").apply { mkdirs() }
        val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val targetFile = File(updatesDir, safeName)
        val tempFile = File(updatesDir, "$safeName.download")

        try {
            val conn = openConnectionFollowingRedirects(
                urlString = url,
                acceptHeader = "application/vnd.android.package-archive",
            )
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    throw IOException("Download failed (HTTP $code)")
                }
                val totalBytes = conn.contentLengthLong
                val buffer = ByteArray(16 * 1024)
                var downloadedBytes = 0L
                var lastReportedPercent = -1

                onProgress(if (totalBytes > 0L) 0 else null)

                BufferedInputStream(conn.inputStream).use { input ->
                    FileOutputStream(tempFile).use { output ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            if (totalBytes > 0L) {
                                val pct = ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                if (pct != lastReportedPercent) {
                                    lastReportedPercent = pct
                                    onProgress(pct)
                                }
                            }
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            onProgress(100)
            Result.success(targetFile)
        } catch (t: Throwable) {
            tempFile.delete()
            Result.failure(t)
        }
    }

    private fun openConnectionFollowingRedirects(
        urlString: String,
        acceptHeader: String,
        maxRedirects: Int = 5,
    ): HttpURLConnection {
        var currentUrl = urlString
        repeat(maxRedirects) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 12_000
                readTimeout = 30_000
                requestMethod = "GET"
                setRequestProperty("Accept", acceptHeader)
                setRequestProperty("User-Agent", "ICCardWallet-Android")
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IOException("Redirect without Location header (HTTP $code)")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
            } else {
                return conn
            }
        }
        throw IOException("Too many redirects while contacting GitHub")
    }
}
