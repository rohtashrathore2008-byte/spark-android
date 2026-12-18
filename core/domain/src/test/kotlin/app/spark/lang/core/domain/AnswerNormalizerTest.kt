package app.spark.lang.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class AnswerNormalizerTest {
    @Test
    fun `french accent and apostrophe normalization accepts casual typing`() {
        assertTrue(
            AnswerNormalizer.matchesTextAnswer(
                Lang.FR,
                "Je voudrais un cafe, s’il vous plait.",
                listOf("Je voudrais un café, s'il vous plaît")
            )
        )
        assertFalse(
            AnswerNormalizer.matchesTextAnswer(
                Lang.FR,
                "Tu veux un thé",
                listOf("Je voudrais un café")
            )
        )
    }

    @Test
    fun `japanese normalization strips Japanese punctuation and fullwidth spaces`() {
        assertTrue(
            AnswerNormalizer.matchesTextAnswer(
                Lang.JP,
                "みず　を　ください。",
                listOf("みずをください")
            )
        )
    }

    @Test
    fun `shuffledChoice distributes correct index fairly across 120 trials`() {
        val rng = Random(42)
        val counts = IntArray(3)
        repeat(120) {
            val c = AnswerNormalizer.shuffledChoice("Right", listOf("Wrong A", "Wrong B"), rng)
            counts[c.correctIndex]++
        }
        for (i in 0..2) {
            assertTrue("Index $i count=${counts[i]} out of [25..55]", counts[i] in 25..55)
        }
        assertEquals(120, counts.sum())
    }

    @Test
    fun `word tiles matching validates French and Japanese token assembly`() {
        assertTrue(
            AnswerNormalizer.matchesTileTokens(
                Lang.FR,
                listOf("Je", "voudrais", "un", "café"),
                listOf("Je", "voudrais", "un", "café"),
                listOf("Je voudrais un café")
            )
        )
        assertTrue(
            AnswerNormalizer.matchesTileTokens(
                Lang.JP,
                listOf("水", "を", "ください"),
                listOf("水", "を", "ください"),
                listOf("水をください")
            )
        )
        assertFalse(
            AnswerNormalizer.matchesTileTokens(
                Lang.JP,
                listOf("水", "は"),
                listOf("水", "を", "ください"),
                listOf("水をください")
            )
        )
    }

    @Test
    fun `spoken attempt matcher handles near-matches and word diff`() {
        val (okFr, simFr) = AnswerNormalizer.evaluateSpokenAttempt(
            Lang.FR,
            "je voudrais un cafe s il vous plait",
            "Je voudrais un café, s'il vous plaît",
            emptyList(),
        )
        assertTrue(okFr)
        assertTrue(simFr >= 95)

        val (badFr, _) = AnswerNormalizer.evaluateSpokenAttempt(
            Lang.FR,
            "bonjour tout le monde",
            "Je voudrais un café",
            emptyList(),
        )
        assertFalse(badFr)

        val (okJp, _) = AnswerNormalizer.evaluateSpokenAttempt(
            Lang.JP,
            "みずをください",
            "水をください",
            listOf("みずをください"),
        )
        assertTrue(okJp)

        val diff = AnswerNormalizer.buildWordDiff(Lang.FR, "je voudrais cafe", "Je voudrais un café")
        assertEquals(4, diff.size)
        assertEquals(55, diff[2].score) // missing "un"
    }
}
