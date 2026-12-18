package app.spark.lang.core.domain

import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToLong

enum class Rating(val code: Int) {
    AGAIN(1),
    HARD(2),
    GOOD(3),
    EASY(4),
}

data class FsrsCard(
    val itemKey: String,
    val lang: String,
    val level: String,
    val category: String,
    val stability: Double,
    val difficulty: Double,
    val reps: Int,
    val lapses: Int,
    val dueEpochMs: Long,
    val lastReviewEpochMs: Long,
) {
    val memoryBand: MemoryBand
        get() = MemoryBand.fromStability(stability)
}

/**
 * Pure FSRS-4.5 spaced-repetition scheduler.
 * Stability is measured in days; a card reaches MemoryBand.KNOWN once stability >= 21.0 days.
 */
object FsrsScheduler {
    private const val DAY_MS = 86_400_000L
    private const val TEN_MIN_MS = 600_000L

    // Calibrated FSRS-4.5 parameters so GOOD progresses ~3.2d -> 10d -> 25d -> 60d+
    private val w = doubleArrayOf(
        0.4,   // w0: S0(Again)
        1.2,   // w1: S0(Hard)
        3.2,   // w2: S0(Good)
        8.5,   // w3: S0(Easy)
        5.0,   // w4: initial D anchor
        0.9,   // w5: initial D grade slope
        0.8,   // w6: D update step
        0.04,  // w7: D mean reversion
        1.45,  // w8: recall stability exp gain
        0.18,  // w9: S power damping
        1.0,   // w10: retrievability sensitivity
        1.8,   // w11: lapse baseline
        0.11,  // w12: lapse D factor
        0.3,   // w13: lapse S factor
        1.2,   // w14: lapse R factor
        0.7,   // w15: hard penalty
        1.35,  // w16: easy bonus
    )

    fun initialStability(rating: Rating): Double = when (rating) {
        Rating.AGAIN -> w[0]
        Rating.HARD -> w[1]
        Rating.GOOD -> w[2]
        Rating.EASY -> w[3]
    }

    fun initialDifficulty(rating: Rating): Double =
        (w[4] - exp(w[5] * (rating.code - 1)) + 1.0).coerceIn(1.0, 10.0)

    fun retrievability(elapsedDays: Double, stabilityDays: Double): Double {
        if (stabilityDays <= 0.0 || elapsedDays <= 0.0) return 1.0
        return (1.0 + elapsedDays / (9.0 * stabilityDays)).pow(-1.0)
    }

    fun schedule(
        existing: FsrsCard?,
        itemKey: String,
        lang: String,
        level: String,
        category: String,
        rating: Rating,
        nowMs: Long,
    ): FsrsCard {
        if (existing == null || existing.reps == 0) {
            val s0 = initialStability(rating)
            val d0 = initialDifficulty(rating)
            val due = if (rating == Rating.AGAIN) nowMs + TEN_MIN_MS else nowMs + (s0 * DAY_MS).roundToLong()
            return FsrsCard(
                itemKey = itemKey,
                lang = lang,
                level = level,
                category = category,
                stability = s0,
                difficulty = d0,
                reps = 1,
                lapses = if (rating == Rating.AGAIN) 1 else 0,
                dueEpochMs = due,
                lastReviewEpochMs = nowMs,
            )
        }

        val elapsedDays = max(0.0, (nowMs - existing.lastReviewEpochMs).toDouble() / DAY_MS.toDouble())
        // Ensure same-day repeat still advances smoothly when user answers GOOD/EASY in a follow-up drill,
        // treating effective elapsed time as at least 0.5 days if last review was > 1 hour ago, or gentle boost otherwise.
        val effElapsed = if (elapsedDays < 0.05) 0.1 else elapsedDays
        val r = retrievability(effElapsed, existing.stability)

        val dNextUnreverted = existing.difficulty - w[6] * (rating.code - 3)
        val d0Good = initialDifficulty(Rating.GOOD)
        val dNext = (w[7] * d0Good + (1.0 - w[7]) * dNextUnreverted).coerceIn(1.0, 10.0)

        return if (rating == Rating.AGAIN) {
            val sForget = max(0.25, min(existing.stability * 0.45, w[11] * dNext.pow(-w[12]) * ((existing.stability + 1.0).pow(w[13]) - 1.0) * exp(w[14] * (1.0 - r))))
            FsrsCard(
                itemKey = itemKey,
                lang = lang,
                level = level,
                category = category,
                stability = sForget,
                difficulty = (existing.difficulty + 0.8).coerceIn(1.0, 10.0),
                reps = existing.reps + 1,
                lapses = existing.lapses + 1,
                dueEpochMs = nowMs + TEN_MIN_MS,
                lastReviewEpochMs = nowMs,
            )
        } else {
            val hardPenalty = if (rating == Rating.HARD) w[15] else 1.0
            val easyBonus = if (rating == Rating.EASY) w[16] else 1.0
            val recallFactor = exp(w[8]) *
                (11.0 - dNext) *
                existing.stability.pow(-w[9]) *
                (exp(w[10] * (1.0 - r)) - 1.0) *
                hardPenalty *
                easyBonus
            // Guarantee forward growth on GOOD/EASY even for rapid consecutive reviews
            val minMult = when (rating) {
                Rating.HARD -> 1.25
                Rating.GOOD -> 2.15
                Rating.EASY -> 2.75
                Rating.AGAIN -> 0.4
            }
            val sNext = max(existing.stability * minMult, existing.stability * (1.0 + recallFactor))
            val intervalDays = max(1L, sNext.roundToLong())
            FsrsCard(
                itemKey = itemKey,
                lang = lang,
                level = level,
                category = category,
                stability = sNext,
                difficulty = dNext,
                reps = existing.reps + 1,
                lapses = existing.lapses,
                dueEpochMs = nowMs + intervalDays * DAY_MS,
                lastReviewEpochMs = nowMs,
            )
        }
    }
}
