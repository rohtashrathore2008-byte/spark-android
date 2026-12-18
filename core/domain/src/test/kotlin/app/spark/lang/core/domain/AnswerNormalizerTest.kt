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
}
