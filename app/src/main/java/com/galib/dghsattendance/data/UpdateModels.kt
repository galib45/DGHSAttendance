package com.galib.dghsattendance.data

import kotlinx.serialization.Serializable

/** The parts of GitHub's "latest release" reply that the app reads. */
@Serializable
data class GitHubRelease(
    val tag_name: String,
    // GitHub sends null for a release without a title, so this must be nullable.
    val name: String? = null,
    val body: String? = null,
    val prerelease: Boolean = false,
    val draft: Boolean = false,
    val assets: List<GitHubAsset> = emptyList()
)

@Serializable
data class GitHubAsset(
    val name: String,
    val browser_download_url: String,
    val size: Long = 0
)

/** A release the app can install. Stored as JSON while an update is pending. */
@Serializable
data class ReleaseInfo(
    val version: String,
    val title: String,
    val changelog: String,
    val downloadUrl: String,
    val sizeBytes: Long
)

sealed interface UpdateCheck {
    /** A stable release newer than the installed version, with an APK attached. */
    data class Available(val release: ReleaseInfo) : UpdateCheck
    data object UpToDate : UpdateCheck
    data class Failed(val message: String) : UpdateCheck
}

/** Pure rules for versions and release assets. No Android types, so they are unit-tested. */
object UpdatePolicy {
    private val VERSION_PREFIX = Regex("""^[vV]?(\d+(?:\.\d+)*)""")

    /**
     * Numeric parts of a version such as "v1.7.0" or "1.7.0-hotfix" ("-hotfix" is ignored).
     * Returns null when there are no digits to compare.
     */
    fun parseVersion(raw: String): List<Int>? {
        val digits = VERSION_PREFIX.find(raw.trim())?.groupValues?.get(1) ?: return null
        val parts = digits.split('.').map { it.toIntOrNull() ?: return null }
        return parts
    }

    /** True only when [candidate] is a readable version and is strictly greater than [installed]. */
    fun isNewer(candidate: String, installed: String): Boolean {
        val a = parseVersion(candidate) ?: return false
        val b = parseVersion(installed) ?: return false
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    /** The installable APK of a release. Debug builds are never offered. */
    fun pickApk(assets: List<GitHubAsset>): GitHubAsset? =
        assets.firstOrNull {
            it.name.endsWith(".apk", ignoreCase = true) && !it.name.contains("debug", ignoreCase = true)
        }

    /** Version string shown to the user: the tag without its leading "v". */
    fun versionOf(tag: String): String = tag.trim().removePrefix("v").removePrefix("V")
}
