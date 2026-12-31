package com.mylifeos.app.planner

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.mylifeos.app.data.local.PlannerTaskEntity
import java.time.ZoneId

/**
 * Result returned after evaluating or executing an AlarmManager schedule request.
 * Never claims guaranteed exact delivery when Android OEM battery restrictions
 * or exact-alarm permissions deny scheduling.
 */
data class AlarmScheduleResult(
    val status: ReminderDeliveryStatus,
    val scheduledExact: Boolean,
    val fallbackInexact: Boolean,
    val triggerEpochMs: Long? = null,
    val explanation: String
)

class PlannerAlarmScheduler(private val context: Context) {

    fun canScheduleExactAlarms(): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun canPostNotifications(): Boolean = ReminderNotificationHelper.canPostNotifications(context)

    fun evaluateReminderCapability(exactRequested: Boolean): AlarmScheduleResult {
        if (!canPostNotifications()) {
            return AlarmScheduleResult(
                status = ReminderDeliveryStatus.WAITING_FOR_PERMISSION,
                scheduledExact = false,
                fallbackInexact = false,
                explanation = "Notification permission is denied. Reminders will wait until notifications are allowed."
            )
        }
        if (!exactRequested) {
            return AlarmScheduleResult(
                status = ReminderDeliveryStatus.SCHEDULED_APPROXIMATE,
                scheduledExact = false,
                fallbackInexact = true,
                explanation = "Scheduled as a battery-friendly approximate reminder."
            )
        }
        return if (canScheduleExactAlarms()) {
            AlarmScheduleResult(
                status = ReminderDeliveryStatus.SCHEDULED_EXACT,
                scheduledExact = true,
                fallbackInexact = false,
                explanation = "Exact alarm permission granted. Will reschedule after reboot, time, or time-zone changes."
            )
        } else {
            AlarmScheduleResult(
                status = ReminderDeliveryStatus.SCHEDULED_APPROXIMATE,
                scheduledExact = false,
                fallbackInexact = true,
                explanation = "Exact alarm permission is unavailable on this device. Falling back to approximate delivery."
            )
        }
    }

    /**
     * Cancels any existing alarm for the task ID, then schedules the next valid trigger
     * with AlarmManager using a unique immutable PendingIntent.
     */
    fun scheduleReminder(
        task: PlannerTaskEntity,
        nowEpochMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): AlarmScheduleResult {
        // Always cancel any prior alarm for this ID first to prevent duplicates on edits.
        cancelReminder(task.id)

        val decision = ReminderTriggerCalculator.decideSchedule(
            task = task,
            nowEpochMs = nowEpochMs,
            zoneId = zoneId,
            canScheduleExact = canScheduleExactAlarms(),
            canPostNotifications = canPostNotifications()
        )

        if (!decision.shouldSchedule || decision.triggerEpochMs == null) {
            return AlarmScheduleResult(
                status = decision.status,
                scheduledExact = false,
                fallbackInexact = false,
                triggerEpochMs = decision.triggerEpochMs,
                explanation = decision.explanation
            )
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return AlarmScheduleResult(
                status = ReminderDeliveryStatus.FAILED,
                scheduledExact = false,
                fallbackInexact = false,
                explanation = "AlarmManager service is unavailable on this device."
            )

        val pendingIntent = buildTriggerPendingIntent(task, decision.notificationId)

        return try {
            if (decision.useExact) {
                try {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        decision.triggerEpochMs,
                        pendingIntent
                    )
                    AlarmScheduleResult(
                        status = ReminderDeliveryStatus.SCHEDULED_EXACT,
                        scheduledExact = true,
                        fallbackInexact = false,
                        triggerEpochMs = decision.triggerEpochMs,
                        explanation = decision.explanation
                    )
                } catch (_: SecurityException) {
                    // Exact alarm permission revoked between check and schedule — fall back safely.
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        decision.triggerEpochMs,
                        pendingIntent
                    )
                    AlarmScheduleResult(
                        status = ReminderDeliveryStatus.SCHEDULED_APPROXIMATE,
                        scheduledExact = false,
                        fallbackInexact = true,
                        triggerEpochMs = decision.triggerEpochMs,
                        explanation = "Exact alarm permission was denied. Scheduled as an approximate fallback."
                    )
                }
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    decision.triggerEpochMs,
                    pendingIntent
                )
                AlarmScheduleResult(
                    status = ReminderDeliveryStatus.SCHEDULED_APPROXIMATE,
                    scheduledExact = false,
                    fallbackInexact = true,
                    triggerEpochMs = decision.triggerEpochMs,
                    explanation = decision.explanation
                )
            }
        } catch (err: Exception) {
            AlarmScheduleResult(
                status = ReminderDeliveryStatus.FAILED,
                scheduledExact = false,
                fallbackInexact = false,
                explanation = "Could not schedule reminder: ${err.message ?: "unexpected error"}"
            )
        }
    }

    /**
     * Cancels any scheduled alarm matching the reminder's unique stable PendingIntent.
     */
    fun cancelReminder(taskId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val requestCode = ReminderTriggerCalculator.stableNotificationId(taskId)
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_TRIGGER_REMINDER
            putExtra(EXTRA_REMINDER_ID, taskId)
        }
        val existing = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) {
            alarmManager.cancel(existing)
            existing.cancel()
        }
    }

    /**
     * Reconciles and reschedules all active reminders from Room (used after boot,
     * app restart, time/time-zone change, or permission updates).
     */
    fun rescheduleAll(
        activeReminders: List<PlannerTaskEntity>,
        nowEpochMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Map<String, AlarmScheduleResult> {
        val uniqueById = activeReminders.associateBy { it.id }
        val results = mutableMapOf<String, AlarmScheduleResult>()
        uniqueById.values.forEach { task ->
            results[task.id] = scheduleReminder(task, nowEpochMs, zoneId)
        }
        return results
    }

    private fun buildTriggerPendingIntent(task: PlannerTaskEntity, requestCode: Int): PendingIntent {
        val body = ReminderTriggerCalculator.formatNotificationBody(
            category = task.category,
            dueTime = task.dueTime,
            notes = task.notes
        )
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_TRIGGER_REMINDER
            putExtra(EXTRA_REMINDER_ID, task.id)
            putExtra(EXTRA_TITLE, task.title)
            putExtra(EXTRA_BODY, body)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun buildExactAlarmSettingsIntent(): Intent? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        } else {
            null
        }
    }

    fun buildAppNotificationSettingsIntent(): Intent {
        return Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
    }

    companion object {
        const val ACTION_TRIGGER_REMINDER = "com.mylifeos.app.ACTION_TRIGGER_REMINDER"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"
    }
}
