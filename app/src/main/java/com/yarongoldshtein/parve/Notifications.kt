package com.yarongoldshtein.parve

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

object Notifications {
    private const val CHANNEL_TIMER = "timer_ongoing"
    // MIN importance = shown in the notification shade only, no status-bar icon.
    private const val CHANNEL_TIMER_HIDDEN = "timer_ongoing_hidden"
    // Android can't change a channel's sound/vibration later, so one channel per combination.
    private const val CHANNEL_PARVE = "parve_sound_vibrate"
    private const val CHANNEL_PARVE_NO_SOUND = "parve_vibrate"
    private const val CHANNEL_PARVE_NO_VIBRATION = "parve_sound"
    private const val CHANNEL_PARVE_QUIET = "parve_quiet"
    private const val ID_TIMER = 1
    private const val ID_PARVE = 2

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.deleteNotificationChannel("parve_alert") // replaced by the four channels below
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_TIMER,
                context.getString(R.string.channel_timer),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = context.getString(R.string.channel_timer_desc)
                setShowBadge(false)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_TIMER_HIDDEN,
                context.getString(R.string.channel_timer_hidden),
                NotificationManager.IMPORTANCE_MIN,
            ).apply { setShowBadge(false) }
        )
        parveChannel(context, nm, CHANNEL_PARVE, R.string.channel_parve, sound = true, vibrate = true)
        parveChannel(context, nm, CHANNEL_PARVE_NO_SOUND, R.string.channel_parve_no_sound, sound = false, vibrate = true)
        parveChannel(context, nm, CHANNEL_PARVE_NO_VIBRATION, R.string.channel_parve_no_vibration, sound = true, vibrate = false)
        parveChannel(context, nm, CHANNEL_PARVE_QUIET, R.string.channel_parve_quiet, sound = false, vibrate = false)
    }

    private fun parveChannel(
        context: Context,
        nm: NotificationManager,
        id: String,
        nameRes: Int,
        sound: Boolean,
        vibrate: Boolean,
    ) {
        nm.createNotificationChannel(
            NotificationChannel(id, context.getString(nameRes), NotificationManager.IMPORTANCE_HIGH).apply {
                description = context.getString(R.string.channel_parve_desc)
                enableVibration(vibrate)
                if (!sound) setSound(null, null)
            }
        )
    }

    fun openAppIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    /** "BESARI · Chicken", "BESARI · Beef" or "HALAVI". */
    fun stateTitle(context: Context, mode: Mode): String {
        val state = context.getString(mode.stateRes)
        return if (mode.isBesari) "$state · ${context.getString(mode.foodRes)}" else state
    }

    /** Ongoing notification: keeps the mode's icon in the status bar until [endTime]. */
    fun showTimer(context: Context, mode: Mode, endTime: Long) {
        val remaining = endTime - System.currentTimeMillis()
        if (remaining <= 0) return
        createChannels(context)
        val endText = formatClock(endTime)
        val channel = if (TimerPrefs.showIcon(context, mode)) CHANNEL_TIMER else CHANNEL_TIMER_HIDDEN
        // If the user swipes it away (allowed on Android 14+), put it back while the timer runs.
        val repostIntent = PendingIntent.getBroadcast(
            context,
            2,
            Intent(context, TimerReceiver::class.java).setAction(TimerReceiver.ACTION_REPOST),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(context, channel)
            .setSmallIcon(mode.statIconRes)
            .setContentTitle(stateTitle(context, mode))
            .setContentText(context.getString(R.string.until, endText))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(true)
            .setWhen(endTime)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            // The system removes the icon exactly at the end, even if the alarm is late.
            .setTimeoutAfter(remaining)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(openAppIntent(context))
            .setDeleteIntent(repostIntent)
            .addAction(0, context.getString(R.string.stop), TimerReceiver.stopIntent(context))
            .build()
        notify(context, ID_TIMER, n)
    }

    fun cancelTimer(context: Context) {
        NotificationManagerCompat.from(context).cancel(ID_TIMER)
    }

    /** Push notification: back to PARVE after [endedMode]'s timer. */
    fun showParve(context: Context, endedMode: Mode, stoppedEarly: Boolean) {
        if (!TimerPrefs.parveNotify(context)) return
        createChannels(context)
        val text = context.getString(
            when {
                endedMode.isBesari && stoppedEarly -> R.string.parve_after_meat_stopped
                endedMode.isBesari -> R.string.parve_after_meat
                stoppedEarly -> R.string.parve_after_dairy_stopped
                else -> R.string.parve_after_dairy
            }
        )
        val sound = TimerPrefs.parveSound(context)
        val vibrate = TimerPrefs.vibrate(context)
        val channel = when {
            sound && vibrate -> CHANNEL_PARVE
            vibrate -> CHANNEL_PARVE_NO_SOUND
            sound -> CHANNEL_PARVE_NO_VIBRATION
            else -> CHANNEL_PARVE_QUIET
        }
        val n = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_parve)
            .setContentTitle(context.getString(R.string.parve))
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context))
            .build()
        notify(context, ID_PARVE, n)
    }

    fun cancelParve(context: Context) {
        NotificationManagerCompat.from(context).cancel(ID_PARVE)
    }

    private fun notify(context: Context, id: Int, n: android.app.Notification) {
        val nm = NotificationManagerCompat.from(context)
        if (!nm.areNotificationsEnabled()) return
        try {
            nm.notify(id, n)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted; the app and widget still show the state.
        }
    }
}
