package app.spark.lang.audio

import android.content.Context
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import app.spark.lang.core.domain.DialogueTurn
import app.spark.lang.core.domain.Lang
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class SpeechPlayer @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val client = OkHttpClient.Builder().build()
    private val cacheDir = File(context.cacheDir, "tatoeba_audio").apply { mkdirs() }

    private var tts: TextToSpeech? = null
    @Volatile
    private var ttsReady = false
    private var mediaPlayer: MediaPlayer? = null
    private var dialogueJob: Job? = null

    init {
        tts = TextToSpeech(context) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
        }
    }

    fun stop() {
        dialogueJob?.cancel()
        dialogueJob = null
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        runCatching { tts?.stop() }
    }

    fun playDialogue(lang: Lang, turns: List<DialogueTurn>, slow: Boolean = false) {
        if (turns.isEmpty()) return
        stop()
        dialogueJob = scope.launch {
            withTimeoutOrNull(1500) {
                while (!ttsReady) delay(50)
            }
            val speakers = turns.map { it.speaker }.distinct()
            for ((idx, t) in turns.withIndex()) {
                val speakerIdx = speakers.indexOf(t.speaker).coerceAtLeast(0)
                val pitch = if (speakerIdx % 2 == 0) 1.03f else 0.87f
                speakAndAwait(lang, t.text, slow, pitch)
                if (idx < turns.lastIndex) delay(360)
            }
        }
    }

    private fun stripJpFurigana(text: String): String =
        text.replace(Regex("\\([\\u3040-\\u30ff・\\s]+\\)"), "").trim()

    fun playLocalFileOrUrl(urlOrPath: String, slow: Boolean = false) {
        if (urlOrPath.isBlank()) return
        stop()
        val speed = if (slow) 0.78f else 1.0f
        if (urlOrPath.startsWith("http://") || urlOrPath.startsWith("https://")) {
            scope.launch {
                val ok = runCatching {
                    withContext(Dispatchers.Main) {
                        val mp = MediaPlayer()
                        mp.setDataSource(urlOrPath)
                        mp.setOnPreparedListener { ready ->
                            runCatching { ready.playbackParams = PlaybackParams().setSpeed(speed) }
                            ready.start()
                        }
                        mp.setOnCompletionListener {
                            it.release()
                            if (mediaPlayer === it) mediaPlayer = null
                        }
                        mp.setOnErrorListener { bad, _, _ ->
                            bad.release()
                            if (mediaPlayer === bad) mediaPlayer = null
                            true
                        }
                        mediaPlayer = mp
                        mp.prepareAsync()
                        true
                    }
                }.getOrDefault(false)
                if (!ok) stop()
            }
        } else {
            val file = File(urlOrPath)
            if (file.exists() && file.length() > 44L) {
                playMp3(file, speed)
            }
        }
    }

    private suspend fun speakAndAwait(lang: Lang, text: String, slow: Boolean, pitch: Float) {
        val engine = tts ?: return
        if (!ttsReady) return
        val uid = "spark_dlg_${System.nanoTime()}"
        withTimeoutOrNull(15_000) {
            suspendCancellableCoroutine { cont ->
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        if (utteranceId == uid && cont.isActive) cont.resume(Unit)
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (utteranceId == uid && cont.isActive) cont.resume(Unit)
                    }
                    override fun onError(utteranceId: String?, errorCode: Int) {
                        if (utteranceId == uid && cont.isActive) cont.resume(Unit)
                    }
                })
                engine.language = if (lang == Lang.FR) Locale.FRENCH else Locale.JAPANESE
                engine.setSpeechRate(if (slow) 0.72f else 1.0f)
                engine.setPitch(pitch)
                val spoken = if (lang == Lang.JP) stripJpFurigana(text) else text
                engine.speak(spoken, TextToSpeech.QUEUE_FLUSH, null, uid)
            }
        }
    }

    fun play(lang: Lang, text: String, tatoebaAudioId: Int? = null, slow: Boolean = false) {
        if (text.isBlank() && tatoebaAudioId == null) return
        stop()

        if (tatoebaAudioId != null) {
            scope.launch {
                val mp3 = fetchOrCacheAudio(tatoebaAudioId)
                if (mp3 != null) {
                    val played = playMp3(mp3, if (slow) 0.75f else 1.0f)
                    if (played) return@launch
                }
                speakTts(lang, text, slow)
            }
        } else {
            speakTts(lang, text, slow)
        }
    }

    private suspend fun fetchOrCacheAudio(audioId: Int): File? = withContext(Dispatchers.IO) {
        val file = File(cacheDir, "tatoeba_$audioId.mp3")
        if (file.exists() && file.length() > 500L) return@withContext file
        runCatching {
            val req = Request.Builder()
                .url("https://tatoeba.org/audio/download/$audioId")
                .header("User-Agent", "spark-languages-android/0.1")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val bytes = resp.body?.bytes() ?: return@withContext null
                if (bytes.size <= 500) return@withContext null
                file.writeBytes(bytes)
                file
            }
        }.getOrNull()
    }

    private fun playMp3(file: File, speed: Float): Boolean = runCatching {
        val mp = MediaPlayer()
        mp.setDataSource(file.absolutePath)
        mp.prepare()
        runCatching {
            mp.playbackParams = PlaybackParams().setSpeed(speed)
        }
        mp.setOnCompletionListener {
            it.release()
            if (mediaPlayer === it) mediaPlayer = null
        }
        mediaPlayer = mp
        mp.start()
        true
    }.getOrDefault(false)

    private fun speakTts(lang: Lang, text: String, slow: Boolean) {
        val engine = tts ?: return
        if (!ttsReady) return
        val locale = if (lang == Lang.FR) Locale.FRENCH else Locale.JAPANESE
        engine.language = locale
        engine.setPitch(1.0f)
        engine.setSpeechRate(if (slow) 0.72f else 1.0f)
        val spoken = if (lang == Lang.JP) stripJpFurigana(text) else text
        engine.speak(spoken, TextToSpeech.QUEUE_FLUSH, null, "spark_${System.nanoTime()}")
    }
}
