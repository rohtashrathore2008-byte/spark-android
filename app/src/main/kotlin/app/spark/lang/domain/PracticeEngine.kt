package app.spark.lang.domain

import app.spark.lang.core.domain.AnswerNormalizer
import app.spark.lang.core.domain.DrillCard
import app.spark.lang.core.domain.FsrsCard
import app.spark.lang.core.domain.FsrsScheduler
import app.spark.lang.core.domain.GuidedUnit
import app.spark.lang.core.domain.Lang
import app.spark.lang.core.domain.LtTrackItem
import app.spark.lang.core.domain.MemoryBand
import app.spark.lang.core.domain.PoolScope
import app.spark.lang.core.domain.PracticeKind
import app.spark.lang.core.domain.PromptStyle
import app.spark.lang.core.domain.Rating
import app.spark.lang.data.content.ContentDatabase
import app.spark.lang.data.content.FrVerbRow
import app.spark.lang.data.content.SentenceRow
import app.spark.lang.data.user.ActivityDao
import app.spark.lang.data.user.DailyActivityEntity
import app.spark.lang.data.user.FsrsDao
import app.spark.lang.data.user.FsrsEntity
import app.spark.lang.data.user.StepCompletionEntity
import app.spark.lang.data.user.StepDao
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

@Singleton
class PracticeEngine @Inject constructor(
    private val contentDb: ContentDatabase,
    private val fsrsDao: FsrsDao,
    private val activityDao: ActivityDao,
    private val stepDao: StepDao,
) {
    private val frPronouns = listOf("je", "tu", "il / elle", "nous", "vous", "ils / elles")
    private val frClozeGroups = mapOf(
        "A1" to listOf(
            "Article" to listOf("un", "une", "des"),
            "Definite Article" to listOf("le", "la", "les"),
            "Preposition" to listOf("à", "de", "en", "au", "dans", "pour", "avec"),
            "Possessive" to listOf("mon", "ma", "mes", "ton", "ta", "son", "sa"),
        ),
        "A2" to listOf(
            "Partitive" to listOf("du", "de la", "des", "un", "une"),
            "Preposition" to listOf("à", "de", "en", "au", "dans", "depuis", "pendant", "chez"),
            "Relative Pronoun" to listOf("qui", "que", "où"),
            "Negation" to listOf("pas", "jamais", "plus", "rien"),
        ),
        "B1" to listOf(
            "Relative Pronoun" to listOf("qui", "que", "dont", "où"),
            "Connector" to listOf("mais", "donc", "cependant", "pourtant", "alors", "puisque"),
            "Preposition" to listOf("à", "de", "en", "pour", "par", "sans", "malgré", "depuis"),
            "Pronoun" to listOf("lui", "leur", "en", "y"),
        ),
        "B2" to listOf(
            "Relative Pronoun" to listOf("qui", "que", "dont", "où", "lequel", "laquelle"),
            "Connector" to listOf("cependant", "néanmoins", "pourtant", "donc", "quoique", "tandis que"),
            "Preposition" to listOf("malgré", "selon", "envers", "parmi", "auprès", "depuis", "sans"),
            "Pronoun" to listOf("lui", "leur", "en", "y"),
        ),
    )

    private val jpParticleRegex = Regex("([\\u4e00-\\u9fff\\u30a0-\\u30ff]{1,4})([はがをにでの])([\\u4e00-\\u9fff\\u3040-\\u30ff]{2,})")
    private val jpParticleConfusables = mapOf(
        'は' to listOf("が", "を", "に", "で"),
        'が' to listOf("は", "を", "に", "で"),
        'を' to listOf("に", "が", "で", "は"),
        'に' to listOf("で", "を", "へ", "は"),
        'で' to listOf("に", "を", "が", "は"),
        'の' to listOf("に", "と", "は", "を"),
    )

    suspend fun buildSprint(
        lang: Lang,
        level: String,
        kind: PracticeKind,
        count: Int = 10,
        scope: PoolScope = PoolScope.STRICT_UNLOCKED,
        random: Random = Random.Default,
    ): List<DrillCard> {
        return when (kind) {
            PracticeKind.TODAY_MIX -> buildTodayMix(lang, level, count, scope, random)
            PracticeKind.I_PLUS_ONE -> buildIPlusOneSentences(lang, level, count, listeningOnly = false, scope = scope, random = random)
            PracticeKind.LISTENING -> buildIPlusOneSentences(lang, level, count, listeningOnly = true, scope = scope, random = random)
            PracticeKind.GRAMMAR_CLOZE -> if (lang == Lang.FR) {
                buildFrCloze(level, count, random)
            } else {
                buildJpParticles(level, count, random)
            }
            PracticeKind.VERBS_OR_KANJI -> if (lang == Lang.FR) {
                buildFrVerbs(level, count, random)
            } else {
                buildJpKanji(level, count, random)
            }
            PracticeKind.VOCAB -> buildVocabInContext(lang, level, count, random)
            PracticeKind.STAGE0 -> buildStage0(lang, count, random)
            PracticeKind.SPEAKING -> buildSpeakingDrill(lang, level, count, scope, random)
            PracticeKind.CHECKPOINT -> buildLevelCheckpoint(lang, level, count, random)
            PracticeKind.HANDWRITING -> emptyList()
        }
    }

    suspend fun getUnlockedTokenSet(lang: Lang): Set<String> {
        val out = mutableSetOf<String>()
        val fsrs = fsrsDao.getAllForLang(lang.code)
        for (c in fsrs) {
            if (MemoryBand.fromStability(c.stability) != MemoryBand.NEW || c.reps > 0) {
                val raw = c.itemKey.substringAfter(":").lowercase().trim()
                if (raw.isNotBlank()) {
                    out.add(raw)
                    if (lang == Lang.FR) out.add(AnswerNormalizer.normalizeFrench(raw))
                }
            }
        }
        val doneIds = stepDao.getCompletedIds(lang.code).toSet()
        if (doneIds.isNotEmpty()) {
            for (u in contentDb.getGuidedUnits(lang)) {
                if (u.id in doneIds) {
                    for (b in u.bricks) {
                        for (t in b.tokens) {
                            val clean = t.lowercase().trim()
                            out.add(clean)
                            if (lang == Lang.FR) out.add(AnswerNormalizer.normalizeFrench(clean))
                        }
                    }
                }
            }
        }
        return out
    }

    private suspend fun buildTodayMix(
        lang: Lang,
        level: String,
        count: Int,
        scope: PoolScope,
        random: Random,
    ): List<DrillCard> {
        val result = mutableListOf<DrillCard>()
        val nowMs = System.currentTimeMillis()
        val dueEntities = fsrsDao.getDue(lang.code, nowMs, limit = 6)
        val allUnits = contentDb.getGuidedUnits(lang)
        val doneIds = stepDao.getCompletedIds(lang.code).toSet()
        val unlocked = getUnlockedTokenSet(lang)
        val studiedUnits = allUnits.filter { it.id in doneIds }.ifEmpty { listOfNotNull(allUnits.firstOrNull()) }

        // Convert due FSRS cards into progressive cards when possible
        for (due in dueEntities) {
            if (result.size >= 5) break
            val card = buildCardForDueEntity(lang, due, unlocked, studiedUnits, random)
            if (card != null && result.none { it.itemKey == card.itemKey }) {
                result.add(card)
            }
        }

        // Add progressive active builds from unlocked guided units (or Unit 1 on Day 1)
        val buildPool = studiedUnits.flatMap { u -> u.builds.map { u to it } }.shuffled(random)
        for ((u, item) in buildPool) {
            if (result.size >= count - 3) break
            val card = buildCardFromUnitItem(u, item, progressive = true, random = random)
            if (result.none { it.id == card.id || it.targetLanguagePrompt == card.targetLanguagePrompt }) {
                result.add(card)
            }
        }

        // Strict i+1 mining (only sentences with <= 1 untaught word in STRICT_UNLOCKED)
        val remaining = (count - result.size).coerceAtLeast(0)
        if (remaining > 0) {
            result.addAll(
                buildIPlusOneSentences(
                    lang = lang,
                    level = level,
                    count = remaining,
                    listeningOnly = false,
                    scope = scope,
                    random = random,
                )
            )
        }

        // Top up safely from studied units' bricks (NEVER leak untaught Tatoeba in STRICT_UNLOCKED)
        if (result.size < count) {
            for (u in studiedUnits.shuffled(random)) {
                for (b in u.bricks.shuffled(random)) {
                    if (result.size >= count) break
                    val dists = u.bricks.filter { it.meaning != b.meaning }.map { it.meaning }.distinct().shuffled(random).take(2)
                    if (dists.size < 2) continue
                    val key = "${lang.code}:${b.tokens.firstOrNull() ?: b.display}"
                    if (result.any { it.itemKey == key }) continue
                    result.add(
                        DrillCard(
                            id = "brk_${u.id}_${b.display}_${random.nextInt(10000)}",
                            itemKey = key,
                            lang = lang,
                            level = if (u.level == "Stage0") lang.levels.first() else u.level,
                            tag = "${u.level} · Unit ${u.ord} Brick",
                            headline = "What does this unlocked item mean?",
                            targetLanguagePrompt = b.display,
                            supportingNote = if (b.literal.isNotBlank()) b.literal else null,
                            audioText = b.audioText,
                            tatoebaAudioId = null,
                            hint = if (lang == Lang.FR) b.reading else "Tap Hear to listen.",
                            explanation = "${b.display} (${b.reading}) = ${b.meaning}",
                            style = AnswerNormalizer.shuffledChoice(b.meaning, dists, random),
                            trackWords = b.tokens.take(2),
                            segments = listOf(b.display),
                            glossMap = mapOf(b.display to "${b.reading} · ${b.meaning}"),
                        )
                    )
                }
            }
        }

        return result.distinctBy { it.id }.take(count)
    }

    private suspend fun buildCardForDueEntity(
        lang: Lang,
        due: FsrsEntity,
        unlocked: Set<String>,
        studiedUnits: List<GuidedUnit>,
        random: Random,
    ): DrillCard? {
        val rawWord = due.itemKey.substringAfter(":", "").trim()
        if (rawWord.isBlank()) return null

        // Prefer matching a build from studied guided units so due reviews progress to WordTiles / TextInput!
        val matchingUnitBuild = studiedUnits.firstNotNullOfOrNull { u ->
            u.builds.firstOrNull { b ->
                b.tokens.any { it.equals(rawWord, ignoreCase = true) } ||
                    b.target.contains(rawWord, ignoreCase = true)
            }?.let { u to it }
        }
        if (matchingUnitBuild != null) {
            val (u, item) = matchingUnitBuild
            val useText = due.stability >= 10.0
            val useTiles = due.stability >= 1.5
            val style = when {
                useText -> PromptStyle.TextInput(item.accepted, "Type in ${lang.displayName}...")
                useTiles -> PromptStyle.WordTiles(item.tokens, item.distractors, item.accepted)
                else -> PromptStyle.WordTiles(item.tokens, emptyList(), item.accepted)
            }
            return DrillCard(
                id = "due_u_${due.itemKey}_${random.nextInt(10000)}",
                itemKey = due.itemKey,
                lang = lang,
                level = due.level.ifBlank { lang.levels.first() },
                tag = "FSRS Review · Unit ${u.ord}",
                headline = item.promptEn,
                targetLanguagePrompt = null,
                supportingNote = if (useText) "Recall from memory" else "Assemble the phrase",
                audioText = item.target,
                tatoebaAudioId = null,
                hint = item.hint,
                explanation = "${item.target}\n${item.explanation}",
                style = style,
                trackWords = listOf(rawWord),
                glossMap = item.gloss,
            )
        }

        val lvl = due.level.ifBlank { if (lang == Lang.FR) "A1" else "N5" }
        val ex = contentDb.findExampleSentenceForWord(lang, lvl, rawWord)
        if (ex != null && countUnknownTokens(lang, ex.text, unlocked) <= 1) {
            val pool = contentDb.sampleSentences(lang, lvl, limit = 30)
            val dists = pool.map { it.eng }.filter { it.isNotBlank() && it != ex.eng }.distinct().take(2)
            if (dists.size >= 2) {
                val (segs, gMap) = buildGlossMap(lang, ex.text)
                return DrillCard(
                    id = "due_${due.itemKey}_${random.nextInt(10000)}",
                    itemKey = due.itemKey,
                    lang = lang,
                    level = lvl,
                    tag = "FSRS Review · $lvl",
                    headline = "Recall this in context",
                    targetLanguagePrompt = ex.text,
                    supportingNote = "Target item: $rawWord (tap any word to peek)",
                    audioText = ex.text,
                    tatoebaAudioId = ex.audioId,
                    hint = "Seen ${due.reps} time(s) before.",
                    explanation = "${ex.text} -> ${ex.eng}",
                    style = AnswerNormalizer.shuffledChoice(ex.eng, dists, random),
                    trackWords = listOf(rawWord),
                    segments = segs,
                    glossMap = gMap,
                )
            }
        }

        // Safe brick fallback from content dictionary
        val gloss = contentDb.lookupWordGloss(lang, rawWord) ?: return null
        val meaning = gloss.substringAfter("— ").substringBeforeLast(" (").trim().ifBlank { gloss }
        val poolV = contentDb.sampleVocab(lang, lvl, limit = 30)
        val dists = poolV.map { it.meaning.split(";", ",").first().trim() }
            .filter { it.isNotBlank() && !it.equals(meaning, true) && it.length <= 44 }
            .distinct().shuffled(random).take(2)
        if (dists.size < 2) return null
        return DrillCard(
            id = "due_v_${due.itemKey}_${random.nextInt(10000)}",
            itemKey = due.itemKey,
            lang = lang,
            level = lvl,
            tag = "FSRS Review · $lvl",
            headline = "Recall meaning",
            targetLanguagePrompt = rawWord,
            supportingNote = "Tap word to peek reading",
            audioText = rawWord,
            tatoebaAudioId = null,
            hint = gloss,
            explanation = gloss,
            style = AnswerNormalizer.shuffledChoice(meaning, dists, random),
            trackWords = listOf(rawWord),
            segments = listOf(rawWord),
            glossMap = mapOf(rawWord to gloss),
        )
    }

    private fun buildCardFromUnitItem(
        unit: GuidedUnit,
        item: app.spark.lang.core.domain.LessonBuildItem,
        progressive: Boolean,
        random: Random,
    ): DrillCard {
        val style = if (!progressive || item.kind == "tiles") {
            PromptStyle.WordTiles(item.tokens, item.distractors, item.accepted)
        } else {
            PromptStyle.TextInput(item.accepted, "Type in ${unit.lang.displayName}...")
        }
        val keyTok = item.tokens.firstOrNull()?.lowercase() ?: item.target.take(12)
        return DrillCard(
            id = "ub_${unit.id}_${item.target.hashCode()}_${random.nextInt(10000)}",
            itemKey = "${unit.lang.code}:$keyTok",
            lang = unit.lang,
            level = if (unit.level == "Stage0") unit.lang.levels.first() else unit.level,
            tag = "Unit ${unit.ord} · Active Build",
            headline = item.promptEn,
            targetLanguagePrompt = null,
            supportingNote = if (style is PromptStyle.WordTiles) "Tap tiles in order" else "Type from memory",
            audioText = item.target,
            tatoebaAudioId = null,
            hint = item.hint,
            explanation = "${item.target}\n${item.explanation}",
            style = style,
            trackWords = item.tokens.take(3),
            glossMap = item.gloss,
        )
    }

    private suspend fun buildIPlusOneSentences(
        lang: Lang,
        level: String,
        count: Int,
        listeningOnly: Boolean,
        scope: PoolScope = PoolScope.STRICT_UNLOCKED,
        random: Random,
    ): List<DrillCard> {
        val unlocked = getUnlockedTokenSet(lang)
        val candidates = contentDb.sampleSentences(
            lang = lang,
            level = level,
            limit = if (scope == PoolScope.STRICT_UNLOCKED) 400 else 180,
            requireAudio = listeningOnly,
        ).ifEmpty {
            contentDb.sampleSentences(lang = lang, level = level, limit = 240, requireAudio = false)
        }
        if (candidates.size < 3) return emptyList()

        val withUnknowns = candidates.map { s ->
            s to countUnknownTokens(lang, s.text, unlocked)
        }
        val eligible = if (scope == PoolScope.STRICT_UNLOCKED) {
            withUnknowns.filter { it.second <= 1 }.sortedBy { it.second }.map { it.first }
        } else {
            withUnknowns.sortedBy {
                when (it.second) {
                    1 -> 0
                    0 -> 1
                    else -> it.second
                }
            }.map { it.first }
        }

        val distractorPool = candidates.map { it.eng }.filter { it.isNotBlank() }.distinct()
        val cards = mutableListOf<DrillCard>()

        for ((idx, s) in eligible.take(count * 3).withIndex()) {
            if (cards.size >= count) break
            val dists = distractorPool.filter { it != s.eng }.shuffled(random).take(2)
            if (dists.size < 2) continue

            val wordsToTrack = if (lang == Lang.FR) {
                AnswerNormalizer.tokenizeFrenchWords(s.text).filter { it.length >= 3 }.take(3)
            } else {
                listOf(s.text.take(8))
            }

            val isListeningCard = listeningOnly || (s.audioId != null && idx % 3 == 2)
            val (segs, gMap) = buildGlossMap(lang, s.text)
            cards.add(
                DrillCard(
                    id = "s_${s.id}_${random.nextInt(10000)}",
                    itemKey = "${lang.code}:sent_${s.id}",
                    lang = lang,
                    level = level,
                    tag = if (isListeningCard) "$level · Listening" else "$level · i+1 Sentence",
                    headline = if (isListeningCard) "Listen and choose the meaning" else "What does this sentence mean?",
                    targetLanguagePrompt = if (isListeningCard) null else s.text,
                    supportingNote = if (isListeningCard) "Tap Hear to replay at 0.75×." else "Tap any word to peek gloss",
                    audioText = s.text,
                    tatoebaAudioId = s.audioId,
                    hint = if (isListeningCard) "Reveal text or replay slower at 0.75×." else "Tap unfamiliar words above to inspect meaning.",
                    explanation = "${s.text}\n${s.eng}",
                    style = AnswerNormalizer.shuffledChoice(s.eng, dists, random),
                    trackWords = wordsToTrack,
                    segments = segs,
                    glossMap = gMap,
                )
            )
        }

        // Strict fallback when user hasn't unlocked enough vocab for Tatoeba yet
        if (cards.isEmpty() && scope == PoolScope.STRICT_UNLOCKED) {
            val allUnits = contentDb.getGuidedUnits(lang)
            val doneIds = stepDao.getCompletedIds(lang.code).toSet()
            val units = allUnits.filter { it.id in doneIds }.ifEmpty { listOfNotNull(allUnits.firstOrNull()) }
            for (u in units) {
                for (item in u.builds) {
                    if (cards.size >= count) break
                    cards.add(buildCardFromUnitItem(u, item, progressive = !listeningOnly, random = random))
                }
            }
        }
        return cards
    }

    private fun countUnknownTokens(lang: Lang, text: String, unlocked: Set<String>): Int {
        if (unlocked.isEmpty()) return 99
        return if (lang == Lang.FR) {
            val toks = AnswerNormalizer.tokenizeFrenchWords(text)
            if (toks.isEmpty()) 99
            else toks.count { t ->
                val norm = AnswerNormalizer.normalizeFrench(t)
                t.lowercase() !in unlocked && norm !in unlocked
            }
        } else {
            // Check substrings / characters in JP against unlocked kana/kanji/words
            val contentChars = text.filter { it in '\u3040'..'\u30ff' || it in '\u4e00'..'\u9fff' }
            if (contentChars.isEmpty()) return 99
            var covered = 0
            for (u in unlocked) {
                if (u.isNotBlank() && u in text) covered += u.length
            }
            val missing = (contentChars.length - covered).coerceAtLeast(0)
            if (missing <= 2) 1 else missing
        }
    }

    suspend fun buildGlossMap(lang: Lang, text: String): Pair<List<String>, Map<String, String>> {
        val segs = if (lang == Lang.FR) {
            text.split(Regex("\\s+")).filter { it.isNotBlank() }
        } else {
            Regex("[\\u4e00-\\u9fff]+|[\\u3040-\\u309f]+|[\\u30a0-\\u30ff]+|[0-9]+")
                .findAll(text).map { it.value }.toList()
        }
        val gMap = mutableMapOf<String, String>()
        for (s in segs.distinct().take(12)) {
            val g = contentDb.lookupWordGloss(lang, s)
            if (g != null) gMap[s] = g
        }
        return segs to gMap
    }

    suspend fun completeGuidedUnit(unit: GuidedUnit, secondsSpent: Int = 360) {
        val nowMs = System.currentTimeMillis()
        stepDao.markDone(StepCompletionEntity(stepId = unit.id, lang = unit.lang.code, completedEpochMs = nowMs))
        val targetLvl = if (unit.level == "Stage0") unit.lang.levels.first() else unit.level
        val toUpsert = mutableListOf<FsrsEntity>()
        for (b in unit.bricks) {
            val prim = (b.tokens.firstOrNull() ?: b.display).lowercase().trim()
            val key = "${unit.lang.code}:$prim"
            val existing = fsrsDao.get(key)?.toDomain()
            if (existing == null || existing.stability < 3.0) {
                val sched = FsrsScheduler.schedule(
                    existing = existing,
                    itemKey = key,
                    lang = unit.lang.code,
                    level = targetLvl,
                    category = b.category,
                    rating = Rating.GOOD,
                    nowMs = nowMs,
                )
                toUpsert.add(FsrsEntity.fromDomain(sched))
            }
        }
        if (toUpsert.isNotEmpty()) fsrsDao.upsertAll(toUpsert)

        val today = LocalDate.now().toString()
        val cur = activityDao.getByDate(today)
        activityDao.upsert(
            DailyActivityEntity(
                dateIso = today,
                itemsCompleted = (cur?.itemsCompleted ?: 0) + unit.bricks.size + unit.builds.size,
                secondsSpent = (cur?.secondsSpent ?: 0) + secondsSpent,
                frItems = (cur?.frItems ?: 0) + if (unit.lang == Lang.FR) unit.bricks.size else 0,
                jpItems = (cur?.jpItems ?: 0) + if (unit.lang == Lang.JP) unit.bricks.size else 0,
            )
        )
    }

    suspend fun buildLtTrackSprint(track: LtTrackItem, random: Random = Random.Default): List<DrillCard> {
        val cards = mutableListOf<DrillCard>()
        for ((idx, d) in track.drills.withIndex()) {
            val style = if (d.kind == "tiles") {
                PromptStyle.WordTiles(d.tokens, d.distractors, d.accepted)
            } else {
                PromptStyle.TextInput(d.accepted, "Type the French sentence...")
            }
            cards.add(
                DrillCard(
                    id = "lt_${track.trackNum}_${idx}_${random.nextInt(10000)}",
                    itemKey = "fr:${d.tokens.firstOrNull()?.lowercase() ?: track.id}",
                    lang = Lang.FR,
                    level = "A1",
                    tag = "Language Transfer · Track ${track.trackNum}",
                    headline = d.promptEn,
                    targetLanguagePrompt = null,
                    supportingNote = "Construct aloud using LT Track ${track.trackNum} logic",
                    audioText = d.target,
                    tatoebaAudioId = null,
                    hint = d.hint,
                    explanation = d.target,
                    style = style,
                    trackWords = d.tokens.take(3),
                )
            )
        }
        val linkedUnit = contentDb.getGuidedUnit(track.linkedUnitId)
        if (linkedUnit != null) {
            for (item in linkedUnit.builds) {
                if (cards.size >= 8) break
                if (cards.none { it.audioText == item.target }) {
                    cards.add(buildCardFromUnitItem(linkedUnit, item, progressive = true, random = random))
                }
            }
        }
        return cards
    }

    suspend fun unlockBaselineForLevel(lang: Lang, targetLevel: String): Int {
        val idx = lang.levels.indexOf(targetLevel)
        if (idx <= 0) return 0
        val priorLevels = lang.levels.subList(0, idx)
        val rows = contentDb.getVocabUpToLevel(lang, priorLevels, limitPerLevel = 900)
        val existingKeys = fsrsDao.getAllForLang(lang.code).map { it.itemKey }.toSet()
        val nowMs = System.currentTimeMillis()
        val batch = ArrayList<FsrsEntity>(rows.size)
        for (v in rows) {
            val k = "${lang.code}:${v.word.lowercase()}"
            if (k in existingKeys) continue
            batch.add(
                FsrsEntity(
                    itemKey = k,
                    lang = lang.code,
                    level = v.level,
                    category = "assumed",
                    stability = 21.0,
                    difficulty = 4.0,
                    reps = 1,
                    lapses = 0,
                    dueEpochMs = Long.MAX_VALUE,
                    lastReviewEpochMs = nowMs,
                )
            )
        }
        if (batch.isNotEmpty()) fsrsDao.upsertAll(batch)
        return batch.size
    }

    private suspend fun buildFrCloze(level: String, count: Int, random: Random): List<DrillCard> {
        val rows = contentDb.sampleSentences(Lang.FR, level, limit = 300)
        val cats = (frClozeGroups[level] ?: frClozeGroups.getValue("A1")).shuffled(random)
        val cards = mutableListOf<DrillCard>()

        for (s in rows) {
            if (cards.size >= count) break
            var matched: Triple<String, String, List<String>>? = null
            var matchRange: IntRange? = null
            for ((catName, words) in cats.shuffled(random)) {
                for (w in words) {
                    val m = Regex("(?<=\\s)(${Regex.escape(w)})(?=\\s)").find(s.text)
                    if (m != null) {
                        val dists = words.filter { it != w }.shuffled(random).take(2)
                        if (dists.size >= 2) {
                            matched = Triple(catName, w, dists)
                            matchRange = m.range
                            break
                        }
                    }
                }
                if (matched != null) break
            }
            if (matched == null || matchRange == null) continue
            val (catName, target, dists) = matched
            val blanked = s.text.substring(0, matchRange.first) + "_____" + s.text.substring(matchRange.last + 1)
            cards.add(
                DrillCard(
                    id = "fr_cloze_${s.id}_${random.nextInt(10000)}",
                    itemKey = "fr:cloze_${target}_$level",
                    lang = Lang.FR,
                    level = level,
                    tag = "$level · $catName",
                    headline = "Complete the sentence",
                    targetLanguagePrompt = blanked,
                    supportingNote = "Meaning: ${s.eng}",
                    audioText = s.text,
                    tatoebaAudioId = s.audioId,
                    hint = "Think about gender, number, or connector logic in “${s.eng}”.",
                    explanation = "${s.text}\n${s.eng}",
                    style = AnswerNormalizer.shuffledChoice(target, dists, random),
                    trackWords = listOf(target),
                )
            )
        }
        return cards
    }

    private suspend fun buildJpParticles(level: String, count: Int, random: Random): List<DrillCard> {
        val rows = contentDb.sampleSentences(Lang.JP, level, limit = 360)
        val cards = mutableListOf<DrillCard>()
        val seenP = mutableSetOf<Char>()

        for (s in rows) {
            if (cards.size >= count) break
            val m = jpParticleRegex.find(s.text) ?: continue
            val pGroup = m.groups[2] ?: continue
            val pChar = pGroup.value.firstOrNull() ?: continue
            if (cards.size < 6 && pChar in seenP && seenP.size < 4) continue
            seenP.add(pChar)

            val blanked = s.text.substring(0, pGroup.range.first) + " [ ___ ] " + s.text.substring(pGroup.range.last + 1)
            val dists = (jpParticleConfusables[pChar] ?: listOf("は", "を", "に")).shuffled(random).take(2)
            cards.add(
                DrillCard(
                    id = "jp_part_${s.id}_${random.nextInt(10000)}",
                    itemKey = "jp:particle_${pChar}_$level",
                    lang = Lang.JP,
                    level = level,
                    tag = "$level · Particle",
                    headline = "Fill the missing particle",
                    targetLanguagePrompt = blanked,
                    supportingNote = "Meaning: ${s.eng}",
                    audioText = s.text,
                    tatoebaAudioId = s.audioId,
                    hint = "What role does the noun before the blank play in “${s.eng}”?",
                    explanation = "${s.text}\n${s.eng}",
                    style = AnswerNormalizer.shuffledChoice(pChar.toString(), dists, random),
                    trackWords = listOf(pChar.toString()),
                )
            )
        }
        return cards
    }

    private suspend fun buildFrVerbs(level: String, count: Int, random: Random): List<DrillCard> {
        val allowedTenses = when (level) {
            "A1" -> setOf("Présent")
            "A2" -> setOf("Présent", "Imparfait", "Futur simple")
            else -> setOf("Présent", "Imparfait", "Futur simple", "Conditionnel", "Subjonctif")
        }
        val rows = contentDb.getAllFrVerbs().filter { it.tense in allowedTenses }.shuffled(random)
        val cards = mutableListOf<DrillCard>()

        for (i in 0 until count) {
            val row: FrVerbRow = rows[i % rows.size]
            val pIdx = random.nextInt(frPronouns.size)
            val pron = frPronouns[pIdx]
            val target = row.forms.getOrNull(pIdx) ?: continue
            val otherForms = row.forms.filterIndexed { idx, f -> idx != pIdx && f != target }.distinct().shuffled(random)
            if (otherForms.size < 2) continue

            val useTyping = i % 3 == 2
            val promptTitle = "${row.infinitive} (${row.eng}) · ${row.tense}"
            cards.add(
                DrillCard(
                    id = "fr_verb_${row.infinitive}_${row.tense}_$pIdx",
                    itemKey = "fr:verb_${row.infinitive}_${row.tense}_$pIdx",
                    lang = Lang.FR,
                    level = level,
                    tag = "$level · Conjugation",
                    headline = promptTitle,
                    targetLanguagePrompt = "$pron _____",
                    supportingNote = "Tense: ${row.tense}",
                    audioText = "${pron.substringBefore(" /")} $target",
                    tatoebaAudioId = null,
                    hint = "Infinitive: ${row.infinitive} (${row.eng})",
                    explanation = "${pron.substringBefore(" /")} $target (${row.infinitive}, ${row.tense})",
                    style = if (useTyping) {
                        PromptStyle.TextInput(listOf(target), "Type conjugated verb...")
                    } else {
                        AnswerNormalizer.shuffledChoice(target, otherForms.take(2), random)
                    },
                    trackWords = listOf(row.infinitive, target),
                )
            )
        }
        return cards
    }

    private suspend fun buildJpKanji(level: String, count: Int, random: Random): List<DrillCard> {
        val kList = contentDb.sampleKanji(level, limit = count * 3)
        val pool = contentDb.sampleKanji(level, limit = 80)
        val cards = mutableListOf<DrillCard>()

        for (k in kList) {
            if (cards.size >= count) break
            val compounds = contentDb.findVocabContainingChar(k.k, limit = 2)
            val compStr = compounds.joinToString(" · ") { "${it.word} (${it.reading})" }
            val readings = listOf(k.kunReadings, k.onReadings).filter { it.isNotBlank() }.joinToString(" / ")

            val dists = pool.filter { it.k != k.k && it.meanings.isNotBlank() && it.meanings != k.meanings }
                .map { it.meanings.split(",").take(2).joinToString(",").trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .shuffled(random)
                .take(2)
            if (dists.size < 2) continue

            val correct = k.meanings.split(",").take(2).joinToString(",").trim()
            cards.add(
                DrillCard(
                    id = "jp_kanji_${k.k}_${random.nextInt(10000)}",
                    itemKey = "jp:${k.k}",
                    lang = Lang.JP,
                    level = level,
                    tag = "$level · Kanji (${k.strokeCount} strokes)",
                    headline = "Core meaning of this kanji",
                    targetLanguagePrompt = k.k,
                    supportingNote = if (compStr.isNotBlank()) "Seen in: $compStr" else null,
                    audioText = compounds.firstOrNull()?.word ?: k.k,
                    tatoebaAudioId = null,
                    hint = if (readings.isNotBlank()) "Readings: $readings" else "Think of its visual components.",
                    explanation = "${k.k} = $correct\nReadings: $readings" + (if (compStr.isNotBlank()) "\n$compStr" else ""),
                    style = AnswerNormalizer.shuffledChoice(correct, dists, random),
                    trackWords = listOf(k.k),
                )
            )
        }
        return cards
    }

    private suspend fun buildVocabInContext(lang: Lang, level: String, count: Int, random: Random): List<DrillCard> {
        val rows = contentDb.sampleVocab(lang, level, limit = count * 5)
        if (rows.size < 4) return emptyList()
        val cards = mutableListOf<DrillCard>()

        if (lang == Lang.JP) {
            val pool = contentDb.sampleVocab(lang, level, limit = 100)
            for (v in rows) {
                if (cards.size >= count) break
                val shortMean = v.meaning.split(";", ",").firstOrNull()?.trim().orEmpty()
                if (shortMean.isBlank() || shortMean.length > 48) continue
                val ex = contentDb.findExampleSentenceForWord(Lang.JP, level, v.word)
                val hasKanji = v.word.any { it in '\u4e00'..'\u9fff' }
                val askReading = hasKanji && v.reading.isNotBlank() && v.reading != v.word && cards.size % 2 == 1

                if (askReading) {
                    val dists = pool.map { it.reading }.filter { it.isNotBlank() && it != v.reading }.distinct().shuffled(random).take(2)
                    if (dists.size < 2) continue
                    cards.add(
                        DrillCard(
                            id = "jp_voc_${v.word}_${random.nextInt(10000)}",
                            itemKey = "jp:${v.word}",
                            lang = Lang.JP,
                            level = level,
                            tag = "$level · Reading",
                            headline = "How do you read this word?",
                            targetLanguagePrompt = v.word,
                            supportingNote = ex?.text,
                            audioText = ex?.text ?: v.word,
                            tatoebaAudioId = ex?.audioId,
                            hint = "Meaning: $shortMean",
                            explanation = "${v.word} (${v.reading}) = $shortMean" + (ex?.let { "\n${it.text}\n${it.eng}" } ?: ""),
                            style = AnswerNormalizer.shuffledChoice(v.reading, dists, random),
                            trackWords = listOf(v.word),
                        )
                    )
                } else {
                    val dists = pool.map { it.meaning.split(";", ",").firstOrNull()?.trim().orEmpty() }
                        .filter { it.isNotBlank() && !it.equals(shortMean, true) && it.length <= 48 }
                        .distinct().shuffled(random).take(2)
                    if (dists.size < 2) continue
                    val disp = if (hasKanji && v.reading.isNotBlank() && v.reading != v.word) "${v.word}（${v.reading}）" else v.word
                    cards.add(
                        DrillCard(
                            id = "jp_voc_${v.word}_${random.nextInt(10000)}",
                            itemKey = "jp:${v.word}",
                            lang = Lang.JP,
                            level = level,
                            tag = "$level · Vocabulary",
                            headline = "What does this word mean?",
                            targetLanguagePrompt = disp,
                            supportingNote = ex?.text,
                            audioText = ex?.text ?: v.word,
                            tatoebaAudioId = ex?.audioId,
                            hint = "Listen to the audio for context.",
                            explanation = "$disp = $shortMean" + (ex?.let { "\n${it.text}\n${it.eng}" } ?: ""),
                            style = AnswerNormalizer.shuffledChoice(shortMean, dists, random),
                            trackWords = listOf(v.word),
                        )
                    )
                }
            }
        } else {
            // French vocab frequency list pairs with real Tatoeba sentence context
            val wordPool = rows.map { it.word }.filter { it.length >= 3 }.distinct()
            for (v in rows) {
                if (cards.size >= count) break
                if (v.word.length < 3) continue
                val ex = contentDb.findExampleSentenceForWord(Lang.FR, level, v.word) ?: continue
                val m = Regex("\\b(${Regex.escape(v.word)})\\b", RegexOption.IGNORE_CASE).find(ex.text) ?: continue
                val actualForm = m.value
                val blanked = ex.text.substring(0, m.range.first) + "_____" + ex.text.substring(m.range.last + 1)
                val dists = wordPool.filter { !it.equals(actualForm, true) }.shuffled(random).take(2)
                if (dists.size < 2) continue
                cards.add(
                    DrillCard(
                        id = "fr_voc_${v.word}_${random.nextInt(10000)}",
                        itemKey = "fr:${v.word.lowercase()}",
                        lang = Lang.FR,
                        level = level,
                        tag = "$level · Vocab in Context",
                        headline = "Pick the word that fits",
                        targetLanguagePrompt = blanked,
                        supportingNote = "English: ${ex.eng}",
                        audioText = ex.text,
                        tatoebaAudioId = ex.audioId,
                        hint = "Freq rank #${v.rank}",
                        explanation = "${ex.text}\n${ex.eng}",
                        style = AnswerNormalizer.shuffledChoice(actualForm, dists, random),
                        trackWords = listOf(v.word.lowercase()),
                    )
                )
            }
        }
        return cards
    }

    private suspend fun buildStage0(lang: Lang, count: Int, random: Random): List<DrillCard> {
        val cards = mutableListOf<DrillCard>()
        if (lang == Lang.JP) {
            val allKana = contentDb.getAllKana()
            val picked = allKana.shuffled(random).take(count)
            for (k in picked) {
                val dists = allKana.filter { it.romaji != k.romaji }.map { it.romaji }.distinct().shuffled(random).take(2)
                val sampleWord = k.words.firstOrNull()?.let { w -> "${w[0]} (${w[1]}) = ${w[2]}" } ?: ""
                cards.add(
                    DrillCard(
                        id = "kana_${k.id}",
                        itemKey = "jp:kana_${k.ch}",
                        lang = Lang.JP,
                        level = "Kana",
                        tag = "${k.script} · Sound",
                        headline = "Which sound is this character?",
                        targetLanguagePrompt = k.ch,
                        supportingNote = if (sampleWord.isNotBlank()) "Word: $sampleWord" else null,
                        audioText = k.ch,
                        tatoebaAudioId = null,
                        hint = k.mnemonic,
                        explanation = "${k.ch} = “${k.romaji}”\n${k.mnemonic}" + (if (sampleWord.isNotBlank()) "\n$sampleWord" else ""),
                        style = AnswerNormalizer.shuffledChoice(k.romaji, dists, random),
                        trackWords = listOf(k.ch),
                    )
                )
            }
        } else {
            val rules = contentDb.getAllPhonics()
            for (r in rules.shuffled(random).take(count)) {
                val dists = rules.filter { it.soundGuide != r.soundGuide }.map { it.soundGuide }.distinct().shuffled(random).take(2)
                cards.add(
                    DrillCard(
                        id = "ph_${r.id}",
                        itemKey = "fr:phonic_${r.id}",
                        lang = Lang.FR,
                        level = "Phonics",
                        tag = "Sound Decoder",
                        headline = "How does this French pattern sound?",
                        targetLanguagePrompt = r.pattern,
                        supportingNote = "Examples: ${r.examples}",
                        audioText = r.examples.split(",").firstOrNull()?.trim(),
                        tatoebaAudioId = null,
                        hint = "Think of: ${r.examples}",
                        explanation = "${r.pattern} -> ${r.soundGuide}\n${r.examples}",
                        style = AnswerNormalizer.shuffledChoice(r.soundGuide, dists, random),
                    )
                )
            }
        }
        return cards
    }

    private suspend fun buildSpeakingDrill(
        lang: Lang,
        level: String,
        count: Int,
        scope: PoolScope,
        random: Random,
    ): List<DrillCard> {
        val cards = mutableListOf<DrillCard>()
        val unlocked = getUnlockedTokenSet(lang)
        val units = contentDb.getGuidedUnits(lang)
        val levelUnits = units.filter { it.level == level }.ifEmpty { units.take(4) }
        for (u in levelUnits.shuffled(random)) {
            for (item in u.builds.shuffled(random)) {
                if (cards.size >= count / 2) break
                val keyTok = item.tokens.firstOrNull()?.lowercase() ?: item.target.take(10)
                cards.add(
                    DrillCard(
                        id = "spk_u_${u.id}_${item.target.hashCode()}_${random.nextInt(10000)}",
                        itemKey = "${lang.code}:$keyTok",
                        lang = lang,
                        level = if (u.level == "Stage0") lang.levels.first() else u.level,
                        tag = "$level · Speak",
                        headline = item.promptEn,
                        targetLanguagePrompt = null,
                        supportingNote = "Tap Speak to say it out loud (or type)",
                        audioText = item.target,
                        tatoebaAudioId = null,
                        hint = "${item.target} (${item.hint})",
                        explanation = "${item.target}\n${item.explanation}",
                        style = PromptStyle.TextInput(item.accepted + item.target, "Speak or type in ${lang.displayName}…"),
                        trackWords = item.tokens.take(3),
                        glossMap = item.gloss,
                    )
                )
            }
        }

        val sentLevel = if (level == "Stage0") lang.levels.first() else if (lang == Lang.JP && level == "N1") "N2" else level
        val candidates = contentDb.sampleSentences(lang, sentLevel, limit = 240, requireAudio = false)
            .filter { it.text.length in 6..58 && it.eng.isNotBlank() }
        val filtered = if (scope == PoolScope.STRICT_UNLOCKED) {
            candidates.filter { countUnknownTokens(lang, it.text, unlocked) <= 1 }
                .ifEmpty { candidates.take(count) }
        } else {
            candidates
        }
        for (s in filtered.shuffled(random)) {
            if (cards.size >= count) break
            val (segs, gMap) = buildGlossMap(lang, s.text)
            cards.add(
                DrillCard(
                    id = "spk_s_${s.id}_${random.nextInt(10000)}",
                    itemKey = "${lang.code}:sent_${s.id}",
                    lang = lang,
                    level = sentLevel,
                    tag = "$sentLevel · Speak",
                    headline = s.eng,
                    targetLanguagePrompt = null,
                    supportingNote = "Tap Speak to say it in ${lang.displayName}",
                    audioText = s.text,
                    tatoebaAudioId = s.audioId,
                    hint = s.text,
                    explanation = "${s.text}\n${s.eng}",
                    style = PromptStyle.TextInput(listOf(s.text), "Speak or type in ${lang.displayName}…"),
                    trackWords = if (lang == Lang.FR) AnswerNormalizer.tokenizeFrenchWords(s.text).take(3) else listOf(s.text.take(6)),
                    segments = segs,
                    glossMap = gMap,
                )
            )
        }
        return cards.distinctBy { it.id }.take(count)
    }

    private suspend fun buildLevelCheckpoint(
        lang: Lang,
        level: String,
        count: Int,
        random: Random,
    ): List<DrillCard> {
        val bucket = (count / 4).coerceAtLeast(1)
        val mixed = mutableListOf<DrillCard>()
        mixed.addAll(buildVocabInContext(lang, level, bucket, random))
        mixed.addAll(if (lang == Lang.FR) buildFrCloze(level, bucket, random) else buildJpParticles(level, bucket, random))
        mixed.addAll(if (lang == Lang.FR) buildFrVerbs(level, bucket, random) else buildJpKanji(level, bucket, random))
        mixed.addAll(buildIPlusOneSentences(lang, level, bucket, listeningOnly = true, scope = PoolScope.OPEN_SANDBOX, random = random))
        if (mixed.size < count) {
            mixed.addAll(
                buildIPlusOneSentences(
                    lang = lang,
                    level = level,
                    count = count - mixed.size,
                    listeningOnly = false,
                    scope = PoolScope.OPEN_SANDBOX,
                    random = random,
                )
            )
        }
        return mixed.distinctBy { it.id }.take(count).shuffled(random)
    }

    suspend fun recordStrokeMastery(char: String, deck: String, rating: Rating = Rating.GOOD) {
        val nowMs = System.currentTimeMillis()
        val key = "jp:stroke_$char"
        val lvl = if (deck == "Hiragana" || deck == "Katakana") "Kana" else deck
        val existing = fsrsDao.get(key)?.toDomain()
        val updated = FsrsScheduler.schedule(
            existing = existing,
            itemKey = key,
            lang = Lang.JP.code,
            level = lvl,
            category = if (lvl == "Kana") "kana" else "kanji",
            rating = rating,
            nowMs = nowMs,
        )
        fsrsDao.upsert(FsrsEntity.fromDomain(updated))
        val today = LocalDate.now().toString()
        val cur = activityDao.getByDate(today)
        activityDao.upsert(
            DailyActivityEntity(
                dateIso = today,
                itemsCompleted = (cur?.itemsCompleted ?: 0) + 1,
                secondsSpent = (cur?.secondsSpent ?: 0) + 20,
                frItems = cur?.frItems ?: 0,
                jpItems = (cur?.jpItems ?: 0) + 1,
            )
        )
    }

    suspend fun recordCardOutcome(
        card: DrillCard,
        wasCorrect: Boolean,
        secondsSpent: Int = 15,
    ) {
        recordCardOutcome(card, if (wasCorrect) Rating.GOOD else Rating.AGAIN, secondsSpent)
    }

    suspend fun recordCardOutcome(
        card: DrillCard,
        rating: Rating,
        secondsSpent: Int = 15,
    ) {
        val nowMs = System.currentTimeMillis()
        val wasCorrect = rating != Rating.AGAIN

        val existing = fsrsDao.get(card.itemKey)?.toDomain()
        val updated = FsrsScheduler.schedule(
            existing = existing,
            itemKey = card.itemKey,
            lang = card.lang.code,
            level = card.level,
            category = when {
                card.tag.contains("Kanji") -> "kanji"
                card.tag.contains("Hiragana") || card.tag.contains("Katakana") -> "kana"
                else -> "vocab"
            },
            rating = rating,
            nowMs = nowMs,
        )
        fsrsDao.upsert(FsrsEntity.fromDomain(updated))

        // Track constituent words for LingQ-style comprehension %
        if (wasCorrect && card.trackWords.isNotEmpty()) {
            val toUpsert = mutableListOf<FsrsEntity>()
            for (w in card.trackWords) {
                val wKey = "${card.lang.code}:$w"
                if (wKey == card.itemKey) continue
                val exW = fsrsDao.get(wKey)?.toDomain()
                val nxtW = FsrsScheduler.schedule(
                    existing = exW,
                    itemKey = wKey,
                    lang = card.lang.code,
                    level = card.level,
                    category = "vocab",
                    rating = Rating.GOOD,
                    nowMs = nowMs,
                )
                toUpsert.add(FsrsEntity.fromDomain(nxtW))
            }
            if (toUpsert.isNotEmpty()) fsrsDao.upsertAll(toUpsert)
        }

        // Update today's non-punishing activity log
        val today = LocalDate.now().toString()
        val cur = activityDao.getByDate(today)
        activityDao.upsert(
            DailyActivityEntity(
                dateIso = today,
                itemsCompleted = (cur?.itemsCompleted ?: 0) + 1,
                secondsSpent = (cur?.secondsSpent ?: 0) + secondsSpent,
                frItems = (cur?.frItems ?: 0) + if (card.lang == Lang.FR) 1 else 0,
                jpItems = (cur?.jpItems ?: 0) + if (card.lang == Lang.JP) 1 else 0,
            )
        )
    }

    suspend fun trackReaderWordForReview(lang: Lang, level: String, word: String) {
        val nowMs = System.currentTimeMillis()
        val key = "${lang.code}:${word.lowercase()}"
        val existing = fsrsDao.get(key)?.toDomain()
        val updated = FsrsScheduler.schedule(
            existing = existing,
            itemKey = key,
            lang = lang.code,
            level = level,
            category = "vocab",
            rating = Rating.AGAIN, // Marks as Learning & due right away
            nowMs = nowMs,
        )
        fsrsDao.upsert(FsrsEntity.fromDomain(updated))
    }

    suspend fun markStepDone(lang: Lang, stepId: String) {
        stepDao.markDone(StepCompletionEntity(stepId = stepId, lang = lang.code, completedEpochMs = System.currentTimeMillis()))
    }
}
