package com.blankpages.trackify.domain

/**
 * Daily reminder time chosen by the user. Value is already validated, so the scheduler
 * only needs to read it without worrying about hour/minute bounds again.
 */
data class ReminderTime(val hour: Int, val minute: Int) {
    init {
        require(hour in 0..23) { "Jam harus 0..23" }
        require(minute in 0..59) { "Menit harus 0..59" }
    }

    /** Format for Settings, e.g. `20.00` or `07.05`. */
    val label: String get() = hour.toString().padStart(2, '0') + "." + minute.toString().padStart(2, '0')

    companion object {
        val DEFAULT = ReminderTime(20, 0)

        /** Safe variant for values from preferences/backup that may be out of range. */
        fun of(hour: Int, minute: Int): ReminderTime = ReminderTime(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
    }
}
