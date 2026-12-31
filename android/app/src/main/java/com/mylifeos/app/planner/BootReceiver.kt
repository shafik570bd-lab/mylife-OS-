package com.mylifeos.app.planner

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.mylifeos.app.MyLifeApplication

/**
 * Receives device lifecycle broadcasts (BOOT_COMPLETED, time changes, time-zone changes,
 * app updates, and exact-alarm permission changes) and delegates reminder rescheduling
 * to WorkManager so BroadcastReceiver.onReceive returns quickly.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val shouldReschedule = action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED)

        if (shouldReschedule) {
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
        val reminders = app.database.plannerTaskDao().getActiveReminders()
        app.alarmScheduler.rescheduleAll(reminders)
        return Result.success()
    }

    companion object {
        const val UNIQUE_WORK_NAME = "mylife_os_reschedule_reminders"
    }
}
