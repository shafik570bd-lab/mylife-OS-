package com.mylifeos.app.planner

import com.mylifeos.app.data.local.PlannerTaskEntity
import java.security.MessageDigest
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs

/**
 * Transparent delivery status shown to the user for each reminder.
 * Never claims guaranteed delivery when Android permissions or OEM battery limits intervene.
 */
enum class ReminderDeliveryStatus(val label: String) {
    SCHEDULED_EXACT("Scheduled exactly"),
    SCHEDULED_APPROXIMATE("Scheduled approximately"),
    WAITING_FOR_PERMISSION("Waiting for permission"),
    FAILED("Failed to schedule"),
    SKIPPED_PAST("Past due — not scheduled"),
    NOT_SCHEDULED("Not scheduled")
}

data class ReminderScheduleDecision(
    val taskId: String,
    val status: ReminderDeliveryStatus,
    val shouldSchedule: Boolean,
    val triggerEpochMs: Long?,
    val useExact: Boolean,
    val notificationId: Int,
    val explanation: String
)

/**
 * Pure-Kotlin reminder calculation and policy engine.
 * Kept free of Android framework types so it can run directly under JVM unit tests.
 */
object ReminderTriggerCalculator {

    private const val MAX_RECURRENCE_STEPS = 400

    /**
     * Generates a stable, deterministic, non-negative Int request code / notification ID
     * from a reminder UUID string so PendingIntents survive restarts and reboots.
     */
    fun stableNotificationId(reminderId: String): Int {
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(reminderId.toByteArray(Charsets.UTF_8))
            val value = ((digest[0].toInt() and 0xFF) shl 24) or
                ((digest[1].toInt() and 0xFF) shl 16) or
                ((digest[2].toInt() and 0xFF) shl 8) or
                (digest[3].toInt() and 0xFF)
            (value and 0x7FFF_FFFF).let { if (it == 0) 1 else it }
        } catch (_: Exception) {
            val fallback = abs(reminderId.hashCode())
            if (fallback == 0 || fallback == Int.MIN_VALUE) 1 else fallback
        }
    }

    /**
     * Calculates the next trigger epoch millisecond for a task's dateIso + dueTime + recurrence.
     * Returns null when date/time is missing, malformed, or a non-recurring reminder is in the past.
     */
    fun computeTriggerEpochMs(
        dateIso: String,
        dueTime: String?,
        recurrence: String,
        nowEpochMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long? {
        val cleanTime = dueTime?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val date = runCatching { LocalDate.parse(dateIso.trim()) }.getOrNull() ?: return null
        val time = runCatching { parseLocalTime(cleanTime) }.getOrNull() ?: return null

        var candidate = ZonedDateTime.of(date, time, zoneId)
        val normRecurrence = recurrence.trim().lowercase()

        if (normRecurrence == "none" || normRecurrence.isEmpty()) {
            val ms = candidate.toInstant().toEpochMilli()
            return if (ms > nowEpochMs) ms else null
        }

        var steps = 0
        while (candidate.toInstant().toEpochMilli() <= nowEpochMs && steps < MAX_RECURRENCE_STEPS) {
            candidate = when (normRecurrence) {
                "daily" -> candidate.plusDays(1)
                "weekly" -> candidate.plusWeeks(1)
                "monthly" -> candidate.plusMonths(1)
                else -> return null
            }
            steps++
        }
        val finalMs = candidate.toInstant().toEpochMilli()
        return if (finalMs > nowEpochMs) finalMs else null
    }

    private fun parseLocalTime(raw: String): LocalTime {
        val parts = raw.split(":")
        require(parts.size == 2) { "Time must be HH:mm" }
        val hour = parts[0].toInt()
        val minute = parts[1].toInt()
        return LocalTime.of(hour, minute)
    }

    /**
     * Determines whether and how a task's reminder should be scheduled.
     */
    fun decideSchedule(
        task: PlannerTaskEntity,
        nowEpochMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
        canScheduleExact: Boolean,
        canPostNotifications: Boolean
    ): ReminderScheduleDecision {
        val notifId = stableNotificationId(task.id)
        val isReminderEligible = !task.done && (task.kind == "reminder" || task.exactAlarmRequested)
        if (!isReminderEligible || task.dueTime.isNullOrBlank()) {
            return ReminderScheduleDecision(
                taskId = task.id,
                status = ReminderDeliveryStatus.NOT_SCHEDULED,
                shouldSchedule = false,
                triggerEpochMs = null,
                useExact = false,
                notificationId = notifId,
                explanation = if (task.done) "Reminder completed; alarm cancelled." else "No active reminder time set."
            )
        }

        val triggerMs = computeTriggerEpochMs(
            dateIso = task.dateIso,
            dueTime = task.dueTime,
            recurrence = task.recurrence,
            nowEpochMs = nowEpochMs,
            zoneId = zoneId
        ) ?: return ReminderScheduleDecision(
            taskId = task.id,
            status = ReminderDeliveryStatus.SKIPPED_PAST,
            shouldSchedule = false,
            triggerEpochMs = null,
            useExact = false,
            notificationId = notifId,
            explanation = "Scheduled time has already passed."
        )

        if (!canPostNotifications) {
            return ReminderScheduleDecision(
                taskId = task.id,
                status = ReminderDeliveryStatus.WAITING_FOR_PERMISSION,
                shouldSchedule = false,
                triggerEpochMs = triggerMs,
                useExact = false,
                notificationId = notifId,
                explanation = "Notification permission is denied. Grant notifications to deliver this reminder."
            )
        }

        return if (task.exactAlarmRequested && canScheduleExact) {
            ReminderScheduleDecision(
                taskId = task.id,
                status = ReminderDeliveryStatus.SCHEDULED_EXACT,
                shouldSchedule = true,
                triggerEpochMs = triggerMs,
                useExact = true,
                notificationId = notifId,
                explanation = "Scheduled with exact alarm (subject to device battery settings)."
            )
        } else if (task.exactAlarmRequested) {
            ReminderScheduleDecision(
                taskId = task.id,
                status = ReminderDeliveryStatus.SCHEDULED_APPROXIMATE,
                shouldSchedule = true,
                triggerEpochMs = triggerMs,
                useExact = false,
                notificationId = notifId,
                explanation = "Exact alarm permission is unavailable. Scheduled as an approximate fallback."
            )
        } else {
            ReminderScheduleDecision(
                taskId = task.id,
                status = ReminderDeliveryStatus.SCHEDULED_APPROXIMATE,
                shouldSchedule = true,
                triggerEpochMs = triggerMs,
                useExact = false,
                notificationId = notifId,
                explanation = "Scheduled as a battery-friendly approximate reminder."
            )
        }
    }

    /**
     * Computes which reminder IDs should be cancelled vs scheduled during reconciliation
     * to prevent duplicate or orphaned alarms across edits and reboots.
     */
    fun computeReconciliationIds(
        activeTasks: List<PlannerTaskEntity>,
        previouslyScheduledIds: Set<String>
    ): Pair<List<PlannerTaskEntity>, Set<String>> {
        val uniqueById = activeTasks.associateBy { it.id }
        val toSchedule = uniqueById.values.filter {
            !it.done && (it.kind == "reminder" || it.exactAlarmRequested) && !it.dueTime.isNullOrBlank()
        }
        val activeIds = toSchedule.map { it.id }.toSet()
        val toCancel = previouslyScheduledIds - activeIds
        return toSchedule to toCancel
    }

    fun formatNotificationBody(category: String, dueTime: String?, notes: String?): String {
        return buildString {
            append(category.ifBlank { "Personal" })
            dueTime?.trim()?.takeIf { it.isNotEmpty() }?.let { append(" • $it") }
            notes?.trim()?.takeIf { it.isNotEmpty() }?.let { append(" — $it") }
        }
    }
}
