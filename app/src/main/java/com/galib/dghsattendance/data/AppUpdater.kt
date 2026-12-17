package com.galib.dghsattendance.data

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

class UpdateException(message: String) : Exception(message)

/**
 * Checks GitHub for a newer stable release, downloads its APK and hands it to the system installer.
 *
 * Used by the manual check (top bar button), the weekly background check and the pending-update
 * prompt on launch. The GitHub request uses its own client without cookies, so the attendance
 * session cookie is never sent to GitHub.
 */
class AppUpdater(
    private val context: Context,
    private val http: OkHttpClient = defaultClient()
) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    /** The installed version, read from the package rather than a constant in the code. */
    fun installedVersion(): String {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= 33) {
            pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, 0)
        }
        return info.versionName.orEmpty()
    }

    /** Manual check: ignores a skipped version, so an explicit request always gets an answer. */
    suspend fun checkManually(now: Long = System.currentTimeMillis()): UpdateCheck =
        checkAndRecord(now)

    /**
     * Weekly background check. Does nothing if a check already ran in the last week.
     * Returns false when the check failed, so WorkManager retries later.
     */
    suspend fun runScheduledCheck(now: Long = System.currentTimeMillis()): Boolean {
        if (now - prefs.getLong(KEY_LAST_CHECK, 0L) < WEEK_MILLIS) return true
        return checkAndRecord(now) !is UpdateCheck.Failed
    }

    /** An update found earlier that is still newer than the installed version and not skipped. */
    fun pendingUpdate(): ReleaseInfo? {
        val pending = prefs.getString(KEY_PENDING, null)?.let {
            runCatching { json.decodeFromString<ReleaseInfo>(it) }.getOrNull()
        } ?: return null
        val installed = installedVersion()
        if (!UpdatePolicy.isNewer(pending.version, installed) || skippedVersion() == pending.version) {
            prefs.edit { remove(KEY_PENDING) }
            return null
        }
        return pending
    }

    fun skip(version: String) {
        prefs.edit {
            putString(KEY_SKIPPED, version)
            remove(KEY_PENDING)
        }
    }

    fun canInstallPackages(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()

    /** Settings page where the user allows this app to install APKs (Android 8 and later). */
    // Only called on Android 8 and later: canInstallPackages() is true on older versions, so the caller never gets here.
    @SuppressLint("InlinedApi")
    fun unknownSourcesSettingsIntent(): Intent =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.fromParts("package", context.packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /** Opens the system installer for a downloaded APK. */
    fun installIntent(apk: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        return Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    /**
     * Downloads the APK into the app's cache, reporting progress from 0 to 1. A partial file is
     * deleted if the download fails or the calling coroutine is cancelled.
     */
    suspend fun download(release: ReleaseInfo, onProgress: (Float) -> Unit): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, UPDATE_DIR).apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, "DGHSAttendance-${release.version}.apk")
        val request = Request.Builder()
            .url(release.downloadUrl)
            .header("User-Agent", USER_AGENT)
            .build()
        try {
            http.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw UpdateException("Download failed (HTTP ${response.code}).")
                val body = response.body
                val total = body.contentLength().takeIf { it > 0 } ?: release.sizeBytes
                body.byteStream().use { input ->
                    file.outputStream().use { output ->
                        val buffer = ByteArray(8192)
                        var read = 0L
                        while (true) {
                            ensureActive()
                            val n = input.read(buffer)
                            if (n == -1) break
                            output.write(buffer, 0, n)
                            read += n
                            if (total > 0) onProgress((read.toFloat() / total).coerceIn(0f, 1f))
                        }
                    }
                }
            }
            file
        } catch (e: Exception) {
            file.delete()
            throw e
        }
    }

    private suspend fun checkAndRecord(now: Long): UpdateCheck {
        val check = withContext(Dispatchers.IO) { requestLatest() }
        when (check) {
            is UpdateCheck.Failed -> Unit
            is UpdateCheck.UpToDate -> prefs.edit {
                putLong(KEY_LAST_CHECK, now)
                remove(KEY_PENDING)
            }
            is UpdateCheck.Available -> prefs.edit {
                putLong(KEY_LAST_CHECK, now)
                putString(KEY_PENDING, json.encodeToString(ReleaseInfo.serializer(), check.release))
            }
        }
        return check
    }

    /** Blocking network call. Always returns a result instead of throwing. */
    private fun requestLatest(): UpdateCheck {
        val request = Request.Builder()
            .url(LATEST_RELEASE_URL)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", USER_AGENT)
            .build()
        return try {
            http.newCall(request).execute().use { response ->
                when {
                    response.code == 404 -> UpdateCheck.Failed("No release has been published yet.")
                    response.code == 403 || response.code == 429 ->
                        UpdateCheck.Failed("GitHub is limiting requests. Try again later.")
                    !response.isSuccessful -> UpdateCheck.Failed("Update check failed (HTTP ${response.code}).")
                    else -> evaluate(json.decodeFromString<GitHubRelease>(response.body.string()))
                }
            }
        } catch (e: IOException) {
            UpdateCheck.Failed("No internet connection. Check your network and try again.")
        } catch (e: SerializationException) {
            UpdateCheck.Failed("Unexpected reply from GitHub.")
        } catch (e: IllegalArgumentException) {
            UpdateCheck.Failed("Unexpected reply from GitHub.")
        }
    }

    private fun evaluate(release: GitHubRelease): UpdateCheck {
        // /releases/latest already skips drafts and pre-releases; this keeps the rule explicit.
        if (release.draft || release.prerelease) return UpdateCheck.UpToDate
        val version = UpdatePolicy.versionOf(release.tag_name)
        if (!UpdatePolicy.isNewer(version, installedVersion())) return UpdateCheck.UpToDate
        val apk = UpdatePolicy.pickApk(release.assets)
            ?: return UpdateCheck.Failed("The latest release has no APK attached.")
        return UpdateCheck.Available(
            ReleaseInfo(
                version = version,
                title = release.name?.takeIf { it.isNotBlank() } ?: "Version $version",
                changelog = release.body?.takeIf { it.isNotBlank() } ?: "",
                downloadUrl = apk.browser_download_url,
                sizeBytes = apk.size
            )
        )
    }

    private fun skippedVersion(): String? = prefs.getString(KEY_SKIPPED, null)

    companion object {
        private const val PREFS = "update_prefs"
        private const val KEY_LAST_CHECK = "last_update_check"
        private const val KEY_SKIPPED = "skipped_update_version"
        private const val KEY_PENDING = "pending_update"
        private const val UPDATE_DIR = "updates"
        private const val WEEK_MILLIS = 7L * 24 * 60 * 60 * 1000

        const val REPO = "galib45/DGHSAttendance"
        private const val LATEST_RELEASE_URL = "https://api.github.com/repos/$REPO/releases/latest"
        private const val USER_AGENT = "DGHSAttendance-Android"

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }
}
