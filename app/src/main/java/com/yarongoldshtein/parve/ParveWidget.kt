package com.yarongoldshtein.parve

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews

/**
 * Home-screen widgets: current state and live countdown, optionally with
 * Chicken / Beef / Dairy / Stop buttons. All sizes share the same view IDs.
 */
abstract class BaseWidget(
    private val layoutRes: Int,
    /** Compact widgets show "BESARI" only; the picture tells chicken from beef. */
    private val compact: Boolean,
    private val hasButtons: Boolean,
) : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        // Also finishes a timer whose alarm was missed, then redraws every widget.
        TimerController.restore(context)
    }

    fun buildViews(context: Context): RemoteViews {
        val views = RemoteViews(context.packageName, layoutRes)
        val mode = TimerPrefs.activeMode(context)
        val remaining = TimerPrefs.endTimeMillis(context) - System.currentTimeMillis()

        if (mode != null && remaining > 0) {
            val title = if (compact) {
                context.getString(mode.stateRes)
            } else {
                Notifications.stateTitle(context, mode)
            }
            views.setImageViewResource(R.id.widget_art, mode.artRes)
            views.setTextViewText(R.id.widget_state, title)
            views.setTextColor(R.id.widget_state, mode.argb)
            views.setChronometer(
                R.id.widget_timer, SystemClock.elapsedRealtime() + remaining, null, true
            )
            views.setChronometerCountDown(R.id.widget_timer, true)
            views.setViewVisibility(R.id.widget_timer, View.VISIBLE)
            views.setViewVisibility(R.id.widget_subtitle, View.GONE)
        } else {
            views.setImageViewResource(R.id.widget_art, R.drawable.art_leaf)
            views.setTextViewText(R.id.widget_state, context.getString(R.string.parve))
            views.setTextColor(R.id.widget_state, Mode.PARVE_GREEN)
            views.setChronometer(R.id.widget_timer, SystemClock.elapsedRealtime(), null, false)
            views.setViewVisibility(R.id.widget_timer, View.GONE)
            views.setViewVisibility(R.id.widget_subtitle, View.VISIBLE)
        }

        views.setOnClickPendingIntent(R.id.widget_header, Notifications.openAppIntent(context))
        if (hasButtons) {
            val running = mode != null && remaining > 0
            views.setViewVisibility(R.id.widget_stop, if (running) View.VISIBLE else View.GONE)
            // Timers hidden in Settings lose their button.
            Mode.entries.forEach { m ->
                views.setViewVisibility(
                    Mode.widgetButtonId(m),
                    if (TimerPrefs.isTimerShown(context, m)) View.VISIBLE else View.GONE,
                )
            }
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
        }
        return views
    }

    companion object {
        private val PROVIDERS: List<BaseWidget> by lazy {
            listOf(ParveWidgetLarge(), ParveWidgetStrip(), ParveWidgetSquare(), ParveWidgetMini())
        }

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            PROVIDERS.forEach { provider ->
                val ids = manager.getAppWidgetIds(ComponentName(context, provider.javaClass))
                if (ids.isNotEmpty()) manager.updateAppWidget(ids, provider.buildViews(context))
            }
        }
    }
}

/** 4×2: picture, full state title, countdown, and text buttons. */
class ParveWidgetLarge : BaseWidget(R.layout.widget_large, compact = false, hasButtons = true)

/** 4×1: one row with picture, state, countdown and icon buttons. */
class ParveWidgetStrip : BaseWidget(R.layout.widget_strip, compact = true, hasButtons = true)

/** 2×2: state and countdown on top, 2×2 grid of icon buttons. */
class ParveWidgetSquare : BaseWidget(R.layout.widget_square, compact = true, hasButtons = true)

/** 2×1: picture, state and countdown only; tap opens the app. */
class ParveWidgetMini : BaseWidget(R.layout.widget_mini, compact = true, hasButtons = false)
