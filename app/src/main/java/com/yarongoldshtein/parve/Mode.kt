package com.yarongoldshtein.parve

/** The three timers. When none is running the user is PARVE (neutral). */
enum class Mode(
    val key: String,
    val defaultMinutes: Int,
    val presetMinutes: List<Int>,
) {
    CHICKEN("chicken", 3 * 60, listOf(60, 180, 240, 300, 360)),
    BEEF("beef", 6 * 60, listOf(60, 180, 240, 300, 360)),
    DAIRY("dairy", 30, listOf(15, 30, 60));

    /** CHICKEN and BEEF are BESARI; DAIRY is HALAVI. */
    val isBesari: Boolean get() = this != DAIRY

    val stateRes: Int get() = if (isBesari) R.string.besari else R.string.halavi

    val foodRes: Int
        get() = when (this) {
            CHICKEN -> R.string.chicken
            BEEF -> R.string.beef
            DAIRY -> R.string.dairy
        }

    val startRes: Int
        get() = when (this) {
            CHICKEN -> R.string.ate_chicken
            BEEF -> R.string.ate_beef
            DAIRY -> R.string.ate_dairy
        }

    val showTimerRes: Int
        get() = when (this) {
            CHICKEN -> R.string.show_timer_chicken
            BEEF -> R.string.show_timer_beef
            DAIRY -> R.string.show_timer_dairy
        }

    val waitTitleRes: Int
        get() = when (this) {
            CHICKEN -> R.string.wait_chicken
            BEEF -> R.string.wait_beef
            DAIRY -> R.string.wait_dairy
        }

    val artRes: Int
        get() = when (this) {
            CHICKEN -> R.drawable.art_chicken
            BEEF -> R.drawable.art_cow
            DAIRY -> R.drawable.art_milk
        }

    val statIconRes: Int
        get() = when (this) {
            CHICKEN -> R.drawable.ic_stat_chicken
            BEEF -> R.drawable.ic_stat_cow
            DAIRY -> R.drawable.ic_stat_halavi
        }

    val argb: Int get() = if (isBesari) MEAT_RED else MILK_BLUE

    companion object {
        val MEAT_RED = 0xFFC8553D.toInt()
        val MILK_BLUE = 0xFF3D7DC8.toInt()
        val PARVE_GREEN = 0xFF3A9B4A.toInt()

        fun fromKey(key: String?): Mode? = Mode.entries.firstOrNull { it.key == key }

        /** The widget button that starts each timer. */
        fun widgetButtonId(mode: Mode): Int = when (mode) {
            CHICKEN -> R.id.widget_chicken
            BEEF -> R.id.widget_beef
            DAIRY -> R.id.widget_dairy
        }
    }
}
