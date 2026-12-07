package com.blankpages.trackify.domain

import com.blankpages.trackify.core.bridge.TrackifyRustBridge
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject

enum class WageMode {
    PER_PACKAGE,
    FLAT_DAILY,
}

enum class WagePeriod {
    DAILY,
    WEEKLY,
    MONTHLY,
}

object WageCalculator {
    fun netIncomeOf(log: DailyLog, mode: WageMode, flatDailyAmount: Double): Double {
        val rust = TrackifyRustBridge.evalValue(
            "net_income_of",
            JSONObject()
                .put("log", log.toRustJson())
                .put("mode", mode.name)
                .put("flatDailyAmount", flatDailyAmount),
        )
        if (rust is Number) return rust.toDouble()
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
        val rust = TrackifyRustBridge.evalValue(
            "gross_income_of",
            JSONObject()
                .put("log", log.toRustJson())
                .put("mode", mode.name)
                .put("flatDailyAmount", flatDailyAmount),
        )
        if (rust is Number) return rust.toDouble()
        val clean = log.sanitized()
        if (!clean.isWorkingDay) return 0.0
        return when (mode) {
            WageMode.PER_PACKAGE -> TrackifyEngine.grossIncomeOf(clean)
            WageMode.FLAT_DAILY -> flatDailyAmount.coerceAtLeast(0.0) + clean.bonus.coerceAtLeast(0.0)
        }
    }

    fun incomeForPeriod(
        logs: List<DailyLog>,
        today: LocalDate,
        mode: WageMode,
        flatDailyAmount: Double,
        period: WagePeriod,
    ): Double {
        val rust = TrackifyRustBridge.evalValue(
            "income_for_period",
            JSONObject()
                .put("logs", logs.toRustJsonArray())
                .put("today", today.toString())
                .put("mode", mode.name)
                .put("flatDailyAmount", flatDailyAmount)
                .put("period", period.name),
        )
        if (rust is Number) return rust.toDouble()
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

    fun targetForPeriod(monthlyTarget: Double, period: WagePeriod): Double {
        val rust = TrackifyRustBridge.evalValue(
            "target_for_period",
            JSONObject().put("monthlyTarget", monthlyTarget).put("period", period.name),
        )
        if (rust is Number) return rust.toDouble()
        return when (period) {
            WagePeriod.DAILY -> monthlyTarget.coerceAtLeast(0.0) / 30.0
            WagePeriod.WEEKLY -> monthlyTarget.coerceAtLeast(0.0) / 4.0
            WagePeriod.MONTHLY -> monthlyTarget.coerceAtLeast(0.0)
        }
    }

    fun labelOf(period: WagePeriod): String = when (period) {
        WagePeriod.DAILY -> "Daily"
        WagePeriod.WEEKLY -> "Weekly"
        WagePeriod.MONTHLY -> "Monthly"
    }
}

fun List<DailyLog>.toWageSummary(mode: WageMode, flatDailyAmount: Double): MonthlySummary {
    val rust = TrackifyRustBridge.evalValue(
        "to_wage_summary",
        JSONObject()
            .put("logs", toRustJsonArray())
            .put("mode", mode.name)
            .put("flatDailyAmount", flatDailyAmount),
    )
    if (rust is JSONObject) {
        return MonthlySummary(
            totalWorkingDays = rust.optInt("total_working_days", 0),
            totalDelivered = rust.optInt("total_delivered", 0),
            totalNetIncome = rust.optDouble("total_net_income", 0.0),
        )
    }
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

private fun DailyLog.toRustJson(): JSONObject = JSONObject()
    .put("date", date)
    .put("is_working_day", isWorkingDay)
    .put("packages_carried", packagesCarried)
    .put("packages_delivered", packagesDelivered)
    .put("rate_per_package", ratePerPackage)
    .put("bonus", bonus)
    .put("expense", expense)
    .put("notes", notes)

private fun List<DailyLog>.toRustJsonArray(): JSONArray {
    val arr = JSONArray()
    for (log in this) arr.put(log.toRustJson())
    return arr
}
