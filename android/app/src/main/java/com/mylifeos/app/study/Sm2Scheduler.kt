package com.mylifeos.app.study

import com.mylifeos.app.data.local.FlashcardEntity
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * Standard SM-2 spaced-repetition scheduler operating strictly offline on Room FlashcardEntity.
 *
 * Quality ratings:
 * - 1 (Again): reset interval to 1 day
 * - 3 (Hard): modest growth with slight ease reduction
 * - 4 (Good): standard SM-2 progression
 * - 5 (Easy): accelerated interval with ease boost
 */
object Sm2Scheduler {
    fun schedule(
        card: FlashcardEntity,
        quality: Int,
        todayIso: String = LocalDate.now().toString()
    ): FlashcardEntity {
        val q = quality.coerceIn(0, 5)
        val today = runCatching { LocalDate.parse(todayIso) }.getOrElse { LocalDate.now() }

        val updatedEase = (card.easeFactor + (0.1 - (5 - q) * (0.08 + (5 - q) * 0.02)))
            .coerceAtLeast(1.3)

        val nextInterval: Int
        val nextReviewCount: Int
        if (q < 3) {
            nextInterval = 1
            nextReviewCount = 0
        } else {
            nextReviewCount = card.reviewCount + 1
            nextInterval = when (nextReviewCount) {
                1 -> if (q == 5) 4 else 1
                2 -> if (q == 5) 8 else if (q == 3) 4 else 6
                else -> {
                    val base = (card.intervalDays.coerceAtLeast(1) * updatedEase).roundToInt()
                    when (q) {
                        3 -> (base * 0.8).roundToInt().coerceAtLeast(2)
                        5 -> (base * 1.25).roundToInt().coerceAtLeast(base + 1)
                        else -> base.coerceAtLeast(2)
                    }
                }
            }
        }

        val nextDate = today.plusDays(nextInterval.toLong()).toString()
        return card.copy(
            intervalDays = nextInterval,
            easeFactor = Math.round(updatedEase * 100.0) / 100.0,
            nextReviewDateIso = nextDate,
            reviewCount = nextReviewCount
        )
    }
}
