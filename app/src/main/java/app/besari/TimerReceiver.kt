package app.besari

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Internal (non-exported) receiver for the alarm and notification actions. */
class TimerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val end = TimerPrefs.endTimeMillis(context)
        val now = System.currentTimeMillis()
        when (intent.action) {
            ACTION_FINISH -> {
                if (end == 0L) return
                if (end - now > 1_000) {
                    TimerController.scheduleAlarm(context, end)
                } else {
                    TimerController.finish(context, stoppedEarly = false)
                }
            }
            ACTION_STOP -> TimerController.finish(context, stoppedEarly = true)
            ACTION_REPOST -> if (end - now > 2_000) Notifications.showBesari(context, end)
        }
    }

    companion object {
        const val ACTION_FINISH = "app.besari.action.FINISH"
        const val ACTION_STOP = "app.besari.action.STOP"
        const val ACTION_REPOST = "app.besari.action.REPOST"
    }
}

/** Exported only for system broadcasts; it never trusts intent extras. */
class SystemEventsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED",
            -> TimerController.restore(context)
        }
    }
}
