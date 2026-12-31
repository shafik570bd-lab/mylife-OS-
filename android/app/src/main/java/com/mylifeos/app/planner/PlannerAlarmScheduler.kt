package com.mylifeos.app.planner

import android.app.AlarmManager
import android.content.Context
import android.os.Build

/**
 * Handles reminder & alarm capability checks transparently.
 * Never claims guaranteed exact delivery when Android OEM battery restrictions
 * or exact-alarm permissions deny scheduling.
 */
data class AlarmScheduleResult(
    val scheduledExact: Boolean,
    val fallbackInexact: Boolean,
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

    fun evaluateReminderCapability(exactRequested: Boolean): AlarmScheduleResult {
        if (!exactRequested) {
            return AlarmScheduleResult(
                scheduledExact = false,
                fallbackInexact = true,
                explanation = "Scheduled as battery-friendly inexact reminder via WorkManager/AlarmManager."
            )
        }
        return if (canScheduleExactAlarms()) {
            AlarmScheduleResult(
                scheduledExact = true,
                fallbackInexact = false,
                explanation = "Exact alarm permission granted. Will be rescheduled after device reboot."
            )
        } else {
            AlarmScheduleResult(
                scheduledExact = false,
                fallbackInexact = true,
                explanation = "Exact alarm permission is unavailable on this device. Falling back to inexact reminder delivery."
            )
        }
    }
}
