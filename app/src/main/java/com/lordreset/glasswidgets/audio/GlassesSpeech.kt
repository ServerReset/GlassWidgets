package com.lordreset.glasswidgets.audio

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat

/**
 * Speech recognition for the glasses microphone. When the eyewear is
 * connected its Bluetooth SCO device is set as the communication device, so
 * recognition listens through the glasses instead of the phone.
 */
class GlassesSpeech(private val context: Context) {

    private var routedManager: AudioManager? = null

    fun isAvailable(): Boolean = hasMicPermission() && SpeechRecognizer.isRecognitionAvailable(context)

    fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    /** Points communication audio at the glasses if the system lists one. */
    fun routeToGlasses(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
        val manager = context.getSystemService(AudioManager::class.java) ?: return false
        val glasses = manager.availableCommunicationDevices.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
        } ?: return false
        val routed = manager.setCommunicationDevice(glasses)
        if (routed) routedManager = manager
        return routed
    }

    /** Restores the phone's own audio routing after a Listen session. */
    fun clearRoute() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        routedManager?.clearCommunicationDevice()
        routedManager = null
    }

    fun start(
        onReady: () -> Unit,
        onPartial: (String) -> Unit,
        onResult: (String) -> Unit,
        onError: (String) -> Unit,
        onDone: () -> Unit,
    ): SpeechRecognizer {
        routeToGlasses()
        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = onReady()
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onError(error: Int) {
                clearRoute()
                onError(recognitionErrorText(error))
            }
            override fun onResults(results: Bundle?) {
                clearRoute()
                onResult(results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty())
                onDone()
            }

            override fun onPartialResults(partialResults: Bundle?) {
                partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let(onPartial)
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
        recognizer.startListening(
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true),
        )
        return recognizer
    }
}

/** Plain-language text for a SpeechRecognizer error code; pure so it can be unit tested. */
fun recognitionErrorText(code: Int): String = when (code) {
    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "I didn't catch that"
    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is needed"
    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network problem while listening"
    SpeechRecognizer.ERROR_AUDIO -> "Microphone problem"
    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer is busy, try again"
    SpeechRecognizer.ERROR_CLIENT -> "Listening was cancelled"
    else -> "Recognition failed (code $code)"
}
