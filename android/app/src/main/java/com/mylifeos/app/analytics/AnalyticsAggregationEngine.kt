package com.mylifeos.app.analytics

import com.mylifeos.app.data.local.ExerciseEntryEntity
import com.mylifeos.app.data.local.FinanceTransactionEntity
import com.mylifeos.app.data.local.JournalEntryEntity
import com.mylifeos.app.data.local.PlannerTaskEntity
import com.mylifeos.app.data.local.SleepRecordEntity
import com.mylifeos.app.data.local.StudySessionEntity
import com.mylifeos.app.data.local.WaterLogEntity

/**
 * Phase 6 — Offline Progress Analytics Aggregation Engine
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
        journalEntries: List<JournalEntryEntity>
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
            journalCount = journalCount
        )
    }
}
