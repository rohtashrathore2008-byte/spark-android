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

    fun matchesTileTokens(
        lang: Lang,
        selected: List<String>,
        correctTokens: List<String>,
        acceptedJoined: List<String>,
    ): Boolean {
        if (selected.isEmpty()) return false
        if (selected.map { it.trim() } == correctTokens.map { it.trim() }) return true
        val joined = when (lang) {
            Lang.FR -> selected.joinToString(" ").replace(" '", "'")
            Lang.JP -> selected.joinToString("")
        }
        val candidates = (acceptedJoined + when (lang) {
            Lang.FR -> correctTokens.joinToString(" ")
            Lang.JP -> correctTokens.joinToString("")
        }).distinct()
        return matchesTextAnswer(lang, joined, candidates)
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

    fun evaluateSpokenAttempt(
        lang: Lang,
        spoken: String,
        target: String,
        accepted: List<String>,
    ): Pair<Boolean, Int> {
        val normSpoken = when (lang) {
            Lang.FR -> normalizeFrench(spoken, accentsOptional = true)
            Lang.JP -> normalizeJapanese(spoken)
        }
        if (normSpoken.isEmpty()) return false to 0
        val candidates = (accepted + target).distinct()
        if (matchesTextAnswer(lang, spoken, candidates)) return true to 100

        var bestSim = 0
        for (cand in candidates) {
            val normCand = when (lang) {
                Lang.FR -> normalizeFrench(cand, accentsOptional = true)
                Lang.JP -> normalizeJapanese(cand)
            }
            if (normCand.isEmpty()) continue
            val maxLen = maxOf(normSpoken.length, normCand.length).coerceAtLeast(1)
            val dist = levenshtein(normSpoken, normCand)
            val sim = (((maxLen - dist) * 100.0) / maxLen).toInt().coerceIn(0, 100)
            if (sim > bestSim) bestSim = sim
        }
        val threshold = if (lang == Lang.JP) 80 else 82
        return (bestSim >= threshold) to bestSim
    }

    fun buildWordDiff(lang: Lang, spoken: String, target: String): List<SpeechWordScore> {
        return if (lang == Lang.FR) {
            val spokenSet = tokenizeFrenchWords(spoken).map { normalizeFrench(it) }.toSet()
            tokenizeFrenchWords(target).map { w ->
                val ok = normalizeFrench(w) in spokenSet
                SpeechWordScore(word = w, score = if (ok) 100 else 55, errorType = if (ok) "None" else "Mispronunciation")
            }
        } else {
            val normSpoken = normalizeJapanese(spoken)
            val parts = target.trim()
                .split(Regex("[\\s、。！？!?,\\.・]+"))
                .filter { it.isNotBlank() }
                .ifEmpty { listOf(target.trim()) }
            parts.map { p ->
                val np = normalizeJapanese(p)
                val ok = np.isNotEmpty() && np in normSpoken
                SpeechWordScore(word = p, score = if (ok) 100 else 55, errorType = if (ok) "None" else "Mispronunciation")
            }
        }
    }

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev = IntArray(b.length + 1) { it }
        var cur = IntArray(b.length + 1)
        for (i in 1..a.length) {
            cur[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = minOf(
                    cur[j - 1] + 1,
                    prev[j] + 1,
                    prev[j - 1] + cost,
                )
            }
            val tmp = prev
            prev = cur
            cur = tmp
        }
        return prev[b.length]
    }
}
