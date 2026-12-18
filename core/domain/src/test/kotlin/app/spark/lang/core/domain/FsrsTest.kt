package app.spark.lang.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FsrsTest {
    @Test
    fun `progression crosses KNOWN threshold after solid recalls`() {
        val dayMs = 86_400_000L
        var now = 1_700_000_000_000L
        var card: FsrsCard? = null

        card = FsrsScheduler.schedule(card, "fr:bonjour", "fr", "A1", "vocab", Rating.GOOD, now)
        assertEquals(MemoryBand.LEARNING, card.memoryBand)
        assertEquals(1, card.reps)

        now += 3 * dayMs
        card = FsrsScheduler.schedule(card, "fr:bonjour", "fr", "A1", "vocab", Rating.GOOD, now)
        assertEquals(MemoryBand.LEARNING, card.memoryBand)
        assertTrue(card.stability > 5.0)

        now += 9 * dayMs
        card = FsrsScheduler.schedule(card, "fr:bonjour", "fr", "A1", "vocab", Rating.GOOD, now)
        now += 15 * dayMs
        card = FsrsScheduler.schedule(card, "fr:bonjour", "fr", "A1", "vocab", Rating.GOOD, now)
        assertEquals(MemoryBand.KNOWN, card.memoryBand)
        assertTrue(card.stability >= MemoryBand.KNOWN_THRESHOLD_DAYS)
    }

    @Test
    fun `AGAIN drops stability and schedules quick 10-min re-check`() {
        val dayMs = 86_400_000L
        var now = 1_700_000_000_000L
        val learned = FsrsScheduler.schedule(null, "jp:猫", "jp", "N5", "kanji", Rating.EASY, now)
        now += 5 * dayMs
        val lapsed = FsrsScheduler.schedule(learned, "jp:猫", "jp", "N5", "kanji", Rating.AGAIN, now)

        assertEquals(1, lapsed.lapses)
        assertTrue(lapsed.stability < learned.stability)
        assertEquals(now + 600_000L, lapsed.dueEpochMs)
    }
}
