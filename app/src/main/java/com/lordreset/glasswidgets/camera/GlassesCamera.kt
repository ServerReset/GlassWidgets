package com.lordreset.glasswidgets.camera

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.camera.camera2.Camera2Config
import androidx.camera.core.CameraIdentifier
import androidx.camera.core.CameraPresenceListener
import androidx.camera.core.CameraXConfig
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.lifecycle.ExperimentalCameraProviderConfiguration
import androidx.camera.lifecycle.LifecycleCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.xr.projected.ProjectedContext
import androidx.xr.projected.experimental.ExperimentalProjectedApi
import androidx.xr.runtime.XrDevice
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * One-shot photo capture from the glasses camera, following Android XR's
 * projected-context pattern: an isolated LifecycleCameraProvider per projected
 * context (never the process-wide ProcessCameraProvider), camera-presence
 * listening, and a single ImageCapture use case because the glasses camera
 * pipeline supports one stream at a time.
 */
@OptIn(ExperimentalProjectedApi::class, ExperimentalCameraProviderConfiguration::class)
class GlassesCamera(private val context: Context) {

    fun isAvailable(): Boolean =
        isSupportedDevice() && hasCameraPermission()

    fun isSupportedDevice(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA && XrDevice.isProjectedServiceAvailable(context)

    private fun hasCameraPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    @androidx.annotation.OptIn(markerClass = [ExperimentalCameraProviderConfiguration::class])
    @SuppressLint("RestrictedApi")
    @RequiresApi(Build.VERSION_CODES.BAKLAVA)
    suspend fun capture(lifecycleOwner: LifecycleOwner): Result<Uri> = runCatching {
        check(hasCameraPermission()) { "Camera permission is required" }
        val projectedContext = ProjectedContext.createProjectedDeviceContext(context)
        val config = CameraXConfig.Builder.fromConfig(Camera2Config.defaultConfig())
            .setRepeatingStreamForced(false)
            .build()
        val provider = LifecycleCameraProvider.createInstance(projectedContext, config)
        try {
            val identifier = withTimeoutOrNull(PRESENCE_TIMEOUT_MS) { awaitCamera(provider) }
                ?: error("Glasses camera is not available")
            val cameraInfo = provider.availableCameraInfos.firstOrNull { identifier.isOf(it) }
                ?: error("Glasses camera is not available")
            val imageCapture = ImageCapture.Builder()
                .setResolutionSelector(
                    ResolutionSelector.Builder()
                        .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                        .build(),
                )
                .build()
            provider.unbindAll()
            provider.bindToLifecycle(lifecycleOwner, cameraInfo.cameraSelector, imageCapture)
            captureToMediaStore(imageCapture)
        } finally {
            provider.unbindAll()
        }
    }

    @androidx.annotation.OptIn(markerClass = [ExperimentalCameraProviderConfiguration::class])
    private suspend fun awaitCamera(provider: LifecycleCameraProvider): CameraIdentifier {
        val identifier = CompletableDeferred<CameraIdentifier>()
        val listener = object : CameraPresenceListener {
            override fun onCamerasAdded(cameraIdentifiers: Set<CameraIdentifier>) {
                cameraIdentifiers.firstOrNull()?.let { identifier.complete(it) }
            }

            override fun onCamerasRemoved(cameraIdentifiers: Set<CameraIdentifier>) = Unit
        }
        provider.addCameraPresenceListener(ContextCompat.getMainExecutor(context), listener)
        try {
            return identifier.await()
        } finally {
            provider.removeCameraPresenceListener(listener)
        }
    }

    /** Writes straight into DCIM/Glasses through MediaStore, so the import shows up in the app and widget. */
    private suspend fun captureToMediaStore(imageCapture: ImageCapture): Uri {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "IMG_${System.currentTimeMillis()}.jpg")
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "DCIM/Glasses")
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("Could not create the media entry")
        val options = ImageCapture.OutputFileOptions.Builder(resolver, uri, values).build()
        return suspendCancellableCoroutine { continuation ->
            imageCapture.takePicture(
                options,
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                        if (continuation.isActive) continuation.resume(uri)
                    }

                    override fun onError(exception: ImageCaptureException) {
                        runCatching { resolver.delete(uri, null, null) }
                        if (continuation.isActive) continuation.resumeWithException(exception)
                    }
                },
            )
        }
    }

    companion object {
        private const val PRESENCE_TIMEOUT_MS = 5_000L
    }
}
