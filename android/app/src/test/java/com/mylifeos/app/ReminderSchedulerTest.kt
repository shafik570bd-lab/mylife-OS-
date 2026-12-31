package com.mylifeos.app

import com.mylifeos.app.data.local.PlannerTaskEntity
import com.mylifeos.app.planner.ReminderDeliveryStatus
import com.mylifeos.app.planner.ReminderTriggerCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderSchedulerTest {

    private val utcZone: ZoneId = ZoneId.of("UTC")
    private val dhakaZone: ZoneId = ZoneId.of("Asia/Dhaka")

    private fun baseReminder(
        id: String = "rem-1",
        title: String = "Morning Review",
        dateIso: String = "2026-12-31",
        dueTime: String? = "10:00",
        kind: String = "reminder",
        recurrence: String = "none",
        done: Boolean = false,
        exactAlarmRequested: Boolean = true
    ): PlannerTaskEntity = PlannerTaskEntity(
        id = id,
        title = title,
        dateIso = dateIso,
        dueTime = dueTime,
        category = "Personal",
        priority = "high",
        kind = kind,
        recurrence = recurrence,
        done = done,
        exactAlarmRequested = exactAlarmRequested
    )

    @Test
    fun futureReminder_computesExactTriggerTimeInZone() {
        val nowMs = ZonedDateTime.of(2026, 12, 31, 9, 0, 0, 0, dhakaZone).toInstant().toEpochMilli()
        val expectedMs = ZonedDateTime.of(2026, 12, 31, 10, 30, 0, 0, dhakaZone).toInstant().toEpochMilli()

        val actual = ReminderTriggerCalculator.computeTriggerEpochMs(
            dateIso = "2026-12-31",
            dueTime = "10:30",
            recurrence = "none",
            nowEpochMs = nowMs,
            zoneId = dhakaZone
        )
        assertEquals(expectedMs, actual)
    }

    @Test
    fun pastNonRecurringReminder_returnsNullAndSkippedPast() {
        val nowMs = ZonedDateTime.of(2026, 12, 31, 12, 0, 0, 0, utcZone).toInstant().toEpochMilli()
        val task = baseReminder(dateIso = "2026-12-31", dueTime = "08:00", recurrence = "none")

        val trigger = ReminderTriggerCalculator.computeTriggerEpochMs(
            dateIso = task.dateIso,
            dueTime = task.dueTime,
            recurrence = task.recurrence,
            nowEpochMs = nowMs,
            zoneId = utcZone
        )
        assertNull(trigger)

        val decision = ReminderTriggerCalculator.decideSchedule(
            task = task,
            nowEpochMs = nowMs,
            zoneId = utcZone,
            canScheduleExact = true,
            canPostNotifications = true
        )
        assertFalse(decision.shouldSchedule)
        assertEquals(ReminderDeliveryStatus.SKIPPED_PAST, decision.status)
    }

    @Test
    fun blankOrMalformedTime_returnsNullAndNotScheduled() {
        val nowMs = ZonedDateTime.of(2026, 12, 31, 9, 0, 0, 0, utcZone).toInstant().toEpochMilli()

        assertNull(
            ReminderTriggerCalculator.computeTriggerEpochMs("2026-12-31", "", "none", nowMs, utcZone)
        )
        assertNull(
            ReminderTriggerCalculator.computeTriggerEpochMs("2026-12-31", "25:99", "none", nowMs, utcZone)
        )
        assertNull(
            ReminderTriggerCalculator.computeTriggerEpochMs("invalid-date", "10:00", "none", nowMs, utcZone)
        )

        val decision = ReminderTriggerCalculator.decideSchedule(
            task = baseReminder(dueTime = null),
            nowEpochMs = nowMs,
            zoneId = utcZone,
            canScheduleExact = true,
            canPostNotifications = true
        )
        assertFalse(decision.shouldSchedule)
        assertEquals(ReminderDeliveryStatus.NOT_SCHEDULED, decision.status)
    }

    @Test
    fun recurringReminders_advanceDailyWeeklyAndMonthly() {
        val nowMs = ZonedDateTime.of(2026, 12, 31, 10, 5, 0, 0, utcZone).toInstant().toEpochMilli()

        val nextDaily = ReminderTriggerCalculator.computeTriggerEpochMs(
            "2026-12-31", "10:00", "daily", nowMs, utcZone
        )
        val expectedDaily = ZonedDateTime.of(2027, 1, 1, 10, 0, 0, 0, utcZone).toInstant().toEpochMilli()
        assertEquals(expectedDaily, nextDaily)

        val nextWeekly = ReminderTriggerCalculator.computeTriggerEpochMs(
            "2026-12-31", "10:00", "weekly", nowMs, utcZone
        )
        val expectedWeekly = ZonedDateTime.of(2027, 1, 7, 10, 0, 0, 0, utcZone).toInstant().toEpochMilli()
        assertEquals(expectedWeekly, nextWeekly)

        val nextMonthly = ReminderTriggerCalculator.computeTriggerEpochMs(
            "2026-12-31", "10:00", "monthly", nowMs, utcZone
        )
        val expectedMonthly = ZonedDateTime.of(2027, 1, 31, 10, 0, 0, 0, utcZone).toInstant().toEpochMilli()
        assertEquals(expectedMonthly, nextMonthly)
    }

    @Test
    fun stableNotificationId_isDeterministicPositiveAndDistinct() {
        val first = ReminderTriggerCalculator.stableNotificationId("task-alpha")
        val firstRepeat = ReminderTriggerCalculator.stableNotificationId("task-alpha")
        val second = ReminderTriggerCalculator.stableNotificationId("task-beta")

        assertEquals(first, firstRepeat)
        assertTrue(first > 0)
        assertTrue(second > 0)
        assertNotEquals(first, second)
    }

    @Test
    fun reconciliationIds_deduplicatesActiveAndCancelsOrphans() {
        val active1 = baseReminder(id = "r1")
        val active1Dup = baseReminder(id = "r1", title = "Updated Morning Review")
        val completed = baseReminder(id = "r2", done = true)
        val nonReminder = baseReminder(id = "r3", kind = "task", exactAlarmRequested = false)

        val (toSchedule, toCancel) = ReminderTriggerCalculator.computeReconciliationIds(
            activeTasks = listOf(active1, active1Dup, completed, nonReminder),
            previouslyScheduledIds = setOf("r1", "r2", "r-deleted")
        )

        assertEquals(1, toSchedule.size)
        assertEquals("r1", toSchedule.first().id)
        assertEquals(setOf("r2", "r-deleted"), toCancel)
    }

    @Test
    fun permissionDenied_fallsBackOrWaitsWithoutSchedulingExact() {
        val nowMs = ZonedDateTime.of(2026, 12, 31, 9, 0, 0, 0, utcZone).toInstant().toEpochMilli()
        val task = baseReminder(dateIso = "2026-12-31", dueTime = "10:00", exactAlarmRequested = true)

        val noNotif = ReminderTriggerCalculator.decideSchedule(
            task = task,
            nowEpochMs = nowMs,
            zoneId = utcZone,
            canScheduleExact = true,
            canPostNotifications = false
        )
        assertFalse(noNotif.shouldSchedule)
        assertEquals(ReminderDeliveryStatus.WAITING_FOR_PERMISSION, noNotif.status)
        assertNotNull(noNotif.triggerEpochMs)

        val noExact = ReminderTriggerCalculator.decideSchedule(
            task = task,
            nowEpochMs = nowMs,
            zoneId = utcZone,
            canScheduleExact = false,
            canPostNotifications = true
        )
        assertTrue(noExact.shouldSchedule)
        assertFalse(noExact.useExact)
        assertEquals(ReminderDeliveryStatus.SCHEDULED_APPROXIMATE, noExact.status)
        assertNotNull(noExact.triggerEpochMs)

        val fullPerm = ReminderTriggerCalculator.decideSchedule(
            task = task,
            nowEpochMs = nowMs,
            zoneId = utcZone,
            canScheduleExact = true,
            canPostNotifications = true
        )
        assertTrue(fullPerm.shouldSchedule)
        assertTrue(fullPerm.useExact)
        assertEquals(ReminderDeliveryStatus.SCHEDULED_EXACT, fullPerm.status)
    }

    @Test
    fun completedOrDisabledReminder_isNotScheduled() {
        val nowMs = ZonedDateTime.of(2026, 12, 31, 9, 0, 0, 0, utcZone).toInstant().toEpochMilli()

        val doneDecision = ReminderTriggerCalculator.decideSchedule(
            task = baseReminder(done = true),
            nowEpochMs = nowMs,
            zoneId = utcZone,
            canScheduleExact = true,
            canPostNotifications = true
        )
        assertFalse(doneDecision.shouldSchedule)
        assertEquals(ReminderDeliveryStatus.NOT_SCHEDULED, doneDecision.status)

        val plainTaskDecision = ReminderTriggerCalculator.decideSchedule(
            task = baseReminder(kind = "task", exactAlarmRequested = false),
            nowEpochMs = nowMs,
            zoneId = utcZone,
            canScheduleExact = true,
            canPostNotifications = true
        )
        assertFalse(plainTaskDecision.shouldSchedule)
        assertEquals(ReminderDeliveryStatus.NOT_SCHEDULED, plainTaskDecision.status)
    }

    @Test
    fun editedReminderTime_producesNewTriggerEpoch() {
        val nowMs = ZonedDateTime.of(2026, 12, 31, 9, 0, 0, 0, utcZone).toInstant().toEpochMilli()
        val original = baseReminder(dateIso = "2026-12-31", dueTime = "10:00")
        val edited = original.copy(dateIso = "2027-01-01", dueTime = "14:15")

        val originalDecision = ReminderTriggerCalculator.decideSchedule(
            original, nowMs, utcZone, canScheduleExact = true, canPostNotifications = true
        )
        val editedDecision = ReminderTriggerCalculator.decideSchedule(
            edited, nowMs, utcZone, canScheduleExact = true, canPostNotifications = true
        )
        assertEquals(originalDecision.notificationId, editedDecision.notificationId)
        assertNotEquals(originalDecision.triggerEpochMs, editedDecision.triggerEpochMs)
    }

    @Test
    fun formatNotificationBody_combinesCategoryTimeAndNotes() {
        val full = ReminderTriggerCalculator.formatNotificationBody("Study", "18:30", "Review Ch. 4")
        assertEquals("Study • 18:30 — Review Ch. 4", full)

        val minimal = ReminderTriggerCalculator.formatNotificationBody("", null, null)
        assertEquals("Personal", minimal)
    }
}
