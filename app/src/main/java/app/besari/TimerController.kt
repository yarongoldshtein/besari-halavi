package app.besari

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

object TimerController {

    fun start(context: Context) {
        val minutes = TimerPrefs.durationMinutes(context)
        val end = System.currentTimeMillis() + minutes * 60_000L
        TimerPrefs.setEndTimeMillis(context, end)
        Notifications.cancelHalavi(context)
        Notifications.showBesari(context, end)
        scheduleAlarm(context, end)
    }

    /** Ends BESARI: removes the status-bar icon and sends the HALAVI push. */
    fun finish(context: Context, stoppedEarly: Boolean) {
        if (!TimerPrefs.isRunning(context)) return
        TimerPrefs.setEndTimeMillis(context, 0L)
        cancelAlarm(context)
        Notifications.cancelBesari(context)
        Notifications.showHalavi(context, stoppedEarly)
    }

    /** Re-creates the notification and alarm after reboot / update / permission change. */
    fun restore(context: Context) {
        val end = TimerPrefs.endTimeMillis(context)
        if (end == 0L) return
        if (end <= System.currentTimeMillis()) {
            finish(context, stoppedEarly = false)
        } else {
            Notifications.showBesari(context, end)
            scheduleAlarm(context, end)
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
