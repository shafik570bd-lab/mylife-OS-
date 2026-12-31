package com.mylifeos.app.analytics

import com.mylifeos.app.data.local.ExerciseEntryEntity
import com.mylifeos.app.data.local.FinanceTransactionEntity
import com.mylifeos.app.data.local.HabitEntity
import com.mylifeos.app.data.local.JournalEntryEntity
import com.mylifeos.app.data.local.LifeGoalEntity
import com.mylifeos.app.data.local.PlannerTaskEntity
import com.mylifeos.app.data.local.SleepRecordEntity
import com.mylifeos.app.data.local.StudySessionEntity
import com.mylifeos.app.data.local.WaterLogEntity

/**
 * Offline Progress Analytics Aggregation Engine.
 *
 * Architectural safeguards:
 * - Aggregates directly from existing Room v5 entities (no extra database tables needed).
 * - Never computes a single combined "overall life score".
 * - Excludes unlogged days from averages (missing data != zero or failure).
 * - Produces neutral, non-diagnostic descriptive summaries only.
 */
object AnalyticsAggregationEngine {

    data class SleepSummary(
        val nightsLogged: Int,
        val avgDurationMinutes: Int?,
        val avgQuality: Double?,
        val restDays: Int
    )

    data class StudySummary(
        val sessionCount: Int,
        val totalMinutes: Int,
        val minutesByMode: Map<String, Int>
    )

    data class HydrationSummary(
        val loggedDaysCount: Int,
        val totalWaterMl: Int,
        val avgDailyWaterMl: Int?
    )

    data class FinanceSummary(
        val transactionCount: Int,
        val income: Double,
        val expense: Double,
        val net: Double,
        val expenseByCategory: Map<String, Double>
    )

    data class HabitSummary(
        val totalHabits: Int,
        val totalCheckInsInRange: Int,
        val activeDaysCount: Int
    )

    data class GoalSummary(
        val totalGoals: Int,
        val avgProgressPct: Int?
    )

    data class TimelineItem(
        val id: String,
        val dateIso: String,
        val domain: String,
        val title: String,
        val detail: String
    )

    data class PeriodSnapshot(
        val startDateIso: String,
        val endDateIso: String,
        val tasksCompleted: Int,
        val tasksOpen: Int,
        val study: StudySummary,
        val sleep: SleepSummary,
        val exerciseMinutes: Int,
        val hydration: HydrationSummary,
        val finance: FinanceSummary,
        val habits: HabitSummary,
        val goals: GoalSummary,
        val journalCount: Int
    )

    fun summarizePeriod(
        startDateIso: String,
        endDateIso: String,
        tasks: List<PlannerTaskEntity>,
        studySessions: List<StudySessionEntity>,
        sleepRecords: List<SleepRecordEntity>,
        exercises: List<ExerciseEntryEntity>,
        waterLogs: List<WaterLogEntity>,
        transactions: List<FinanceTransactionEntity>,
        journalEntries: List<JournalEntryEntity>,
        habits: List<HabitEntity> = emptyList(),
        goals: List<LifeGoalEntity> = emptyList()
    ): PeriodSnapshot {
        fun inRange(dateIso: String) = dateIso in startDateIso..endDateIso

        val tasksInRange = tasks.filter { inRange(it.dateIso) }
        val completed = tasksInRange.count { it.done }

        val studyInRange = studySessions.filter { inRange(it.dateIso) }
        val studyByMode = studyInRange.groupBy { it.mode }
            .mapValues { (_, list) -> list.sumOf { it.durationMinutes } }

        val sleepInRange = sleepRecords.filter { inRange(it.dateIso) }
        val avgSleepDur = if (sleepInRange.isEmpty()) null else {
            sleepInRange.map { it.durationMinutes }.average().toInt()
        }
        val avgSleepQual = if (sleepInRange.isEmpty()) null else {
            Math.round(sleepInRange.map { it.quality }.average() * 10.0) / 10.0
        }

        val exMinutes = exercises.filter { inRange(it.dateIso) }.sumOf { it.durationMinutes }

        val waterByDay = waterLogs.filter { inRange(it.dateIso) }
            .groupBy { it.dateIso }
            .mapValues { (_, list) -> list.sumOf { it.amountMl } }
        val avgWater = if (waterByDay.isEmpty()) null else {
            waterByDay.values.average().toInt()
        }

        val txInRange = transactions.filter { inRange(it.dateIso) }
        val income = txInRange.filter { it.kind == "income" }.sumOf { it.amount }
        val expense = txInRange.filter { it.kind == "expense" }.sumOf { it.amount }
        val expByCat = txInRange.filter { it.kind == "expense" }
            .groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        val habitDatesInRange = habits.flatMap { habit ->
            habit.completedDatesCsv
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() && inRange(it) }
        }
        val avgGoalProgress = if (goals.isEmpty()) null else {
            goals.map { it.progressPct }.average().toInt()
        }

        val journalCount = journalEntries.count { inRange(it.dateIso) }

        return PeriodSnapshot(
            startDateIso = startDateIso,
            endDateIso = endDateIso,
            tasksCompleted = completed,
            tasksOpen = tasksInRange.size - completed,
            study = StudySummary(
                sessionCount = studyInRange.size,
                totalMinutes = studyInRange.sumOf { it.durationMinutes },
                minutesByMode = studyByMode
            ),
            sleep = SleepSummary(
                nightsLogged = sleepInRange.size,
                avgDurationMinutes = avgSleepDur,
                avgQuality = avgSleepQual,
                restDays = sleepInRange.count { it.isRestDay }
            ),
            exerciseMinutes = exMinutes,
            hydration = HydrationSummary(
                loggedDaysCount = waterByDay.size,
                totalWaterMl = waterByDay.values.sum(),
                avgDailyWaterMl = avgWater
            ),
            finance = FinanceSummary(
                transactionCount = txInRange.size,
                income = income,
                expense = expense,
                net = income - expense,
                expenseByCategory = expByCat
            ),
            habits = HabitSummary(
                totalHabits = habits.size,
                totalCheckInsInRange = habitDatesInRange.size,
                activeDaysCount = habitDatesInRange.toSet().size
            ),
            goals = GoalSummary(
                totalGoals = goals.size,
                avgProgressPct = avgGoalProgress
            ),
            journalCount = journalCount
        )
    }

    fun buildUnifiedTimeline(
        tasks: List<PlannerTaskEntity>,
        studySessions: List<StudySessionEntity>,
        sleepRecords: List<SleepRecordEntity>,
        exercises: List<ExerciseEntryEntity>,
        transactions: List<FinanceTransactionEntity>,
        journalEntries: List<JournalEntryEntity>,
        currency: String = "BDT"
    ): List<TimelineItem> {
        val items = mutableListOf<TimelineItem>()
        tasks.forEach {
            items.add(
                TimelineItem(
                    id = "task_${it.id}",
                    dateIso = it.dateIso,
                    domain = "Task",
                    title = it.title,
                    detail = "${it.category} • ${if (it.done) "Done" else "Open"}"
                )
            )
        }
        studySessions.forEach {
            items.add(
                TimelineItem(
                    id = "study_${it.id}",
                    dateIso = it.dateIso,
                    domain = "Study",
                    title = it.topic,
                    detail = "${it.durationMinutes} min • ${it.mode}"
                )
            )
        }
        sleepRecords.forEach {
            items.add(
                TimelineItem(
                    id = "sleep_${it.id}",
                    dateIso = it.dateIso,
                    domain = "Sleep",
                    title = "${it.durationMinutes / 60}h ${it.durationMinutes % 60}m sleep",
                    detail = "${it.bedtime} – ${it.wakeTime} • quality ${it.quality}/5"
                )
            )
        }
        exercises.forEach {
            items.add(
                TimelineItem(
                    id = "ex_${it.id}",
                    dateIso = it.dateIso,
                    domain = "Exercise",
                    title = it.type,
                    detail = "${it.durationMinutes} min • ${it.intensity}"
                )
            )
        }
        transactions.forEach {
            items.add(
                TimelineItem(
                    id = "tx_${it.id}",
                    dateIso = it.dateIso,
                    domain = "Finance",
                    title = it.description,
                    detail = "${if (it.kind == "income") "+" else "-"}${it.amount} $currency • ${it.category}"
                )
            )
        }
        journalEntries.forEach {
            items.add(
                TimelineItem(
                    id = "jrn_${it.id}",
                    dateIso = it.dateIso,
                    domain = "Journal",
                    title = it.title,
                    detail = it.kind
                )
            )
        }
        return items.sortedByDescending { it.dateIso }
    }
}
