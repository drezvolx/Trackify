package com.blankpages.trackify.ui.home

import com.blankpages.trackify.domain.DailyLog
import com.blankpages.trackify.domain.WageCalculator
import com.blankpages.trackify.domain.WageMode
import com.blankpages.trackify.domain.WagePeriod
import java.time.LocalDate
import kotlin.math.roundToInt

/** Pure Home logic, kept out of Compose. No Android or resource types. */
object HomeScreenLogic {
    /** `carriedText`/`deliveredText` are user input; fallback to current safe values. */
    fun buildUpdatedTodayLog(activeToday: DailyLog, carriedText: String, deliveredText: String): DailyLog {
        val carried = carriedText.trim().toIntOrNull()?.coerceAtLeast(0) ?: activeToday.safeCarried
        val delivered = deliveredText.trim().toIntOrNull()?.coerceAtLeast(0) ?: activeToday.safeDelivered
        return activeToday.copy(
            isWorkingDay = true,
            packagesCarried = carried,
            packagesDelivered = delivered.coerceAtMost(carried),
        ).sanitized()
    }

    fun sentPct(activeToday: DailyLog): Int = if (activeToday.isWorkingDay && activeToday.safeCarried > 0) {
        ((activeToday.safeDelivered.toFloat() / activeToday.safeCarried) * 100f).roundToInt().coerceIn(0, 100)
    } else {
        0
    }

    fun periodTargetAmount(targetAmount: Double, wagePeriod: WagePeriod): Double =
        WageCalculator.targetForPeriod(targetAmount, wagePeriod)

    fun targetPct(periodIncome: Double, periodTargetAmount: Double): Int = if (periodTargetAmount > 0.0) {
        ((periodIncome / periodTargetAmount) * 100.0).roundToInt().coerceIn(0, 100)
    } else {
        0
    }

    fun periodIncome(
        monthlyLogs: List<DailyLog>,
        todayObj: LocalDate,
        wageMode: WageMode,
        flatDailyAmount: Double,
        wagePeriod: WagePeriod,
    ): Double = WageCalculator.incomeForPeriod(monthlyLogs, todayObj, wageMode, flatDailyAmount, wagePeriod)

    fun p1Net(monthlyLogs: List<DailyLog>, wageMode: WageMode, flatDailyAmount: Double): Double =
        monthlyLogs.sumOf { raw ->
            val log = raw.sanitized()
            val day = log.date.takeLast(2).toIntOrNull() ?: 1
            if (log.isWorkingDay && day <= 15) WageCalculator.netIncomeOf(log, wageMode, flatDailyAmount) else 0.0
        }

    fun p2Net(monthlyLogs: List<DailyLog>, wageMode: WageMode, flatDailyAmount: Double): Double =
        monthlyLogs.sumOf { raw ->
            val log = raw.sanitized()
            val day = log.date.takeLast(2).toIntOrNull() ?: 1
            if (log.isWorkingDay && day > 15) WageCalculator.netIncomeOf(log, wageMode, flatDailyAmount) else 0.0
        }

    fun gajian1(p1Net: Double): Double = p1Net * 0.5
    fun gajian2(p1Net: Double, p2Net: Double): Double = p2Net + (p1Net * 0.5)
}
