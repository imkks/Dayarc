package com.dayarc.journal.ui.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import java.util.Locale

/**
 * Voice dictation for journal entries. Offline-first, like the rest of Dayarc:
 * on API 31+ the on-device recognizer is used when the device offers one (audio
 * never leaves the phone); otherwise the platform recognizer is asked to prefer
 * offline recognition via [RecognizerIntent.EXTRA_PREFER_OFFLINE]. That extra is
 * a hint, not a guarantee — some OEM recognizers may still use their own network
 * service, which is outside Dayarc's (absent) INTERNET permission.
 *
 * Usage:
 * ```
 * val dictate = rememberVoiceDictation(
 *     onResult = { text -> entry += text },
 *     onUnavailable = { /* show "Voice isn't available on this device" */ },
 * )
 * IconLabelButton(DayarcIcons.Mic, if (dictate.isListening.value) "Stop" else "Speak", dictate)
 * ```
 * Invoking the returned handle toggles listening. It is never a dead button:
 * missing recognizer or denied microphone permission routes to [onUnavailable]
 * instead of silently doing nothing. Callers can also hide the affordance up
 * front via [VoiceDictation.isAvailable].
 */
class VoiceDictation internal constructor(
    /** True while the recognizer is actively listening. */
    val isListening: State<Boolean>,
    /** False when the device has no speech recognition service at all. */
    val isAvailable: Boolean,
    private val toggle: () -> Unit,
) : () -> Unit {
    override fun invoke() = toggle()
}

@Composable
fun rememberVoiceDictation(
    onResult: (String) -> Unit,
    onUnavailable: () -> Unit = {},
    onListeningChange: (Boolean) -> Unit = {},
): VoiceDictation {
    val context = LocalContext.current
    val currentOnResult by rememberUpdatedState(onResult)
    val currentOnUnavailable by rememberUpdatedState(onUnavailable)
    val currentOnListeningChange by rememberUpdatedState(onListeningChange)

    val listening = remember { mutableStateOf(false) }
    fun setListening(value: Boolean) {
        if (listening.value != value) {
            listening.value = value
            currentOnListeningChange(value)
        }
    }

    val available = remember { SpeechRecognizer.isRecognitionAvailable(context) }
    var usingOnDevice by remember { mutableStateOf(false) }
    var triedFallback by remember { mutableStateOf(false) }
    var recognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    fun startListening() {
        val engine = recognizer ?: return currentOnUnavailable()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        }
        try {
            setListening(true)
            engine.startListening(intent)
        } catch (e: Exception) {
            setListening(false)
            currentOnUnavailable()
        }
    }

    // (Re)create the recognizer. On-device first; if its language model is
    // missing it errors with LANGUAGE_NOT_SUPPORTED/UNAVAILABLE and we fall
    // back once to the platform recognizer rather than failing the tap.
    fun createRecognizer(preferOnDevice: Boolean): SpeechRecognizer? {
        if (!available) return null
        val onDevice = preferOnDevice &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        usingOnDevice = onDevice
        val engine = if (onDevice) {
            SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
        } else {
            SpeechRecognizer.createSpeechRecognizer(context)
        }
        engine.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = setListening(true)
            override fun onBeginningOfSpeech() = setListening(true)
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit // wait for results/error
            override fun onPartialResults(partialResults: Bundle?) = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit

            override fun onResults(results: Bundle?) {
                setListening(false)
                val text = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull { it.isNotBlank() }
                if (text != null) currentOnResult(text.trim())
            }

            override fun onError(error: Int) {
                setListening(false)
                when (error) {
                    // Normal outcomes: user said nothing / stopped. Stay quiet,
                    // the button simply returns to its idle state.
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
                    SpeechRecognizer.ERROR_CLIENT -> Unit
                    SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                    SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> {
                        if (usingOnDevice && !triedFallback) {
                            triedFallback = true
                            recognizer?.destroy()
                            recognizer = createRecognizer(preferOnDevice = false)
                            if (recognizer != null) startListening() else currentOnUnavailable()
                        } else {
                            currentOnUnavailable()
                        }
                    }
                    else -> currentOnUnavailable()
                }
            }
        })
        return engine
    }

    DisposableEffect(Unit) {
        recognizer = createRecognizer(preferOnDevice = true)
        onDispose {
            recognizer?.cancel()
            recognizer?.destroy()
            recognizer = null
            setListening(false)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startListening() else currentOnUnavailable()
    }

    val toggle: () -> Unit = {
        when {
            listening.value -> {
                recognizer?.stopListening()
                setListening(false)
            }
            recognizer == null -> currentOnUnavailable()
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED -> startListening()
            else -> permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    return remember(available) { VoiceDictation(listening, available, toggle) }
}
