package app.spark.lang.data.content

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import app.spark.lang.core.domain.ConceptBlueprint
import app.spark.lang.core.domain.ContrastPair
import app.spark.lang.core.domain.DialogueTurn
import app.spark.lang.core.domain.GuidedUnit
import app.spark.lang.core.domain.Lang
import app.spark.lang.core.domain.LessonBrick
import app.spark.lang.core.domain.LessonBuildItem
import app.spark.lang.core.domain.LessonCheckout
import app.spark.lang.core.domain.LessonDialogue
import app.spark.lang.core.domain.LtDrillItem
import app.spark.lang.core.domain.LtTrackItem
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
    @Volatile
    private var jpReadingDict: List<Pair<String, String>>? = null

    private suspend fun ensureDb(): SQLiteDatabase = mutex.withLock {
        db?.let { if (it.isOpen) return@withLock it }
        withContext(Dispatchers.IO) {
            for (staleName in listOf("spark_content_v1.sqlite", "spark_content_v2.sqlite")) {
                val stale = File(context.noBackupFilesDir, staleName)
                if (stale.exists()) runCatching { stale.delete() }
            }
            val target = File(context.noBackupFilesDir, "spark_content_v3.sqlite")
            if (!target.exists() || target.length() < 1_000_000L) {
                target.parentFile?.mkdirs()
                val tmp = File(context.noBackupFilesDir, "spark_content_v3.sqlite.tmp")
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

    suspend fun getGuidedUnits(lang: Lang): List<GuidedUnit> = withContext(Dispatchers.IO) {
        val d = ensureDb()
        val out = mutableListOf<GuidedUnit>()
        d.rawQuery(
            "SELECT payload_json FROM guided_units WHERE lang=? ORDER BY ord ASC",
            arrayOf(lang.code)
        ).use { c ->
            while (c.moveToNext()) {
                out.add(parseGuidedUnit(c.getString(0)))
            }
        }
        out
    }

    suspend fun getGuidedUnit(id: String): GuidedUnit? = withContext(Dispatchers.IO) {
        val d = ensureDb()
        d.rawQuery(
            "SELECT payload_json FROM guided_units WHERE id=? LIMIT 1",
            arrayOf(id)
        ).use { c ->
            if (c.moveToFirst()) parseGuidedUnit(c.getString(0)) else null
        }
    }

    private fun parseGuidedUnit(payloadJson: String): GuidedUnit {
        val obj = json.parseToJsonElement(payloadJson).jsonObject
        val bricks = obj["bricks"]!!.jsonArray.map { el ->
            val b = el.jsonObject
            LessonBrick(
                display = b["display"]?.jsonPrimitive?.content ?: "",
                reading = b["reading"]?.jsonPrimitive?.content ?: "",
                meaning = b["meaning"]?.jsonPrimitive?.content ?: "",
                literal = b["literal"]?.jsonPrimitive?.content ?: "",
                audioText = b["audioText"]?.jsonPrimitive?.content ?: "",
                category = b["category"]?.jsonPrimitive?.content ?: "vocab",
                tokens = b["tokens"]?.jsonArray?.map { it.jsonPrimitive.content } ?: emptyList(),
            )
        }
        val bpObj = obj["blueprint"]!!.jsonObject
        val blueprint = ConceptBlueprint(
            headline = bpObj["headline"]?.jsonPrimitive?.content ?: "",
            bullets = bpObj["bullets"]?.jsonArray?.map { it.jsonPrimitive.content } ?: emptyList(),
            contrasts = bpObj["contrasts"]?.jsonArray?.map { el ->
                val cp = el.jsonObject
                ContrastPair(
                    left = cp["left"]?.jsonPrimitive?.content ?: "",
                    right = cp["right"]?.jsonPrimitive?.content ?: "",
                    note = cp["note"]?.jsonPrimitive?.content ?: "",
                    audioText = cp["audioText"]?.jsonPrimitive?.content ?: "",
                )
            } ?: emptyList(),
        )
        val builds = obj["builds"]!!.jsonArray.map { el ->
            val b = el.jsonObject
            val glossObj = b["gloss"]?.jsonObject
            LessonBuildItem(
                kind = b["kind"]?.jsonPrimitive?.content ?: "tiles",
                promptEn = b["promptEn"]?.jsonPrimitive?.content ?: "",
                target = b["target"]?.jsonPrimitive?.content ?: "",
                tokens = b["tokens"]?.jsonArray?.map { it.jsonPrimitive.content } ?: emptyList(),
                distractors = b["distractors"]?.jsonArray?.map { it.jsonPrimitive.content } ?: emptyList(),
                accepted = b["accepted"]?.jsonArray?.map { it.jsonPrimitive.content } ?: emptyList(),
                hint = b["hint"]?.jsonPrimitive?.content ?: "",
                explanation = b["explanation"]?.jsonPrimitive?.content ?: "",
                gloss = glossObj?.entries?.associate { it.key to it.value.jsonPrimitive.content } ?: emptyMap(),
            )
        }
        val dlgObj = obj["dialogue"]!!.jsonObject
        val dialogue = LessonDialogue(
            title = dlgObj["title"]?.jsonPrimitive?.content ?: "",
            plays = dlgObj["plays"]?.jsonPrimitive?.intOrNull ?: 2,
            turns = dlgObj["turns"]?.jsonArray?.map { el ->
                val t = el.jsonObject
                DialogueTurn(
                    speaker = t["speaker"]?.jsonPrimitive?.content ?: "",
                    text = t["text"]?.jsonPrimitive?.content ?: "",
                    tokens = t["tokens"]?.jsonArray?.map { it.jsonPrimitive.content } ?: emptyList(),
                    eng = t["eng"]?.jsonPrimitive?.content ?: "",
                )
            } ?: emptyList(),
            questions = dlgObj["questions"]?.jsonArray?.map { el ->
                val q = el.jsonObject
                PassageQuestion(
                    type = "choice",
                    prompt = q["prompt"]?.jsonPrimitive?.content ?: "",
                    options = q["options"]?.jsonArray?.map { it.jsonPrimitive.content } ?: emptyList(),
                    correctIndex = q["correctIndex"]?.jsonPrimitive?.intOrNull ?: 0,
                    hint = "",
                    solution = q["explanation"]?.jsonPrimitive?.content ?: "",
                )
            } ?: emptyList(),
        )
        val coObj = obj["checkout"]!!.jsonObject
        val coGloss = coObj["gloss"]?.jsonObject
        val checkout = LessonCheckout(
            scenario = coObj["scenario"]?.jsonPrimitive?.content ?: "",
            promptEn = coObj["promptEn"]?.jsonPrimitive?.content ?: "",
            tokens = coObj["tokens"]?.jsonArray?.map { it.jsonPrimitive.content } ?: emptyList(),
            distractors = coObj["distractors"]?.jsonArray?.map { it.jsonPrimitive.content } ?: emptyList(),
            accepted = coObj["accepted"]?.jsonArray?.map { it.jsonPrimitive.content } ?: emptyList(),
            sample = coObj["sample"]?.jsonPrimitive?.content ?: "",
            hint = coObj["hint"]?.jsonPrimitive?.content ?: "",
            gloss = coGloss?.entries?.associate { it.key to it.value.jsonPrimitive.content } ?: emptyMap(),
        )
        return GuidedUnit(
            id = obj["id"]!!.jsonPrimitive.content,
            lang = Lang.fromCode(obj["lang"]!!.jsonPrimitive.content),
            level = obj["level"]!!.jsonPrimitive.content,
            ord = obj["ord"]!!.jsonPrimitive.intOrNull ?: 1,
            chapter = obj["chapter"]!!.jsonPrimitive.content,
            title = obj["title"]!!.jsonPrimitive.content,
            subtitle = obj["subtitle"]!!.jsonPrimitive.content,
            estMin = obj["estMin"]?.jsonPrimitive?.intOrNull ?: 7,
            ltTracks = obj["ltTracks"]?.jsonArray?.mapNotNull { it.jsonPrimitive.intOrNull } ?: emptyList(),
            bricks = bricks,
            blueprint = blueprint,
            builds = builds,
            dialogue = dialogue,
            checkout = checkout,
        )
    }

    suspend fun getLtTracks(): List<LtTrackItem> = withContext(Dispatchers.IO) {
        val d = ensureDb()
        val out = mutableListOf<LtTrackItem>()
        d.rawQuery(
            "SELECT track_num, id, title, focus, linked_unit_id, duration_sec, lq_object, lq_bytes, hq_object, drills_json FROM lt_tracks ORDER BY track_num ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val drills = json.parseToJsonElement(c.getString(9)).jsonArray.map { el ->
                    val o = el.jsonObject
                    LtDrillItem(
                        kind = o["kind"]?.jsonPrimitive?.content ?: "tiles",
                        promptEn = o["promptEn"]?.jsonPrimitive?.content ?: "",
                        target = o["target"]?.jsonPrimitive?.content ?: "",
                        tokens = o["tokens"]?.jsonArray?.map { it.jsonPrimitive.content } ?: emptyList(),
                        distractors = o["distractors"]?.jsonArray?.map { it.jsonPrimitive.content } ?: emptyList(),
                        accepted = o["accepted"]?.jsonArray?.map { it.jsonPrimitive.content } ?: emptyList(),
                        hint = o["hint"]?.jsonPrimitive?.content ?: "",
                    )
                }
                out.add(
                    LtTrackItem(
                        trackNum = c.getInt(0),
                        id = c.getString(1),
                        title = c.getString(2),
                        focus = c.getString(3),
                        linkedUnitId = c.getString(4),
                        durationSec = c.getInt(5),
                        lqObject = c.getString(6),
                        lqBytes = c.getLong(7),
                        hqObject = c.getString(8),
                        drills = drills,
                    )
                )
            }
        }
        out
    }

    suspend fun lookupWordGloss(lang: Lang, rawToken: String): String? = withContext(Dispatchers.IO) {
        val clean = rawToken.trim().trim('.', ',', '!', '?', ':', ';', '«', '»', '"', '\'', '(', ')', '。', '、', '？', '！', '「', '」')
        if (clean.isEmpty()) return@withContext null
        val d = ensureDb()
        if (lang == Lang.FR) {
            d.rawQuery(
                "SELECT word, meaning, level FROM vocab WHERE lang='fr' AND lower(word)=lower(?) LIMIT 1",
                arrayOf(clean)
            ).use { c ->
                if (c.moveToFirst()) return@withContext "${c.getString(0)} — ${c.getString(1)} (${c.getString(2)})"
            }
            // Check irregular/regular verbs
            d.rawQuery("SELECT infinitive, eng, tense, forms_json FROM fr_verbs", null).use { c ->
                while (c.moveToNext()) {
                    val forms = c.getString(3)
                    if (forms.contains("\"$clean\"", ignoreCase = true)) {
                        return@withContext "$clean -> ${c.getString(0)} (${c.getString(1)}, ${c.getString(2)})"
                    }
                }
            }
        } else {
            d.rawQuery(
                "SELECT word, reading, meaning, level FROM vocab WHERE lang='jp' AND (word=? OR reading=?) LIMIT 1",
                arrayOf(clean, clean)
            ).use { c ->
                if (c.moveToFirst()) {
                    val r = c.getString(1)
                    val disp = if (r.isNotBlank() && r != c.getString(0)) "${c.getString(0)} ($r)" else c.getString(0)
                    return@withContext "$disp — ${c.getString(2)} (${c.getString(3)})"
                }
            }
            if (clean.length == 1) {
                d.rawQuery(
                    "SELECT k, kun_readings, on_readings, meanings, level FROM kanji WHERE k=? LIMIT 1",
                    arrayOf(clean)
                ).use { c ->
                    if (c.moveToFirst()) {
                        val rd = listOf(c.getString(1), c.getString(2)).filter { it.isNotBlank() }.joinToString(" / ")
                        return@withContext "${c.getString(0)} [$rd] — ${c.getString(3)} (${c.getString(4)})"
                    }
                }
            }
        }
        null
    }

    suspend fun getVocabUpToLevel(lang: Lang, levels: List<String>, limitPerLevel: Int = 900): List<VocabRow> =
        withContext(Dispatchers.IO) {
            val d = ensureDb()
            val out = mutableListOf<VocabRow>()
            for (lvl in levels) {
                d.rawQuery(
                    "SELECT lang, level, word, reading, meaning, rank FROM vocab WHERE lang=? AND level=? ORDER BY rank ASC LIMIT ?",
                    arrayOf(lang.code, lvl, limitPerLevel.toString())
                ).use { c ->
                    while (c.moveToNext()) {
                        out.add(VocabRow(c.getString(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4), c.getInt(5)))
                    }
                }
            }
            out
        }

    suspend fun getKanjiByLevel(level: String): List<KanjiRow> = withContext(Dispatchers.IO) {
        val d = ensureDb()
        val out = mutableListOf<KanjiRow>()
        d.rawQuery(
            "SELECT k, level, on_readings, kun_readings, meanings, stroke_count FROM kanji WHERE level=? ORDER BY ROWID ASC",
            arrayOf(level)
        ).use { c ->
            while (c.moveToNext()) {
                out.add(KanjiRow(c.getString(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4), c.getInt(5)))
            }
        }
        out
    }

    suspend fun annotateJapaneseFurigana(lines: List<String>): List<String> = withContext(Dispatchers.IO) {
        if (lines.isEmpty()) return@withContext emptyList()
        val dict = getOrLoadJpReadingDict()
        lines.map { line ->
            if (!line.any { it in '\u4e00'..'\u9fff' }) return@map line
            val sb = StringBuilder(line.length + 24)
            val seenInLine = HashSet<String>()
            var idx = 0
            while (idx < line.length) {
                val ch = line[idx]
                if (ch !in '\u4e00'..'\u9fff') {
                    sb.append(ch)
                    idx++
                    continue
                }
                // Check longest compound match first
                var matched: Pair<String, String>? = null
                for ((word, reading) in dict) {
                    if (word.length <= line.length - idx && line.regionMatches(idx, word, 0, word.length)) {
                        val nextIdx = idx + word.length
                        val alreadyAnnotated = nextIdx < line.length && (line[nextIdx] == '(' || line[nextIdx] == '（')
                        if (!alreadyAnnotated) {
                            matched = word to reading
                        }
                        break
                    }
                }
                if (matched != null) {
                    val (word, reading) = matched
                    sb.append(word)
                    if (seenInLine.add(word)) {
                        sb.append('(').append(reading).append(')')
                    }
                    idx += word.length
                } else {
                    sb.append(ch)
                    idx++
                }
            }
            sb.toString()
        }
    }

    private suspend fun getOrLoadJpReadingDict(): List<Pair<String, String>> {
        jpReadingDict?.let { return it }
        val d = ensureDb()
        val map = LinkedHashMap<String, String>(12_000)
        d.rawQuery(
            "SELECT word, reading FROM vocab WHERE lang='jp' AND reading != '' AND word != reading ORDER BY rank ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val w = c.getString(0).trim()
                val r = c.getString(1).trim()
                if (w.length in 1..8 && w.any { it in '\u4e00'..'\u9fff' } && r.isNotEmpty()) {
                    map.putIfAbsent(w, r)
                }
            }
        }
        d.rawQuery("SELECT k, kun_readings, on_readings FROM kanji", null).use { c ->
            while (c.moveToNext()) {
                val k = c.getString(0).trim()
                if (k.length == 1 && !map.containsKey(k)) {
                    val raw = c.getString(1).ifBlank { c.getString(2) }
                        .split(',', '、', ' ').firstOrNull { it.isNotBlank() }
                        ?.substringBefore('.')
                        ?.replace("-", "")
                        ?.trim()
                        .orEmpty()
                    if (raw.isNotEmpty()) map[k] = raw
                }
            }
        }
        val sorted = map.entries
            .sortedByDescending { it.key.length }
            .map { it.key to it.value }
        jpReadingDict = sorted
        return sorted
    }
}
