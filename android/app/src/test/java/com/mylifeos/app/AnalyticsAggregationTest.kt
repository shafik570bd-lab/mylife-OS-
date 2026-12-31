package com.mylifeos.app

import com.mylifeos.app.analytics.AnalyticsAggregationEngine
import com.mylifeos.app.data.local.FinanceTransactionEntity
import com.mylifeos.app.data.local.SleepRecordEntity
import com.mylifeos.app.data.local.WaterLogEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AnalyticsAggregationTest {

    @Test
    fun missingDaysAreExcludedFromSleepAndWaterAverages() {
        val sleep = listOf(
            SleepRecordEntity(
                id = "s1",
                dateIso = "2026-12-29",
                bedtime = "23:00",
                wakeTime = "06:30",
                durationMinutes = 450,
                quality = 4,
                daytimeTiredness = 2,
                isRestDay = false
            ),
            SleepRecordEntity(
                id = "s2",
                dateIso = "2026-12-30",
                bedtime = "23:30",
                wakeTime = "06:00",
                durationMinutes = 390,
                quality = 3,
                daytimeTiredness = 3,
                isRestDay = false
            )
        )
        val water = listOf(
            WaterLogEntity(id = "w1", dateIso = "2026-12-30", time = "09:00", amountMl = 1000),
            WaterLogEntity(id = "w2", dateIso = "2026-12-30", time = "14:00", amountMl = 500)
        )

        val snapshot = AnalyticsAggregationEngine.summarizePeriod(
            startDateIso = "2026-12-25",
            endDateIso = "2026-12-31",
            tasks = emptyList(),
            studySessions = emptyList(),
            sleepRecords = sleep,
            exercises = emptyList(),
            waterLogs = water,
            transactions = emptyList(),
            journalEntries = emptyList()
        )

        assertEquals(2, snapshot.sleep.nightsLogged)
        assertEquals(420, snapshot.sleep.avgDurationMinutes)
        assertEquals(1, snapshot.hydration.loggedDaysCount)
        assertEquals(1500, snapshot.hydration.avgDailyWaterMl)
    }

    @Test
    fun emptyRangeReturnsNullAveragesInsteadOfZero() {
        val snapshot = AnalyticsAggregationEngine.summarizePeriod(
            startDateIso = "2026-12-25",
            endDateIso = "2026-12-31",
            tasks = emptyList(),
            studySessions = emptyList(),
            sleepRecords = emptyList(),
            exercises = emptyList(),
            waterLogs = emptyList(),
            transactions = listOf(
                FinanceTransactionEntity(
                    id = "tx1",
                    dateIso = "2026-12-01", // outside range
                    kind = "expense",
                    category = "Food",
                    description = "Outside window",
                    amount = 500.0
                )
            ),
            journalEntries = emptyList()
        )

        assertNull(snapshot.sleep.avgDurationMinutes)
        assertNull(snapshot.hydration.avgDailyWaterMl)
        assertNull(snapshot.goals.avgProgressPct)
        assertEquals(0, snapshot.finance.transactionCount)
        assertEquals(0.0, snapshot.finance.net, 0.001)
    }

    @Test
    fun habitsGoalsAndUnifiedTimeline_aggregateRealRecords() {
        val habits = listOf(
            com.mylifeos.app.data.local.HabitEntity(
                id = "h1",
                name = "Read 20m",
                schedule = "daily",
                completedDatesCsv = "2026-12-29,2026-12-30,2026-12-01"
            )
        )
        val goals = listOf(
            com.mylifeos.app.data.local.LifeGoalEntity(
                id = "g1",
                horizon = "medium",
                category = "Study",
                title = "Finish literature review",
                progressPct = 60
            )
        )
        val snapshot = AnalyticsAggregationEngine.summarizePeriod(
            startDateIso = "2026-12-25",
            endDateIso = "2026-12-31",
            tasks = emptyList(),
            studySessions = emptyList(),
            sleepRecords = emptyList(),
            exercises = emptyList(),
            waterLogs = emptyList(),
            transactions = emptyList(),
            journalEntries = emptyList(),
            habits = habits,
            goals = goals
        )
        assertEquals(1, snapshot.habits.totalHabits)
        assertEquals(2, snapshot.habits.totalCheckInsInRange)
        assertEquals(60, snapshot.goals.avgProgressPct)

        val timeline = AnalyticsAggregationEngine.buildUnifiedTimeline(
            tasks = emptyList(),
            studySessions = listOf(
                com.mylifeos.app.data.local.StudySessionEntity(
                    id = "st1",
                    dateIso = "2026-12-31",
                    topic = "SM-2 review",
                    durationMinutes = 30,
                    mode = "pomodoro"
                )
            ),
            sleepRecords = emptyList(),
            exercises = emptyList(),
            transactions = emptyList(),
            journalEntries = emptyList()
        )
        assertEquals(1, timeline.size)
        assertEquals("Study", timeline.first().domain)
    }
}
