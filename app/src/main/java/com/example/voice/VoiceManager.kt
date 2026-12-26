package com.example.voice

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.ai.CompanionLanguage
import com.example.data.ai.VoiceState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.sin

private const val TAG = "VoiceManager"

class VoiceManager(private val context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var lipSyncJob: Job? = null
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var focusRequest: AudioFocusRequest? = null
    private var pendingOnSpeechFinished: (() -> Unit)? = null

    private val _voiceState = MutableStateFlow(VoiceState.IDLE)
    val voiceState: StateFlow<VoiceState> = _voiceState.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _audioLevel = MutableStateFlow(0f)
    val audioLevel: StateFlow<Float> = _audioLevel.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    val isSpeechRecognitionAvailable: Boolean
        get() = SpeechRecognizer.isRecognitionAvailable(appContext)

    init {
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    ttsReady = true
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _voiceState.value = VoiceState.SPEAKING
                            startSpeechCadencePulse()
                        }

                        override fun onDone(utteranceId: String?) {
                            stopSpeechCadencePulse()
                            abandonAudioFocus()
                            val callback = pendingOnSpeechFinished
                            pendingOnSpeechFinished = null
                            if (_voiceState.value == VoiceState.SPEAKING) {
                                _voiceState.value = VoiceState.IDLE
                                if (callback != null) {
                                    scope.launch {
                                        delay(320L)
                                        callback()
                                    }
                                }
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            stopSpeechCadencePulse()
                            abandonAudioFocus()
                            pendingOnSpeechFinished = null
                            _voiceState.value = VoiceState.ERROR
                            _lastError.value = "Text-to-speech playback encountered an issue."
                        }
                    })
                } else {
                    Log.w(TAG, "TextToSpeech init failed with status=$status")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize TTS", e)
        }
    }

    fun startListening(
        language: CompanionLanguage,
        onFinalResult: (String) -> Unit
    ) {
        if (!isSpeechRecognitionAvailable) {
            _voiceState.value = VoiceState.ERROR
            _lastError.value = "Speech recognition service is not available on this device."
            return
        }
        stopSpeaking()
        _lastError.value = null
        _partialTranscript.value = ""

        try {
            speechRecognizer?.destroy()
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _voiceState.value = VoiceState.LISTENING
                    }

                    override fun onBeginningOfSpeech() {
                        _voiceState.value = VoiceState.LISTENING
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                        _audioLevel.value = normalized
                    }

                    override fun onBufferReceived(buffer: ByteArray?) = Unit

                    override fun onEndOfSpeech() {
                        _audioLevel.value = 0.1f
                        _voiceState.value = VoiceState.PROCESSING
                    }

                    override fun onError(error: Int) {
                        _audioLevel.value = 0f
                        val msg = when (error) {
                            SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                            SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Tap mic to try again."
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                "Speech recognition needs network (or install offline speech pack)."
                            else -> "Voice input paused (code $error)."
                        }
                        _lastError.value = msg
                        _voiceState.value = if (error == SpeechRecognizer.ERROR_NO_MATCH ||
                            error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                        ) {
                            VoiceState.IDLE
                        } else {
                            VoiceState.ERROR
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        _audioLevel.value = 0f
                        val text = results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                            .trim()
                        _partialTranscript.value = text
                        if (text.isNotEmpty()) {
                            _voiceState.value = VoiceState.PROCESSING
                            onFinalResult(text)
                        } else {
                            _voiceState.value = VoiceState.IDLE
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val text = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                        if (text.isNotBlank()) {
                            _partialTranscript.value = text
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.localeTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.localeTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "SpeechRecognizer start failed", e)
            _voiceState.value = VoiceState.ERROR
            _lastError.value = e.localizedMessage ?: "Unable to start microphone."
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
        } catch (_: Exception) {
        }
        _audioLevel.value = 0f
        if (_voiceState.value == VoiceState.LISTENING) {
            _voiceState.value = VoiceState.IDLE
        }
    }

    fun speak(
        text: String,
        language: CompanionLanguage,
        speed: Float = 1.0f,
        pitch: Float = 1.05f,
        onFinished: (() -> Unit)? = null
    ) {
        if (!ttsReady || text.isBlank()) {
            onFinished?.invoke()
            return
        }
        pendingOnSpeechFinished = onFinished
        val cleaned = text
            .replace(Regex("```[\\s\\S]*?```"), " code block omitted ")
            .replace(Regex("[*_#`>]"), "")
            .take(1800)

        try {
            val locale = Locale.forLanguageTag(language.localeTag)
            tts?.language = locale
            tts?.setSpeechRate(speed.coerceIn(0.6f, 1.8f))
            tts?.setPitch(pitch.coerceIn(0.6f, 1.6f))
            requestAudioFocus()
            val params = Bundle()
            tts?.speak(cleaned, TextToSpeech.QUEUE_FLUSH, params, UUID.randomUUID().toString())
        } catch (e: Exception) {
            Log.e(TAG, "TTS speak failed", e)
            pendingOnSpeechFinished = null
            _voiceState.value = VoiceState.ERROR
            _lastError.value = "Unable to play speech audio."
        }
    }

    fun stopSpeaking() {
        pendingOnSpeechFinished = null
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        stopSpeechCadencePulse()
        abandonAudioFocus()
        if (_voiceState.value == VoiceState.SPEAKING) {
            _voiceState.value = VoiceState.INTERRUPTED
            scope.launch {
                delay(450L)
                if (_voiceState.value == VoiceState.INTERRUPTED) {
                    _voiceState.value = VoiceState.IDLE
                }
            }
        }
    }

    fun setProcessing() {
        _voiceState.value = VoiceState.PROCESSING
    }

    fun setIdle() {
        if (_voiceState.value != VoiceState.SPEAKING && _voiceState.value != VoiceState.LISTENING) {
            _voiceState.value = VoiceState.IDLE
        }
    }

    fun clearError() {
        _lastError.value = null
        if (_voiceState.value == VoiceState.ERROR) {
            _voiceState.value = VoiceState.IDLE
        }
    }

    private fun startSpeechCadencePulse() {
        lipSyncJob?.cancel()
        lipSyncJob = scope.launch {
            var tick = 0f
            while (isActive) {
                tick += 0.34f
                val envelope = (0.35f + 0.45f * abs(sin(tick)) + 0.2f * abs(sin(tick * 2.3f)))
                    .coerceIn(0f, 1f)
                _audioLevel.value = envelope
                delay(60L)
            }
        }
    }

    private fun stopSpeechCadencePulse() {
        lipSyncJob?.cancel()
        lipSyncJob = null
        _audioLevel.value = 0f
    }

    private fun requestAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .build()
            focusRequest = req
            audioManager?.requestAudioFocus(req)
        }
    }

    private fun abandonAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { audioManager?.abandonAudioFocusRequest(it) }
        }
    }

    fun release() {
        stopSpeechCadencePulse()
        try {
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        abandonAudioFocus()
    }
}
