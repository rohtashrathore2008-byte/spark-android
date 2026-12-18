package app.spark.lang.domain

import app.spark.lang.core.domain.AnswerNormalizer
import app.spark.lang.core.domain.DrillCard
import app.spark.lang.core.domain.FsrsCard
import app.spark.lang.core.domain.FsrsScheduler
import app.spark.lang.core.domain.Lang
import app.spark.lang.core.domain.MemoryBand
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
        random: Random = Random.Default,
    ): List<DrillCard> {
        return when (kind) {
            PracticeKind.TODAY_MIX -> buildTodayMix(lang, level, count, random)
            PracticeKind.I_PLUS_ONE -> buildIPlusOneSentences(lang, level, count, listeningOnly = false, random = random)
            PracticeKind.LISTENING -> buildIPlusOneSentences(lang, level, count, listeningOnly = true, random = random)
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
        }
    }

    private suspend fun buildTodayMix(lang: Lang, level: String, count: Int, random: Random): List<DrillCard> {
        val result = mutableListOf<DrillCard>()
        val nowMs = System.currentTimeMillis()
        val dueEntities = fsrsDao.getDue(lang.code, nowMs, limit = 6)

        // Blend Stage 0 Hiragana early on if JP N5 and user knows < 15 kana
        if (lang == Lang.JP && level == "N5") {
            val allJp = fsrsDao.getAllForLang("jp")
            val kanaLearned = allJp.count { it.category == "kana" && it.stability >= 3.0 }
            if (kanaLearned < 15) {
                result.addAll(buildStage0(Lang.JP, 3, random))
            }
        }

        // Convert due FSRS cards into contextual cards when possible
        for (due in dueEntities) {
            if (result.size >= 6) break
            val card = buildCardForDueEntity(lang, due, random)
            if (card != null && result.none { it.itemKey == card.itemKey }) {
                result.add(card)
            }
        }

        val remaining = (count - result.size).coerceAtLeast(0)
        if (remaining > 0) {
            val sentCount = (remaining * 0.5).toInt().coerceAtLeast(1)
            val gramCount = (remaining - sentCount).coerceAtLeast(0)
            result.addAll(buildIPlusOneSentences(lang, level, sentCount, listeningOnly = false, random = random))
            if (gramCount > 0) {
                result.addAll(buildSprint(lang, level, PracticeKind.GRAMMAR_CLOZE, gramCount, random))
            }
        }

        if (result.size < count) {
            result.addAll(buildVocabInContext(lang, level, count - result.size, random))
        }
        return result.distinctBy { it.id }.take(count)
    }

    private suspend fun buildCardForDueEntity(lang: Lang, due: FsrsEntity, random: Random): DrillCard? {
        val rawWord = due.itemKey.substringAfter(":", "")
        if (rawWord.isBlank()) return null
        val lvl = due.level.ifBlank { if (lang == Lang.FR) "A1" else "N5" }
        val ex = contentDb.findExampleSentenceForWord(lang, lvl, rawWord) ?: return null
        val pool = contentDb.sampleSentences(lang, lvl, limit = 30)
        val dists = pool.map { it.eng }.filter { it.isNotBlank() && it != ex.eng }.distinct().take(2)
        if (dists.size < 2) return null

        return DrillCard(
            id = "due_${due.itemKey}_${random.nextInt(10000)}",
            itemKey = due.itemKey,
            lang = lang,
            level = lvl,
            tag = "FSRS Review · $lvl",
            headline = "Recall this in context",
            targetLanguagePrompt = ex.text,
            supportingNote = "Target item: $rawWord",
            audioText = ex.text,
            tatoebaAudioId = ex.audioId,
            hint = "Seen ${due.reps} time(s) before.",
            explanation = "${ex.text} -> ${ex.eng}",
            style = AnswerNormalizer.shuffledChoice(ex.eng, dists, random),
            trackWords = listOf(rawWord),
        )
    }

    private suspend fun buildIPlusOneSentences(
        lang: Lang,
        level: String,
        count: Int,
        listeningOnly: Boolean,
        random: Random,
    ): List<DrillCard> {
        val allUser = fsrsDao.getAllForLang(lang.code)
        val knownTokens = allUser
            .filter { MemoryBand.fromStability(it.stability) != MemoryBand.NEW }
            .map { it.itemKey.substringAfter(":").lowercase() }
            .toSet()

        val candidates = contentDb.sampleSentences(
            lang = lang,
            level = level,
            limit = 180,
            requireAudio = listeningOnly,
        ).ifEmpty {
            contentDb.sampleSentences(lang = lang, level = level, limit = 180, requireAudio = false)
        }
        if (candidates.size < 3) return emptyList()

        // Rank sentences toward i+1 (most tokens already familiar, concise length)
        val scored = candidates.sortedByDescending { s ->
            if (lang == Lang.FR) {
                val toks = AnswerNormalizer.tokenizeFrenchWords(s.text)
                if (toks.isEmpty()) -100 else {
                    val unknown = toks.count { AnswerNormalizer.normalizeFrench(it) !in knownTokens && it !in knownTokens }
                    when {
                        unknown == 1 -> 100
                        unknown in 2..3 -> 60 - unknown * 5
                        else -> 20 - s.text.length / 6
                    }
                }
            } else {
                20 - kotlin.math.abs(s.text.length - 12)
            }
        }

        val distractorPool = candidates.map { it.eng }.filter { it.isNotBlank() }.distinct()
        val cards = mutableListOf<DrillCard>()

        for ((idx, s) in scored.take(count * 3).withIndex()) {
            if (cards.size >= count) break
            val dists = distractorPool.filter { it != s.eng }.shuffled(random).take(2)
            if (dists.size < 2) continue

            val wordsToTrack = if (lang == Lang.FR) {
                AnswerNormalizer.tokenizeFrenchWords(s.text).filter { it.length >= 3 }.take(3)
            } else {
                listOf(s.text.take(8))
            }

            val isListeningCard = listeningOnly || (s.audioId != null && idx % 3 == 2)
            cards.add(
                DrillCard(
                    id = "s_${s.id}_${random.nextInt(10000)}",
                    itemKey = "${lang.code}:sent_${s.id}",
                    lang = lang,
                    level = level,
                    tag = if (isListeningCard) "$level · Listening" else "$level · i+1 Sentence",
                    headline = if (isListeningCard) "Listen and choose the meaning" else "What does this sentence mean?",
                    targetLanguagePrompt = if (isListeningCard) null else s.text,
                    supportingNote = if (isListeningCard) "Tap Hear if you want to replay at 0.75×." else null,
                    audioText = s.text,
                    tatoebaAudioId = s.audioId,
                    hint = if (isListeningCard) "Reveal text or replay slower at 0.75×." else "Focus on the core verb and particles.",
                    explanation = "${s.text}\n${s.eng}",
                    style = AnswerNormalizer.shuffledChoice(s.eng, dists, random),
                    trackWords = wordsToTrack,
                )
            )
        }
        return cards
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

    suspend fun recordCardOutcome(
        card: DrillCard,
        wasCorrect: Boolean,
        secondsSpent: Int = 15,
    ) {
        val nowMs = System.currentTimeMillis()
        val rating = if (wasCorrect) Rating.GOOD else Rating.AGAIN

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
