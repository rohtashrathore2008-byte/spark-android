package app.spark.lang.audio

import android.content.Context
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.speech.tts.TextToSpeech
import app.spark.lang.core.domain.Lang
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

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

    init {
        tts = TextToSpeech(context) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
        }
    }

    fun stop() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        runCatching { tts?.stop() }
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
        engine.setSpeechRate(if (slow) 0.72f else 1.0f)
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "spark_${System.nanoTime()}")
    }
}
