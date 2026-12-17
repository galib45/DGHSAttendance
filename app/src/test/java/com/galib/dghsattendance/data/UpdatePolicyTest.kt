package com.galib.dghsattendance.data

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatePolicyTest {

    @Test
    fun parseVersion_acceptsTagsWithAndWithoutVPrefix() {
        assertEquals(listOf(1, 7, 0), UpdatePolicy.parseVersion("v1.7.0"))
        assertEquals(listOf(1, 7, 0), UpdatePolicy.parseVersion("V1.7.0"))
        assertEquals(listOf(1, 7, 0), UpdatePolicy.parseVersion("1.7.0"))
    }

    @Test
    fun parseVersion_ignoresSuffixesInsteadOfCrashing() {
        assertEquals(listOf(1, 7, 0), UpdatePolicy.parseVersion("v1.7.0-hotfix"))
        assertEquals(listOf(2), UpdatePolicy.parseVersion("2"))
    }

    @Test
    fun parseVersion_returnsNullWhenThereIsNoNumber() {
        assertNull(UpdatePolicy.parseVersion("latest"))
        assertNull(UpdatePolicy.parseVersion(""))
    }

    @Test
    fun isNewer_comparesNumericallyNotAsText() {
        assertTrue(UpdatePolicy.isNewer("1.10.0", "1.9.9"))
        assertFalse(UpdatePolicy.isNewer("1.9.0", "1.10.0"))
    }

    @Test
    fun isNewer_treatsMissingPartsAsZero() {
        assertTrue(UpdatePolicy.isNewer("1.7", "1.6.9"))
        assertFalse(UpdatePolicy.isNewer("1.6", "1.6.0"))
        assertFalse(UpdatePolicy.isNewer("1.6.0", "1.6"))
    }

    @Test
    fun isNewer_isFalseForTheSameOrOlderVersion() {
        assertFalse(UpdatePolicy.isNewer("1.6.1", "1.6.1"))
        assertFalse(UpdatePolicy.isNewer("1.6.0", "1.6.1"))
    }

    @Test
    fun isNewer_isFalseWhenEitherSideCannotBeRead() {
        assertFalse(UpdatePolicy.isNewer("latest", "1.6.1"))
        assertFalse(UpdatePolicy.isNewer("1.7.0", ""))
    }

    @Test
    fun pickApk_skipsDebugBuildsAndNonApkFiles() {
        val assets = listOf(
            GitHubAsset("notes.txt", "https://x/notes.txt", 1),
            GitHubAsset("DGHS-Attendance-debug.apk", "https://x/debug.apk", 2),
            GitHubAsset("DGHS-Attendance-1.7.0.APK", "https://x/release.apk", 3),
        )
        assertEquals("https://x/release.apk", UpdatePolicy.pickApk(assets)?.browser_download_url)
    }

    @Test
    fun pickApk_isNullWhenNoApkIsAttached() {
        assertNull(UpdatePolicy.pickApk(listOf(GitHubAsset("source.zip", "https://x/s.zip", 1))))
    }

    @Test
    fun versionOf_stripsTheLeadingV() {
        assertEquals("1.7.0", UpdatePolicy.versionOf("v1.7.0"))
        assertEquals("1.7.0", UpdatePolicy.versionOf(" 1.7.0 "))
    }

    @Test
    fun releaseJson_withNullNameAndExtraFields_decodes() {
        // GitHub sends "name": null for untitled releases and many fields the app doesn't use.
        val body = """
            {
              "tag_name": "v1.7.0",
              "name": null,
              "body": null,
              "draft": false,
              "prerelease": false,
              "html_url": "https://github.com/galib45/DGHSAttendance/releases/tag/v1.7.0",
              "assets": [
                {"name": "app.apk", "browser_download_url": "https://x/app.apk", "size": 1234, "id": 9}
              ]
            }
        """.trimIndent()
        val release = Json { ignoreUnknownKeys = true }.decodeFromString<GitHubRelease>(body)
        assertNull(release.name)
        assertEquals("v1.7.0", release.tag_name)
        assertEquals(1234L, release.assets.single().size)
    }
}
