package com.yarongoldshtein.parve

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Internal (non-exported) receiver for the alarm, notification and widget actions. */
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
            ACTION_START -> Mode.fromKey(intent.getStringExtra(EXTRA_MODE))
                ?.let { TimerController.start(context, it) }
            ACTION_REPOST -> {
                val mode = TimerPrefs.activeMode(context) ?: return
                if (end - now > 2_000) Notifications.showTimer(context, mode, end)
            }
        }
    }

    companion object {
        const val ACTION_FINISH = "com.yarongoldshtein.parve.action.FINISH"
        const val ACTION_STOP = "com.yarongoldshtein.parve.action.STOP"
        const val ACTION_START = "com.yarongoldshtein.parve.action.START"
        const val ACTION_REPOST = "com.yarongoldshtein.parve.action.REPOST"
        const val EXTRA_MODE = "mode"

        fun stopIntent(context: Context): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                1,
                Intent(context, TimerReceiver::class.java).setAction(ACTION_STOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )

        /** Distinct request codes so each mode gets its own PendingIntent. */
        fun startIntent(context: Context, mode: Mode): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                10 + mode.ordinal,
                Intent(context, TimerReceiver::class.java)
                    .setAction(ACTION_START)
                    .putExtra(EXTRA_MODE, mode.key),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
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
