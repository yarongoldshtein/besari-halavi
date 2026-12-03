package com.yarongoldshtein.parve

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Persistent timer state. No active mode (end time 0) means PARVE. */
object TimerPrefs {
    private const val FILE = "parve_timer"
    private const val KEY_END_TIME = "end_time_millis"
    private const val KEY_ACTIVE_MODE = "active_mode"
    private const val KEY_SHOW_BESARI_ICON = "show_besari_icon"
    private const val KEY_SHOW_HALAVI_ICON = "show_halavi_icon"
    private const val KEY_PARVE_NOTIFY = "parve_notify"
    private const val KEY_PARVE_SOUND = "parve_sound"
    private const val KEY_VIBRATE = "vibrate"
    private const val KEY_WELCOME_SEEN = "welcome_seen"

    private fun prefs(context: Context) =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    private fun durationKey(mode: Mode) = "duration_${mode.key}"

    fun durationMinutes(context: Context, mode: Mode): Int =
        prefs(context).getInt(durationKey(mode), mode.defaultMinutes)

    fun setDurationMinutes(context: Context, mode: Mode, minutes: Int) {
        prefs(context).edit().putInt(durationKey(mode), minutes.coerceAtLeast(1)).apply()
    }

    fun endTimeMillis(context: Context): Long = prefs(context).getLong(KEY_END_TIME, 0L)

    /** The running timer, or null when PARVE. A timer saved without a mode counts as BEEF. */
    fun activeMode(context: Context): Mode? {
        if (endTimeMillis(context) == 0L) return null
        return Mode.fromKey(prefs(context).getString(KEY_ACTIVE_MODE, null)) ?: Mode.BEEF
    }

    fun setActive(context: Context, mode: Mode?, end: Long) {
        // commit() so the state is on disk before a receiver/process may die.
        prefs(context).edit()
            .putLong(KEY_END_TIME, if (mode == null) 0L else end)
            .putString(KEY_ACTIVE_MODE, mode?.key)
            .commit()
    }

    fun isRunning(context: Context): Boolean = endTimeMillis(context) > 0L

    fun showBesariIcon(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SHOW_BESARI_ICON, true)

    fun setShowBesariIcon(context: Context, show: Boolean) {
        prefs(context).edit().putBoolean(KEY_SHOW_BESARI_ICON, show).apply()
    }

    fun showHalaviIcon(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SHOW_HALAVI_ICON, true)

    fun setShowHalaviIcon(context: Context, show: Boolean) {
        prefs(context).edit().putBoolean(KEY_SHOW_HALAVI_ICON, show).apply()
    }

    private fun shownKey(mode: Mode) = "show_timer_${mode.key}"

    /** Whether [mode]'s timer appears on the main screen and in the widgets. */
    fun isTimerShown(context: Context, mode: Mode): Boolean =
        prefs(context).getBoolean(shownKey(mode), true)

    fun shownModes(context: Context): List<Mode> = Mode.entries.filter { isTimerShown(context, it) }

    /** Returns false, and changes nothing, if this would hide the last visible timer. */
    fun setTimerShown(context: Context, mode: Mode, show: Boolean): Boolean {
        if (!show && shownModes(context) == listOf(mode)) return false
        prefs(context).edit().putBoolean(shownKey(mode), show).apply()
        return true
    }

    /** Send the PARVE notification when a timer ends or is stopped. */
    fun parveNotify(context: Context) = prefs(context).getBoolean(KEY_PARVE_NOTIFY, true)

    fun setParveNotify(context: Context, on: Boolean) =
        prefs(context).edit().putBoolean(KEY_PARVE_NOTIFY, on).apply()

    fun parveSound(context: Context) = prefs(context).getBoolean(KEY_PARVE_SOUND, true)

    fun setParveSound(context: Context, on: Boolean) =
        prefs(context).edit().putBoolean(KEY_PARVE_SOUND, on).apply()

    /** Vibration for the PARVE notification and for tapping the picture. */
    fun vibrate(context: Context) = prefs(context).getBoolean(KEY_VIBRATE, true)

    fun setVibrate(context: Context, on: Boolean) =
        prefs(context).edit().putBoolean(KEY_VIBRATE, on).apply()

    /** The first-launch welcome screen is shown only once. */
    fun welcomeSeen(context: Context) = prefs(context).getBoolean(KEY_WELCOME_SEEN, false)

    fun setWelcomeSeen(context: Context) =
        prefs(context).edit().putBoolean(KEY_WELCOME_SEEN, true).apply()

    fun showIcon(context: Context, mode: Mode): Boolean =
        if (mode.isBesari) showBesariIcon(context) else showHalaviIcon(context)
}

fun formatDuration(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    val hours = when (h) {
        1 -> "שעה"
        2 -> "שעתיים"
        else -> "$h שעות"
    }
    val mins = if (m == 1) "דקה" else "$m דקות"
    return when {
        m == 0 -> hours
        h == 0 -> mins
        // "ו-30 דקות" before a number, "ודקה" before a word
        m == 1 -> "$hours ו$mins"
        else -> "$hours ו-$mins"
    }
}

/** Clock time in 24-hour format, e.g. "18:42". */
fun formatClock(millis: Long): String =
    SimpleDateFormat("HH:mm", Locale.ROOT).format(Date(millis))

/** H:MM:SS, rounded up so the countdown never shows 0:00:00 before the end. */
fun formatRemaining(millis: Long): String {
    val total = (millis.coerceAtLeast(0) + 999) / 1000
    return "%d:%02d:%02d".format(total / 3600, (total % 3600) / 60, total % 60)
}
