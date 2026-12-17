package com.lordreset.glasswidgets.data

import android.content.Context
import android.os.Build
import android.util.Log
import androidx.lifecycle.Lifecycle
import androidx.xr.projected.BatteryState
import androidx.xr.projected.ProjectedContext
import androidx.xr.projected.ProjectedDeviceController
import androidx.xr.projected.experimental.ExperimentalProjectedApi
import androidx.xr.runtime.XrDevice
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

    fun isSupported(): Boolean = runCatching { XrDevice.isProjectedServiceAvailable(context) }.getOrDefault(false)

    /**
     * Live battery updates from the glasses. Emits nothing when the projected
     * service is absent, so collecting it is a no-op on ordinary phones.
     */
    fun batteryUpdates(): Flow<BatteryState> = callbackFlow {
        if (!isSupported() || Build.VERSION.SDK_INT < Build.VERSION_CODES.BAKLAVA) {
            close()
            return@callbackFlow
        }
        val controller = runCatching {
            ProjectedDeviceController.create(ProjectedContext.createProjectedDeviceContext(context))
        }.getOrNull()
        if (controller == null) {
            close()
            return@callbackFlow
        }
        val listener: (BatteryState) -> Unit = { trySend(it) }
        val added = runCatching { controller.addBatteryStateChangedListener(Dispatchers.Default, listener) }.isSuccess
        if (!added) {
            runCatching { controller.close() }
            close()
            return@callbackFlow
        }
        awaitClose {
            runCatching { controller.removeBatteryStateChangedListener(listener) }
            runCatching { controller.close() }
        }
    }

    /** Live connection state from the projected service; a single false when unsupported. */
    fun connectionUpdates(): Flow<Boolean> =
        if (isSupported() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            ProjectedContext.isProjectedDeviceConnected(context, Dispatchers.Default)
        } else {
            flowOf(false)
        }

    suspend fun load(mediaLimit: Int = MEDIA_LIMIT): GlassesStatus {
        val media = withContext(Dispatchers.IO) {
            val repository = MediaRepository(context)
            val fromGlasses = repository.glassesMedia(mediaLimit)
            withoutGlassesImports(repository.recentMedia(mediaLimit), fromGlasses) to fromGlasses
        }
        val recent = media.first
        val fromGlasses = media.second
        val now = System.currentTimeMillis()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE || !isSupported()) {
            return GlassesStatus(recentMedia = recent, glassesMedia = fromGlasses, updatedAtEpochMs = now)
        }

        return withContext(Dispatchers.Main.immediate) {
            val deviceName = runCatching { ProjectedContext.getProjectedDeviceName(context) }.getOrNull()
            val connected = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
                withTimeoutOrNull(CONNECT_TIMEOUT_MS) {
                    ProjectedContext.isProjectedDeviceConnected(context, coroutineContext).first()
                } ?: false
            } else {
                deviceName != null
            }
            if (!connected) {
                return@withContext GlassesStatus(deviceName = deviceName, recentMedia = recent, glassesMedia = fromGlasses, updatedAtEpochMs = now)
            }

            var availability = GlassesAvailability.CONNECTED
            var battery: BatteryState? = null
            var audioNames: List<String> = emptyList()
            var capabilityNames: List<String> = emptyList()

            val projectedContext = runCatching { ProjectedContext.createProjectedDeviceContext(context) }.getOrNull()
            if (projectedContext != null) {
                runCatching {
                    val state = XrDevice.getCurrentDevice(projectedContext).getLifecycle().currentState
                    availability = when (state) {
                        Lifecycle.State.STARTED -> GlassesAvailability.IN_USE
                        Lifecycle.State.CREATED -> GlassesAvailability.CONNECTED
                        else -> GlassesAvailability.DISCONNECTED
                    }
                }.onFailure { Log.w(TAG, "lifecycle read failed", it) }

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
                    } finally {
                        controller.close()
                    }
                }.onFailure { Log.w(TAG, "controller read failed", it) }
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
        }

    companion object {
        const val MEDIA_LIMIT = 30
        private const val TAG = "GlassesStatus"
        private const val CONNECT_TIMEOUT_MS = 1_500L
        private const val BATTERY_TIMEOUT_MS = 2_500L
    }
}
