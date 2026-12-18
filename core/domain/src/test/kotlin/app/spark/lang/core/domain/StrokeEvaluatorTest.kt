package app.spark.lang.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StrokeEvaluatorTest {
    private val sampleCurveD = "M35,16.5c0.25,1.75,0.25,4.25-0.88,6.8C28.91,35.01,22.37,46.02,10.5,60.29"
    private val sampleHorizD = "M20,50c12-1,40-1,68,0"

    @Test
    fun `parses compact KanjiVG path with negative joins`() {
        val pts = StrokeEvaluator.sampleSvgPath(sampleCurveD)
        assertEquals(21, pts.size)
        assertEquals(35f, pts.first().x, 0.01f)
        assertEquals(16.5f, pts.first().y, 0.01f)
        assertEquals(10.5f, pts.last().x, 0.01f)
        assertEquals(60.29f, pts.last().y, 0.01f)
    }

    @Test
    fun `accepts accurate forward stroke and rejects reversed or off-target stroke`() {
        val target = StrokeEvaluator.sampleSvgPath(sampleCurveD)
        val goodUser = target.map { Pt(it.x + 2f, it.y - 2f) }
        assertTrue(StrokeEvaluator.evaluateStroke(goodUser, sampleCurveD).accepted)

        val reversedUser = target.reversed()
        val revCheck = StrokeEvaluator.evaluateStroke(reversedUser, sampleCurveD)
        assertFalse(revCheck.accepted)
        assertTrue(revCheck.hint.contains("direction", ignoreCase = true))

        val offTarget = listOf(Pt(80f, 80f), Pt(80f, 95f), Pt(90f, 100f))
        assertFalse(StrokeEvaluator.evaluateStroke(offTarget, sampleHorizD).accepted)
    }
}
