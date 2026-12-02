package app.besari

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews

/** Home-screen widget: current state, live countdown, and Chicken / Beef / Dairy / Stop buttons. */
class BesariWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        // Also finishes a timer whose alarm was missed, then redraws every widget.
        TimerController.restore(context)
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, BesariWidget::class.java))
            if (ids.isNotEmpty()) manager.updateAppWidget(ids, buildViews(context))
        }

        private fun buildViews(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_besari)
            val mode = TimerPrefs.activeMode(context)
            val remaining = TimerPrefs.endTimeMillis(context) - System.currentTimeMillis()

            if (mode != null && remaining > 0) {
                views.setImageViewResource(R.id.widget_art, mode.artRes)
                views.setTextViewText(R.id.widget_state, Notifications.stateTitle(context, mode))
                views.setTextColor(R.id.widget_state, mode.argb)
                views.setChronometer(
                    R.id.widget_timer, SystemClock.elapsedRealtime() + remaining, null, true
                )
                views.setChronometerCountDown(R.id.widget_timer, true)
                views.setViewVisibility(R.id.widget_timer, View.VISIBLE)
                views.setViewVisibility(R.id.widget_subtitle, View.GONE)
                views.setViewVisibility(R.id.widget_stop, View.VISIBLE)
            } else {
                views.setImageViewResource(R.id.widget_art, R.drawable.art_leaf)
                views.setTextViewText(R.id.widget_state, context.getString(R.string.parve))
                views.setTextColor(R.id.widget_state, Mode.PARVE_GREEN)
                views.setChronometer(R.id.widget_timer, SystemClock.elapsedRealtime(), null, false)
                views.setViewVisibility(R.id.widget_timer, View.GONE)
                views.setViewVisibility(R.id.widget_subtitle, View.VISIBLE)
                views.setViewVisibility(R.id.widget_stop, View.GONE)
            }

            views.setOnClickPendingIntent(R.id.widget_header, Notifications.openAppIntent(context))
            views.setOnClickPendingIntent(
                R.id.widget_chicken, TimerReceiver.startIntent(context, Mode.CHICKEN)
            )
            views.setOnClickPendingIntent(
                R.id.widget_beef, TimerReceiver.startIntent(context, Mode.BEEF)
            )
            views.setOnClickPendingIntent(
                R.id.widget_dairy, TimerReceiver.startIntent(context, Mode.DAIRY)
            )
            views.setOnClickPendingIntent(R.id.widget_stop, TimerReceiver.stopIntent(context))
            return views
        }
    }
}
