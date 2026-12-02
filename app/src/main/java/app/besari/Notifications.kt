package app.besari

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.text.DateFormat
import java.util.Date

object Notifications {
    private const val CHANNEL_BESARI = "besari_ongoing"
    private const val CHANNEL_HALAVI = "halavi_alert"
    // MIN importance = shown in the notification shade only, no status-bar icon.
    private const val CHANNEL_BESARI_HIDDEN = "besari_ongoing_hidden"
    private const val CHANNEL_HALAVI_HIDDEN = "halavi_alert_hidden"
    private const val ID_BESARI = 1
    private const val ID_HALAVI = 2

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_BESARI,
                context.getString(R.string.channel_besari),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = context.getString(R.string.channel_besari_desc)
                setShowBadge(false)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_HALAVI,
                context.getString(R.string.channel_halavi),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply { description = context.getString(R.string.channel_halavi_desc) }
        )
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_BESARI_HIDDEN,
                context.getString(R.string.channel_besari_hidden),
                NotificationManager.IMPORTANCE_MIN,
            ).apply { setShowBadge(false) }
        )
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_HALAVI_HIDDEN,
                context.getString(R.string.channel_halavi_hidden),
                NotificationManager.IMPORTANCE_MIN,
            )
        )
    }

    private fun openAppIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    /** Ongoing notification: keeps the meat icon in the status bar until [endTime]. */
    fun showBesari(context: Context, endTime: Long) {
        val remaining = endTime - System.currentTimeMillis()
        if (remaining <= 0) return
        createChannels(context)
        val endText = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(endTime))
        val stopIntent = PendingIntent.getBroadcast(
            context,
            1,
            Intent(context, TimerReceiver::class.java).setAction(TimerReceiver.ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        // If the user swipes it away (allowed on Android 14+), put it back while still BESARI.
        val repostIntent = PendingIntent.getBroadcast(
            context,
            2,
            Intent(context, TimerReceiver::class.java).setAction(TimerReceiver.ACTION_REPOST),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val channel = if (TimerPrefs.showBesariIcon(context)) CHANNEL_BESARI else CHANNEL_BESARI_HIDDEN
        val n = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_besari)
            .setContentTitle(context.getString(R.string.besari))
            .setContentText(context.getString(R.string.besari_until, endText))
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
            .addAction(0, context.getString(R.string.stop), stopIntent)
            .build()
        notify(context, ID_BESARI, n)
    }

    fun cancelBesari(context: Context) {
        NotificationManagerCompat.from(context).cancel(ID_BESARI)
    }

    /** Push notification: the user may now eat dairy. */
    fun showHalavi(context: Context, stoppedEarly: Boolean) {
        createChannels(context)
        val text = context.getString(
            if (stoppedEarly) R.string.halavi_stopped else R.string.halavi_done
        )
        val showIcon = TimerPrefs.showHalaviIcon(context)
        val n = NotificationCompat.Builder(context, if (showIcon) CHANNEL_HALAVI else CHANNEL_HALAVI_HIDDEN)
            .setSmallIcon(R.drawable.ic_stat_halavi)
            .setContentTitle(context.getString(R.string.halavi))
            .setContentText(text)
            .setPriority(if (showIcon) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_MIN)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context))
            .build()
        notify(context, ID_HALAVI, n)
    }

    fun cancelHalavi(context: Context) {
        NotificationManagerCompat.from(context).cancel(ID_HALAVI)
    }

    private fun notify(context: Context, id: Int, n: android.app.Notification) {
        val nm = NotificationManagerCompat.from(context)
        if (!nm.areNotificationsEnabled()) return
        try {
            nm.notify(id, n)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted; the in-app screen still shows the state.
        }
    }
}
