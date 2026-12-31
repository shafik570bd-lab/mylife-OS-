package com.mylifeos.app.planner

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mylifeos.app.MyLifeApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Receives scheduled reminder AlarmManager intents, verifies the reminder is still
 * active in Room (ignoring deleted/completed items), posts the notification safely,
 * and schedules the next occurrence for recurring reminders.
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != PlannerAlarmScheduler.ACTION_TRIGGER_REMINDER) return
        val reminderId = intent.getStringExtra(PlannerAlarmScheduler.EXTRA_REMINDER_ID)?.takeIf { it.isNotBlank() }
            ?: return
        val fallbackTitle = intent.getStringExtra(PlannerAlarmScheduler.EXTRA_TITLE).orEmpty()
        val fallbackBody = intent.getStringExtra(PlannerAlarmScheduler.EXTRA_BODY).orEmpty()

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val app = appContext as? MyLifeApplication
                if (app == null) {
                    val notifId = ReminderTriggerCalculator.stableNotificationId(reminderId)
                    ReminderNotificationHelper.postReminder(
                        context = appContext,
                        notificationId = notifId,
                        title = fallbackTitle.ifBlank { "Reminder" },
                        body = fallbackBody,
                        reminderId = reminderId
                    )
                    return@launch
                }

                val task = app.database.plannerTaskDao().getById(reminderId)
                // Guard against stale, deleted, completed, or disabled reminders.
                if (task == null || task.done || (task.kind != "reminder" && !task.exactAlarmRequested)) {
                    app.alarmScheduler.cancelReminder(reminderId)
                    return@launch
                }

                val notificationId = ReminderTriggerCalculator.stableNotificationId(task.id)
                val body = ReminderTriggerCalculator.formatNotificationBody(
                    category = task.category,
                    dueTime = task.dueTime,
                    notes = task.notes
                )

                ReminderNotificationHelper.postReminder(
                    context = appContext,
                    notificationId = notificationId,
                    title = task.title,
                    body = body,
                    reminderId = task.id
                )

                // Re-arm recurring reminders for their next future occurrence.
                if (task.recurrence != "none" && !task.dueTime.isNullOrBlank()) {
                    app.alarmScheduler.scheduleReminder(
                        task = task,
                        nowEpochMs = System.currentTimeMillis() + 1_000L
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
