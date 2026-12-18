package com.lordreset.glasswidgets.data

import android.content.Context
import android.os.Build
import androidx.lifecycle.Lifecycle
import androidx.xr.projected.BatteryState
import androidx.xr.projected.ProjectedContext
import androidx.xr.projected.ProjectedDeviceController
import androidx.xr.projected.experimental.ExperimentalProjectedApi
import androidx.xr.runtime.XrDevice
import com.lordreset.glasswidgets.util.AppLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * The real companion data path: Android XR's projected service on the host
 * phone, which is how a phone app talks to the Intelligent Eyewear.
 *
 * Battery comes from [ProjectedDeviceController]'s [BatteryState] listener,
 * presence from [ProjectedContext.isProjectedDeviceConnected], availability
 * from the [XrDevice] lifecycle. Nothing here is simulated: if the glasses are
 * not connected, the result says so instead of showing made-up values.
 */
@OptIn(ExperimentalProjectedApi::class)
class ProjectedGlassesRepository(private val context: Context) {

    fun isSupported(): Boolean = runCatching { XrDevice.isProjectedServiceAvailable(context) }
        .onFailure { AppLog.e("Projected", "isProjectedServiceAvailable failed", it) }
        .getOrDefault(false)

    /**
     * Live battery updates from the glasses. Emits nothing when the projected
     * service is absent, so collecting it is a no-op on ordinary phones.
     */
    fun batteryUpdates(): Flow<BatteryState> = callbackFlow {
        if (!isSupported() || Build.VERSION.SDK_INT < Build.VERSION_CODES.BAKLAVA) {
            AppLog.d("Projected", "battery listener unavailable (supported=${isSupported()} sdk=${Build.VERSION.SDK_INT})")
            close()
            return@callbackFlow
        }
        val controller = runCatching {
            ProjectedDeviceController.create(ProjectedContext.createProjectedDeviceContext(context))
        }.onFailure { AppLog.e("Projected", "battery controller create failed", it) }.getOrNull()
        if (controller == null) {
            close()
            return@callbackFlow
        }
        val listener: (BatteryState) -> Unit = { trySend(it) }
        val added = runCatching { controller.addBatteryStateChangedListener(Dispatchers.Default, listener) }
            .onFailure { AppLog.e("Projected", "battery listener add failed", it) }
            .isSuccess
        if (!added) {
            runCatching { controller.close() }
            close()
            return@callbackFlow
        }
        AppLog.i("Projected", "battery listener registered")
        awaitClose {
            AppLog.d("Projected", "battery listener closed")
            runCatching { controller.removeBatteryStateChangedListener(listener) }
            runCatching { controller.close() }
        }
    }

    /** Live connection state from the projected service; a single false when unsupported. */
    fun connectionUpdates(): Flow<Boolean> =
        if (isSupported() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            ProjectedContext.isProjectedDeviceConnected(context, Dispatchers.Default)
        } else {
            AppLog.d("Projected", "connection updates unavailable; emitting false")
            flowOf(false)
        }

    suspend fun load(mediaLimit: Int = MEDIA_LIMIT): GlassesStatus {
        val start = System.currentTimeMillis()
        val media = withContext(Dispatchers.IO) {
            val repository = MediaRepository(context)
            val fromGlasses = repository.glassesMedia(mediaLimit)
            withoutGlassesImports(repository.recentMedia(mediaLimit), fromGlasses) to fromGlasses
        }
        val recent = media.first
        val fromGlasses = media.second
        AppLog.d("Media", "scan: glasses=$fromGlasses (${fromGlasses.size}) recent=$recent (${recent.size}) in ${System.currentTimeMillis() - start}ms")
        val now = System.currentTimeMillis()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE || !isSupported()) {
            AppLog.d("Projected", "no projected service on this phone; media-only status")
            return GlassesStatus(recentMedia = recent, glassesMedia = fromGlasses, updatedAtEpochMs = now)
        }

        return withContext(Dispatchers.Main.immediate) {
            val deviceName = runCatching { ProjectedContext.getProjectedDeviceName(context) }
                .onFailure { AppLog.e("Projected", "device name read failed", it) }
                .getOrNull()
            val connected = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
                withTimeoutOrNull(CONNECT_TIMEOUT_MS) {
                    ProjectedContext.isProjectedDeviceConnected(context, coroutineContext).first()
                } ?: false.also { AppLog.w("Projected", "connection state timed out after ${CONNECT_TIMEOUT_MS}ms") }
            } else {
                deviceName != null
            }
            AppLog.d("Projected", "device=${deviceName ?: "-"} connected=$connected")
            if (!connected) {
                return@withContext GlassesStatus(deviceName = deviceName, recentMedia = recent, glassesMedia = fromGlasses, updatedAtEpochMs = now)
            }

            var availability = GlassesAvailability.CONNECTED
            var battery: BatteryState? = null
            var audioNames: List<String> = emptyList()
            var capabilityNames: List<String> = emptyList()

            val projectedContext = runCatching { ProjectedContext.createProjectedDeviceContext(context) }
                .onFailure { AppLog.e("Projected", "projected context create failed", it) }
                .getOrNull()
            if (projectedContext != null) {
                runCatching {
                    val state = XrDevice.getCurrentDevice(projectedContext).getLifecycle().currentState
                    availability = when (state) {
                        Lifecycle.State.STARTED -> GlassesAvailability.IN_USE
                        Lifecycle.State.CREATED -> GlassesAvailability.CONNECTED
                        else -> GlassesAvailability.DISCONNECTED
                    }
                    AppLog.d("Projected", "lifecycle=$state availability=$availability")
                }.onFailure { AppLog.e("Projected", "lifecycle read failed", it) }

                runCatching {
                    val controller = ProjectedDeviceController.create(projectedContext)
                    try {
                        audioNames = controller.audioDevices
                            .mapNotNull { it.productName?.toString()?.takeIf(String::isNotBlank) }
                            .distinct()
                        capabilityNames = controller.capabilities
                            .map { it.toString().substringAfterLast('.').substringAfterLast('$') }
                            .distinct()
                        battery = readBattery(controller)
                        AppLog.d("Projected", "controller: audio=$audioNames caps=$capabilityNames battery=${battery?.batteryLevel}")
                    } finally {
                        controller.close()
                    }
                }.onFailure { AppLog.e("Projected", "controller read failed", it) }
            }

            GlassesStatus(
                connected = true,
                deviceName = deviceName,
                batteryLevel = battery?.batteryLevel,
                charging = battery?.isCharging,
                availability = availability,
                audioDeviceNames = audioNames,
                capabilityNames = capabilityNames,
                recentMedia = recent,
                glassesMedia = fromGlasses,
                updatedAtEpochMs = now,
            )
        }
    }

    /** First battery reading from the controller's listener; the listener unregisters with the scope. */
    private suspend fun readBattery(controller: ProjectedDeviceController): BatteryState? =
        withTimeoutOrNull(BATTERY_TIMEOUT_MS) {
            val scope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
            try {
                suspendCancellableCoroutine { continuation ->
                    controller.addBatteryStateChangedListener(scope.coroutineContext) { state ->
                        if (continuation.isActive) continuation.resume(state)
                    }
                }
            } finally {
                scope.cancel()
            }
        }.also { if (it == null) AppLog.w("Projected", "battery read timed out after ${BATTERY_TIMEOUT_MS}ms") }

    companion object {
        const val MEDIA_LIMIT = 30
        private const val CONNECT_TIMEOUT_MS = 1_500L
        private const val BATTERY_TIMEOUT_MS = 2_500L
    }
}
