package com.lordreset.glasswidgets.audio

import android.content.Context
import android.os.Bundle
import android.util.Log
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Text-to-speech output for the glasses. When the eyewear is connected its
 * audio devices are the active route, so spoken status lands in the user's
 * ears; with nothing connected it plays on the phone speaker.
 */
class GlassesSpeaker(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: String? = null
    private val _speaking = MutableStateFlow(false)

    /** True while an utterance is playing, so the UI can offer Stop. */
    val speaking: StateFlow<Boolean> = _speaking.asStateFlow()

    fun start() {
        if (tts != null) return
        tts = TextToSpeech(appContext) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) {
                tts?.language = Locale.getDefault()
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _speaking.value = true
                    }

                    override fun onDone(utteranceId: String?) {
                        _speaking.value = false
                    }

                    override fun onError(utteranceId: String?) {
                        _speaking.value = false
                    }
                })
                pending?.let { speakNow(it) }
                pending = null
            }
        }
    }

    fun speak(text: String) {
        if (tts == null) start()
        if (ready) speakNow(text) else pending = text
    }

    /** Cuts the current utterance short. */
    fun stop() {
        tts?.stop()
        pending = null
        _speaking.value = false
    }

    private fun speakNow(text: String) {
        Log.d(TAG, "speaking: $text")
        _speaking.value = true
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle.EMPTY, UTTERANCE_ID)
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
        _speaking.value = false
    }

    companion object {
        private const val UTTERANCE_ID = "glasswidgets"
        private const val TAG = "GlassesSpeaker"

        /** Fire-and-forget speech for broadcast receivers: the engine is released when the phrase ends. */
        fun sayOnce(context: Context, text: String) {
            var engine: TextToSpeech? = null
            engine = TextToSpeech(context.applicationContext) { status ->
                Log.d(TAG, "tts init status=$status")
                if (status != TextToSpeech.SUCCESS) {
                    engine?.shutdown()
                    return@TextToSpeech
                }
                engine?.language = Locale.getDefault()
                engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        Log.d(TAG, "utterance started: $utteranceId")
                    }

                    override fun onDone(utteranceId: String?) {
                        Log.d(TAG, "utterance done: $utteranceId")
                        engine?.shutdown()
                    }

                    override fun onError(utteranceId: String?) {
                        Log.d(TAG, "utterance error: $utteranceId")
                        engine?.shutdown()
                    }
                })
                engine?.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle.EMPTY, UTTERANCE_ID)
            }
        }
    }
}
