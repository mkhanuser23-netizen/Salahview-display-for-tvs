package com.salahview.tv.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.salahview.core.settings.SalahSettings
import com.salahview.core.update.ReleaseInfo
import com.salahview.core.update.UpdateCheck
import com.salahview.tv.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data class UpToDate(val version: String) : UpdateState
    data class Available(val release: ReleaseInfo) : UpdateState
    data class Downloading(val release: ReleaseInfo, val percent: Int) : UpdateState
    /** Downloaded in the background; one press installs it. */
    data class Ready(val release: ReleaseInfo, val file: File) : UpdateState
    /** Android must allow SalahView to install apps first (one-time system setting). */
    data class NeedsPermission(val release: ReleaseInfo) : UpdateState
    data class Failed(val release: ReleaseInfo?) : UpdateState
}

/**
 * Sideload-only self-update: checks the GitHub "latest release" (at most every 12 h, only when
 * online), downloads SalahView.apk over HTTPS and hands it to Android's own installer, which
 * always asks the user to confirm. The APK is signed with the same key, so settings are kept.
 * Nothing is sent except a normal HTTPS request to GitHub.
 */
class UpdateManager(
    private val context: Context,
    settings: StateFlow<SalahSettings>,
    online: StateFlow<Boolean>,
    private val scope: CoroutineScope,
) {
    val supported: Boolean = BuildConfig.SELF_UPDATE && BuildConfig.UPDATE_REPO.isNotBlank()
    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()
    private var job: Job? = null

    init {
        if (supported) {
            scope.launch {
                combine(settings, online) { s, on -> s.updates.autoCheck && on }
                    .distinctUntilChanged()
                    .collectLatest { active ->
                        if (!active) return@collectLatest
                        delay(30_000) // let the display settle after boot
                        while (true) {
                            checkNow()
                            delay(12 * 60 * 60 * 1000L)
                        }
                    }
            }
        }
    }

    val installedVersion: String get() = UpdateCheck.normalize(BuildConfig.VERSION_NAME) ?: BuildConfig.VERSION_NAME

    fun checkNow() {
        if (!supported) return
        val busy = _state.value
        if (busy is UpdateState.Downloading || busy is UpdateState.Checking || busy is UpdateState.Ready) return
        job = scope.launch(Dispatchers.IO) {
            _state.value = UpdateState.Checking
            val release = try {
                UpdateCheck.parseLatest(get(UpdateCheck.latestReleaseUrl(BuildConfig.UPDATE_REPO)))
            } catch (_: Exception) {
                null
            }
            _state.value = when {
                release != null && UpdateCheck.isNewer(release.version, installedVersion) -> UpdateState.Available(release)
                release != null -> UpdateState.UpToDate(installedVersion)
                else -> UpdateState.Failed(null)
            }
            // Fetch it quietly now, so installing later is a single press.
            if (release != null && _state.value is UpdateState.Available) {
                _state.value = try {
                    UpdateState.Ready(release, download(release, quiet = true))
                } catch (_: Exception) {
                    UpdateState.Available(release)
                }
            }
        }
    }

    /** Downloads (if needed) and opens Android's installer. Safe to call repeatedly. */
    fun install() {
        val release = when (val s = _state.value) {
            is UpdateState.Available -> s.release
            is UpdateState.Ready -> s.release
            is UpdateState.NeedsPermission -> s.release
            is UpdateState.Failed -> s.release ?: return
            else -> return
        }
        if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
            _state.value = UpdateState.NeedsPermission(release)
            openInstallPermissionSettings()
            return
        }
        job = scope.launch(Dispatchers.IO) {
            try {
                val file = download(release)
                _state.value = UpdateState.Ready(release, file)
                launchInstaller(file)
            } catch (_: Exception) {
                _state.value = UpdateState.Failed(release)
            }
        }
    }

    private fun openInstallPermissionSettings() {
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            try { context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
        }
    }

    private fun download(release: ReleaseInfo, quiet: Boolean = false): File {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val target = File(dir, "SalahView-${release.version}.apk")
        if (target.isFile && target.length() == release.sizeBytes) return target // already fetched
        dir.listFiles()?.forEach { it.delete() }
        val tmp = File(dir, "download.tmp")
        var connection = open(release.apkUrl)
        // GitHub redirects release downloads to its CDN; follow HTTPS redirects only.
        var hops = 0
        while (connection.responseCode in 300..399 && hops++ < 5) {
            val next = connection.getHeaderField("Location") ?: throw IOException("redirect without location")
            connection.disconnect()
            if (!next.startsWith("https://")) throw IOException("insecure redirect")
            connection = open(next)
        }
        if (connection.responseCode != 200) throw IOException("HTTP ${connection.responseCode}")
        connection.inputStream.use { input ->
            tmp.outputStream().use { out ->
                val buf = ByteArray(64 * 1024)
                var total = 0L
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    total += n
                    if (total > release.sizeBytes + 1024) throw IOException("larger than announced")
                    if (!quiet) _state.value = UpdateState.Downloading(release, ((total * 100) / release.sizeBytes).toInt().coerceIn(0, 100))
                }
                if (total != release.sizeBytes) throw IOException("incomplete download")
            }
        }
        connection.disconnect()
        if (!tmp.renameTo(target)) throw IOException("could not store update")
        return target
    }

    private fun launchInstaller(file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", file)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    private fun open(url: String): HttpURLConnection {
        val u = URL(url)
        if (u.protocol != "https") throw IOException("HTTPS required")
        return (u.openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = false
            setRequestProperty("User-Agent", "SalahView-TV")
            setRequestProperty("Accept", "application/vnd.github+json, application/octet-stream")
        }
    }

    private fun get(url: String): String {
        val c = open(url)
        try {
            if (c.responseCode != 200) throw IOException("HTTP ${c.responseCode}")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }
}
