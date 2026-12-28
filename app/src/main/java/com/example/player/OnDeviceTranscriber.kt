package com.example.player

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.example.data.model.TranscriptSegment

/**
 * Lightweight on-device SpeechRecognizer wrapper for optional user-triggered transcription
 * when an episode lacks a Podcasting 2.0 transcript.
 *
 * Requires RECORD_AUDIO permission to be granted before calling [start].
 */
class OnDeviceTranscriber(private val context: Context) {

    private var recognizer: SpeechRecognizer? = null
    private var isListening = false
    private var startElapsedMs: Long = 0L
    private var lastSegmentEndMs: Long = 0L
    private val mainHandler = Handler(Looper.getMainLooper())

    fun isAvailable(): Boolean {
        val onDevice = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        return onDevice || SpeechRecognizer.isRecognitionAvailable(context)
    }

    fun start(
        languageTag: String = "en-US",
        basePositionMs: Long = 0L,
        onPartial: (String) -> Unit,
        onSegmentFinal: (TranscriptSegment) -> Unit,
        onError: (String) -> Unit,
        onListeningChanged: (Boolean) -> Unit,
    ) {
        if (!isAvailable()) {
            onError("No on-device speech recognizer is installed on this device.")
            onListeningChanged(false)
            return
        }
        stop()

        val created = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        ) {
            SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
        } else {
            SpeechRecognizer.createSpeechRecognizer(context)
        }
        recognizer = created
        startElapsedMs = System.currentTimeMillis()
        lastSegmentEndMs = basePositionMs.coerceAtLeast(0L)

        created.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                onListeningChanged(true)
            }

            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onPartialResults(partialResults: Bundle?) {
                val text = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (text.isNotEmpty()) onPartial(text)
            }

            override fun onResults(results: Bundle?) {
                val text = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (text.isNotEmpty()) {
                    val elapsed = (System.currentTimeMillis() - startElapsedMs).coerceAtLeast(1500L)
                    val segStart = lastSegmentEndMs
                    val segEnd = (basePositionMs + elapsed).coerceAtLeast(segStart + 1500L)
                    lastSegmentEndMs = segEnd
                    onSegmentFinal(
                        TranscriptSegment(
                            startMs = segStart,
                            endMs = segEnd,
                            text = text,
                        )
                    )
                }
                isListening = false
                onListeningChanged(false)
            }

            override fun onError(error: Int) {
                isListening = false
                onListeningChanged(false)
                val msg = when (error) {
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected. Speak clearly near audio."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out. Tap again to continue."
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy. Try again."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "Offline model unavailable on this device."
                    else -> "Speech recognition error ($error)."
                }
                onError(msg)
            }

            override fun onEndOfSpeech() {
                isListening = false
                onListeningChanged(false)
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
        }
        mainHandler.post {
            try {
                created.startListening(intent)
            } catch (e: Exception) {
                isListening = false
                onListeningChanged(false)
                onError(e.localizedMessage ?: "Failed to start speech recognizer")
            }
        }
    }

    fun stop() {
        isListening = false
        mainHandler.post {
            try {
                recognizer?.stopListening()
            } catch (_: Exception) {
            }
        }
    }

    fun destroy() {
        isListening = false
        val current = recognizer
        recognizer = null
        mainHandler.post {
            try {
                current?.cancel()
                current?.destroy()
            } catch (_: Exception) {
            }
        }
    }
}
