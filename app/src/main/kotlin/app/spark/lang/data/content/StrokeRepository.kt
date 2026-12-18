package app.spark.lang.data.content

import android.content.Context
import app.spark.lang.core.domain.StrokeCharacterSpec
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.InputStream
import javax.inject.Inject
import javax.inject.Singleton

private data class RawStrokeEntry(
    val strokes: List<String>,
    val radicals: List<String>,
)

@Singleton
class StrokeRepository(
    private val context: Context,
    private val contentDb: ContentDatabase,
    private val openStrokeAsset: () -> InputStream,
) {
    @Inject
    constructor(
        @ApplicationContext context: Context,
        contentDb: ContentDatabase,
    ) : this(context, contentDb, { context.assets.open("stroke_data.json") })

    private val json = Json { ignoreUnknownKeys = true }
    private val mutex = Mutex()
    @Volatile
    private var cache: Map<String, RawStrokeEntry>? = null

    private suspend fun ensureLoaded(): Map<String, RawStrokeEntry> = mutex.withLock {
        cache?.let { return@withLock it }
        withContext(Dispatchers.IO) {
            val rawText = openStrokeAsset().bufferedReader(Charsets.UTF_8).use { it.readText() }
            val root = json.parseToJsonElement(rawText).jsonObject
            val charsObj = root["chars"]?.jsonObject ?: return@withContext emptyMap()
            val out = HashMap<String, RawStrokeEntry>(charsObj.size)
            for ((k, v) in charsObj) {
                val obj = v.jsonObject
                val strokes = obj["s"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty()
                val radicals = obj["r"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty()
                if (strokes.isNotEmpty()) {
                    out[k] = RawStrokeEntry(strokes, radicals)
                }
            }
            cache = out
            out
        }
    }

    suspend fun getDeck(deckKey: String, limit: Int = 40): List<StrokeCharacterSpec> {
        val strokeMap = ensureLoaded()
        return when (deckKey) {
            "Hiragana", "Katakana" -> {
                val rows = contentDb.getAllKana().filter { it.script == deckKey && it.ch.length == 1 }
                val seen = HashSet<String>()
                rows.mapNotNull { row ->
                    if (!seen.add(row.ch)) return@mapNotNull null
                    val entry = strokeMap[row.ch] ?: return@mapNotNull null
                    StrokeCharacterSpec(
                        char = row.ch,
                        reading = row.romaji,
                        meaning = row.mnemonic,
                        level = deckKey,
                        radicals = emptyList(),
                        strokesSvg = entry.strokes,
                    )
                }.take(limit)
            }
            else -> {
                val kanjiRows = contentDb.getKanjiByLevel(deckKey)
                kanjiRows.mapNotNull { row ->
                    val entry = strokeMap[row.k] ?: return@mapNotNull null
                    val rd = listOf(row.kunReadings, row.onReadings).filter { it.isNotBlank() }.joinToString(" / ")
                    StrokeCharacterSpec(
                        char = row.k,
                        reading = rd,
                        meaning = row.meanings,
                        level = row.level,
                        radicals = entry.radicals,
                        strokesSvg = entry.strokes,
                    )
                }.take(limit)
            }
        }
    }
}
