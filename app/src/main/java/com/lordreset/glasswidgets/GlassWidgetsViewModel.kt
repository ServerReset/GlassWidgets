package com.lordreset.glasswidgets

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LifecycleOwner
import com.lordreset.glasswidgets.data.AppSettings
import com.lordreset.glasswidgets.data.AppUpdateState
import com.lordreset.glasswidgets.data.COMPANION_PACKAGES
import com.lordreset.glasswidgets.data.GlassesStatus
import com.lordreset.glasswidgets.data.UpdateChecker
import com.lordreset.glasswidgets.data.installedCompanion
import com.lordreset.glasswidgets.data.ProjectedGlassesRepository
import com.lordreset.glasswidgets.data.SettingsStore
import com.lordreset.glasswidgets.camera.GlassesCamera
import com.lordreset.glasswidgets.gemini.GeminiLauncher
import com.lordreset.glasswidgets.widget.GlassesStatusWidget
import com.lordreset.glasswidgets.util.AppLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/** Owns the live glasses status and the app settings. */
class GlassWidgetsViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsStore = SettingsStore(application)
    val settings: StateFlow<AppSettings> = settingsStore.settings
    private val repository = ProjectedGlassesRepository(application)

    var status by mutableStateOf<GlassesStatus?>(null)
        private set
    var refreshing by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
        private set
    var updateState by mutableStateOf<AppUpdateState>(AppUpdateState.Idle)
        private set

    /** True when this phone carries Android XR's projected service (the glasses bridge). */
    val projectedServiceAvailable: Boolean get() = repository.isSupported()

    init {
        AppLog.attach(application)
        AppLog.i("App", "GlassWidgets ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) started · sdk=${Build.VERSION.SDK_INT} · projectedService=${repository.isSupported()}")
        viewModelScope.launch {
            repository.connectionUpdates().distinctUntilChanged().collect { connected ->
                AppLog.i("Glasses", "connection update: connected=$connected")
                if (connected) refresh(viewModelScope)
            }
        }
        viewModelScope.launch {
            repository.batteryUpdates().collect { battery ->
                AppLog.d("Glasses", "battery update: ${battery.batteryLevel}% charging=${battery.isCharging}")
                status = status?.copy(
                    batteryLevel = battery.batteryLevel,
                    charging = battery.isCharging,
                    updatedAtEpochMs = System.currentTimeMillis(),
                )
            }
        }
        checkForUpdates() // silent auto-check: debounced, and only surfaces a newer release
    }

    /** One-line digest of a glasses snapshot for the log. */
    private fun statusSummary(s: GlassesStatus?): String = if (s == null) {
        "none"
    } else {
        "availability=${s.availability} device=${s.deviceName ?: "-"} battery=${s.batteryLevel ?: "-"} " +
            "charging=${s.charging} audio=${s.audioDeviceNames.size} caps=${s.capabilityNames.size} " +
            "media=${s.glassesMedia.size}/${s.recentMedia.size}"
    }

    /** Checks GitHub Releases; [force] bypasses the 24h debounce (a manual tap). */
    fun checkForUpdates(force: Boolean = false) {
        if (updateState is AppUpdateState.Checking || updateState is AppUpdateState.Downloading) {
            AppLog.d("Update", "check skipped: already ${updateState::class.simpleName}")
            return
        }
        viewModelScope.launch {
            updateState = AppUpdateState.Checking
            val start = System.currentTimeMillis()
            AppLog.i("Update", "checking GitHub releases (force=$force, current=${BuildConfig.VERSION_NAME})")
            updateState = when (val result = UpdateChecker.check(getApplication(), BuildConfig.VERSION_NAME, force)) {
                is UpdateChecker.Result.Available -> AppUpdateState.Available(result.release).also {
                    AppLog.i("Update", "update available: ${result.release.tag} (${result.release.apkSizeBytes} bytes) after ${System.currentTimeMillis() - start}ms")
                }
                UpdateChecker.Result.UpToDate -> AppUpdateState.UpToDate.also {
                    AppLog.i("Update", "up to date after ${System.currentTimeMillis() - start}ms")
                }
                UpdateChecker.Result.Skipped -> AppUpdateState.Idle.also {
                    AppLog.d("Update", "check skipped by debounce/snooze")
                }
                is UpdateChecker.Result.Failed -> AppUpdateState.Failed(result.message).also {
                    AppLog.w("Update", "check failed: ${result.message} after ${System.currentTimeMillis() - start}ms")
                }
            }
        }
    }

    /** Downloads the available APK and hands it to the system installer. */
    fun downloadAndInstallUpdate() {
        val available = updateState as? AppUpdateState.Available ?: run {
            AppLog.w("Update", "download requested without an available release")
            return
        }
        viewModelScope.launch {
            updateState = AppUpdateState.Downloading(0)
            AppLog.i("Update", "downloading ${available.release.tag} from ${available.release.apkUrl}")
            var lastMilestone = -10
            runCatching {
                UpdateChecker.downloadApk(getApplication(), available.release.apkUrl) { percent ->
                    updateState = AppUpdateState.Downloading(percent)
                    if (percent / 10 > lastMilestone / 10) {
                        lastMilestone = percent
                        AppLog.d("Update", "download $percent%")
                    }
                }
            }.onSuccess { file ->
                AppLog.i("Update", "downloaded ${file.length()} bytes to ${file.name}; launching installer")
                updateState = AppUpdateState.Available(available.release)
                UpdateChecker.installApk(getApplication(), file)
            }.onFailure { error ->
                AppLog.e("Update", "download/install failed", error)
                updateState = AppUpdateState.Failed(error.message ?: "Download failed")
            }
        }
    }

    /** "Later": snoozes update offers for a week. */
    fun snoozeUpdate() {
        AppLog.i("Update", "snoozed for 7 days")
        UpdateChecker.snooze(getApplication(), 7L * 24 * 60 * 60 * 1000)
        updateState = AppUpdateState.Idle
    }

    fun refresh(scope: CoroutineScope) {
        if (refreshing) {
            AppLog.v("Status", "refresh skipped: already refreshing")
            return
        }
        scope.launch {
            refreshing = true
            val start = System.currentTimeMillis()
            AppLog.d("Status", "refresh start")
            status = repository.load()
            refreshing = false
            AppLog.d("Status", "refresh done in ${System.currentTimeMillis() - start}ms · ${statusSummary(status)}")
        }
    }

    /** True when the launcher accepted the pin request for the status widget. */
    fun requestStatusWidget(): Boolean {
        val app = getApplication<Application>()
        val manager = AppWidgetManager.getInstance(app)
        if (!manager.isRequestPinAppWidgetSupported) {
            message = "This launcher doesn't support pinning widgets; add it from the widget picker"
            return false
        }
        return manager.requestPinAppWidget(ComponentName(app, GlassesStatusWidget::class.java), null, null)
    }

    fun companionPackage(): String? {
        val pm = getApplication<Application>().packageManager
        val installed = COMPANION_PACKAGES.filter { pkg ->
            runCatching { pm.getPackageInfo(pkg, 0) }.isSuccess
        }.toSet()
        return installedCompanion(installed)
    }

    /**
     * Opens the real glasses companion app, where the eyewear settings live.
     * Google's companion ships on Pixel, Samsung's "Glasses" app on Galaxy.
     */
    fun openGlassesApp(context: Context): Boolean {
        val pm = context.packageManager
        val companion = COMPANION_PACKAGES.firstOrNull { pkg ->
            runCatching { pm.getPackageInfo(pkg, 0) }.isSuccess
        }
        if (companion == null) {
            message = "The glasses companion app isn't available on this phone"
            return false
        }
        return runCatching {
            context.startActivity(
                Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_LAUNCHER)
                    .setPackage(companion),
            )
            true
        }.getOrElse {
            message = "The glasses companion app isn't available on this phone"
            false
        }
    }

    /** Captures one photo from the glasses camera into DCIM/Glasses. */
    fun captureFromGlasses(scope: CoroutineScope, lifecycleOwner: LifecycleOwner) {
        val camera = GlassesCamera(getApplication())
        if (!camera.isSupportedDevice()) {
            AppLog.w("Camera", "capture requested but no connected glasses")
            message = "Camera capture needs connected glasses on this phone"
            return
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.BAKLAVA) {
            AppLog.w("Camera", "capture needs Android 16+ (sdk=${Build.VERSION.SDK_INT})")
            return
        }
        scope.launch {
            AppLog.i("Camera", "capture from glasses started")
            message = "Capturing from the glasses…"
            camera.capture(lifecycleOwner)
                .onSuccess {
                    AppLog.i("Camera", "capture succeeded")
                    refresh(scope)
                    message = "Photo captured from the glasses"
                }
                .onFailure {
                    AppLog.e("Camera", "capture failed", it)
                    message = it.message ?: "Capture failed"
                }
        }
    }

    /** Hands a prompt (or just the Gemini app) off to the Gemini app for intelligence. */
    fun askGemini(context: android.content.Context, prompt: String?) {
        AppLog.i("Gemini", "handoff${if (prompt.isNullOrBlank()) "" else " with prompt (${prompt.length} chars)"}")
        if (!GeminiLauncher.ask(context, prompt)) {
            AppLog.w("Gemini", "Gemini app not available")
            message = "Gemini isn't available on this phone"
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val before = settings.value
        settingsStore.update(transform)
        val after = settings.value
        if (before != after) AppLog.i("Settings", "changed: ${before.diff(after)}")
    }

    private fun AppSettings.diff(other: AppSettings): String {
        val changes = buildList {
            if (themeMode != other.themeMode) add("themeMode=$themeMode->${other.themeMode}")
            if (dynamicColor != other.dynamicColor) add("dynamicColor=$dynamicColor->${other.dynamicColor}")
            if (font != other.font) add("font=$font->${other.font}")
            if (frame != other.frame) add("frame=$frame->${other.frame}")
            if (mediaSort != other.mediaSort) add("mediaSort=$mediaSort->${other.mediaSort}")
        }
        return changes.joinToString(", ").ifEmpty { "no tracked field" }
    }

    fun clearMessage() {
        message = null
    }

}
