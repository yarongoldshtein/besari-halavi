package com.yarongoldshtein.parve

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

object TimerController {

    /** Starts [mode]'s timer, replacing any timer that is already running. */
    fun start(context: Context, mode: Mode) {
        val minutes = TimerPrefs.durationMinutes(context, mode)
        val end = System.currentTimeMillis() + minutes * 60_000L
        TimerPrefs.setActive(context, mode, end)
        Notifications.cancelParve(context)
        Notifications.showTimer(context, mode, end)
        scheduleAlarm(context, end)
        BaseWidget.updateAll(context)
    }

    /** Back to PARVE: removes the status-bar icon and sends the PARVE push. */
    fun finish(context: Context, stoppedEarly: Boolean) {
        val mode = TimerPrefs.activeMode(context) ?: return
        TimerPrefs.setActive(context, null, 0L)
        cancelAlarm(context)
        Notifications.cancelTimer(context)
        Notifications.showParve(context, mode, stoppedEarly)
        BaseWidget.updateAll(context)
    }

    /** Re-creates the notification, alarm and widget after reboot / update / settings change. */
    fun restore(context: Context) {
        val mode = TimerPrefs.activeMode(context)
        val end = TimerPrefs.endTimeMillis(context)
        when {
            mode == null -> BaseWidget.updateAll(context)
            end <= System.currentTimeMillis() -> finish(context, stoppedEarly = false)
            else -> {
                Notifications.showTimer(context, mode, end)
                scheduleAlarm(context, end)
                BaseWidget.updateAll(context)
            }
        }
    }

    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    }

    private fun alarmIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, TimerReceiver::class.java).setAction(TimerReceiver.ACTION_FINISH),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    fun scheduleAlarm(context: Context, end: Long) {
        val am = context.getSystemService(AlarmManager::class.java)
        val pi = alarmIntent(context)
        if (canScheduleExact(context)) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, end, pi)
        } else {
            // Without the exact-alarm permission the push may arrive a few minutes late;
            // the status-bar icon is still removed on time via setTimeoutAfter.
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, end, pi)
        }
    }

    private fun cancelAlarm(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(alarmIntent(context))
    }
}
