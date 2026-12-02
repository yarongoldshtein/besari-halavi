package app.besari

import android.content.Context

/** Persistent timer state. endTimeMillis == 0 means the timer is not running (HALAVI). */
object TimerPrefs {
    private const val FILE = "besari_timer"
    private const val KEY_DURATION_MIN = "duration_minutes"
    private const val KEY_END_TIME = "end_time_millis"
    private const val KEY_SHOW_BESARI_ICON = "show_besari_icon"
    private const val KEY_SHOW_HALAVI_ICON = "show_halavi_icon"

    const val DEFAULT_DURATION_MIN = 6 * 60
    val PRESET_HOURS = listOf(1, 3, 4, 5, 6)

    private fun prefs(context: Context) =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun durationMinutes(context: Context): Int =
        prefs(context).getInt(KEY_DURATION_MIN, DEFAULT_DURATION_MIN)

    fun setDurationMinutes(context: Context, minutes: Int) {
        prefs(context).edit().putInt(KEY_DURATION_MIN, minutes.coerceAtLeast(1)).apply()
    }

    fun endTimeMillis(context: Context): Long = prefs(context).getLong(KEY_END_TIME, 0L)

    fun setEndTimeMillis(context: Context, end: Long) {
        // commit() so the state is on disk before a receiver/process may die.
        prefs(context).edit().putLong(KEY_END_TIME, end).commit()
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
}

fun formatDuration(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return when {
        m == 0 && h == 1 -> "1 hour"
        m == 0 -> "$h hours"
        h == 0 -> "$m min"
        else -> "$h h $m min"
    }
}
