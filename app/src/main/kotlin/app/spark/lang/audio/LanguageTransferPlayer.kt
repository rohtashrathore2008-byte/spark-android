package app.spark.lang.audio

import android.content.Context
import android.media.MediaPlayer
import android.media.PlaybackParams
import app.spark.lang.core.domain.LtTrackItem
import app.spark.lang.data.user.LtProgressDao
import app.spark.lang.data.user.LtTrackProgressEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class LtPlayerUiState(
    val activeTrack: LtTrackItem? = null,
    val isPlaying: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val speed: Float = 1.0f,
    val error: String? = null,
)

@Singleton
class LanguageTransferPlayer @Inject constructor(
    @ApplicationContext private val context: Context,
    private val ltProgressDao: LtProgressDao,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val client = OkHttpClient.Builder().build()
    private val audioDir = File(context.noBackupFilesDir, "lt_audio").apply { mkdirs() }

    private val _state = MutableStateFlow(LtPlayerUiState())
    val state: StateFlow<LtPlayerUiState> = _state.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var downloadJob: Job? = null

    fun localFileFor(track: LtTrackItem): File = File(audioDir, "${track.id}.mp4")

    fun isCached(track: LtTrackItem): Boolean {
        val f = localFileFor(track)
        return f.exists() && f.length() > 100_000L
    }

    fun selectAndToggle(track: LtTrackItem) {
        val cur = _state.value
        if (cur.activeTrack?.trackNum == track.trackNum && mediaPlayer != null) {
            togglePlayPause()
            return
        }
        loadAndPlay(track)
    }

    fun loadAndPlay(track: LtTrackItem) {
        stopInternal(savePosition = true)
        downloadJob?.cancel()
        _state.update {
            it.copy(
                activeTrack = track,
                isPlaying = false,
                isDownloading = !isCached(track),
                downloadProgress = if (isCached(track)) 1f else 0f,
                positionMs = 0L,
                durationMs = track.durationSec * 1000L,
                error = null,
            )
        }
        downloadJob = scope.launch {
            val saved = ltProgressDao.get(track.trackNum)
            val file = ensureDownloaded(track)
            if (file == null) {
                _state.update {
                    it.copy(
                        isDownloading = false,
                        error = "Could not download track audio (check Wi-Fi).",
                    )
                }
                return@launch
            }
            ltProgressDao.upsert(
                LtTrackProgressEntity(
                    trackNum = track.trackNum,
                    positionMs = saved?.positionMs ?: 0L,
                    durationMs = saved?.durationMs?.takeIf { d -> d > 0 } ?: (track.durationSec * 1000L),
                    completed = saved?.completed ?: false,
                    cachedBytes = file.length(),
                    updatedEpochMs = System.currentTimeMillis(),
                )
            )
            startMediaPlayer(track, file, saved?.positionMs ?: 0L)
        }
    }

    private suspend fun ensureDownloaded(track: LtTrackItem): File? = withContext(Dispatchers.IO) {
        val target = localFileFor(track)
        if (target.exists() && target.length() > 100_000L) return@withContext target
        val tmp = File(audioDir, "${track.id}.mp4.tmp")
        if (tmp.exists()) tmp.delete()
        val url = "https://downloads.languagetransfer.org/cas/${track.lqObject}"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "spark-languages-android/0.2")
            .build()
        runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val body = resp.body ?: return@withContext null
                val total = body.contentLength().takeIf { it > 0 } ?: track.lqBytes.coerceAtLeast(1L)
                body.byteStream().use { input ->
                    tmp.outputStream().use { out ->
                        val buf = ByteArray(16 * 1024)
                        var copied = 0L
                        var lastEmit = 0L
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            copied += n
                            val now = System.currentTimeMillis()
                            if (now - lastEmit > 150L) {
                                lastEmit = now
                                val p = (copied.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                _state.update { it.copy(downloadProgress = p, isDownloading = true) }
                            }
                        }
                    }
                }
            }
            if (target.exists()) target.delete()
            tmp.renameTo(target)
            _state.update { it.copy(isDownloading = false, downloadProgress = 1f) }
            target
        }.getOrNull()
    }

    private fun startMediaPlayer(track: LtTrackItem, file: File, resumeMs: Long) {
        runCatching {
            val mp = MediaPlayer()
            mp.setDataSource(file.absolutePath)
            mp.prepare()
            val dur = mp.duration.toLong().coerceAtLeast(track.durationSec * 1000L)
            val startAt = if (resumeMs in 1000L until (dur - 5000L)) resumeMs else 0L
            if (startAt > 0L) mp.seekTo(startAt.toInt())
            val spd = _state.value.speed
            runCatching { mp.playbackParams = PlaybackParams().setSpeed(spd) }
            mp.setOnCompletionListener {
                scope.launch {
                    persistProgress(track.trackNum, dur, dur, forceComplete = true, cachedBytes = file.length())
                    _state.update { it.copy(isPlaying = false, positionMs = dur) }
                }
            }
            mediaPlayer = mp
            mp.start()
            _state.update {
                it.copy(
                    isDownloading = false,
                    isPlaying = true,
                    positionMs = startAt,
                    durationMs = dur,
                    error = null,
                )
            }
            startTicker(track.trackNum, file.length())
        }.onFailure {
            _state.update {
                it.copy(
                    isDownloading = false,
                    isPlaying = false,
                    error = "Playback error on ${track.title}.",
                )
            }
        }
    }

    private fun startTicker(trackNum: Int, cachedBytes: Long) {
        progressJob?.cancel()
        progressJob = scope.launch {
            var ticks = 0
            while (isActive) {
                delay(400L)
                val mp = mediaPlayer ?: break
                val playing = runCatching { mp.isPlaying }.getOrDefault(false)
                val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(_state.value.positionMs)
                val dur = runCatching { mp.duration.toLong() }.getOrDefault(_state.value.durationMs).coerceAtLeast(1L)
                _state.update { it.copy(isPlaying = playing, positionMs = pos, durationMs = dur) }
                ticks++
                if (ticks % 10 == 0 || !playing) {
                    persistProgress(trackNum, pos, dur, forceComplete = false, cachedBytes = cachedBytes)
                }
                if (!playing) break
            }
        }
    }

    fun togglePlayPause() {
        val track = _state.value.activeTrack ?: return
        val mp = mediaPlayer
        if (mp == null) {
            loadAndPlay(track)
            return
        }
        runCatching {
            if (mp.isPlaying) {
                mp.pause()
                progressJob?.cancel()
                val pos = mp.currentPosition.toLong()
                val dur = mp.duration.toLong()
                _state.update { it.copy(isPlaying = false, positionMs = pos) }
                scope.launch {
                    persistProgress(track.trackNum, pos, dur, forceComplete = false, cachedBytes = localFileFor(track).length())
                }
            } else {
                mp.start()
                _state.update { it.copy(isPlaying = true) }
                startTicker(track.trackNum, localFileFor(track).length())
            }
        }
    }

    fun seekBy(deltaMs: Long) {
        val mp = mediaPlayer ?: return
        val dur = runCatching { mp.duration.toLong() }.getOrDefault(_state.value.durationMs)
        val cur = runCatching { mp.currentPosition.toLong() }.getOrDefault(_state.value.positionMs)
        val target = (cur + deltaMs).coerceIn(0L, dur)
        runCatching { mp.seekTo(target.toInt()) }
        _state.update { it.copy(positionMs = target) }
    }

    fun seekTo(posMs: Long) {
        val mp = mediaPlayer ?: return
        val dur = runCatching { mp.duration.toLong() }.getOrDefault(_state.value.durationMs)
        val target = posMs.coerceIn(0L, dur)
        runCatching { mp.seekTo(target.toInt()) }
        _state.update { it.copy(positionMs = target) }
    }

    fun cycleSpeed() {
        val next = when (_state.value.speed) {
            1.0f -> 1.15f
            1.15f -> 0.85f
            else -> 1.0f
        }
        _state.update { it.copy(speed = next) }
        val mp = mediaPlayer ?: return
        runCatching {
            val wasPlaying = mp.isPlaying
            mp.playbackParams = PlaybackParams().setSpeed(next)
            if (!wasPlaying) mp.pause()
        }
    }

    fun stop() {
        stopInternal(savePosition = true)
    }

    fun dismiss() {
        stopInternal(savePosition = true)
        _state.update { LtPlayerUiState() }
    }

    private fun stopInternal(savePosition: Boolean) {
        progressJob?.cancel()
        val track = _state.value.activeTrack
        val mp = mediaPlayer
        if (savePosition && track != null && mp != null) {
            val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(_state.value.positionMs)
            val dur = runCatching { mp.duration.toLong() }.getOrDefault(_state.value.durationMs)
            val fLen = localFileFor(track).takeIf { it.exists() }?.length() ?: 0L
            scope.launch { persistProgress(track.trackNum, pos, dur, forceComplete = false, cachedBytes = fLen) }
        }
        runCatching {
            mp?.stop()
            mp?.release()
        }
        mediaPlayer = null
        _state.update { it.copy(isPlaying = false) }
    }

    private suspend fun persistProgress(
        trackNum: Int,
        positionMs: Long,
        durationMs: Long,
        forceComplete: Boolean,
        cachedBytes: Long,
    ) {
        val prev = ltProgressDao.get(trackNum)
        val nearEnd = durationMs > 10_000L && positionMs >= (durationMs * 0.90).toLong()
        ltProgressDao.upsert(
            LtTrackProgressEntity(
                trackNum = trackNum,
                positionMs = positionMs,
                durationMs = durationMs,
                completed = (prev?.completed == true) || forceComplete || nearEnd,
                cachedBytes = cachedBytes.coerceAtLeast(prev?.cachedBytes ?: 0L),
                updatedEpochMs = System.currentTimeMillis(),
            )
        )
    }
}
