package com.mylifeos.app

import com.mylifeos.app.data.local.FlashcardEntity
import com.mylifeos.app.study.Sm2Scheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Sm2SchedulerTest {

    @Test
    fun goodReviews_progressIntervalAndCount() {
        val initial = FlashcardEntity(
            id = "fc1",
            front = "Q",
            back = "A",
            intervalDays = 1,
            easeFactor = 2.5,
            nextReviewDateIso = "2026-12-31",
            reviewCount = 0
        )

        val first = Sm2Scheduler.schedule(initial, quality = 4, todayIso = "2026-12-31")
        assertEquals(1, first.reviewCount)
        assertEquals(1, first.intervalDays)
        assertEquals("2027-01-01", first.nextReviewDateIso)

        val second = Sm2Scheduler.schedule(first, quality = 4, todayIso = "2027-01-01")
        assertEquals(2, second.reviewCount)
        assertEquals(6, second.intervalDays)
        assertEquals("2027-01-07", second.nextReviewDateIso)

        val third = Sm2Scheduler.schedule(second, quality = 4, todayIso = "2027-01-07")
        assertEquals(3, third.reviewCount)
        assertTrue(third.intervalDays > second.intervalDays)
    }

    @Test
    fun againRating_resetsIntervalAndReviewCount() {
        val learned = FlashcardEntity(
            id = "fc2",
            front = "Q",
            back = "A",
            intervalDays = 15,
            easeFactor = 2.5,
            nextReviewDateIso = "2026-12-31",
            reviewCount = 4
        )
        val reset = Sm2Scheduler.schedule(learned, quality = 1, todayIso = "2026-12-31")
        assertEquals(0, reset.reviewCount)
        assertEquals(1, reset.intervalDays)
        assertEquals("2027-01-01", reset.nextReviewDateIso)
        assertTrue(reset.easeFactor >= 1.3)
    }
}
