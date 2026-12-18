package app.spark.lang.audio

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Base64
import app.spark.lang.core.domain.AnswerNormalizer
import app.spark.lang.core.domain.Lang
import app.spark.lang.core.domain.SpeechEvalResult
import app.spark.lang.core.domain.SpeechWordScore
import app.spark.lang.data.user.SpeechLogDao
import app.spark.lang.data.user.SpeechLogEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

data class VoiceCoachUiState(
    val isRecording: Boolean = false,
    val isScoring: Boolean = false,
    val partialText: String = "",
    val evalResult: SpeechEvalResult? = null,
    val error: String? = null,
    val mirrorWavPath: String? = null,
)

@Singleton
class VoiceCoach @Inject constructor(
    @ApplicationContext private val context: Context,
    private val speechLogDao: SpeechLogDao,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val _state = MutableStateFlow(VoiceCoachUiState())
    val state: StateFlow<VoiceCoachUiState> = _state.asStateFlow()

    private var activeRecognizer: SpeechRecognizer? = null
    private var recordingJob: Job? = null
    private var activeTarget: String = ""
    private var activeAccepted: List<String> = emptyList()
    private var activeLang: Lang = Lang.FR
    private var activeAzureKey: String = ""
    private var activeAzureRegion: String = "centralindia"
    private var activeAutoCallback: ((SpeechEvalResult) -> Unit)? = null

    private val phonemeTips = mapOf(
        "r" to "r -> French: soft back-of-throat gargle; Japanese: quick single tongue-tap",
        "ʁ" to "ʁ -> soft gargle at back of throat, tongue tip stays down",
        "y" to "y (u) -> say 'ee' then round lips into 'oo' without moving tongue",
        "u" to "u (ou) -> pushed-forward 'oo' in French, or flat unrounded 'u' in Japanese",
        "ø" to "ø (eu) -> say 'eh' with rounded lips (like 'deux')",
        "œ" to "œ -> relaxed 'uh' with rounded lips (like 'heure')",
        "ə" to "ə -> short relaxed 'uh' (keep 'je' crisp, not 'jay')",
        "ɑ̃" to "an/en -> nasal 'ah' through nose, silent final 'n'",
        "ɔ̃" to "on -> nasal 'oh' through nose (like 'bonjour'), silent 'n'",
        "ɛ̃" to "in/ain -> nasal 'eh' through nose (like 'vin'), silent 'n'",
        "on" to "on -> nasal 'oh' through nose, silent 'n'",
        "an" to "an -> nasal 'ah' through nose, silent 'n'",
        "in" to "in -> nasal 'eh' through nose, silent 'n'",
        "Q" to "っ -> hold the silent consonant beat for a crisp double consonant",
        "ː" to "ー -> hold long vowels clearly (おばさん vs おばあさん)",
    )

    fun clear() {
        stopInternal()
        _state.value = VoiceCoachUiState()
    }

    fun startListening(
        lang: Lang,
        targetText: String,
        accepted: List<String>,
        azureKey: String,
        azureRegion: String,
        onAutoMatched: ((SpeechEvalResult) -> Unit)? = null,
    ) {
        stopInternal()
        activeLang = lang
        activeTarget = targetText
        activeAccepted = accepted
        activeAzureKey = azureKey.trim()
        activeAzureRegion = azureRegion.trim().ifBlank { "centralindia" }
        activeAutoCallback = onAutoMatched
        _state.value = VoiceCoachUiState(isRecording = true)

        if (activeAzureKey.isNotBlank()) {
            startPcmCaptureAndAzure()
        } else if (SpeechRecognizer.isRecognitionAvailable(context)) {
            startAndroidStt()
        } else {
            startPcmMirrorOnly()
        }
    }

    fun stopListening() {
        val wasAzure = activeAzureKey.isNotBlank() && recordingJob?.isActive == true
        if (wasAzure) {
            _state.update { it.copy(isRecording = false, isScoring = true) }
            recordingJob?.cancel()
            return
        }
        runCatching { activeRecognizer?.stopListening() }
        recordingJob?.cancel()
        _state.update { it.copy(isRecording = false) }
    }

    private fun stopInternal() {
        recordingJob?.cancel()
        recordingJob = null
        runCatching {
            activeRecognizer?.cancel()
            activeRecognizer?.destroy()
        }
        activeRecognizer = null
    }

    private fun startAndroidStt() {
        val sr = runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
        if (sr == null) {
            startPcmMirrorOnly()
            return
        }
        activeRecognizer = sr
        val localeTag = if (activeLang == Lang.FR) "fr-FR" else "ja-JP"
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                _state.update { it.copy(isRecording = false, isScoring = true) }
            }

            override fun onError(error: Int) {
                val msg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission needed."
                    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                        "Didn't catch clear speech — try speaking closer."
                    else -> "Voice recognition unavailable right now."
                }
                _state.update { it.copy(isRecording = false, isScoring = false, error = msg) }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val list = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                val first = list.firstOrNull().orEmpty()
                if (first.isNotBlank()) {
                    _state.update { it.copy(partialText = first) }
                }
            }

            override fun onResults(results: Bundle?) {
                val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                if (list.isEmpty()) {
                    _state.update { it.copy(isRecording = false, isScoring = false, error = "No speech recognized.") }
                    return
                }
                var bestTranscript = list.first()
                var bestMatched = false
                var bestSim = -1
                for (cand in list) {
                    val (ok, sim) = AnswerNormalizer.evaluateSpokenAttempt(activeLang, cand, activeTarget, activeAccepted)
                    if (sim > bestSim || (ok && !bestMatched)) {
                        bestTranscript = cand
                        bestMatched = ok
                        bestSim = sim
                    }
                }
                val diff = AnswerNormalizer.buildWordDiff(activeLang, bestTranscript, activeTarget)
                val eval = SpeechEvalResult(
                    transcript = bestTranscript,
                    matched = bestMatched,
                    similarityPct = bestSim.coerceIn(0, 100),
                    wordScores = diff,
                    tips = if (bestMatched) emptyList() else listOf("Tap Hear for native speed, then retry."),
                    hasMirrorAudio = false,
                    usedAzure = false,
                )
                scope.launch(Dispatchers.IO) {
                    speechLogDao.insert(
                        SpeechLogEntity(
                            lang = activeLang.code,
                            score = eval.similarityPct,
                            weakPhonemesCsv = diff.filter { it.score < 75 }.joinToString(",") { it.word },
                            createdEpochMs = System.currentTimeMillis(),
                        )
                    )
                }
                _state.update {
                    it.copy(isRecording = false, isScoring = false, partialText = bestTranscript, evalResult = eval, error = null)
                }
                if (bestMatched) activeAutoCallback?.invoke(eval)
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
        }
        runCatching {
            sr.startListening(intent)
        }.onFailure { err ->
            _state.update { it.copy(isRecording = false, error = err.message ?: "Unable to start microphone") }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startPcmCaptureAndAzure() {
        val wavFile = File(context.cacheDir, "last_user_speech.wav")
        recordingJob = scope.launch(Dispatchers.IO) {
            val wavBytes = captureWav16kMono(maxMs = 9500L)
            if (wavBytes == null) {
                _state.update {
                    it.copy(isRecording = false, isScoring = false, error = "Microphone access denied or unavailable.")
                }
                return@launch
            }
            wavFile.writeBytes(wavBytes)
            _state.update { it.copy(isRecording = false, isScoring = true, mirrorWavPath = wavFile.absolutePath) }

            val azureEval = callAzurePronunciationRest(wavBytes, wavFile.absolutePath)
            if (azureEval != null) {
                speechLogDao.insert(
                    SpeechLogEntity(
                        lang = activeLang.code,
                        score = azureEval.overallScore ?: azureEval.similarityPct,
                        weakPhonemesCsv = azureEval.wordScores.flatMap { it.weakPhonemes }.distinct().joinToString(","),
                        createdEpochMs = System.currentTimeMillis(),
                    )
                )
                _state.update {
                    it.copy(isScoring = false, partialText = azureEval.transcript, evalResult = azureEval, error = null)
                }
                if (azureEval.matched) {
                    withContext(Dispatchers.Main) { activeAutoCallback?.invoke(azureEval) }
                }
            } else {
                _state.update {
                    it.copy(
                        isScoring = false,
                        evalResult = SpeechEvalResult(
                            transcript = "",
                            matched = false,
                            similarityPct = 0,
                            tips = listOf("Saved your voice recording — tap Compare Voice to check against native audio."),
                            hasMirrorAudio = true,
                            usedAzure = false,
                        ),
                        error = "Azure speech did not recognize clear audio; check key/region or retry.",
                    )
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startPcmMirrorOnly() {
        val wavFile = File(context.cacheDir, "last_user_speech.wav")
        recordingJob = scope.launch(Dispatchers.IO) {
            val wavBytes = captureWav16kMono(maxMs = 6000L)
            if (wavBytes == null) {
                _state.update {
                    it.copy(isRecording = false, isScoring = false, error = "No speech recognizer or mic permission available.")
                }
                return@launch
            }
            wavFile.writeBytes(wavBytes)
            _state.update {
                it.copy(
                    isRecording = false,
                    isScoring = false,
                    mirrorWavPath = wavFile.absolutePath,
                    evalResult = SpeechEvalResult(
                        transcript = "(Recorded for mirror compare)",
                        matched = false,
                        similarityPct = 0,
                        tips = listOf("Device STT unavailable — tap Compare Voice to hear yourself side-by-side with native audio."),
                        hasMirrorAudio = true,
                        usedAzure = false,
                    ),
                )
            }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun captureWav16kMono(maxMs: Long): ByteArray? = withContext(Dispatchers.IO) {
        val sampleRate = 16_000
        val minBuf = AudioRecord.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            .coerceAtLeast(3200)
        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2,
            )
        } catch (_: SecurityException) {
            return@withContext null
        } catch (_: Throwable) {
            return@withContext null
        }
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            return@withContext null
        }
        val pcmOut = ByteArrayOutputStream()
        val buf = ByteArray(minBuf)
        val deadline = System.currentTimeMillis() + maxMs
        try {
            recorder.startRecording()
            while (coroutineContext.isActive && System.currentTimeMillis() < deadline) {
                val read = recorder.read(buf, 0, buf.size)
                if (read > 0) pcmOut.write(buf, 0, read)
            }
        } catch (_: Throwable) {
        } finally {
            runCatching { recorder.stop() }
            runCatching { recorder.release() }
        }
        val pcm = pcmOut.toByteArray()
        if (pcm.size < 1600) return@withContext null
        wrapPcmAsWav(pcm, sampleRate, 1, 16)
    }

    private fun wrapPcmAsWav(pcm: ByteArray, sampleRate: Int, channels: Int, bitsPerSample: Int): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + pcm.size)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1) // PCM
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort((channels * bitsPerSample / 8).toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(pcm.size)
        }.array()
        return header + pcm
    }

    private fun callAzurePronunciationRest(wavBytes: ByteArray, wavPath: String): SpeechEvalResult? = runCatching {
        val langCode = if (activeLang == Lang.FR) "fr-FR" else "ja-JP"
        val cleanRef = activeTarget.trim()
        val paJson = """{"ReferenceText":${jsonQuote(cleanRef)},"GradingSystem":"HundredMark","Granularity":"Phoneme","Dimension":"Comprehensive","EnableMiscue":true}"""
        val paB64 = Base64.encodeToString(paJson.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        val url = "https://$activeAzureRegion.stt.speech.microsoft.com/speech/recognition/conversation/cognitiveservices/v1?language=$langCode&format=detailed"
        val req = Request.Builder()
            .url(url)
            .header("Ocp-Apim-Subscription-Key", activeAzureKey)
            .header("Accept", "application/json")
            .header("Pronunciation-Assessment", paB64)
            .post(wavBytes.toRequestBody("audio/wav; codecs=audio/pcm; samplerate=16000".toMediaType()))
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body.string()
            val root = json.parseToJsonElement(body).jsonObject
            val status = root["RecognitionStatus"]?.jsonPrimitive?.content
            if (status != "Success") return null
            val best = root["NBest"]?.jsonArray?.firstOrNull()?.jsonObject ?: return null
            val transcript = best["Display"]?.jsonPrimitive?.content
                ?: best["Lexical"]?.jsonPrimitive?.content
                ?: ""
            if (transcript.isBlank()) return null

            val pa = best["PronunciationAssessment"]?.jsonObject ?: best
            val acc = scoreInt(pa, "AccuracyScore")
            val flu = scoreInt(pa, "FluencyScore")
            val comp = scoreInt(pa, "CompletenessScore")
            val pron = scoreInt(pa, "PronScore").takeIf { it > 0 } ?: acc

            val wordScores = mutableListOf<SpeechWordScore>()
            val tips = mutableListOf<String>()
            best["Words"]?.jsonArray?.forEach { wEl ->
                val wObj = wEl.jsonObject
                val wTxt = wObj["Word"]?.jsonPrimitive?.content.orEmpty()
                val wpa = wObj["PronunciationAssessment"]?.jsonObject ?: wObj
                val wAcc = scoreInt(wpa, "AccuracyScore")
                val errT = wpa["ErrorType"]?.jsonPrimitive?.content ?: "None"
                val badPhonemes = mutableListOf<String>()
                wObj["Phonemes"]?.jsonArray?.forEach { pEl ->
                    val pObj = pEl.jsonObject
                    val ph = pObj["Phoneme"]?.jsonPrimitive?.content.orEmpty()
                    val ppa = pObj["PronunciationAssessment"]?.jsonObject ?: pObj
                    val pAcc = scoreInt(ppa, "AccuracyScore")
                    if (pAcc < 72 && ph.isNotBlank()) {
                        badPhonemes.add(ph)
                        phonemeTips[ph]?.let { tip ->
                            if (tip !in tips && tips.size < 2) tips.add(tip)
                        }
                    }
                }
                wordScores.add(SpeechWordScore(word = wTxt, score = wAcc, errorType = errT, weakPhonemes = badPhonemes.take(3)))
            }

            val (textOk, sim) = AnswerNormalizer.evaluateSpokenAttempt(activeLang, transcript, activeTarget, activeAccepted)
            SpeechEvalResult(
                transcript = transcript,
                matched = textOk || pron >= 72,
                similarityPct = sim,
                overallScore = pron,
                accuracyScore = acc,
                fluencyScore = flu,
                completenessScore = comp,
                wordScores = wordScores,
                tips = tips,
                hasMirrorAudio = wavPath.isNotBlank(),
                usedAzure = true,
            )
        }
    }.getOrNull()

    private fun scoreInt(obj: JsonObject, key: String): Int =
        obj[key]?.jsonPrimitive?.doubleOrNull?.roundToInt()?.coerceIn(0, 100) ?: 0

    private fun jsonQuote(s: String): String =
        "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ") + "\""
}
