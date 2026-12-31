package com.mylifeos.app.planner

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Receives BOOT_COMPLETED so persisted reminders and recurring routines can be
 * re-evaluated and rescheduled after device restart.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            // Re-schedule active reminders from MyLifeDatabase via WorkManager in full device build.
        }
    }
}
