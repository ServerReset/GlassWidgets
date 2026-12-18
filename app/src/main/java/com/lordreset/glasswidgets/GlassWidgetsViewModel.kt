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
        viewModelScope.launch {
            repository.connectionUpdates().distinctUntilChanged().collect { connected ->
                if (connected) refresh(viewModelScope)
            }
        }
        viewModelScope.launch {
            repository.batteryUpdates().collect { battery ->
                status = status?.copy(
                    batteryLevel = battery.batteryLevel,
                    charging = battery.isCharging,
                    updatedAtEpochMs = System.currentTimeMillis(),
                )
            }
        }
        checkForUpdates() // silent auto-check: debounced, and only surfaces a newer release
    }

    /** Checks GitHub Releases; [force] bypasses the 24h debounce (a manual tap). */
    fun checkForUpdates(force: Boolean = false) {
        if (updateState is AppUpdateState.Checking || updateState is AppUpdateState.Downloading) return
        viewModelScope.launch {
            updateState = AppUpdateState.Checking
            updateState = when (val result = UpdateChecker.check(getApplication(), BuildConfig.VERSION_NAME, force)) {
                is UpdateChecker.Result.Available -> AppUpdateState.Available(result.release)
                UpdateChecker.Result.UpToDate -> AppUpdateState.UpToDate
                UpdateChecker.Result.Skipped -> AppUpdateState.Idle
                is UpdateChecker.Result.Failed -> AppUpdateState.Failed(result.message)
            }
        }
    }

    /** Downloads the available APK and hands it to the system installer. */
    fun downloadAndInstallUpdate() {
        val available = updateState as? AppUpdateState.Available ?: return
        viewModelScope.launch {
            updateState = AppUpdateState.Downloading(0)
            runCatching {
                UpdateChecker.downloadApk(getApplication(), available.release.apkUrl) { percent ->
                    updateState = AppUpdateState.Downloading(percent)
                }
            }.onSuccess { file ->
                updateState = AppUpdateState.Available(available.release)
                UpdateChecker.installApk(getApplication(), file)
            }.onFailure { error ->
                updateState = AppUpdateState.Failed(error.message ?: "Download failed")
            }
        }
    }

    /** "Later": snoozes update offers for a week. */
    fun snoozeUpdate() {
        UpdateChecker.snooze(getApplication(), 7L * 24 * 60 * 60 * 1000)
        updateState = AppUpdateState.Idle
    }

    fun refresh(scope: CoroutineScope) {
        if (refreshing) return
        scope.launch {
            refreshing = true
            status = repository.load()
            refreshing = false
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
            message = "Camera capture needs connected glasses on this phone"
            return
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.BAKLAVA) return
        scope.launch {
            message = "Capturing from the glasses…"
            camera.capture(lifecycleOwner)
                .onSuccess {
                    refresh(scope)
                    message = "Photo captured from the glasses"
                }
                .onFailure { message = it.message ?: "Capture failed" }
        }
    }

    /** Hands a prompt (or just the Gemini app) off to the Gemini app for intelligence. */
    fun askGemini(context: android.content.Context, prompt: String?) {
        if (!GeminiLauncher.ask(context, prompt)) {
            message = "Gemini isn't available on this phone"
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) = settingsStore.update(transform)

    fun clearMessage() {
        message = null
    }

}
