package com.blankpages.trackify.ui.spreadsheet

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blankpages.trackify.R
import com.blankpages.trackify.domain.DailyLog
import com.blankpages.trackify.domain.MonthlySummary
import com.blankpages.trackify.domain.PeriodBreakdown
import com.blankpages.trackify.domain.TrackifyEngine
import com.blankpages.trackify.domain.WageCalculator
import com.blankpages.trackify.domain.WageMode
import com.blankpages.trackify.domain.WagePeriod
import com.blankpages.trackify.ui.DataTaskResult
import com.blankpages.trackify.ui.message
import com.blankpages.trackify.ui.theme.LocalPinnedBottomPadding
import com.blankpages.trackify.ui.theme.ScreenTitle
import com.blankpages.trackify.ui.theme.TrackifyButton
import com.blankpages.trackify.ui.theme.TrackifyColors
import com.blankpages.trackify.ui.theme.TrackifyDialog
import com.blankpages.trackify.ui.theme.TrackifyGradients
import com.blankpages.trackify.ui.theme.TrackifyIconButton
import com.blankpages.trackify.ui.theme.TrackifyIcons
import com.blankpages.trackify.ui.theme.TrackifyTextButton
import com.blankpages.trackify.ui.theme.TrackifyTopBar
import com.blankpages.trackify.ui.theme.trackifyFieldColors
import com.blankpages.trackify.ui.wagePeriodLabel
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

// Indonesian Rupiah always formats with id-ID grouping; month/day names follow the app locale.
private val idrLocale = Locale.forLanguageTag("id-ID")

private fun monthFmt(locale: Locale) = DateTimeFormatter.ofPattern("MMMM yyyy", locale)
private fun shortMonthFmt(locale: Locale) = DateTimeFormatter.ofPattern("MMM", locale)
private fun shortDayFmt(locale: Locale) = DateTimeFormatter.ofPattern("EEE", locale)

private fun sanitizeDecimalInput(value: String): String {
    val normalized = value.replace(',', '.')
    val firstDot = normalized.indexOf('.')
    if (firstDot < 0) return normalized.filter { it.isDigit() }
    val before = normalized.substring(0, firstDot).filter { it.isDigit() }
    val after = normalized.substring(firstDot + 1).filter { it.isDigit() }
    return "$before.$after"
}

// idrLocale is reused for currency grouping.

private val idrFormat = NumberFormat.getCurrencyInstance(idrLocale).apply {
    maximumFractionDigits = 0
    minimumFractionDigits = 0
}

private fun Double.formatIdr(): String = idrFormat.format(this).replace("\u00a0", "")

private fun Double.formatCompactK(): String {
    val rounded = this.roundToInt()
    val sign = if (rounded < 0) "-" else ""
    val absVal = abs(rounded)
    return if (absVal >= 1000) {
        val kVal = absVal / 1000.0
        val formatted = if (kVal % 1.0 == 0.0) kVal.toInt().toString() else "%.1f".format(idrLocale, kVal)
        "${sign}${formatted}k"
    } else {
        "${sign}$absVal"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpreadsheetScreen(
    todayLog: DailyLog,
    yesterdayRemaining: Int,
    defaultRate: Double,
    selectedMonth: YearMonth,
    monthlyLogs: List<DailyLog>,
    summary: MonthlySummary,
    targetAmount: Double = 3_600_000.0,
    wageMode: WageMode = WageMode.PER_PACKAGE,
    flatDailyAmount: Double = 2_500.0,
    wagePeriod: WagePeriod = WagePeriod.MONTHLY,
    onUpdateTarget: (Double) -> Unit = {},
    onShiftMonth: (Long) -> Unit,
    onCarryoverYesterday: () -> Unit,
    onExportCsv: (Uri, (DataTaskResult) -> Unit) -> Unit,
    onUpdateLog: (DailyLog) -> Unit,
    onDeleteLog: (DailyLog) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val appLocale = LocalConfiguration.current.locales[0]

    var subTab by rememberSaveable { mutableIntStateOf(0) }
    var viewMode by rememberSaveable { mutableIntStateOf(0) }
    var sortDesc by rememberSaveable { mutableStateOf(true) }
    var filterMode by rememberSaveable { mutableIntStateOf(0) }
    var showSearch by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    var editingLog by remember { mutableStateOf<DailyLog?>(null) }
    var pendingDeleteLog by remember { mutableStateOf<DailyLog?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTargetSheet by remember { mutableStateOf(false) }
    var targetRupiah by remember(targetAmount) { mutableDoubleStateOf(targetAmount) }

    val csvExporter = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) {
            onExportCsv(uri) { result ->
                Toast.makeText(context, result.message(context), Toast.LENGTH_SHORT).show()
            }
        }
    }

    val monthLabel = remember(selectedMonth, appLocale) {
        selectedMonth.atDay(1).format(monthFmt(appLocale)).replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(appLocale) else it.toString()
        }
    }

    val breakdown = remember(monthlyLogs, summary.totalWorkingDays) {
        TrackifyEngine.computePeriodBreakdown(monthlyLogs, summary.totalWorkingDays)
    }

    val chartSummary = remember(selectedMonth, monthlyLogs) {
        TrackifyEngine.buildMonthlyChart(selectedMonth, monthlyLogs)
    }

    val logsByDate = remember(monthlyLogs) {
        monthlyLogs.associate { it.date to it.sanitized() }
    }

    val grossTotal = remember(monthlyLogs, wageMode, flatDailyAmount) {
        monthlyLogs.sumOf { raw -> WageCalculator.grossIncomeOf(raw, wageMode, flatDailyAmount) }
    }

    val expenseTotal = remember(monthlyLogs) {
        monthlyLogs.sumOf { raw ->
            val l = raw.sanitized()
            if (l.isWorkingDay) l.expense else 0.0
        }
    }

    val p1Net = remember(monthlyLogs, wageMode, flatDailyAmount) {
        monthlyLogs.sumOf { raw ->
            val l = raw.sanitized()
            val d = l.date.takeLast(2).toIntOrNull() ?: 1
            if (l.isWorkingDay && d <= 15) WageCalculator.netIncomeOf(l, wageMode, flatDailyAmount) else 0.0
        }
    }

    val p2Net = remember(monthlyLogs, wageMode, flatDailyAmount) {
        monthlyLogs.sumOf { raw ->
            val l = raw.sanitized()
            val d = l.date.takeLast(2).toIntOrNull() ?: 1
            if (l.isWorkingDay && d > 15) WageCalculator.netIncomeOf(l, wageMode, flatDailyAmount) else 0.0
        }
    }

    val gajian1 = p1Net * 0.5
    val gajian2 = p2Net + (p1Net * 0.5)
    val avgPerWorkDay = if (summary.totalWorkingDays > 0) {
        summary.totalDelivered.toDouble() / summary.totalWorkingDays
    } else {
        0.0
    }

    val todayObj = remember { LocalDate.now() }
    val periodTargetAmount = remember(targetRupiah, wagePeriod) {
        WageCalculator.targetForPeriod(targetRupiah, wagePeriod)
    }
    val periodIncome = remember(monthlyLogs, todayObj, wageMode, flatDailyAmount, wagePeriod) {
        WageCalculator.incomeForPeriod(monthlyLogs, todayObj, wageMode, flatDailyAmount, wagePeriod)
    }
    val targetPct = if (periodTargetAmount > 0.0) {
        ((periodIncome / periodTargetAmount).toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val filteredLogs = remember(monthlyLogs, filterMode, sortDesc, searchQuery, appLocale, selectedMonth) {
        val q = searchQuery.trim()
        monthlyLogs
            .map { it.sanitized() }
            .filter { log ->
                val matchesFilter = when (filterMode) {
                    1 -> log.isWorkingDay
                    2 -> !log.isWorkingDay
                    3 -> log.remainingPackages > 0
                    else -> true
                }
                if (!matchesFilter) return@filter false
                if (q.isEmpty()) return@filter true
                val dayNum = log.date.takeLast(2).toIntOrNull()
                val dayLabel = if (dayNum != null && dayNum in 1..selectedMonth.lengthOfMonth()) {
                    val dt = selectedMonth.atDay(dayNum)
                    "${dt.format(shortDayFmt(appLocale))}, $dayNum ${dt.format(shortMonthFmt(appLocale))}"
                } else {
                    ""
                }
                log.date.contains(q, ignoreCase = true) ||
                    dayLabel.contains(q, ignoreCase = true) ||
                    log.notes.contains(q, ignoreCase = true) ||
                    log.safeDelivered.toString().contains(q)
            }
            .let { list ->
                if (sortDesc) list.sortedByDescending { it.date } else list.sortedBy { it.date }
            }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(TrackifyGradients.background()),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = LocalPinnedBottomPadding.current.calculateTopPadding(),
            bottom = LocalPinnedBottomPadding.current.calculateBottomPadding(),
        ),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ScreenTitle(
                    text = stringResource(R.string.summary_title),
                    modifier = Modifier.weight(1f),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SheetPillAction(text = stringResource(R.string.summary_pill_date), onClick = {
                        showDatePicker = true
                    })
                    SheetPillAction(
                        text = stringResource(R.string.summary_pill_add_log),
                        onClick = {
                            val defaultDate = if (YearMonth.now() == selectedMonth) {
                                LocalDate.now().toString()
                            } else {
                                selectedMonth.atDay(1).toString()
                            }
                            editingLog = logsByDate[defaultDate] ?: DailyLog(
                                date = defaultDate,
                                ratePerPackage = defaultRate,
                            )
                        },
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SheetCircleIconButton(onClick = { onShiftMonth(-1L) }) {
                        Icon(
                            imageVector = TrackifyIcons.ChevronLeft,
                            contentDescription = stringResource(R.string.summary_month_prev),
                            tint = scheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Text(
                        text = monthLabel,
                        fontSize = 19.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )

                    SheetCircleIconButton(onClick = { onShiftMonth(1L) }) {
                        Icon(
                            imageVector = TrackifyIcons.ChevronRight,
                            contentDescription = stringResource(R.string.summary_month_next),
                            tint = scheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    val subTabs = listOf(
                        stringResource(R.string.summary_tab_summary),
                        stringResource(R.string.summary_tab_chart),
                    )
                    subTabs.forEachIndexed { idx, title ->
                        val active = subTab == idx
                        Column(
                            modifier = Modifier
                                .clickable { subTab = idx }
                                .padding(top = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = title,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) scheme.onSurface else scheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                            Box(
                                modifier = Modifier
                                    .width(56.dp)
                                    .height(2.dp)
                                    .background(if (active) scheme.onSurface else TrackifyColors.Transparent),
                            )
                        }
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = scheme.outlineVariant)
            }
        }

        if (subTab == 0) {
            item {
                val firstDay = selectedMonth.atDay(1)
                val daysInMonth = selectedMonth.lengthOfMonth()
                val leadingBlanks = ((firstDay.dayOfWeek.value + 6) % 7)
                val totalCells = leadingBlanks + daysInMonth
                val rowsCount = (totalCells + 6) / 7
                val todayStr = LocalDate.now().toString()

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.summary_calendar),
                        fontSize = 17.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onBackground,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )

                    SheetCard {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                val dow = listOf(
                                    stringResource(R.string.summary_dow_mon),
                                    stringResource(R.string.summary_dow_tue),
                                    stringResource(R.string.summary_dow_wed),
                                    stringResource(R.string.summary_dow_thu),
                                    stringResource(R.string.summary_dow_fri),
                                    stringResource(R.string.summary_dow_sat),
                                    stringResource(R.string.summary_dow_sun),
                                )
                                dow.forEach { dowLabel ->
                                    Text(
                                        text = dowLabel,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = scheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }

                            for (r in 0 until rowsCount) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    for (c in 0 until 7) {
                                        val idx = r * 7 + c
                                        val dayNum = idx - leadingBlanks + 1
                                        if (dayNum < 1 || dayNum > daysInMonth) {
                                            Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                        } else {
                                            val dateStr = selectedMonth.atDay(dayNum).toString()
                                            val logItem = logsByDate[dateStr]
                                            val isToday = dateStr == todayStr
                                            val isOffDay = logItem != null && !logItem.isWorkingDay

                                            val cellBg = when {
                                                isToday -> scheme.onSurface
                                                isOffDay -> TrackifyColors.Transparent
                                                else -> scheme.surfaceVariant
                                            }
                                            val cellFg = if (isToday) scheme.surface else scheme.onSurface
                                            val subFg = if (isToday) {
                                                scheme.surface.copy(
                                                    alpha = 0.72f,
                                                )
                                            } else {
                                                scheme.onSurfaceVariant
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .clip(RoundedCornerShape(11.dp))
                                                    .background(cellBg)
                                                    .then(
                                                        if (isOffDay && !isToday) {
                                                            Modifier.border(
                                                                1.dp,
                                                                scheme.outlineVariant,
                                                                RoundedCornerShape(11.dp),
                                                            )
                                                        } else {
                                                            Modifier
                                                        },
                                                    )
                                                    .clickable {
                                                        editingLog =
                                                            logItem
                                                                ?: DailyLog(
                                                                    date = dateStr,
                                                                    ratePerPackage = defaultRate,
                                                                )
                                                    },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text(
                                                        dayNum.toString(),
                                                        fontSize = 13.sp,
                                                        lineHeight = 16.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = cellFg,
                                                    )
                                                    Text(
                                                        text = when {
                                                            logItem == null -> " "
                                                            logItem.isWorkingDay -> "${logItem.safeDelivered}"
                                                            else -> stringResource(R.string.summary_day_off_short)
                                                        },
                                                        fontSize = 10.sp,
                                                        lineHeight = 12.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = subFg,
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.summary_section_summary),
                        fontSize = 17.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onBackground,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )

                    SheetCard {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                SheetStatItem(
                                    "${summary.totalWorkingDays}",
                                    stringResource(R.string.summary_working_days),
                                    modifier = Modifier.weight(1f),
                                )
                                SheetStatItem(
                                    "${summary.totalDelivered}",
                                    stringResource(R.string.summary_delivered),
                                    modifier = Modifier.weight(1f),
                                )
                                SheetStatItem(
                                    "%.1f".format(appLocale, avgPerWorkDay),
                                    stringResource(R.string.summary_avg_per_day),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth()) {
                                SheetStatItem(
                                    grossTotal.formatIdr(),
                                    stringResource(R.string.summary_gross),
                                    modifier = Modifier.weight(1f),
                                )
                                SheetStatItem(
                                    expenseTotal.formatIdr(),
                                    stringResource(R.string.summary_deduction),
                                    modifier = Modifier.weight(1f),
                                )
                                SheetStatItem(
                                    summary.totalNetIncome.formatIdr(),
                                    stringResource(R.string.summary_net),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.summary_estimate),
                            fontSize = 17.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onBackground,
                        )
                        Text(
                            text = stringResource(R.string.summary_total, summary.totalNetIncome.formatIdr()),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = scheme.onSurfaceVariant,
                        )
                    }

                    SheetCard {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            val totalSplit = (abs(gajian1) + abs(gajian2)).coerceAtLeast(1.0)
                            val w1 = (abs(gajian1) / totalSplit).toFloat().coerceIn(0.25f, 0.75f)
                            val w2 = (1f - w1).coerceAtLeast(0.25f)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(w1)
                                        .fillMaxHeight()
                                        .background(scheme.onSurface)
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    Text(
                                        stringResource(R.string.summary_period_1),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = scheme.surface,
                                        maxLines = 1,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(w2)
                                        .fillMaxHeight()
                                        .background(scheme.surfaceVariant)
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    Text(
                                        stringResource(R.string.summary_period_2),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = scheme.onSurface,
                                        maxLines = 1,
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                SheetStatItem(
                                    value = gajian1.formatIdr(),
                                    label = stringResource(R.string.summary_p1_label, breakdown.p1Delivered),
                                    large = true,
                                    modifier = Modifier.weight(1f),
                                )
                                SheetStatItem(
                                    value = gajian2.formatIdr(),
                                    label = stringResource(R.string.summary_p2_label, breakdown.p2Delivered),
                                    large = true,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.summary_target),
                            fontSize = 17.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onBackground,
                        )
                        SheetPillAction(text = stringResource(R.string.summary_pill_set), onClick = {
                            showTargetSheet =
                                true
                        })
                    }

                    SheetCard {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = periodIncome.formatIdr(),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface,
                                )
                                Text(
                                    text = stringResource(
                                        R.string.summary_target_meta,
                                        periodTargetAmount.formatIdr(),
                                        wagePeriodLabel(wagePeriod),
                                    ),
                                    fontSize = 12.sp,
                                    color = scheme.onSurfaceVariant,
                                )
                            }

                            SheetProgressBar(progress = targetPct, gradient = false)

                            val pctInt = (targetPct * 100).roundToInt()
                            val dayNow = LocalDate.now().dayOfMonth.coerceAtLeast(1)
                            val dim = selectedMonth.lengthOfMonth()
                            val showProj = YearMonth.now() == selectedMonth && periodIncome > 0.0
                            val projVal = (periodIncome / dayNow) * dim
                            val remainingTarget = (periodTargetAmount - periodIncome).coerceAtLeast(0.0)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    stringResource(R.string.summary_pct_reached, pctInt),
                                    fontSize = 12.sp,
                                    color = scheme.onSurfaceVariant,
                                )
                                Column(horizontalAlignment = Alignment.End) {
                                    if (remainingTarget > 0.0) {
                                        Text("Sisa: ${remainingTarget.formatIdr()}", fontSize = 11.sp, color = scheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.summary_chart_title),
                        fontSize = 17.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onBackground,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )

                    SheetCard {
                        val workingDays = remember(monthlyLogs) {
                            monthlyLogs.map { it.sanitized() }.filter { it.isWorkingDay }
                        }
                        if (workingDays.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    stringResource(R.string.summary_chart_empty),
                                    fontSize = 13.sp,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            val maxDelivered = workingDays.maxOf { it.safeDelivered }.coerceAtLeast(1)
                            val peakDay = chartSummary.bestDay
                            val daysCount = selectedMonth.lengthOfMonth()

                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(92.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.Bottom,
                                ) {
                                    for (d in 1..daysCount) {
                                        val dateStr = selectedMonth.atDay(d).toString()
                                        val log = logsByDate[dateStr]
                                        val sentVal = if (log != null && log.isWorkingDay) log.safeDelivered else 0
                                        val ratio = (sentVal.toFloat() / maxDelivered).coerceIn(0f, 1f)
                                        val isPeak = peakDay != null && peakDay.dateStr == dateStr && sentVal > 0

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight(),
                                            contentAlignment = Alignment.BottomCenter,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .fillMaxHeight(
                                                        if (sentVal >
                                                            0
                                                        ) {
                                                            ratio.coerceAtLeast(0.06f)
                                                        } else {
                                                            0.02f
                                                        },
                                                    )
                                                    .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                                    .background(
                                                        if (isPeak) scheme.onSurface else scheme.onSurfaceVariant,
                                                    ),
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    SheetStatItem(
                                        value = stringResource(R.string.summary_avg_value, avgPerWorkDay),
                                        label = "Rata-rata per hari",
                                        large = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                    SheetStatItem(
                                        value = if (peakDay != null) {
                                            stringResource(
                                                R.string.summary_peak_value,
                                                peakDay.dateStr.takeLast(2).toIntOrNull() ?: 1,
                                                peakDay.delivered,
                                            )
                                        } else {
                                            "-"
                                        },
                                        label = stringResource(R.string.summary_peak_day),
                                        large = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (YearMonth.now() == selectedMonth) {
            item {
                val activeToday = todayLog.sanitized()
                val dateObj = runCatching { LocalDate.parse(activeToday.date) }.getOrElse { LocalDate.now() }
                val dayHeader = "${dateObj.format(shortDayFmt(appLocale)).replaceFirstChar {
                    it.titlecase(appLocale)
                }}, ${dateObj.dayOfMonth} ${dateObj.format(shortMonthFmt(appLocale))}"

                var carriedText by remember(activeToday.date, activeToday.safeCarried) {
                    mutableStateOf(activeToday.safeCarried.toString())
                }
                var deliveredText by remember(activeToday.date, activeToday.safeDelivered) {
                    mutableStateOf(activeToday.safeDelivered.toString())
                }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.summary_today),
                        fontSize = 17.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onBackground,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )

                    SheetCard {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    dayHeader,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface,
                                )

                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(scheme.surfaceVariant)
                                        .padding(4.dp),
                                ) {
                                    val stateLabels = listOf(
                                        true to stringResource(R.string.summary_working),
                                        false to stringResource(R.string.summary_off),
                                    )
                                    stateLabels.forEach { (stateVal, labelTxt) ->
                                        val sel = activeToday.isWorkingDay == stateVal
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (sel) scheme.onSurface else TrackifyColors.Transparent)
                                                .border(1.dp, scheme.outlineVariant, CircleShape)
                                                .clickable {
                                                    val next = if (stateVal) {
                                                        activeToday.copy(isWorkingDay = true)
                                                    } else {
                                                        activeToday.copy(
                                                            isWorkingDay = false,
                                                            packagesCarried = 0,
                                                            packagesDelivered = 0,
                                                            expense = 0.0,
                                                        )
                                                    }.sanitized()
                                                    onUpdateLog(next)
                                                }
                                                .padding(horizontal = 12.dp, vertical = 4.dp),
                                        ) {
                                            Text(
                                                text = labelTxt,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (sel) scheme.surface else scheme.onSurface,
                                            )
                                        }
                                    }
                                }
                            }

                            if (!activeToday.isWorkingDay) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        stringResource(R.string.summary_day_off_body),
                                        fontSize = 13.sp,
                                        color = scheme.onSurfaceVariant,
                                    )
                                }
                            } else {
                                if (yesterdayRemaining > 0 && activeToday.safeCarried == 0) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(scheme.surfaceVariant)
                                            .border(1.dp, scheme.outlineVariant, RoundedCornerShape(12.dp))
                                            .clickable { onCarryoverYesterday() }
                                            .padding(vertical = 12.dp, horizontal = 12.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.summary_carry_yesterday, yesterdayRemaining),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = scheme.onSurface,
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(scheme.surfaceVariant)
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                    ) {
                                        Text(
                                            stringResource(R.string.summary_carried),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = scheme.onSurface,
                                        )
                                        SheetBigNumberInput(
                                            value = carriedText,
                                            onValueChange = { raw ->
                                                val digits = raw.filter { it.isDigit() }
                                                carriedText = digits
                                                val nextC = digits.toIntOrNull() ?: 0
                                                val nextS = activeToday.safeDelivered.coerceAtMost(nextC)
                                                onUpdateLog(
                                                    activeToday.copy(
                                                        isWorkingDay = true,
                                                        packagesCarried = nextC,
                                                        packagesDelivered = nextS,
                                                    ).sanitized(),
                                                )
                                            },
                                        )
                                    }

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(scheme.surfaceVariant)
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                    ) {
                                        Text(
                                            stringResource(R.string.summary_delivered_label),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = scheme.onSurface,
                                        )
                                        SheetBigNumberInput(
                                            value = deliveredText,
                                            onValueChange = { raw ->
                                                val digits = raw.filter { it.isDigit() }
                                                deliveredText = digits
                                                val parsedS = digits.toIntOrNull() ?: 0
                                                val nextC = activeToday.safeCarried.coerceAtLeast(parsedS)
                                                onUpdateLog(
                                                    activeToday.copy(
                                                        isWorkingDay = true,
                                                        packagesCarried = nextC,
                                                        packagesDelivered = parsedS,
                                                    ).sanitized(),
                                                )
                                            },
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    SheetStatItem(
                                        "${activeToday.remainingPackages}",
                                        stringResource(R.string.summary_remaining_today),
                                        large = true,
                                    )
                                    SheetPillAction(
                                        text = stringResource(R.string.summary_pill_edit),
                                        onClick = { editingLog = activeToday },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.summary_history),
                        fontSize = 17.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onBackground,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SheetPillAction(
                            text = stringResource(R.string.summary_pill_copy),
                            onClick = {
                                val report = TrackifyEngine.formatMonthlyWhatsappReport(
                                    monthLabel = monthLabel,
                                    logs = monthlyLogs,
                                    summary = summary,
                                    breakdown = breakdown,
                                )
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(
                                    ClipData.newPlainText(
                                        context.getString(R.string.summary_report_clip_label),
                                        report,
                                    ),
                                )
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.summary_report_copied),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            },
                        )
                        SheetPillAction(
                            text = stringResource(R.string.summary_pill_csv),
                            onClick = { csvExporter.launch("Trackify_$selectedMonth.csv") },
                        )
                    }
                }

                SheetCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(scheme.surfaceVariant)
                                    .padding(4.dp),
                            ) {
                                val viewLabels = listOf(
                                    0 to stringResource(R.string.summary_view_cards),
                                    1 to stringResource(R.string.summary_view_grid),
                                )
                                viewLabels.forEach { (idx, lbl) ->
                                    val sel = viewMode == idx
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(CircleShape)
                                            .background(if (sel) scheme.onSurface else TrackifyColors.Transparent)
                                            .border(1.dp, scheme.outlineVariant, CircleShape)
                                            .clickable { viewMode = idx }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            lbl,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (sel) scheme.surface else scheme.onSurface,
                                        )
                                    }
                                }
                            }

                            SheetPillAction(
                                text = stringResource(
                                    if (sortDesc) R.string.summary_sort_newest else R.string.summary_sort_oldest,
                                ),
                                onClick = { sortDesc = !sortDesc },
                            )

                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(if (showSearch) scheme.onSurface else scheme.surfaceVariant)
                                    .border(1.dp, scheme.outlineVariant, CircleShape)
                                    .clickable {
                                        showSearch = !showSearch
                                        if (!showSearch) searchQuery = ""
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = TrackifyIcons.Search,
                                    contentDescription = stringResource(R.string.summary_search_desc),
                                    tint = if (showSearch) scheme.surface else scheme.onSurface,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }

                        if (showSearch) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = {
                                    Text(
                                        stringResource(R.string.summary_search_hint),
                                        fontSize = 13.sp,
                                        color = scheme.onSurfaceVariant,
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = trackifyFieldColors(),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val filters = listOf(
                                stringResource(R.string.summary_filter_all),
                                stringResource(R.string.summary_filter_on),
                                stringResource(R.string.summary_filter_off),
                                stringResource(R.string.summary_filter_remaining),
                            )
                            filters.forEachIndexed { idx, chipLabel ->
                                val active = filterMode == idx
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (active) scheme.onSurface else scheme.surfaceVariant)
                                        .border(1.dp, scheme.outlineVariant, CircleShape)
                                        .clickable { filterMode = idx }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        chipLabel,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active) scheme.surface else scheme.onSurface,
                                    )
                                }
                            }
                        }

                        HorizontalDivider(thickness = 1.dp, color = scheme.outlineVariant)

                        if (monthlyLogs.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.summary_empty_month, monthLabel),
                                    fontSize = 13.sp,
                                    color = scheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                TrackifyButton(
                                    onClick = {
                                        val d1 = selectedMonth.atDay(1).toString()
                                        editingLog = logsByDate[d1] ?: DailyLog(date = d1, ratePerPackage = defaultRate)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text(
                                        stringResource(R.string.summary_add_log),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        } else if (filteredLogs.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    stringResource(R.string.summary_no_match),
                                    fontSize = 13.sp,
                                    color = scheme.onSurfaceVariant,
                                )
                                SheetPillAction(
                                    text = stringResource(R.string.summary_reset_filter),
                                    onClick = {
                                        filterMode = 0
                                        searchQuery = ""
                                    },
                                )
                            }
                        } else if (viewMode == 0) {
                            Column {
                                filteredLogs.forEachIndexed { idx, item ->
                                    if (idx > 0) HorizontalDivider(thickness = 1.dp, color = scheme.outlineVariant)
                                    val dayNum = item.date.takeLast(2).toIntOrNull() ?: 1
                                    val dt = selectedMonth.atDay(dayNum.coerceIn(1, selectedMonth.lengthOfMonth()))
                                    val rowTitle = "${dt.format(shortDayFmt(appLocale)).replaceFirstChar {
                                        it.titlecase(appLocale)
                                    }}, ${dt.dayOfMonth} ${dt.format(shortMonthFmt(appLocale))}"

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { editingLog = item }
                                            .padding(vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    rowTitle,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = scheme.onSurface,
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (item.isWorkingDay) {
                                                                scheme.onSurface
                                                            } else {
                                                                TrackifyColors.Transparent
                                                            },
                                                        )
                                                        .then(
                                                            if (!item.isWorkingDay) {
                                                                Modifier.border(
                                                                    1.dp,
                                                                    scheme.outline,
                                                                    CircleShape,
                                                                )
                                                            } else {
                                                                Modifier
                                                            },
                                                        )
                                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                                ) {
                                                    Text(
                                                        text = stringResource(
                                                            if (item.isWorkingDay) {
                                                                R.string.summary_working
                                                            } else {
                                                                R.string.summary_off
                                                            },
                                                        ),
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (item.isWorkingDay) {
                                                            scheme.surface
                                                        } else {
                                                            scheme.onSurfaceVariant
                                                        },
                                                    )
                                                }
                                            }
                                            Text(
                                                text = if (item.isWorkingDay) {
                                                    val remPart = if (item.remainingPackages > 0) {
                                                        stringResource(
                                                            R.string.summary_remaining_suffix,
                                                            item.remainingPackages,
                                                        )
                                                    } else {
                                                        ""
                                                    }
                                                    stringResource(
                                                        R.string.summary_packages_of,
                                                        item.safeDelivered,
                                                        item.safeCarried,
                                                    ) + remPart
                                                } else {
                                                    stringResource(R.string.summary_no_packages)
                                                },
                                                fontSize = 13.sp,
                                                color = scheme.onSurfaceVariant,
                                            )
                                        }
                                        Text(
                                            text = WageCalculator.netIncomeOf(
                                                item,
                                                wageMode,
                                                flatDailyAmount,
                                            ).formatIdr(),
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = scheme.onSurface,
                                        )
                                    }
                                }
                            }
                        } else {
                            val totC = filteredLogs.sumOf { if (it.isWorkingDay) it.safeCarried else 0 }
                            val totS = filteredLogs.sumOf { if (it.isWorkingDay) it.safeDelivered else 0 }
                            val totR = filteredLogs.sumOf { if (it.isWorkingDay) it.remainingPackages else 0 }
                            val totE = filteredLogs.sumOf { if (it.isWorkingDay) it.expense else 0.0 }
                            val totN = filteredLogs.sumOf { WageCalculator.netIncomeOf(it, wageMode, flatDailyAmount) }

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                                    Text(
                                        stringResource(R.string.summary_col_date),
                                        fontSize = 12.sp,
                                        color = scheme.onSurfaceVariant,
                                        modifier = Modifier.weight(0.9f),
                                    )
                                    Text(
                                        stringResource(R.string.summary_col_carried),
                                        fontSize = 12.sp,
                                        color = scheme.onSurfaceVariant,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        stringResource(R.string.summary_col_delivered),
                                        fontSize = 12.sp,
                                        color = scheme.onSurfaceVariant,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        stringResource(R.string.summary_col_remaining),
                                        fontSize = 12.sp,
                                        color = scheme.onSurfaceVariant,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(0.9f),
                                    )
                                    Text(
                                        stringResource(R.string.summary_col_deduction),
                                        fontSize = 12.sp,
                                        color = scheme.onSurfaceVariant,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        stringResource(R.string.summary_col_net),
                                        fontSize = 12.sp,
                                        color = scheme.onSurfaceVariant,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1.1f),
                                    )
                                }

                                filteredLogs.forEach { item ->
                                    val dNum = item.date.takeLast(2).toIntOrNull() ?: 1
                                    HorizontalDivider(thickness = 1.dp, color = scheme.outlineVariant)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { editingLog = item }
                                            .padding(vertical = 8.dp),
                                    ) {
                                        Text(
                                            "$dNum",
                                            fontSize = 12.sp,
                                            color = scheme.onSurface,
                                            modifier = Modifier.weight(0.9f),
                                        )
                                        Text(
                                            "${item.safeCarried}",
                                            fontSize = 12.sp,
                                            color = scheme.onSurface,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            "${item.safeDelivered}",
                                            fontSize = 12.sp,
                                            color = scheme.onSurface,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            "${item.remainingPackages}",
                                            fontSize = 12.sp,
                                            color = scheme.onSurface,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.weight(0.9f),
                                        )
                                        Text(
                                            item.expense.formatCompactK(),
                                            fontSize = 12.sp,
                                            color = scheme.onSurface,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            WageCalculator.netIncomeOf(
                                                item,
                                                wageMode,
                                                flatDailyAmount,
                                            ).formatCompactK(),
                                            fontSize = 12.sp,
                                            color = scheme.onSurface,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.weight(1.1f),
                                        )
                                    }
                                }

                                HorizontalDivider(thickness = 2.dp, color = scheme.onSurface)
                                Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                                    Text(
                                        stringResource(R.string.summary_total_label),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.onSurface,
                                        modifier = Modifier.weight(0.9f),
                                    )
                                    Text(
                                        "$totC",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.onSurface,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        "$totS",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.onSurface,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        "$totR",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.onSurface,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(0.9f),
                                    )
                                    Text(
                                        totE.formatCompactK(),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.onSurface,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        totN.formatCompactK(),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.onSurface,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1.1f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val initialDate = runCatching {
            LocalDate.parse(editingLog?.date ?: LocalDate.now().toString())
        }.getOrElse {
            if (YearMonth.now() == selectedMonth) LocalDate.now() else selectedMonth.atDay(1)
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TrackifyTextButton(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis
                        if (millis != null) {
                            val dateStr = Instant.ofEpochMilli(
                                millis,
                            ).atZone(ZoneId.systemDefault()).toLocalDate().toString()
                            editingLog = logsByDate[dateStr] ?: DailyLog(date = dateStr, ratePerPackage = defaultRate)
                        }
                        showDatePicker = false
                    },
                ) { Text(stringResource(R.string.summary_pick)) }
            },
            dismissButton = {
                TrackifyTextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        ) { DatePicker(state = datePickerState) }
    }

    if (showTargetSheet) {
        var draftTargetText by remember(targetRupiah) { mutableStateOf(targetRupiah.toLong().toString()) }
        val keyboardController = LocalSoftwareKeyboardController.current
        val focusManager = LocalFocusManager.current

        TrackifyDialog(
            onDismissRequest = { showTargetSheet = false },
            title = {
                Text(
                    stringResource(R.string.summary_target_dialog_title),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.summary_target_net), fontSize = 14.sp)
                    OutlinedTextField(
                        value = draftTargetText,
                        onValueChange = { draftTargetText = it.filter { c -> c.isDigit() } },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                val parsed = draftTargetText.toDoubleOrNull() ?: 0.0
                                targetRupiah = parsed
                                onUpdateTarget(parsed)
                                keyboardController?.hide()
                                focusManager.clearFocus()
                                showTargetSheet = false
                            },
                        ),
                        colors = trackifyFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TrackifyButton(
                    onClick = {
                        val parsed = draftTargetText.toDoubleOrNull() ?: 0.0
                        targetRupiah = parsed
                        onUpdateTarget(parsed)
                        showTargetSheet = false
                    },
                ) { Text(stringResource(R.string.summary_target_save)) }
            },
            dismissButton = {
                TrackifyTextButton(onClick = { showTargetSheet = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    editingLog?.let { current ->
        SheetLogEditorDialog(
            log = current,
            defaultRate = defaultRate,
            onDismiss = { editingLog = null },
            onSave = { updated ->
                onUpdateLog(updated)
                editingLog = null
            },
            onDelete = { target ->
                pendingDeleteLog = target
                editingLog = null
            },
        )
    }

    pendingDeleteLog?.let { target ->
        TrackifyDialog(
            onDismissRequest = { pendingDeleteLog = null },
            title = { Text(stringResource(R.string.summary_delete_log_title), fontWeight = FontWeight.SemiBold) },
            text = { Text(stringResource(R.string.summary_delete_log_body, target.date)) },
            confirmButton = {
                TrackifyButton(
                    onClick = {
                        onDeleteLog(target)
                        pendingDeleteLog = null
                    },
                    contentColor = scheme.error,
                ) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TrackifyTextButton(onClick = { pendingDeleteLog = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun SheetCard(content: @Composable ColumnScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = scheme.surface,
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
private fun SheetStatItem(value: String, label: String, large: Boolean = false, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = value,
            fontSize = if (large) 20.sp else 15.sp,
            lineHeight = if (large) 24.sp else 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = label,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            color = scheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SheetPillAction(text: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(scheme.surfaceVariant)
            .border(1.dp, scheme.outlineVariant, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = scheme.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
private fun SheetCircleIconButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(scheme.surface)
            .border(1.dp, scheme.outlineVariant, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun SheetProgressBar(progress: Float, gradient: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(CircleShape)
            .background(scheme.surfaceVariant),
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        if (gradient) {
                            Brush.horizontalGradient(listOf(scheme.outline, scheme.onSurface))
                        } else {
                            Brush.horizontalGradient(listOf(scheme.onSurface, scheme.onSurface))
                        },
                    ),
            )
        }
    }
}

@Composable
private fun SheetBigNumberInput(value: String, onValueChange: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = LocalTextStyle.current.copy(
            fontSize = 26.sp,
            lineHeight = 30.sp,
            fontWeight = FontWeight.SemiBold,
            color = scheme.onSurface,
        ),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = {
            keyboardController?.hide()
            focusManager.clearFocus()
        }),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
    )
}

@Composable
private fun SheetLogEditorDialog(
    log: DailyLog,
    defaultRate: Double,
    onDismiss: () -> Unit,
    onSave: (DailyLog) -> Unit,
    onDelete: (DailyLog) -> Unit,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val clean = remember(log) { log.sanitized() }
    var isWorking by remember(clean) { mutableStateOf(clean.isWorkingDay) }
    var carried by remember(clean) { mutableIntStateOf(clean.safeCarried) }
    var delivered by remember(clean) { mutableIntStateOf(clean.safeDelivered) }
    var rateText by remember(clean, defaultRate) {
        val r = if (clean.ratePerPackage > 0.0) clean.ratePerPackage else defaultRate
        mutableStateOf(r.toLong().toString())
    }
    var bonusText by remember(clean) { mutableStateOf(clean.bonus.toLong().toString()) }
    var expenseText by remember(clean) { mutableStateOf(clean.expense.toLong().toString()) }
    var noteText by remember(clean) { mutableStateOf(clean.notes) }

    val commitSave = {
        keyboardController?.hide()
        focusManager.clearFocus()
        val updated = clean.copy(
            isWorkingDay = isWorking,
            packagesCarried = carried,
            packagesDelivered = delivered,
            ratePerPackage = rateText.toDoubleOrNull() ?: defaultRate,
            bonus = bonusText.toDoubleOrNull() ?: 0.0,
            expense = expenseText.toDoubleOrNull() ?: 0.0,
            notes = noteText.trim(),
        ).sanitized()
        onSave(updated)
    }

    TrackifyDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(R.string.summary_log_title, clean.date),
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.summary_status_on), fontSize = 14.sp)
                    Switch(checked = isWorking, onCheckedChange = { isWorking = it })
                }
                var carriedText by remember(carried) { mutableStateOf(carried.toString()) }
                var deliveredText by remember(delivered) { mutableStateOf(delivered.toString()) }
                val keyboardController = LocalSoftwareKeyboardController.current
                val focusManager = LocalFocusManager.current

                OutlinedTextField(
                    value = carriedText,
                    onValueChange = {
                        carriedText = it.filter { c -> c.isDigit() }
                        carried = carriedText.toIntOrNull() ?: 0
                        delivered = delivered.coerceAtMost(carried)
                    },
                    label = { Text(stringResource(R.string.summary_status_carried)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    colors = trackifyFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = deliveredText,
                    onValueChange = {
                        deliveredText = it.filter { c -> c.isDigit() }
                        delivered = deliveredText.toIntOrNull() ?: 0
                        carried = carried.coerceAtLeast(delivered)
                    },
                    label = { Text(stringResource(R.string.summary_status_delivered)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                        },
                    ),
                    colors = trackifyFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = rateText,
                    onValueChange = {
                        rateText = sanitizeDecimalInput(it)
                    },
                    label = {
                        Text(stringResource(R.string.summary_rate_label))
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = trackifyFieldColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { commitSave() }),
                )
                OutlinedTextField(
                    value = bonusText,
                    onValueChange = {
                        bonusText = sanitizeDecimalInput(it)
                    },
                    label = {
                        Text(stringResource(R.string.summary_bonus_label))
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = trackifyFieldColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { commitSave() }),
                )
                OutlinedTextField(
                    value = expenseText,
                    onValueChange = {
                        expenseText = sanitizeDecimalInput(it)
                    },
                    label = {
                        Text(stringResource(R.string.summary_deduction_label))
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = trackifyFieldColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { commitSave() }),
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text(stringResource(R.string.summary_notes_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = trackifyFieldColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { commitSave() }),
                )
            }
        },
        confirmButton = {
            TrackifyButton(
                onClick = commitSave,
            ) { Text(stringResource(R.string.summary_save_log)) }
        },
        dismissButton = {
            Row {
                TrackifyTextButton(
                    onClick = {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                        onDelete(clean)
                    },
                    contentColor = MaterialTheme.colorScheme.error,
                ) { Text(stringResource(R.string.action_delete)) }
                TrackifyTextButton(
                    onClick = {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                        onDismiss()
                    },
                ) { Text(stringResource(R.string.action_cancel)) }
            }
        },
    )
}
