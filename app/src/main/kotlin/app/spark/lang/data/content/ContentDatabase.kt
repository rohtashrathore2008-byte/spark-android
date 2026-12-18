package app.spark.lang.data.content

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import app.spark.lang.core.domain.Lang
import app.spark.lang.core.domain.PassageItem
import app.spark.lang.core.domain.PassageQuestion
import app.spark.lang.core.domain.PathStepInfo
import app.spark.lang.core.domain.SyllabusLevelInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.io.InputStream
import javax.inject.Inject
import javax.inject.Singleton

data class SentenceRow(
    val id: Int,
    val lang: String,
    val text: String,
    val eng: String,
    val level: String,
    val audioId: Int?,
)

data class VocabRow(
    val lang: String,
    val level: String,
    val word: String,
    val reading: String,
    val meaning: String,
    val rank: Int,
)

data class KanjiRow(
    val k: String,
    val level: String,
    val onReadings: String,
    val kunReadings: String,
    val meanings: String,
    val strokeCount: Int,
)

data class KanaRow(
    val id: String,
    val setId: String,
    val script: String,
    val setTitle: String,
    val ord: Int,
    val ch: String,
    val romaji: String,
    val mnemonic: String,
    val words: List<List<String>>,
)

data class PhonicRow(
    val id: String,
    val setId: String,
    val setTitle: String,
    val ord: Int,
    val pattern: String,
    val soundGuide: String,
    val examples: String,
)

data class FrVerbRow(
    val infinitive: String,
    val eng: String,
    val tense: String,
    val forms: List<String>,
)

data class LevelCounts(
    val sentenceCount: Int,
    val audioCount: Int,
    val vocabCount: Int,
    val kanjiCount: Int,
)

@Singleton
class ContentDatabase internal constructor(
    private val context: Context,
    private val openAsset: () -> InputStream,
) {
    @Inject
    constructor(@ApplicationContext context: Context) : this(
        context = context,
        openAsset = { context.assets.open("spark_content.sqlite") },
    )
    private val json = Json { ignoreUnknownKeys = true }
    private val mutex = Mutex()
    @Volatile
    private var db: SQLiteDatabase? = null

    private suspend fun ensureDb(): SQLiteDatabase = mutex.withLock {
        db?.let { if (it.isOpen) return@withLock it }
        withContext(Dispatchers.IO) {
            val target = File(context.noBackupFilesDir, "spark_content_v1.sqlite")
            if (!target.exists() || target.length() < 1_000_000L) {
                target.parentFile?.mkdirs()
                val tmp = File(context.noBackupFilesDir, "spark_content_v1.sqlite.tmp")
                if (tmp.exists()) tmp.delete()
                openAsset().use { raw ->
                    tmp.outputStream().use { out ->
                        raw.copyTo(out, 64 * 1024)
                    }
                }
                if (target.exists()) target.delete()
                tmp.renameTo(target)
            }
            val opened = SQLiteDatabase.openDatabase(
                target.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY,
            )
            db = opened
            opened
        }
    }

    suspend fun getLevelCounts(lang: Lang, level: String): LevelCounts = withContext(Dispatchers.IO) {
        val d = ensureDb()
        var sCount = 0
        var aCount = 0
        d.rawQuery(
            "SELECT COUNT(*), COALESCE(SUM(CASE WHEN audio_id IS NOT NULL THEN 1 ELSE 0 END), 0) FROM sentences WHERE lang=? AND level=?",
            arrayOf(lang.code, level)
        ).use { c ->
            if (c.moveToFirst()) {
                sCount = c.getInt(0)
                aCount = c.getInt(1)
            }
        }
        var vCount = 0
        d.rawQuery(
            "SELECT COUNT(*) FROM vocab WHERE lang=? AND level=?",
            arrayOf(lang.code, level)
        ).use { c ->
            if (c.moveToFirst()) vCount = c.getInt(0)
        }
        var kCount = 0
        if (lang == Lang.JP) {
            d.rawQuery("SELECT COUNT(*) FROM kanji WHERE level=?", arrayOf(level)).use { c ->
                if (c.moveToFirst()) kCount = c.getInt(0)
            }
        }
        LevelCounts(sCount, aCount, vCount, kCount)
    }

    suspend fun sampleSentences(
        lang: Lang,
        level: String,
        limit: Int = 180,
        requireAudio: Boolean = false,
    ): List<SentenceRow> = withContext(Dispatchers.IO) {
        val d = ensureDb()
        val audioClause = if (requireAudio) " AND audio_id IS NOT NULL" else ""
        val sql = "SELECT id, lang, text, eng, level, audio_id FROM sentences WHERE lang=? AND level=?$audioClause ORDER BY RANDOM() LIMIT ?"
        val out = ArrayList<SentenceRow>(limit)
        d.rawQuery(sql, arrayOf(lang.code, level, limit.toString())).use { c ->
            while (c.moveToNext()) {
                out.add(
                    SentenceRow(
                        id = c.getInt(0),
                        lang = c.getString(1),
                        text = c.getString(2),
                        eng = c.getString(3),
                        level = c.getString(4),
                        audioId = if (c.isNull(5)) null else c.getInt(5),
                    )
                )
            }
        }
        out
    }

    suspend fun findExampleSentenceForWord(lang: Lang, level: String, word: String): SentenceRow? =
        withContext(Dispatchers.IO) {
            val d = ensureDb()
            val sql = if (lang == Lang.FR) {
                "SELECT id, lang, text, eng, level, audio_id FROM sentences WHERE lang=? AND level=? AND LOWER(text) LIKE ? ORDER BY LENGTH(text) ASC LIMIT 1"
            } else {
                "SELECT id, lang, text, eng, level, audio_id FROM sentences WHERE lang=? AND level=? AND text LIKE ? ORDER BY LENGTH(text) ASC LIMIT 1"
            }
            val pat = if (lang == Lang.FR) "% ${word.lowercase()} %" else "%$word%"
            d.rawQuery(sql, arrayOf(lang.code, level, pat)).use { c ->
                if (c.moveToFirst()) {
                    return@withContext SentenceRow(
                        id = c.getInt(0),
                        lang = c.getString(1),
                        text = c.getString(2),
                        eng = c.getString(3),
                        level = c.getString(4),
                        audioId = if (c.isNull(5)) null else c.getInt(5),
                    )
                }
            }
            // Fallback across all levels if exact level didn't match
            val fallbackSql = "SELECT id, lang, text, eng, level, audio_id FROM sentences WHERE lang=? AND LOWER(text) LIKE ? ORDER BY LENGTH(text) ASC LIMIT 1"
            d.rawQuery(fallbackSql, arrayOf(lang.code, "%${word.lowercase()}%")).use { c ->
                if (c.moveToFirst()) {
                    return@withContext SentenceRow(
                        id = c.getInt(0),
                        lang = c.getString(1),
                        text = c.getString(2),
                        eng = c.getString(3),
                        level = c.getString(4),
                        audioId = if (c.isNull(5)) null else c.getInt(5),
                    )
                }
            }
            null
        }

    suspend fun sampleVocab(lang: Lang, level: String, limit: Int = 80): List<VocabRow> =
        withContext(Dispatchers.IO) {
            val d = ensureDb()
            val out = ArrayList<VocabRow>(limit)
            d.rawQuery(
                "SELECT lang, level, word, reading, meaning, rank FROM vocab WHERE lang=? AND level=? AND word != '' ORDER BY RANDOM() LIMIT ?",
                arrayOf(lang.code, level, limit.toString())
            ).use { c ->
                while (c.moveToNext()) {
                    out.add(VocabRow(c.getString(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4), c.getInt(5)))
                }
            }
            out
        }

    suspend fun sampleKanji(level: String, limit: Int = 60): List<KanjiRow> =
        withContext(Dispatchers.IO) {
            val d = ensureDb()
            val out = ArrayList<KanjiRow>(limit)
            d.rawQuery(
                "SELECT k, level, on_readings, kun_readings, meanings, stroke_count FROM kanji WHERE level=? AND meanings != '' ORDER BY RANDOM() LIMIT ?",
                arrayOf(level, limit.toString())
            ).use { c ->
                while (c.moveToNext()) {
                    out.add(KanjiRow(c.getString(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4), c.getInt(5)))
                }
            }
            out
        }

    suspend fun findVocabContainingChar(charStr: String, limit: Int = 2): List<VocabRow> =
        withContext(Dispatchers.IO) {
            val d = ensureDb()
            val out = ArrayList<VocabRow>(limit)
            d.rawQuery(
                "SELECT lang, level, word, reading, meaning, rank FROM vocab WHERE lang='jp' AND word LIKE ? LIMIT ?",
                arrayOf("%$charStr%", limit.toString())
            ).use { c ->
                while (c.moveToNext()) {
                    out.add(VocabRow(c.getString(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4), c.getInt(5)))
                }
            }
            out
        }

    suspend fun getAllKana(): List<KanaRow> = withContext(Dispatchers.IO) {
        val d = ensureDb()
        val out = mutableListOf<KanaRow>()
        d.rawQuery("SELECT id, set_id, script, set_title, ord, ch, romaji, mnemonic, words_json FROM kana ORDER BY ord", null).use { c ->
            while (c.moveToNext()) {
                val arr = json.parseToJsonElement(c.getString(8)).jsonArray
                val words = arr.map { el -> el.jsonArray.map { it.jsonPrimitive.content } }
                out.add(KanaRow(c.getString(0), c.getString(1), c.getString(2), c.getString(3), c.getInt(4), c.getString(5), c.getString(6), c.getString(7), words))
            }
        }
        out
    }

    suspend fun getAllPhonics(): List<PhonicRow> = withContext(Dispatchers.IO) {
        val d = ensureDb()
        val out = mutableListOf<PhonicRow>()
        d.rawQuery("SELECT id, set_id, set_title, ord, pattern, sound_guide, examples FROM phonics ORDER BY ord", null).use { c ->
            while (c.moveToNext()) {
                out.add(PhonicRow(c.getString(0), c.getString(1), c.getString(2), c.getInt(3), c.getString(4), c.getString(5), c.getString(6)))
            }
        }
        out
    }

    suspend fun getAllFrVerbs(): List<FrVerbRow> = withContext(Dispatchers.IO) {
        val d = ensureDb()
        val out = mutableListOf<FrVerbRow>()
        d.rawQuery("SELECT infinitive, eng, tense, forms_json FROM fr_verbs", null).use { c ->
            while (c.moveToNext()) {
                val forms = json.parseToJsonElement(c.getString(3)).jsonArray.map { it.jsonPrimitive.content }
                out.add(FrVerbRow(c.getString(0), c.getString(1), c.getString(2), forms))
            }
        }
        out
    }

    suspend fun getPassages(lang: Lang): List<PassageItem> = withContext(Dispatchers.IO) {
        val d = ensureDb()
        val out = mutableListOf<PassageItem>()
        d.rawQuery(
            "SELECT id, lang, mode, level, kind, title, lines_json, glossary_json, translation, questions_json FROM passages WHERE lang=?",
            arrayOf(lang.code)
        ).use { c ->
            while (c.moveToNext()) {
                val lines = json.parseToJsonElement(c.getString(6)).jsonArray.map { it.jsonPrimitive.content }
                val gObj = json.parseToJsonElement(c.getString(7)).jsonObject
                val glossary = gObj.entries.associate { it.key to it.value.jsonPrimitive.content }
                val qArr = json.parseToJsonElement(c.getString(9)).jsonArray
                val questions = qArr.map { qEl ->
                    parseQuestion(qEl.jsonObject)
                }
                out.add(
                    PassageItem(
                        id = c.getString(0),
                        lang = Lang.fromCode(c.getString(1)),
                        mode = c.getString(2),
                        level = c.getString(3),
                        kind = c.getString(4),
                        title = c.getString(5),
                        lines = lines,
                        glossary = glossary,
                        translation = c.getString(8),
                        questions = questions,
                    )
                )
            }
        }
        out
    }

    private fun parseQuestion(obj: JsonObject): PassageQuestion {
        val rawPrompt = obj["prompt"]?.jsonPrimitive?.content ?: ""
        val expected = obj["expected"]?.jsonPrimitive?.content ?: "a"
        val hint = obj["hint"]?.jsonPrimitive?.content ?: ""
        val solution = obj["solution"]?.jsonPrimitive?.content ?: ""

        // Extract bracketed options like `[a] Opt 1   [b] Opt 2   [c] Opt 3`
        val splitIdx = rawPrompt.indexOf("[a]")
        val stem = if (splitIdx > 0) rawPrompt.substring(0, splitIdx).trim() else rawPrompt
        val optMatches = Regex("\\[([a-d])\\]\\s*([^\\[]+)").findAll(rawPrompt).toList()
        val options = optMatches.map { it.groupValues[2].trim() }
        val expIdx = optMatches.indexOfFirst { it.groupValues[1].equals(expected.trim(), ignoreCase = true) }
            .coerceAtLeast(0)

        return PassageQuestion(
            type = obj["type"]?.jsonPrimitive?.content ?: "choice",
            prompt = stem,
            options = if (options.isNotEmpty()) options else listOf("True", "False"),
            correctIndex = if (options.isNotEmpty()) expIdx else 0,
            hint = hint,
            solution = solution,
        )
    }

    suspend fun getSyllabusLevels(lang: Lang): List<SyllabusLevelInfo> = withContext(Dispatchers.IO) {
        val d = ensureDb()
        val out = mutableListOf<SyllabusLevelInfo>()
        d.rawQuery(
            "SELECT lang, level, exam, guided_hours, can_do_json, grammar_json FROM syllabus_levels WHERE lang=?",
            arrayOf(lang.code)
        ).use { c ->
            while (c.moveToNext()) {
                val canDo = json.parseToJsonElement(c.getString(4)).jsonArray.map { it.jsonPrimitive.content }
                val grammar = json.parseToJsonElement(c.getString(5)).jsonArray.map { it.jsonPrimitive.content }
                out.add(SyllabusLevelInfo(Lang.fromCode(c.getString(0)), c.getString(1), c.getString(2), c.getString(3), canDo, grammar))
            }
        }
        out
    }

    suspend fun getPathSteps(lang: Lang): List<PathStepInfo> = withContext(Dispatchers.IO) {
        val d = ensureDb()
        val out = mutableListOf<PathStepInfo>()
        d.rawQuery(
            "SELECT lang, step_num, step_id, chapter, kind, title, why, est_min, tag FROM path_steps WHERE lang=? ORDER BY step_num",
            arrayOf(lang.code)
        ).use { c ->
            while (c.moveToNext()) {
                out.add(
                    PathStepInfo(
                        lang = Lang.fromCode(c.getString(0)),
                        stepNum = c.getInt(1),
                        stepId = c.getString(2),
                        chapter = c.getString(3),
                        kind = c.getString(4),
                        title = c.getString(5),
                        why = c.getString(6),
                        estMin = c.getInt(7),
                        tag = c.getString(8),
                    )
                )
            }
        }
        out
    }
}
