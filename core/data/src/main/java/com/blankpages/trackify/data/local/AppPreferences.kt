package com.blankpages.trackify.data.local

import android.content.Context
import com.blankpages.trackify.domain.ReminderTime
import com.blankpages.trackify.domain.WageMode
import com.blankpages.trackify.domain.WagePeriod

class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("trackify_prefs", Context.MODE_PRIVATE)

    var defaultRatePerPackage: Double
        get() = Double.fromBits(prefs.getLong(KEY_DEFAULT_RATE, 2500.0.toBits())).coerceAtLeast(0.0)
        set(value) {
            prefs.edit().putLong(KEY_DEFAULT_RATE, value.coerceAtLeast(0.0).toBits()).apply()
        }

    /** Bonus earned per working day (Rp). */
    var defaultBonusAmount: Double
        get() = Double.fromBits(prefs.getLong(KEY_DEFAULT_BONUS, 0.0.toBits())).coerceAtLeast(0.0)
        set(value) {
            prefs.edit().putLong(KEY_DEFAULT_BONUS, value.coerceAtLeast(0.0).toBits()).apply()
        }

    /** Monthly net income target (Rp). */
    var monthlyTargetAmount: Double
        get() = Double.fromBits(prefs.getLong(KEY_TARGET_AMOUNT, 3_600_000.0.toBits())).coerceAtLeast(0.0)
        set(value) {
            prefs.edit().putLong(KEY_TARGET_AMOUNT, value.coerceAtLeast(0.0).toBits()).apply()
        }

    var dailyReminderEnabled: Boolean
        get() = prefs.getBoolean(KEY_DAILY_REMINDER, true)
        set(value) {
            prefs.edit().putBoolean(KEY_DAILY_REMINDER, value).apply()
        }

    /** How wages are calculated. Default follows previous behavior: rate x package delivered. */
    var wageMode: WageMode
        get() = runCatching {
            WageMode.valueOf(prefs.getString(KEY_WAGE_MODE, WageMode.PER_PACKAGE.name)!!)
        }.getOrDefault(WageMode.PER_PACKAGE)
        set(value) {
            prefs.edit().putString(KEY_WAGE_MODE, value.name).apply()
        }

    /** Fixed amount per working day, used when [wageMode] = FLAT_DAILY. */
    var flatDailyAmount: Double
        get() = Double.fromBits(prefs.getLong(KEY_FLAT_DAILY_AMOUNT, 2_500.0.toBits())).coerceAtLeast(0.0)
        set(value) {
            prefs.edit().putLong(KEY_FLAT_DAILY_AMOUNT, value.coerceAtLeast(0.0).toBits()).apply()
        }

    /** Home/Rekap period. Default Monthly like previous behavior. */
    var wagePeriod: WagePeriod
        get() = runCatching {
            WagePeriod.valueOf(prefs.getString(KEY_WAGE_PERIOD, WagePeriod.MONTHLY.name)!!)
        }.getOrDefault(WagePeriod.MONTHLY)
        set(value) {
            prefs.edit().putString(KEY_WAGE_PERIOD, value.name).apply()
        }

    /** Payday date in the Monthly period (1-31). */
    var paydayDate: Int
        get() = prefs.getInt(KEY_PAYDAY_DATE, 25).coerceIn(1, 31)
        set(value) {
            prefs.edit().putInt(KEY_PAYDAY_DATE, value.coerceIn(1, 31)).apply()
        }

    /** Daily reminder time. Previous default 20.00 is kept. */
    var reminderTime: ReminderTime
        get() = ReminderTime.of(
            prefs.getInt(KEY_REMINDER_HOUR, ReminderTime.DEFAULT.hour),
            prefs.getInt(KEY_REMINDER_MINUTE, ReminderTime.DEFAULT.minute),
        )
        set(value) {
            prefs.edit()
                .putInt(KEY_REMINDER_HOUR, value.hour)
                .putInt(KEY_REMINDER_MINUTE, value.minute)
                .apply()
        }

    /** Legacy: kept only for backup compatibility. App theme always follows the system. */
    var themeMode: Int
        get() = prefs.getInt(KEY_THEME_MODE, 0).coerceIn(0, 2)
        set(value) {
            prefs.edit().putInt(KEY_THEME_MODE, value.coerceIn(0, 2)).apply()
        }

    /** Epoch millis of the last successful JSON backup export, or `0L` if never exported. */
    var lastBackupTimestamp: Long
        get() = prefs.getLong(KEY_LAST_BACKUP_TIMESTAMP, 0L).coerceAtLeast(0L)
        set(value) {
            prefs.edit().putLong(KEY_LAST_BACKUP_TIMESTAMP, value.coerceAtLeast(0L)).apply()
        }

    /** IDs of locations pinned as favorites. Stored in preferences to keep DB schema v8 untouched. */
    var favoriteLocationIds: Set<Int>
        get() = prefs.getString(KEY_FAVORITE_LOCATION_IDS, "")
            .orEmpty()
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .toSet()
        set(value) {
            prefs.edit()
                .putString(KEY_FAVORITE_LOCATION_IDS, value.sorted().joinToString(","))
                .apply()
        }

    fun toggleFavoriteLocation(locationId: Int): Set<Int> {
        val current = favoriteLocationIds.toMutableSet()
        if (!current.add(locationId)) {
            current.remove(locationId)
        }
        favoriteLocationIds = current
        return current
    }

    fun removeFavoriteLocation(locationId: Int): Set<Int> {
        val current = favoriteLocationIds
        if (locationId !in current) return current
        val updated = current - locationId
        favoriteLocationIds = updated
        return updated
    }

    /** Courier operational profile fields. */
    var courierName: String
        get() = prefs.getString(KEY_COURIER_NAME, "") ?: ""
        set(value) {
            prefs.edit().putString(KEY_COURIER_NAME, value).apply()
        }

    var logisticsProvider: String
        get() = prefs.getString(KEY_LOGISTICS_PROVIDER, "") ?: ""
        set(value) {
            prefs.edit().putString(KEY_LOGISTICS_PROVIDER, value).apply()
        }

    /** Update notification cooldown + dedupe (no DB schema change). */
    var lastUpdateCheckAt: Long
        get() = prefs.getLong(KEY_LAST_UPDATE_CHECK_AT, 0L).coerceAtLeast(0L)
        set(value) {
            prefs.edit().putLong(KEY_LAST_UPDATE_CHECK_AT, value.coerceAtLeast(0L)).apply()
        }

    var lastNotifiedUpdateTag: String
        get() = prefs.getString(KEY_LAST_NOTIFIED_UPDATE_TAG, "") ?: ""
        set(value) {
            prefs.edit().putString(KEY_LAST_NOTIFIED_UPDATE_TAG, value).apply()
        }

    var updateNotificationsEnabled: Boolean
        get() = prefs.getBoolean(KEY_UPDATE_NOTIF_ENABLED, true)
        set(value) {
            prefs.edit().putBoolean(KEY_UPDATE_NOTIF_ENABLED, value).apply()
        }

    var autoBackupEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_BACKUP_ENABLED, true)
        set(value) {
            prefs.edit().putBoolean(KEY_AUTO_BACKUP_ENABLED, value).apply()
        }

    var lastAutoBackupAt: Long
        get() = prefs.getLong(KEY_LAST_AUTO_BACKUP_AT, 0L)
        set(value) {
            prefs.edit().putLong(KEY_LAST_AUTO_BACKUP_AT, value).apply()
        }

    var lastAutoBackupStatus: String
        get() = prefs.getString(KEY_LAST_AUTO_BACKUP_STATUS, "") ?: ""
        set(value) {
            prefs.edit().putString(KEY_LAST_AUTO_BACKUP_STATUS, value).apply()
        }

    // (Onboarding) > Show for first launch and after app updates.
    var onboardingDone: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING_DONE, false)
        set(value) {
            prefs.edit().putBoolean(KEY_ONBOARDING_DONE, value).apply()
        }

    var onboardingSeenVersion: String
        get() = prefs.getString(KEY_ONBOARDING_SEEN_VERSION, "") ?: ""
        set(value) {
            prefs.edit().putString(KEY_ONBOARDING_SEEN_VERSION, value).apply()
        }

    fun shouldShowOnboarding(currentVersion: String): Boolean = !onboardingDone

    fun markOnboardingSeen(currentVersion: String) {
        prefs.edit()
            .putBoolean(KEY_ONBOARDING_DONE, true)
            .putString(KEY_ONBOARDING_SEEN_VERSION, currentVersion)
            .apply()
    }

    /** Reset all preferences to defaults (used on data reset). */
    fun resetAll() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val KEY_DEFAULT_RATE = "default_rate_per_package"
        private const val KEY_DEFAULT_BONUS = "default_bonus_amount"
        private const val KEY_TARGET_AMOUNT = "monthly_target_amount"
        private const val KEY_DAILY_REMINDER = "daily_reminder_enabled"
        private const val KEY_WAGE_MODE = "wage_mode"
        private const val KEY_FLAT_DAILY_AMOUNT = "flat_daily_amount"
        private const val KEY_WAGE_PERIOD = "wage_period"
        private const val KEY_PAYDAY_DATE = "payday_date"
        private const val KEY_REMINDER_HOUR = "reminder_hour"
        private const val KEY_REMINDER_MINUTE = "reminder_minute"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_LAST_BACKUP_TIMESTAMP = "last_backup_timestamp"
        private const val KEY_FAVORITE_LOCATION_IDS = "favorite_location_ids"
        private const val KEY_COURIER_NAME = "courier_name"
        private const val KEY_LOGISTICS_PROVIDER = "logistics_provider"
        private const val KEY_LAST_UPDATE_CHECK_AT = "last_update_check_at"
        private const val KEY_LAST_NOTIFIED_UPDATE_TAG = "last_notified_update_tag"
        private const val KEY_UPDATE_NOTIF_ENABLED = "update_notifications_enabled"
        private const val KEY_AUTO_BACKUP_ENABLED = "auto_backup_enabled"
        private const val KEY_LAST_AUTO_BACKUP_AT = "last_auto_backup_at"
        private const val KEY_LAST_AUTO_BACKUP_STATUS = "last_auto_backup_status"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val KEY_ONBOARDING_SEEN_VERSION = "onboarding_seen_version"
    }
}
