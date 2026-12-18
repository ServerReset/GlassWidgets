package com.lordreset.glasswidgets.data

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.FileProvider
import androidx.core.content.edit
import com.lordreset.glasswidgets.util.AppLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * GitHub-Releases update checker, modeled on BLOO's update system
 * (ServerReset/Bloo `update/`, via FNB Studio's canonical copy): gate with
 * debounce + snooze, stamp the check time even on failure so a rate-limited
 * call never hot-loops, only fully-uploaded release assets count, and a
 * Play-installed copy never self-updates. Sideload apps compare semver tags
 * (`vX.Y.Z`) against BuildConfig.VERSION_NAME.
 */
object UpdateChecker {
    const val REPO = "ServerReset/GlassWidgets"
    const val RELEASES_URL = "https://github.com/$REPO/releases"
    /** GlassWidgets release assets are named GlassWidgets-<version>.apk. */
    const val APK_ASSET_SUFFIX = ".apk"
    const val MIN_INTERVAL_MS = 24L * 60 * 60 * 1000

    data class RemoteRelease(
        val tag: String,
        val name: String,
        val body: String,
        val apkUrl: String,
        val apkSizeBytes: Long,
    )

    sealed interface Result {
        data class Available(val release: RemoteRelease) : Result
        data object UpToDate : Result
        /** No network call was made (debounce/snooze) - says nothing about updates. */
        data object Skipped : Result
        data class Failed(val message: String) : Result
    }

    /** Pure gate: skip when debouncing or snoozed, unless forced. Unit-tested. */
    fun shouldSkip(nowMs: Long, lastCheckedAtMs: Long, snoozeUntilMs: Long, force: Boolean): Boolean {
        if (force) return false
        if (nowMs < snoozeUntilMs) return true
        return lastCheckedAtMs > 0 && nowMs - lastCheckedAtMs < MIN_INTERVAL_MS
    }

    /** Semver-ish compare of `vX.Y.Z` tags against a versionName. Unit-tested. */
    fun isNewer(remoteTag: String, currentVersion: String): Boolean {
        fun parts(v: String): List<Int> =
            v.trim().removePrefix("v").split('-', '+').first()
                .split('.').map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val r = parts(remoteTag)
        val c = parts(currentVersion)
        val n = maxOf(r.size, c.size)
        for (i in 0 until n) {
            val rv = r.getOrElse(i) { 0 }
            val cv = c.getOrElse(i) { 0 }
            if (rv != cv) return rv > cv
        }
        return false
    }

    fun fromPlayStore(context: Context): Boolean = runCatching {
        val pm = context.packageManager
        val installer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            pm.getInstallSourceInfo(context.packageName).installingPackageName
        } else {
            @Suppress("DEPRECATION")
            pm.getInstallerPackageName(context.packageName)
        }
        installer == "com.android.vending"
    }.getOrDefault(false)

    private fun prefs(context: Context) =
        context.getSharedPreferences("update_check", Context.MODE_PRIVATE)

    fun lastCheckedAt(context: Context): Long = prefs(context).getLong("last_checked_at", 0L)
    fun snoozeUntil(context: Context): Long = prefs(context).getLong("snooze_until", 0L)
    fun stampChecked(context: Context, nowMs: Long = System.currentTimeMillis()) {
        prefs(context).edit { putLong("last_checked_at", nowMs) }
    }
    fun snooze(context: Context, durationMs: Long) {
        prefs(context).edit { putLong("snooze_until", System.currentTimeMillis() + durationMs) }
    }

    suspend fun check(context: Context, currentVersion: String, force: Boolean = false): Result =
        withContext(Dispatchers.IO) {
            if (fromPlayStore(context)) {
                AppLog.d("Update", "skip: installed from Play")
                return@withContext Result.UpToDate
            }
            val now = System.currentTimeMillis()
            if (shouldSkip(now, lastCheckedAt(context), snoozeUntil(context), force)) {
                AppLog.d("Update", "skip: debounce/snooze (force=$force)")
                return@withContext Result.Skipped
            }
            val release = fetchLatest()
            stampChecked(context, now) // even on failure: never hot-loop a rate-limited API
            when {
                release == null -> Result.Failed("Couldn't reach GitHub. Rate limited or offline.")
                isNewer(release.tag, currentVersion) -> Result.Available(release)
                else -> Result.UpToDate
            }
        }

    private fun fetchLatest(): RemoteRelease? = runCatching {
        val conn = (URL("https://api.github.com/repos/$REPO/releases/latest").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "GlassWidgets-UpdateChecker")
            connectTimeout = 10_000
            readTimeout = 15_000
        }
        try {
            val code = conn.responseCode
            AppLog.d("Update", "GET $REPO releases/latest -> HTTP $code")
            if (code != 200) return@runCatching null
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val assets = json.optJSONArray("assets") ?: return@runCatching null
            var apk: JSONObject? = null
            for (i in 0 until assets.length()) {
                val a = assets.optJSONObject(i) ?: continue
                val ready = a.optString("state") == "uploaded" && a.optLong("size") > 0 &&
                    a.optString("browser_download_url").isNotBlank()
                if (ready && a.optString("name").endsWith(APK_ASSET_SUFFIX)) {
                    apk = a
                    break
                }
            }
            val asset = apk ?: run {
                AppLog.w("Update", "no ready $APK_ASSET_SUFFIX asset on ${json.optString("tag_name")}")
                return@runCatching null
            }
            RemoteRelease(
                tag = json.optString("tag_name"),
                name = json.optString("name").ifBlank { json.optString("tag_name") },
                body = json.optString("body"),
                apkUrl = asset.optString("browser_download_url"),
                apkSizeBytes = asset.optLong("size"),
            )
        } finally {
            conn.disconnect()
        }
    }.onFailure { AppLog.e("Update", "fetchLatest failed", it) }.getOrNull()

    /** Downloads [url] into cacheDir/updates, reporting 0..100 percent. Returns the file. */
    suspend fun downloadApk(
        context: Context,
        url: String,
        onProgress: (Int) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val out = File(dir, "GlassWidgets-update.apk")
        out.delete()
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 60_000
        }
        try {
            val code = conn.responseCode
            AppLog.d("Update", "download HTTP $code · length=${conn.contentLengthLong}")
            check(code in 200..299) { "Download failed ($code)" }
            val total = conn.contentLengthLong.coerceAtLeast(1L)
            conn.inputStream.use { input ->
                out.outputStream().use { output ->
                    val buf = ByteArray(64 * 1024)
                    var done = 0L
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        output.write(buf, 0, n)
                        done += n
                        onProgress(((done * 100) / total).toInt().coerceIn(0, 100))
                    }
                }
            }
        } finally {
            conn.disconnect()
        }
        AppLog.d("Update", "download finished: ${out.length()} bytes")
        out
    }

    fun installApk(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        AppLog.i("Update", "handing $uri to the system installer")
        context.startActivity(intent)
    }

    /** True when this copy may offer a self-install update (sideload build, not Play-installed). */
    fun canSelfUpdate(context: Context): Boolean = !fromPlayStore(context)
}

/** UI-facing update state (Settings card). */
sealed interface AppUpdateState {
    data object Idle : AppUpdateState
    data object Checking : AppUpdateState
    data object UpToDate : AppUpdateState
    data class Available(val release: UpdateChecker.RemoteRelease) : AppUpdateState
    data class Downloading(val percent: Int) : AppUpdateState
    data class Failed(val message: String) : AppUpdateState
}

/** One-line status for the Settings row. Pure. */
fun updateStatusLabel(state: AppUpdateState): String = when (state) {
    AppUpdateState.Idle -> "Check now"
    AppUpdateState.Checking -> "Checking…"
    AppUpdateState.UpToDate -> "Up to date"
    is AppUpdateState.Available -> "${state.release.tag} available"
    is AppUpdateState.Downloading -> "Downloading ${state.percent}%"
    is AppUpdateState.Failed -> "Check failed"
}
