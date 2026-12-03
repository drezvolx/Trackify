package com.blankpages.trackify.domain

import java.time.LocalDate

/** How income is calculated. Previous default [PER_PACKAGE] is kept. */
enum class WageMode {
    PER_PACKAGE,
    FLAT_DAILY,
}

/** Period on Home/Rekap. Only changes labels and aggregation, not the DB schema. */
enum class WagePeriod {
    DAILY,
    WEEKLY,
    MONTHLY,
}

/** Pure income calculation — reads no prefs or database. */
object WageCalculator {
    fun netIncomeOf(log: DailyLog, mode: WageMode, flatDailyAmount: Double): Double {
        val clean = log.sanitized()
        if (!clean.isWorkingDay) return 0.0
        return when (mode) {
            WageMode.PER_PACKAGE -> clean.netIncome

            WageMode.FLAT_DAILY ->
                flatDailyAmount.coerceAtLeast(0.0) +
                    clean.bonus.coerceAtLeast(0.0) -
                    clean.expense.coerceAtLeast(0.0)
        }
    }

    fun grossIncomeOf(log: DailyLog, mode: WageMode, flatDailyAmount: Double): Double {
        val clean = log.sanitized()
        if (!clean.isWorkingDay) return 0.0
        return when (mode) {
            WageMode.PER_PACKAGE -> TrackifyEngine.grossIncomeOf(clean)
            WageMode.FLAT_DAILY -> flatDailyAmount.coerceAtLeast(0.0) + clean.bonus.coerceAtLeast(0.0)
        }
    }

    /** Aggregate for the period selected by the user. */
    fun incomeForPeriod(
        logs: List<DailyLog>,
        today: LocalDate,
        mode: WageMode,
        flatDailyAmount: Double,
        period: WagePeriod,
    ): Double {
        val byDate = logs.associateBy { it.date }
        return when (period) {
            WagePeriod.DAILY -> netIncomeOf(
                byDate[today.toString()] ?: DailyLog(today.toString(), isWorkingDay = false),
                mode,
                flatDailyAmount,
            )

            WagePeriod.WEEKLY -> (0L..6L).sumOf { offset ->
                val date = today.minusDays(offset)
                netIncomeOf(
                    byDate[date.toString()] ?: DailyLog(date.toString(), isWorkingDay = false),
                    mode,
                    flatDailyAmount,
                )
            }

            WagePeriod.MONTHLY -> logs.sumOf { netIncomeOf(it, mode, flatDailyAmount) }
        }
    }

    /** Monthly target is split across the Home/Rekap period so progress stays meaningful. */
    fun targetForPeriod(monthlyTarget: Double, period: WagePeriod): Double = when (period) {
        WagePeriod.DAILY -> monthlyTarget.coerceAtLeast(0.0) / 30.0
        WagePeriod.WEEKLY -> monthlyTarget.coerceAtLeast(0.0) / 4.0
        WagePeriod.MONTHLY -> monthlyTarget.coerceAtLeast(0.0)
    }

    fun labelOf(period: WagePeriod): String = when (period) {
        WagePeriod.DAILY -> "Daily"
        WagePeriod.WEEKLY -> "Weekly"
        WagePeriod.MONTHLY -> "Monthly"
    }
}

/** Summary with the wage mode selected by the user. Top-level so callers only need to import one name. */
fun List<DailyLog>.toWageSummary(mode: WageMode, flatDailyAmount: Double): MonthlySummary {
    var workDays = 0
    var delivered = 0
    var income = 0.0
    for (raw in this) {
        val clean = raw.sanitized()
        if (!clean.isWorkingDay) continue
        workDays++
        delivered += clean.safeDelivered
        income += WageCalculator.netIncomeOf(clean, mode, flatDailyAmount)
    }
    return MonthlySummary(workDays, delivered, income)
}
