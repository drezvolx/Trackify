package com.blankpages.trackify.domain

import com.blankpages.trackify.core.bridge.TrackifyRustBridge
import org.json.JSONObject

/**
 * Daily reminder time chosen by the user. Value is already validated, so the scheduler
 * only needs to read it without worrying about hour/minute bounds again.
 */
data class ReminderTime(val hour: Int, val minute: Int) {
    init {
        require(hour in 0..23) { "Hour must be 0..23" }
        require(minute in 0..59) { "Minute must be 0..59" }
    }

    // (Reminder) > Display label.
    val label: String get() = hour.toString().padStart(2, '0') + "." + minute.toString().padStart(2, '0')

    companion object {
        val DEFAULT = ReminderTime(20, 0)

        /** Safe variant for values from preferences/backup that may be out of range. */
        fun of(hour: Int, minute: Int): ReminderTime {
            val rust = TrackifyRustBridge.evalValue(
                "reminder_clamped",
                JSONObject().put("hour", hour).put("minute", minute),
            )
            if (rust is JSONObject) {
                return ReminderTime(
                    rust.optInt("hour", hour.coerceIn(0, 23)),
                    rust.optInt("minute", minute.coerceIn(0, 59)),
                )
            }
            return ReminderTime(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        }
    }
}
