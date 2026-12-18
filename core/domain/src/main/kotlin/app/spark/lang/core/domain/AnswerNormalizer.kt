package app.spark.lang.core.domain

import java.text.Normalizer
import kotlin.random.Random

object AnswerNormalizer {
    private val combiningMarks = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val frWordRegex = Regex("[a-zA-ZÀ-ÿœæŒÆ]+")
    private val jpPunct = Regex("[\\s、。！？!?,\\.・…「」『』（）()]+")

    fun normalizeFrench(input: String, accentsOptional: Boolean = true): String {
        var s = input.trim().lowercase()
            .replace('’', '\'')
            .replace('‘', '\'')
            .replace("œ", "oe")
            .replace("æ", "ae")
        if (accentsOptional) {
            s = Normalizer.normalize(s, Normalizer.Form.NFKD).replace(combiningMarks, "")
        }
        s = s.replace(Regex("[^a-z0-9'\\s-]"), " ")
        return s.replace(Regex("\\s+"), " ").trim()
    }

    fun normalizeJapanese(input: String): String {
        val nfkc = Normalizer.normalize(input.trim(), Normalizer.Form.NFKC)
        return nfkc.replace(jpPunct, "").lowercase()
    }

    fun matchesTextAnswer(lang: Lang, userInput: String, accepted: List<String>): Boolean {
        val normUser = when (lang) {
            Lang.FR -> normalizeFrench(userInput, accentsOptional = true)
            Lang.JP -> normalizeJapanese(userInput)
        }
        if (normUser.isEmpty()) return false
        return accepted.any { candidate ->
            val normCand = when (lang) {
                Lang.FR -> normalizeFrench(candidate, accentsOptional = true)
                Lang.JP -> normalizeJapanese(candidate)
            }
            normUser == normCand
        }
    }

    fun tokenizeFrenchWords(text: String): List<String> =
        frWordRegex.findAll(text.lowercase()).map { it.value }.toList()

    /**
     * Build a Choice prompt with unbiased runtime shuffling so the correct option index
     * is evenly distributed across 0..options.lastIndex.
     */
    fun shuffledChoice(
        correct: String,
        distractors: List<String>,
        random: Random = Random.Default,
    ): PromptStyle.Choice {
        val uniqueDistractors = distractors
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.equals(correct.trim(), ignoreCase = true) }
            .distinct()
            .take(2)
        val options = (listOf(correct.trim()) + uniqueDistractors).shuffled(random)
        val correctIdx = options.indexOf(correct.trim()).coerceAtLeast(0)
        return PromptStyle.Choice(options = options, correctIndex = correctIdx)
    }

    /**
     * Compute % of content tokens known by the user in a reading passage.
     * Baseline: empty knownSet returns a sensible floor (0%) rather than NaN.
     */
    fun computeComprehensionPct(lang: Lang, lines: List<String>, knownWords: Set<String>): Int {
        val joined = lines.joinToString(" ")
        return if (lang == Lang.FR) {
            val tokens = tokenizeFrenchWords(joined)
            if (tokens.isEmpty()) return 0
            val knownCount = tokens.count { it in knownWords || normalizeFrench(it) in knownWords }
            ((knownCount * 100.0) / tokens.size).toInt().coerceIn(0, 100)
        } else {
            val chars = joined.filter { it in '\u3040'..'\u30ff' || it in '\u4e00'..'\u9fff' }
            if (chars.isEmpty()) return 0
            var covered = 0
            for (w in knownWords) {
                if (w.isNotEmpty() && w in joined) {
                    covered += w.length
                }
            }
            ((covered.coerceAtMost(chars.length) * 100.0) / chars.length).toInt().coerceIn(0, 100)
        }
    }
}
