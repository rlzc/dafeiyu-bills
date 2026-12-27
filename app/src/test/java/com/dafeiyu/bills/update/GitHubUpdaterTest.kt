package com.dafeiyu.bills.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubUpdaterTest {

    @Test
    fun versionComparisonHandlesPrefixesAndNumericSegments() {
        assertTrue(GitHubUpdater.compareVersionNames("0.5.1", "0.5.0") > 0)
        assertTrue(GitHubUpdater.compareVersionNames("v0.10.0", "0.9.9") > 0)
        assertEquals(0, GitHubUpdater.compareVersionNames("v0.5.0", "0.5.0"))
        assertFalse(GitHubUpdater.compareVersionNames("0.5.0", "0.5.1") > 0)
    }

    @Test
    fun sha256NormalizesGithubDigestPrefix() {
        val hex = "AB".repeat(32)
        assertEquals("ab".repeat(32), GitHubUpdater.normalizeSha256("SHA256:$hex"))
        assertEquals(null, GitHubUpdater.normalizeSha256(""))
    }

    @Test(expected = IllegalStateException::class)
    fun sha256RejectsMalformedDigest() {
        GitHubUpdater.normalizeSha256("sha256:1234")
    }

    @Test
    fun releaseNotesAreCleanedForInAppDisplay() {
        val raw = """
            # v0.5.1
            ## 更新内容
            - 优先读取 **latest.json**
            * 增加 `SHA-256` 校验
        """.trimIndent()
        assertEquals("更新内容\n• 优先读取 latest.json\n• 增加 SHA-256 校验", GitHubUpdater.cleanReleaseNotes(raw, "0.5.1"))
    }

    @Test
    fun releaseNewerCheckUsesVersionName() {
        val release = UpdateRelease(
            tagName = "v0.5.1",
            versionName = "0.5.1",
            title = "v0.5.1",
            notes = "",
            publishedAtLabel = "2026-12-27",
            htmlUrl = "",
            assetName = null,
            assetUrl = null,
            assetSize = 0,
        )
        assertTrue(release.isNewerThan("0.5.0"))
        assertFalse(release.isNewerThan("0.5.1"))
        assertFalse(release.isNewerThan("0.6.0"))
    }
}
