package com.blankpages.trackify.domain
import com.blankpages.trackify.core.bridge.TrackifyRustBridge
import com.blankpages.trackify.domain.CourierNote
import com.blankpages.trackify.domain.DailyLog
import com.blankpages.trackify.domain.MonthlySummary
import com.blankpages.trackify.domain.SavedLocation
import com.blankpages.trackify.domain.toMonthlySummary
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import org.json.JSONArray
import org.json.JSONObject

sealed interface EngineResult<out T> {
    data class Ok<T>(val value: T) : EngineResult<T>
    data class Err(val message: String) : EngineResult<Nothing>
}

/** Settings included in backup. `themeMode` is intentionally not included: theme always follows the system. */
data class BackupSettings(
    val defaultRate: Double = 2500.0,
    val defaultBonus: Double = 0.0,
    val targetAmount: Double = 3_600_000.0,
    val dailyReminderEnabled: Boolean = true,
    val wageMode: WageMode = WageMode.PER_PACKAGE,
    val flatDailyAmount: Double = 2_500.0,
    val wagePeriod: WagePeriod = WagePeriod.MONTHLY,
    val paydayDate: Int = 25,
    val reminderTime: ReminderTime = ReminderTime.DEFAULT,
)

data class BackupPayload(
    val logs: List<DailyLog>,
    val locations: List<SavedLocation>,
    val notes: List<CourierNote>,
    val settings: BackupSettings = BackupSettings(),
    val notePhotos: List<NotePhoto> = emptyList(),
)

data class PeriodBreakdown(
    val p1WorkDays: Int = 0,
    val p1Delivered: Int = 0,
    val p1GrossIncome: Double = 0.0,
    val p1Expense: Double = 0.0,
    val p1NetIncome: Double = 0.0,
    val p1HalfPayout: Double = 0.0,
    val p1HalfCarryover: Double = 0.0,
    val p2WorkDays: Int = 0,
    val p2Delivered: Int = 0,
    val p2GrossIncome: Double = 0.0,
    val p2Expense: Double = 0.0,
    val p2NetIncome: Double = 0.0,
    val p2TotalPayout: Double = 0.0,
    val avgDeliveredPerWorkDay: Double = 0.0,
    val deliveryEfficiencyPct: Int = 0,
    val periodDiffPackages: Int = 0,
)

data class TieredBonusSummary(
    val tier1Target: Int = 2500,
    val tier1Bonus: Double = 0.0,
    val tier1Reached: Boolean = false,
    val tier1Remaining: Int = 2500,
    val tier2Target: Int = 3000,
    val tier2Bonus: Double = 0.0,
    val tier2Reached: Boolean = false,
    val tier2Remaining: Int = 3000,
    val earnedBonus: Double = 0.0,
)

data class DailyChartBar(
    val day: Int,
    val dateStr: String,
    val delivered: Int,
    val carried: Int,
    val expense: Double,
    val netIncome: Double,
    val isWorkingDay: Boolean,
    val hasLog: Boolean,
)

data class MonthlyChartSummary(
    val bars: List<DailyChartBar> = emptyList(),
    val maxDelivered: Int = 0,
    val bestDay: DailyChartBar? = null,
    val avgDelivered: Double = 0.0,
)

object TrackifyEngine {
    private const val EARTH_RADIUS_M = 6_371_000.0
    private val reportLocale = Locale.forLanguageTag("id-ID")

    fun grossIncomeOf(log: DailyLog): Double {
        val rust = TrackifyRustBridge.evalValue(
            "gross_income_of",
            org.json.JSONObject()
                .put(
                    "log",
                    org.json.JSONObject()
                        .put("date", log.date)
                        .put("is_working_day", log.isWorkingDay)
                        .put("packages_carried", log.packagesCarried)
                        .put("packages_delivered", log.packagesDelivered)
                        .put("rate_per_package", log.ratePerPackage)
                        .put("bonus", log.bonus)
                        .put("expense", log.expense)
                        .put("notes", log.notes),
                )
                .put("mode", "PER_PACKAGE")
                .put("flatDailyAmount", 0.0),
        )
        if (rust is Number) return rust.toDouble()
        val clean = log.sanitized()
        if (!clean.isWorkingDay) return 0.0
        return (clean.safeDelivered * clean.ratePerPackage.coerceAtLeast(0.0)) + clean.bonus.coerceAtLeast(0.0)
    }

    fun buildMonthlyChart(month: YearMonth, logs: List<DailyLog>): MonthlyChartSummary {
        val arr = org.json.JSONArray()
        for (l in logs) {
            arr.put(
                org.json.JSONObject().put(
                    "date",
                    l.date,
                ).put(
                    "is_working_day",
                    l.isWorkingDay,
                ).put(
                    "packages_carried",
                    l.packagesCarried,
                ).put(
                    "packages_delivered",
                    l.packagesDelivered,
                ).put(
                    "rate_per_package",
                    l.ratePerPackage,
                ).put("bonus", l.bonus).put("expense", l.expense).put("notes", l.notes),
            )
        }
        val rust = TrackifyRustBridge.evalValue(
            "build_monthly_chart",
            org.json.JSONObject().put("year", month.year).put("month", month.monthValue).put("logs", arr),
        )
        if (rust is JSONObject) {
            val barsArr = rust.optJSONArray("bars")
            val bars = if (barsArr == null) {
                emptyList()
            } else {
                List(barsArr.length()) { i ->
                    val o = barsArr.getJSONObject(i)
                    DailyChartBar(
                        day = o.optInt("day"),
                        dateStr = o.optString("date_str"),
                        delivered = o.optInt("delivered"),
                        carried = o.optInt("carried"),
                        expense = o.optDouble("expense"),
                        netIncome = o.optDouble("net_income"),
                        isWorkingDay = o.optBoolean("is_working_day"),
                        hasLog = o.optBoolean("has_log"),
                    )
                }
            }
            val bestObj = rust.optJSONObject("best_day")
            val best = if (bestObj == null) {
                null
            } else {
                DailyChartBar(
                    day = bestObj.optInt("day"),
                    dateStr = bestObj.optString("date_str"),
                    delivered = bestObj.optInt("delivered"),
                    carried = bestObj.optInt("carried"),
                    expense = bestObj.optDouble("expense"),
                    netIncome = bestObj.optDouble("net_income"),
                    isWorkingDay = bestObj.optBoolean("is_working_day"),
                    hasLog = bestObj.optBoolean("has_log"),
                )
            }
            return MonthlyChartSummary(
                bars = bars,
                maxDelivered = rust.optInt("max_delivered"),
                bestDay = best,
                avgDelivered = rust.optDouble("avg_delivered"),
            )
        }
        val byDate = logs.associateBy { it.date }
        val daysCount = month.lengthOfMonth()
        val bars = ArrayList<DailyChartBar>(daysCount)
        var maxDlv = 0
        var best: DailyChartBar? = null
        var workDays = 0
        var totalDlv = 0

        for (day in 1..daysCount) {
            val dateStr = month.atDay(day).toString()
            val log = byDate[dateStr]?.sanitized()
            val bar = if (log != null) {
                DailyChartBar(
                    day = day,
                    dateStr = dateStr,
                    delivered = log.safeDelivered,
                    carried = log.safeCarried,
                    expense = log.expense,
                    netIncome = log.netIncome,
                    isWorkingDay = log.isWorkingDay,
                    hasLog = true,
                )
            } else {
                DailyChartBar(
                    day = day,
                    dateStr = dateStr,
                    delivered = 0,
                    carried = 0,
                    expense = 0.0,
                    netIncome = 0.0,
                    isWorkingDay = false,
                    hasLog = false,
                )
            }
            bars.add(bar)
            if (bar.hasLog && bar.isWorkingDay) {
                workDays++
                totalDlv += bar.delivered
                if (bar.delivered > maxDlv) {
                    maxDlv = bar.delivered
                    best = bar
                }
            }
        }

        val avg = if (workDays > 0) totalDlv.toDouble() / workDays else 0.0
        return MonthlyChartSummary(
            bars = bars,
            maxDelivered = maxDlv,
            bestDay = best,
            avgDelivered = avg,
        )
    }

    fun computePeriodBreakdown(logs: List<DailyLog>, workDays: Int): PeriodBreakdown {
        val arr = org.json.JSONArray()
        for (l in logs) {
            arr.put(
                org.json.JSONObject().put(
                    "date",
                    l.date,
                ).put(
                    "is_working_day",
                    l.isWorkingDay,
                ).put(
                    "packages_carried",
                    l.packagesCarried,
                ).put(
                    "packages_delivered",
                    l.packagesDelivered,
                ).put(
                    "rate_per_package",
                    l.ratePerPackage,
                ).put("bonus", l.bonus).put("expense", l.expense).put("notes", l.notes),
            )
        }
        val rust = TrackifyRustBridge.evalValue(
            "period_breakdown",
            org.json.JSONObject().put("logs", arr).put("workDays", workDays),
        )
        if (rust is JSONObject) {
            return PeriodBreakdown(
                p1WorkDays = rust.optInt("p1_work_days", 0),
                p1Delivered = rust.optInt("p1_delivered", 0),
                p1GrossIncome = rust.optDouble("p1_gross_income", 0.0),
                p1Expense = rust.optDouble("p1_expense", 0.0),
                p1NetIncome = rust.optDouble("p1_net_income", 0.0),
                p1HalfPayout = rust.optDouble("p1_half_payout", 0.0),
                p1HalfCarryover = rust.optDouble("p1_half_carryover", 0.0),
                p2WorkDays = rust.optInt("p2_work_days", 0),
                p2Delivered = rust.optInt("p2_delivered", 0),
                p2GrossIncome = rust.optDouble("p2_gross_income", 0.0),
                p2Expense = rust.optDouble("p2_expense", 0.0),
                p2NetIncome = rust.optDouble("p2_net_income", 0.0),
                p2TotalPayout = rust.optDouble("p2_total_payout", 0.0),
                avgDeliveredPerWorkDay = rust.optDouble("avg_delivered_per_work_day", 0.0),
                deliveryEfficiencyPct = rust.optInt("delivery_efficiency_pct", 0),
                periodDiffPackages = rust.optInt("period_diff_packages", 0),
            )
        }
        if (logs.isEmpty()) return PeriodBreakdown()
        var p1Days = 0
        var p1Dlv = 0
        var p1Gross = 0.0
        var p1Exp = 0.0
        var p1Net = 0.0

        var p2Days = 0
        var p2Dlv = 0
        var p2Gross = 0.0
        var p2Exp = 0.0
        var p2Net = 0.0

        var totalCarriedWork = 0
        var totalDeliveredWork = 0

        for (raw in logs) {
            val log = raw.sanitized()
            val dayOfMonth = log.date.takeLast(2).toIntOrNull() ?: 1
            val gross = grossIncomeOf(log)
            val exp = if (log.isWorkingDay) log.expense else 0.0
            val net = log.netIncome

            if (log.isWorkingDay) {
                totalCarriedWork += log.safeCarried
                totalDeliveredWork += log.safeDelivered
            }

            if (dayOfMonth <= 15) {
                if (log.isWorkingDay) p1Days++
                p1Dlv += log.safeDelivered
                p1Gross += gross
                p1Exp += exp
                p1Net += net
            } else {
                if (log.isWorkingDay) p2Days++
                p2Dlv += log.safeDelivered
                p2Gross += gross
                p2Exp += exp
                p2Net += net
            }
        }

        val p1Half = p1Net * 0.5
        val p1Rem = p1Net - p1Half
        val p2Payout = p1Rem + p2Net
        val totalDlv = p1Dlv + p2Dlv
        val avgPerDay = if (workDays > 0) totalDlv.toDouble() / workDays else 0.0
        val effPct = if (totalCarriedWork > 0) {
            ((totalDeliveredWork.toDouble() / totalCarriedWork.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
        } else {
            0
        }

        return PeriodBreakdown(
            p1WorkDays = p1Days,
            p1Delivered = p1Dlv,
            p1GrossIncome = p1Gross,
            p1Expense = p1Exp,
            p1NetIncome = p1Net,
            p1HalfPayout = p1Half,
            p1HalfCarryover = p1Rem,
            p2WorkDays = p2Days,
            p2Delivered = p2Dlv,
            p2GrossIncome = p2Gross,
            p2Expense = p2Exp,
            p2NetIncome = p2Net,
            p2TotalPayout = p2Payout,
            avgDeliveredPerWorkDay = avgPerDay,
            deliveryEfficiencyPct = effPct,
            periodDiffPackages = p2Dlv - p1Dlv,
        )
    }

    fun formatMonthlyWhatsappReport(
        monthLabel: String,
        logs: List<DailyLog>,
        summary: MonthlySummary,
        breakdown: PeriodBreakdown,
        tieredBonus: TieredBonusSummary = TieredBonusSummary(),
    ): String {
        val rust = TrackifyRustBridge.evalValue(
            "format_monthly_whatsapp_report",
            org.json.JSONObject()
                .put("monthLabel", monthLabel)
                .put("totalWorkingDays", summary.totalWorkingDays)
                .put("totalDelivered", summary.totalDelivered)
                .put("totalNetIncome", summary.totalNetIncome)
                .put("earnedBonus", tieredBonus.earnedBonus)
                .put(
                    "breakdown",
                    org.json.JSONObject()
                        .put("p1WorkDays", breakdown.p1WorkDays)
                        .put("p1Delivered", breakdown.p1Delivered)
                        .put("p1GrossIncome", breakdown.p1GrossIncome)
                        .put("p1Expense", breakdown.p1Expense)
                        .put("p1NetIncome", breakdown.p1NetIncome)
                        .put("p1HalfPayout", breakdown.p1HalfPayout)
                        .put("p1HalfCarryover", breakdown.p1HalfCarryover)
                        .put("p2WorkDays", breakdown.p2WorkDays)
                        .put("p2Delivered", breakdown.p2Delivered)
                        .put("p2GrossIncome", breakdown.p2GrossIncome)
                        .put("p2Expense", breakdown.p2Expense)
                        .put("p2NetIncome", breakdown.p2NetIncome)
                        .put("p2TotalPayout", breakdown.p2TotalPayout)
                        .put("avgDeliveredPerWorkDay", breakdown.avgDeliveredPerWorkDay)
                        .put("deliveryEfficiencyPct", breakdown.deliveryEfficiencyPct)
                        .put("periodDiffPackages", breakdown.periodDiffPackages),
                ),
        )
        if (rust is String) return rust
        return buildString(448) {
            val totalGross = breakdown.p1GrossIncome + breakdown.p2GrossIncome
            val totalExpense = breakdown.p1Expense + breakdown.p2Expense
            val totalNetWithBonus = summary.totalNetIncome + tieredBonus.earnedBonus
            val p2WithBonus = breakdown.p2TotalPayout + tieredBonus.earnedBonus
            appendLine("*REKAP BULANAN KURIR - TRACKIFY*")
            appendLine("Bulan      : $monthLabel")
            appendLine("Hari Kerja : ${summary.totalWorkingDays} hari")
            appendLine(
                "Terkirim   : ${summary.totalDelivered} paket (Avg ${"%.1f".format(
                    reportLocale,
                    breakdown.avgDeliveredPerWorkDay,
                )}/hr \u2022 ${breakdown.deliveryEfficiencyPct}%)",
            )
            appendLine(
                "Gajian 1 (1-15 \u00F7 2) : ${breakdown.p1HalfPayout.toRupiah()} (Full 1-15: ${breakdown.p1NetIncome.toRupiah()})",
            )
            appendLine(
                "Gajian 2 (16-Akh)   : ${p2WithBonus.toRupiah()} (Sisa P1: ${breakdown.p1HalfCarryover.toRupiah()} + P2: ${breakdown.p2NetIncome.toRupiah()})",
            )
            if (tieredBonus.earnedBonus > 0.0) {
                appendLine("Bonus Tier : +${tieredBonus.earnedBonus.toRupiah()}")
            }
            appendLine("Kotor      : ${totalGross.toRupiah()}")
            appendLine("Potongan   : -${totalExpense.toRupiah()}")
            append("Bersih     : ${totalNetWithBonus.toRupiah()}")
        }
    }

    fun encodeMonthlyCsv(logs: List<DailyLog>): String {
        val arr = org.json.JSONArray()
        for (l in logs) {
            arr.put(
                org.json.JSONObject()
                    .put("date", l.date)
                    .put("is_working_day", l.isWorkingDay)
                    .put("packages_carried", l.packagesCarried)
                    .put("packages_delivered", l.packagesDelivered)
                    .put("rate_per_package", l.ratePerPackage)
                    .put("bonus", l.bonus)
                    .put("expense", l.expense)
                    .put("notes", l.notes),
            )
        }
        val rust = TrackifyRustBridge.evalValue("to_csv_report", org.json.JSONObject().put("logs", arr))
        if (rust is String) return rust
        return buildString(logs.size * 96 + 192) {
            appendLine(
                "Tanggal,Status,Paket_Dibawa,Paket_Terkirim,Sisa_Paket,Tarif_Satuan,Bonus,Pendapatan_Kotor,Potongan,Pendapatan_Bersih,Catatan",
            )
            var sumCarried = 0
            var sumDelivered = 0
            var sumRemaining = 0
            var sumBonus = 0
            var sumGross = 0
            var sumExpense = 0
            var sumNet = 0
            logs.sortedBy { it.date }.forEach { raw ->
                val l = raw.sanitized()
                val status = if (l.isWorkingDay) "MASUK" else "LIBUR"
                val gross = grossIncomeOf(l)
                val cleanNotes = l.notes.replace(",", ";").replace("\n", " ").trim()
                sumCarried += l.safeCarried
                sumDelivered += l.safeDelivered
                sumRemaining += l.remainingPackages
                sumBonus += l.bonus.toInt()
                sumGross += gross.toInt()
                sumExpense += l.expense.toInt()
                sumNet += l.netIncome.toInt()
                appendLine(
                    "${l.date},$status,${l.safeCarried},${l.safeDelivered},${l.remainingPackages},${l.ratePerPackage.toInt()},${l.bonus.toInt()},${gross.toInt()},${l.expense.toInt()},${l.netIncome.toInt()},\"$cleanNotes\"",
                )
            }
            appendLine(
                "TOTAL_BULAN,-,$sumCarried,$sumDelivered,$sumRemaining,-,$sumBonus,$sumGross,$sumExpense,$sumNet,\"\"",
            )
        }
    }

    fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val rust = TrackifyRustBridge.evalValue(
            "distance_meters",
            org.json.JSONObject().put("fromLat", lat1).put("fromLng", lon1).put("toLat", lat2).put("toLng", lon2),
        )
        if (rust is Number) return rust.toDouble()
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat * 0.5).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon * 0.5).pow(2)
        return 2.0 * EARTH_RADIUS_M * asin(sqrt(a.coerceIn(0.0, 1.0)))
    }

    fun isGeofenceArrived(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double,
        radiusMeters: Double = 50.0,
    ): Boolean {
        val rust = TrackifyRustBridge.evalValue(
            "is_geofence_arrived",
            org.json.JSONObject()
                .put("fromLat", lat1).put("fromLng", lon1)
                .put("toLat", lat2).put("toLng", lon2)
                .put("radiusMeters", radiusMeters),
        )
        if (rust is Boolean) return rust
        return distanceMeters(lat1, lon1, lat2, lon2) <= radiusMeters.coerceAtLeast(1.0)
    }

    fun levenshteinSimilarity(a: String, b: String): Double {
        val rust = TrackifyRustBridge.evalValue(
            "levenshtein_similarity",
            org.json.JSONObject().put("a", a).put("b", b),
        )
        if (rust is Number) return rust.toDouble()
        val aClean = a.trim().lowercase()
        val bClean = b.trim().lowercase()
        if (aClean == bClean) return 1.0
        if (aClean.isEmpty() || bClean.isEmpty()) return 0.0

        val lenA = aClean.length
        val lenB = bClean.length
        val dp = Array(lenA + 1) { IntArray(lenB + 1) }

        for (i in 0..lenA) dp[i][0] = i
        for (j in 0..lenB) dp[0][j] = j

        for (i in 1..lenA) {
            for (j in 1..lenB) {
                val cost = if (aClean[i - 1] == bClean[j - 1]) 0 else 1
                dp[i][j] = minOf(
                    dp[i - 1][j] + 1,
                    dp[i][j - 1] + 1,
                    dp[i - 1][j - 1] + cost,
                )
            }
        }
        val dist = dp[lenA][lenB].toDouble()
        val maxLen = maxOf(lenA, lenB).toDouble()
        return (1.0 - (dist / maxLen)).coerceAtLeast(0.0)
    }

    fun formatDistance(meters: Double): String {
        val rust = TrackifyRustBridge.evalValue("format_distance", org.json.JSONObject().put("meters", meters))
        if (rust is String) return rust
        return if (meters < 1000.0) "${meters.roundToInt()} m" else "%.1f km".format(meters / 1000.0)
    }

    fun filterLocations(
        items: List<SavedLocation>,
        query: String,
        currentLat: Double?,
        currentLon: Double?,
        favoriteIds: Set<Int> = emptySet(),
    ): List<Pair<SavedLocation, Double?>> {
        if (items.isEmpty()) return emptyList()
        val arr = org.json.JSONArray()
        for (loc in items) {
            arr.put(
                org.json.JSONObject().put(
                    "id",
                    loc.id,
                ).put(
                    "customerName",
                    loc.customerName,
                ).put("landmarkNote", loc.landmarkNote).put("latitude", loc.latitude).put("longitude", loc.longitude),
            )
        }
        val favArr = org.json.JSONArray()
        for (id in favoriteIds) favArr.put(id)
        val args = org.json.JSONObject().put("locations", arr).put("query", query).put("favoriteIds", favArr)
        if (currentLat != null) args.put("currentLat", currentLat)
        if (currentLon != null) args.put("currentLon", currentLon)
        val rust = TrackifyRustBridge.evalValue("filter_locations", args)
        if (rust is org.json.JSONArray) {
            val out = ArrayList<Pair<SavedLocation, Double?>>(rust.length())
            for (i in 0 until rust.length()) {
                val o = rust.optJSONObject(i) ?: continue
                val idx = o.optInt("index", -1)
                if (idx !in items.indices) continue
                val dist = if (o.has("distanceMeters") &&
                    !o.isNull("distanceMeters")
                ) {
                    o.optDouble("distanceMeters")
                } else {
                    null
                }
                out.add(items[idx] to dist)
            }
            return out
        }
        val q = query.trim()
        val hasCoords = currentLat != null && currentLon != null
        val result = ArrayList<Pair<SavedLocation, Double?>>(items.size)
        for (loc in items) {
            if (q.isNotEmpty() &&
                !loc.customerName.contains(q, ignoreCase = true) &&
                !loc.landmarkNote.contains(q, ignoreCase = true)
            ) {
                continue
            }
            val dist = if (hasCoords) distanceMeters(currentLat!!, currentLon!!, loc.latitude, loc.longitude) else null
            result.add(loc to dist)
        }
        if (result.size > 1 && (hasCoords || favoriteIds.isNotEmpty())) {
            result.sortWith { a, b ->
                val aFav = a.first.id in favoriteIds
                val bFav = b.first.id in favoriteIds
                when {
                    aFav != bFav -> if (aFav) -1 else 1
                    hasCoords -> (a.second ?: Double.MAX_VALUE).compareTo(b.second ?: Double.MAX_VALUE)
                    else -> 0
                }
            }
        }
        return result
    }

    fun filterNotes(
        items: List<CourierNote>,
        query: String,
        filterMode: Int = 0,
        locations: List<SavedLocation> = emptyList(),
    ): List<CourierNote> {
        if (items.isEmpty()) return emptyList()
        val notesArr = org.json.JSONArray()
        for (n in items) {
            notesArr.put(
                org.json.JSONObject().put(
                    "id",
                    n.id,
                ).put(
                    "title",
                    n.title,
                ).put("content", n.content).put("isPinned", n.isPinned).put("isResolved", n.isResolved).put(
                    "linkedLocationId",
                    n.linkedLocationId ?: JSONObject.NULL,
                ),
            )
        }
        val locNames = org.json.JSONObject()
        for (l in locations) locNames.put(l.id.toString(), l.customerName)
        val rust = TrackifyRustBridge.evalValue(
            "filter_notes",
            org.json.JSONObject().put(
                "notes",
                notesArr,
            ).put("query", query).put("filterMode", filterMode).put("locationNames", locNames),
        )
        if (rust is org.json.JSONArray) {
            val out = ArrayList<CourierNote>(rust.length())
            for (i in 0 until rust.length()) {
                val idx = rust.optInt(i, -1)
                if (idx in items.indices) out.add(items[idx])
            }
            return out
        }
        val q = query.trim()
        val locationNames = locations.associate { it.id to it.customerName }
        val result = ArrayList<CourierNote>(items.size)
        for (note in items) {
            val matchesStatus = when (filterMode) {
                1 -> !note.isResolved
                2 -> note.isResolved
                else -> true
            }
            if (!matchesStatus) continue
            if (q.isNotEmpty() &&
                !note.title.contains(q, ignoreCase = true) &&
                !note.content.contains(q, ignoreCase = true) &&
                locationNames[note.linkedLocationId]?.contains(q, ignoreCase = true) != true
            ) {
                continue
            }
            result.add(note)
        }
        return result
    }

    fun encodeBackup(today: String, payload: BackupPayload): EngineResult<String> {
        val rust = TrackifyRustBridge.evalValue(
            "encode_backup",
            org.json.JSONObject().put("today", today).put("payload", backupPayloadToJson(payload)),
        )
        if (rust is String && rust.contains("\"app\"")) return EngineResult.Ok(rust)
        return runCatching {
            JSONObject().apply {
                put("app", "Trackify")
                put("schema", 8)
                put("exportedAt", today)
                put(
                    "settings",
                    JSONObject().apply {
                        put("defaultRate", payload.settings.defaultRate)
                        put("defaultBonus", payload.settings.defaultBonus)
                        put("targetAmount", payload.settings.targetAmount)
                        put("dailyReminderEnabled", payload.settings.dailyReminderEnabled)
                        put("wageMode", payload.settings.wageMode.name)
                        put("flatDailyAmount", payload.settings.flatDailyAmount)
                        put("wagePeriod", payload.settings.wagePeriod.name)
                        put("paydayDate", payload.settings.paydayDate)
                        put("reminderHour", payload.settings.reminderTime.hour)
                        put("reminderMinute", payload.settings.reminderTime.minute)
                    },
                )
                put(
                    "daily_logs",
                    JSONArray().apply {
                        payload.logs.forEach { rawLog ->
                            val l = rawLog.sanitized()
                            put(
                                JSONObject().apply {
                                    put("date", l.date)
                                    put("isWorkingDay", l.isWorkingDay)
                                    put("packagesCarried", l.packagesCarried)
                                    put("packagesDelivered", l.packagesDelivered)
                                    put("ratePerPackage", l.ratePerPackage)
                                    put("bonus", l.bonus)
                                    put("expense", l.expense)
                                    put("notes", l.notes)
                                },
                            )
                        }
                    },
                )
                put(
                    "saved_locations",
                    JSONArray().apply {
                        payload.locations.forEach { loc ->
                            put(
                                JSONObject().apply {
                                    put("id", loc.id)
                                    put("customerName", loc.customerName)
                                    put("landmarkNote", loc.landmarkNote)
                                    put("latitude", loc.latitude)
                                    put("longitude", loc.longitude)
                                    put("photoPath", loc.photoPath)
                                },
                            )
                        }
                    },
                )
                put(
                    "courier_notes",
                    JSONArray().apply {
                        val photosByNote = payload.notePhotos.groupBy { it.noteId }
                        payload.notes.forEach { n ->
                            put(
                                JSONObject().apply {
                                    put("id", n.id)
                                    put("title", n.title)
                                    put("content", n.content)
                                    put("isPinned", n.isPinned)
                                    put("updatedAt", n.updatedAt)
                                    put("linkedLocationId", n.linkedLocationId ?: JSONObject.NULL)
                                    put("isResolved", n.isResolved)
                                    put(
                                        "photos",
                                        JSONArray().apply {
                                            photosByNote[n.id].orEmpty()
                                                .sortedBy { it.sortOrder }
                                                .take(5)
                                                .forEach { put(it.path) }
                                        },
                                    )
                                },
                            )
                        }
                    },
                )
            }.toString(2)
        }.fold(
            onSuccess = { EngineResult.Ok(it) },
            onFailure = { EngineResult.Err("Encode failed: ${it.localizedMessage}") },
        )
    }

    private fun backupPayloadFromJson(root: JSONObject, fallbackDate: String): BackupPayload {
        val logs = root.optJSONArray("logs").mapObjects { o ->
            DailyLog(
                date = o.optString("date").trim(),
                isWorkingDay = o.optBoolean("isWorkingDay", true),
                packagesCarried = o.optInt("packagesCarried").coerceAtLeast(0),
                packagesDelivered = o.optInt("packagesDelivered").coerceAtLeast(0),
                ratePerPackage = o.optDouble("ratePerPackage", 2500.0).coerceAtLeast(0.0),
                bonus = o.optDouble("bonus").coerceAtLeast(0.0),
                expense = o.optDouble("expense").coerceAtLeast(0.0),
                notes = o.optString("notes"),
            ).sanitized()
        }
        val locs = root.optJSONArray("locations").mapObjects { o ->
            SavedLocation(
                id = o.optInt("id"),
                customerName = o.optString("customerName").trim(),
                landmarkNote = o.optString("landmarkNote").trim(),
                latitude = o.optDouble("latitude"),
                longitude = o.optDouble("longitude"),
                photoPath = o.optString("photoPath"),
            )
        }
        val notePhotos = mutableListOf<NotePhoto>()
        val notes = root.optJSONArray("notes").mapObjects { o ->
            val noteId = o.optInt("id")
            o.optJSONArray("photos")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val p = arr.optString(i).trim()
                    if (p.isEmpty()) continue
                    notePhotos +=
                        NotePhoto(noteId = noteId, path = p, sortOrder = notePhotos.count { it.noteId == noteId })
                }
            }
            CourierNote(
                id = noteId,
                title = o.optString("title").trim(),
                content = o.optString("content").trim(),
                isPinned = o.optBoolean("isPinned"),
                updatedAt = o.optString("updatedAt", fallbackDate),
                linkedLocationId = if (o.isNull("linkedLocationId")) null else o.optInt("linkedLocationId"),
                isResolved = o.optBoolean("isResolved", false),
            )
        }
        val s = root.optJSONObject("settings") ?: JSONObject()
        val settings = BackupSettings(
            defaultRate = s.optDouble("defaultRate", 2500.0).coerceAtLeast(0.0),
            defaultBonus = s.optDouble("defaultBonus", 0.0).coerceAtLeast(0.0),
            targetAmount = s.optDouble("targetAmount", 3_600_000.0).coerceAtLeast(0.0),
            dailyReminderEnabled = s.optBoolean("dailyReminderEnabled", true),
            wageMode = runCatching {
                WageMode.valueOf(s.optString("wageMode", WageMode.PER_PACKAGE.name))
            }.getOrDefault(WageMode.PER_PACKAGE),
            flatDailyAmount = s.optDouble("flatDailyAmount", 2_500.0).coerceAtLeast(0.0),
            wagePeriod = runCatching {
                WagePeriod.valueOf(s.optString("wagePeriod", WagePeriod.MONTHLY.name))
            }.getOrDefault(WagePeriod.MONTHLY),
            paydayDate = s.optInt("paydayDate", 25).coerceIn(1, 31),
            reminderTime = ReminderTime.of(
                s.optInt("reminderHour", ReminderTime.DEFAULT.hour),
                s.optInt("reminderMinute", ReminderTime.DEFAULT.minute),
            ),
        )
        return BackupPayload(logs, locs, notes, settings, notePhotos)
    }
    private fun backupPayloadToJson(payload: BackupPayload): JSONObject {
        val photosByNote = payload.notePhotos.groupBy { it.noteId }
        return JSONObject().apply {
            put(
                "settings",
                JSONObject().apply {
                    put("defaultRate", payload.settings.defaultRate)
                    put("defaultBonus", payload.settings.defaultBonus)
                    put("targetAmount", payload.settings.targetAmount)
                    put("dailyReminderEnabled", payload.settings.dailyReminderEnabled)
                    put("wageMode", payload.settings.wageMode.name)
                    put("flatDailyAmount", payload.settings.flatDailyAmount)
                    put("wagePeriod", payload.settings.wagePeriod.name)
                    put("paydayDate", payload.settings.paydayDate)
                    put("reminderHour", payload.settings.reminderTime.hour)
                    put("reminderMinute", payload.settings.reminderTime.minute)
                },
            )
            put(
                "logs",
                JSONArray().apply {
                    payload.logs.forEach { rawLog ->
                        val l = rawLog.sanitized()
                        put(
                            JSONObject().apply {
                                put("date", l.date)
                                put("isWorkingDay", l.isWorkingDay)
                                put("packagesCarried", l.packagesCarried)
                                put("packagesDelivered", l.packagesDelivered)
                                put("ratePerPackage", l.ratePerPackage)
                                put("bonus", l.bonus)
                                put("expense", l.expense)
                                put("notes", l.notes)
                            },
                        )
                    }
                },
            )
            put(
                "locations",
                JSONArray().apply {
                    payload.locations.forEach { loc ->
                        put(
                            JSONObject().apply {
                                put("id", loc.id)
                                put("customerName", loc.customerName)
                                put("landmarkNote", loc.landmarkNote)
                                put("latitude", loc.latitude)
                                put("longitude", loc.longitude)
                                put("photoPath", loc.photoPath)
                            },
                        )
                    }
                },
            )
            put(
                "notes",
                JSONArray().apply {
                    payload.notes.forEach { n ->
                        put(
                            JSONObject().apply {
                                put("id", n.id)
                                put("title", n.title)
                                put("content", n.content)
                                put("isPinned", n.isPinned)
                                put("updatedAt", n.updatedAt)
                                put("linkedLocationId", n.linkedLocationId ?: JSONObject.NULL)
                                put("isResolved", n.isResolved)
                                put(
                                    "photos",
                                    JSONArray().apply {
                                        photosByNote[n.id].orEmpty().sortedBy {
                                            it.sortOrder
                                        }.take(5).forEach { put(it.path) }
                                    },
                                )
                            },
                        )
                    }
                },
            )
        }
    }
    fun decodeBackup(raw: String, fallbackDate: String): EngineResult<BackupPayload> {
        val rust = TrackifyRustBridge.evalValue(
            "decode_backup",
            org.json.JSONObject().put("raw", raw).put("fallbackDate", fallbackDate),
        )
        if (rust is JSONObject && rust.has("logs") && rust.has("settings")) {
            val parsed = runCatching { backupPayloadFromJson(rust, fallbackDate) }
            if (parsed.isSuccess) return EngineResult.Ok(parsed.getOrThrow())
        }
        return runCatching {
            val root = try {
                val tokener = org.json.JSONTokener(raw)
                val value = tokener.nextValue()
                if (tokener.more()) {
                    throw IllegalArgumentException("File backup rusak atau tidak valid")
                }
                value as? JSONObject ?: throw IllegalArgumentException("File backup rusak atau tidak valid")
            } catch (e: IllegalArgumentException) {
                throw e
            } catch (_: Exception) {
                throw IllegalArgumentException("File backup rusak atau tidak valid")
            }
            require(root.optString("app") == "Trackify") { "Header file mismatch (not a Trackify backup)" }

            val logs = root.optJSONArray("daily_logs").mapObjects { o ->
                val dateStr = o.optString("date").trim()
                require(dateStr.isNotEmpty()) { "A summary entry has an empty date" }
                DailyLog(
                    date = dateStr,
                    isWorkingDay = o.optBoolean("isWorkingDay", true),
                    packagesCarried = o.optInt("packagesCarried").coerceAtLeast(0),
                    packagesDelivered = o.optInt("packagesDelivered").coerceAtLeast(0),
                    ratePerPackage = o.optDouble("ratePerPackage", 2500.0).coerceAtLeast(0.0),
                    bonus = o.optDouble("bonus").coerceAtLeast(0.0),
                    expense = o.optDouble("expense").coerceAtLeast(0.0),
                    notes = o.optString("notes"),
                ).sanitized()
            }
            val locs = root.optJSONArray("saved_locations").mapObjects { o ->
                SavedLocation(
                    id = o.optInt("id"),
                    customerName = o.getString("customerName").trim(),
                    landmarkNote = o.optString("landmarkNote").trim(),
                    latitude = o.getDouble("latitude"),
                    longitude = o.getDouble("longitude"),
                    photoPath = o.optString("photoPath"),
                )
            }
            val notePhotos = mutableListOf<NotePhoto>()
            val notes = root.optJSONArray("courier_notes").mapObjects { o ->
                val noteId = o.optInt("id")
                // Schema 7 and older have no `photos`; the key is optional.
                o.optJSONArray("photos")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val path = arr.optString(i).trim()
                        if (path.isEmpty()) continue
                        notePhotos += NotePhoto(
                            noteId = noteId,
                            path = path,
                            sortOrder = notePhotos.count { it.noteId == noteId },
                        )
                    }
                }
                CourierNote(
                    id = noteId,
                    title = o.getString("title").trim(),
                    content = o.getString("content").trim(),
                    isPinned = o.optBoolean("isPinned"),
                    updatedAt = o.optString("updatedAt", fallbackDate),
                    linkedLocationId = if (o.isNull("linkedLocationId")) null else o.optInt("linkedLocationId"),
                    isResolved = o.optBoolean("isResolved", false),
                )
            }
            // Legacy backup > Schema 5 has no settings; fall back to defaults.
            val settingsObj = root.optJSONObject("settings")
            val settings = if (settingsObj == null) {
                BackupSettings()
            } else {
                BackupSettings(
                    defaultRate = settingsObj.optDouble("defaultRate", 2500.0).coerceAtLeast(0.0),
                    defaultBonus = settingsObj.optDouble("defaultBonus", 0.0).coerceAtLeast(0.0),
                    targetAmount = settingsObj.optDouble("targetAmount", 3_600_000.0).coerceAtLeast(0.0),
                    dailyReminderEnabled = settingsObj.optBoolean("dailyReminderEnabled", true),
                    wageMode = runCatching {
                        WageMode.valueOf(settingsObj.optString("wageMode", WageMode.PER_PACKAGE.name))
                    }.getOrDefault(WageMode.PER_PACKAGE),
                    flatDailyAmount = settingsObj.optDouble("flatDailyAmount", 2_500.0).coerceAtLeast(0.0),
                    wagePeriod = runCatching {
                        WagePeriod.valueOf(settingsObj.optString("wagePeriod", WagePeriod.MONTHLY.name))
                    }.getOrDefault(WagePeriod.MONTHLY),
                    paydayDate = settingsObj.optInt("paydayDate", 25).coerceIn(1, 31),
                    reminderTime = ReminderTime.of(
                        settingsObj.optInt("reminderHour", ReminderTime.DEFAULT.hour),
                        settingsObj.optInt("reminderMinute", ReminderTime.DEFAULT.minute),
                    ),
                )
            }
            BackupPayload(logs, locs, notes, settings, notePhotos)
        }.fold(
            onSuccess = { EngineResult.Ok(it) },
            onFailure = { EngineResult.Err(it.localizedMessage ?: "Malformed JSON") },
        )
    }

    private inline fun <T> JSONArray?.mapObjects(transform: (JSONObject) -> T): List<T> =
        if (this == null) emptyList() else List(length()) { transform(getJSONObject(it)) }
}
