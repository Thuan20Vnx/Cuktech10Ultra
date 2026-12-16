package com.cuktech.ultra

import com.cuktech.ultra.network.OtaUpdateManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OtaUpdateManagerTest {

    @Test
    fun normalizeSourceUrl_handlesShorthandAndFullGitHubUrls() {
        assertEquals(
            "https://api.github.com/repos/Thuan20Vnx/Cuktech10Ultra/releases/latest",
            OtaUpdateManager.normalizeSourceUrl("Thuan20Vnx/Cuktech10Ultra")
        )
        assertEquals(
            "https://api.github.com/repos/Thuan20Vnx/Cuktech10Ultra/releases/latest",
            OtaUpdateManager.normalizeSourceUrl("https://github.com/Thuan20Vnx/Cuktech10Ultra.git")
        )
        assertEquals(
            "https://example.com/ota/update.json",
            OtaUpdateManager.normalizeSourceUrl("https://example.com/ota/update.json")
        )
    }

    @Test
    fun compareSemanticVersions_ordersVersionsCorrectly() {
        assertTrue(OtaUpdateManager.compareSemanticVersions("1.1.0", "1.0.0") > 0)
        assertTrue(OtaUpdateManager.compareSemanticVersions("1.10.0", "1.2.0") > 0)
        assertEquals(0, OtaUpdateManager.compareSemanticVersions("v1.0.0", "1.0.0"))
        assertTrue(OtaUpdateManager.compareSemanticVersions("1.0.0", "1.2.0") < 0)
    }

    @Test
    fun parseReleaseJson_prefersReleaseApkOverDebugApk() {
        val ghJson = """
            {
              "tag_name": "v1.1.0",
              "name": "Cuktech 10 Ultra v1.1.0",
              "body": "- Giao diện Liquid Glass & Dark Mode\n- Cập nhật OTA trực tiếp",
              "published_at": "2026-12-17T00:00:00Z",
              "assets": [
                {
                  "name": "CUKTECH-10U-debug.apk",
                  "size": 1500000,
                  "browser_download_url": "https://github.com/Thuan20Vnx/Cuktech10Ultra/releases/download/v1.1.0/CUKTECH-10U-debug.apk"
                },
                {
                  "name": "CUKTECH-10U-release.apk",
                  "size": 1700000,
                  "browser_download_url": "https://github.com/Thuan20Vnx/Cuktech10Ultra/releases/download/v1.1.0/CUKTECH-10U-release.apk"
                }
              ]
            }
        """.trimIndent()

        val info = OtaUpdateManager.parseReleaseJson(ghJson, currentVersionCode = 1L, currentVersionName = "1.0.0")
        assertTrue(info.isNewer)
        assertEquals("1.1.0", info.versionName)
        assertTrue(info.apkUrl.endsWith("CUKTECH-10U-release.apk"))
        assertEquals(1700000L, info.apkSizeBytes)

        val sameVer = OtaUpdateManager.parseReleaseJson(ghJson, currentVersionCode = 2L, currentVersionName = "1.1.0")
        assertFalse(sameVer.isNewer)
    }
}
