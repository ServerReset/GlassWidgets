package com.lordreset.glasswidgets

import android.speech.SpeechRecognizer
import com.lordreset.glasswidgets.audio.recognitionErrorText
import org.junit.Assert.assertEquals
import org.junit.Test

class RecognitionErrorTextTest {
    @Test
    fun `common failures read plainly`() {
        assertEquals("I didn't catch that", recognitionErrorText(SpeechRecognizer.ERROR_NO_MATCH))
        assertEquals("I didn't catch that", recognitionErrorText(SpeechRecognizer.ERROR_SPEECH_TIMEOUT))
        assertEquals("Microphone permission is needed", recognitionErrorText(SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS))
        assertEquals("Network problem while listening", recognitionErrorText(SpeechRecognizer.ERROR_NETWORK))
        assertEquals("Microphone problem", recognitionErrorText(SpeechRecognizer.ERROR_AUDIO))
        assertEquals("Recognizer is busy, try again", recognitionErrorText(SpeechRecognizer.ERROR_RECOGNIZER_BUSY))
        assertEquals("Listening was cancelled", recognitionErrorText(SpeechRecognizer.ERROR_CLIENT))
    }

    @Test
    fun `unknown code keeps the number`() {
        assertEquals("Recognition failed (code 99)", recognitionErrorText(99))
    }
}
