package com.iccardwallet.app.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

interface OtaUpdateClient {
    suspend fun fetchLatestRelease(): Result<GitHubReleaseInfo>
}

class NoOpOtaUpdateClient : OtaUpdateClient {
    override suspend fun fetchLatestRelease(): Result<GitHubReleaseInfo> =
        Result.failure(UnsupportedOperationException("OTA client disabled"))
}

class GitHubOtaUpdateClient : OtaUpdateClient {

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
