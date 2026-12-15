package com.iccardwallet.app.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OtaUpdateLogicTest {

    @Test
    fun parseVersionParts_handlesPrefixesAndSuffixes() {
        assertEquals(listOf(1, 3, 0), OtaUpdateLogic.parseVersionParts("v1.3.0"))
        assertEquals(listOf(2, 10, 4), OtaUpdateLogic.parseVersionParts("V2.10.4-beta1"))
        assertEquals(emptyList<Int>(), OtaUpdateLogic.parseVersionParts("  "))
    }

    @Test
    fun isNewerVersion_comparesSemanticVersionsCorrectly() {
        assertTrue(OtaUpdateLogic.isNewerVersion("1.2.0", "v1.3.0"))
        assertTrue(OtaUpdateLogic.isNewerVersion("1.2.0", "1.2.1"))
        assertTrue(OtaUpdateLogic.isNewerVersion("1.9.9", "2.0.0"))
        assertTrue(OtaUpdateLogic.isNewerVersion("1.3", "1.3.1"))
        assertTrue(OtaUpdateLogic.isNewerVersion("1.3.0-rc1", "v1.3.0"))

        assertFalse(OtaUpdateLogic.isNewerVersion("1.3.0", "v1.3.0"))
        assertFalse(OtaUpdateLogic.isNewerVersion("1.3.0", "1.3"))
        assertFalse(OtaUpdateLogic.isNewerVersion("1.3.0", "v1.2.9"))
        assertFalse(OtaUpdateLogic.isNewerVersion("2.0.0", "v1.99.0"))
    }

    @Test
    fun parseLatestReleaseJson_selectsApkAssetAndSkipsDrafts() {
        val json = """
            {
              "tag_name": "v1.4.0",
              "name": "IC Card Wallet v1.4.0",
              "draft": false,
              "html_url": "https://github.com/InnerKobold/ic-card-wallet/releases/tag/v1.4.0",
              "body": "## Notes\n- Added feature",
              "assets": [
                {
                  "name": "ICCardWallet-v1.4.0-release.aab",
                  "size": 4000000,
                  "browser_download_url": "https://github.com/InnerKobold/ic-card-wallet/releases/download/v1.4.0/ICCardWallet-v1.4.0-release.aab"
                },
                {
                  "name": "ICCardWallet-v1.4.0-release.apk",
                  "size": 1600000,
                  "browser_download_url": "https://github.com/InnerKobold/ic-card-wallet/releases/download/v1.4.0/ICCardWallet-v1.4.0-release.apk"
                }
              ]
            }
        """.trimIndent()

        val parsed = OtaUpdateLogic.parseLatestReleaseJson(json)
        assertNotNull(parsed)
        assertEquals("v1.4.0", parsed!!.tagName)
        assertEquals("1.4.0", parsed.versionName)
        assertEquals("ICCardWallet-v1.4.0-release.apk", parsed.apkFileName)
        assertEquals(
            "https://github.com/InnerKobold/ic-card-wallet/releases/download/v1.4.0/ICCardWallet-v1.4.0-release.apk",
            parsed.apkDownloadUrl,
        )
        assertEquals(1_600_000L, parsed.apkSizeBytes)

        val draftJson = """{"tag_name": "v1.5.0", "draft": true, "assets": []}"""
        assertNull(OtaUpdateLogic.parseLatestReleaseJson(draftJson))
    }

    @Test
    fun formatFileSize_formatsKilobytesAndMegabytes() {
        assertNull(OtaUpdateLogic.formatFileSize(null))
        assertNull(OtaUpdateLogic.formatFileSize(0L))
        assertEquals("512 KB", OtaUpdateLogic.formatFileSize(512 * 1024L))
        assertEquals("1.5 MB", OtaUpdateLogic.formatFileSize((1.5 * 1024 * 1024).toLong()))
    }
}
