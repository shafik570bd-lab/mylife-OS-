package com.mylifeos.app.planner

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.mylifeos.app.MyLifeApplication

/**
 * Receives BOOT_COMPLETED and delegates reminder re-evaluation to WorkManager
 * so BroadcastReceiver.onReceive returns quickly without blocking the main thread.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val request = OneTimeWorkRequestBuilder<ReminderRescheduleWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                ReminderRescheduleWorker.UNIQUE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}

class ReminderRescheduleWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? MyLifeApplication ?: return Result.failure()
        val scheduler = PlannerAlarmScheduler(applicationContext)
        val reminders = app.database.plannerTaskDao().getActiveReminders()

        // Evaluate alarm capability transparently per reminder.
        // Actual AlarmManager PendingIntent dispatch & notification channel posting
        // are left to the notification receiver step before Phase 9 release.
        reminders.forEach { task ->
            scheduler.evaluateReminderCapability(task.exactAlarmRequested)
        }
        return Result.success()
    }

    companion object {
        const val UNIQUE_WORK_NAME = "mylife_os_reschedule_reminders"
    }
}
