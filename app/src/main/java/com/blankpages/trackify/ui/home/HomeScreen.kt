package com.blankpages.trackify.ui.home
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blankpages.trackify.R
import com.blankpages.trackify.domain.CourierNote
import com.blankpages.trackify.domain.DailyLog
import com.blankpages.trackify.domain.MonthlySummary
import com.blankpages.trackify.domain.SavedLocation
import com.blankpages.trackify.domain.WageCalculator
import com.blankpages.trackify.domain.WageMode
import com.blankpages.trackify.domain.WagePeriod
import com.blankpages.trackify.ui.theme.LocalPinnedBottomPadding
import com.blankpages.trackify.ui.theme.ScreenTitle
import com.blankpages.trackify.ui.theme.TabularFigures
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
import com.blankpages.trackify.update.ApkInstaller
import com.blankpages.trackify.update.ReleaseInfo
import com.blankpages.trackify.update.openExternalUrl
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private val homeIdLocale = Locale.forLanguageTag("id-ID")
private val homeShortDayFmt = DateTimeFormatter.ofPattern("EEE", homeIdLocale)

private val homeIdrFormat = NumberFormat.getCurrencyInstance(homeIdLocale).apply {
    maximumFractionDigits = 0
    minimumFractionDigits = 0
}

private fun Double.homeIdr(): String = homeIdrFormat.format(this).replace("\u00a0", "")

@Composable
fun HomeScreen(
    todayLog: DailyLog,
    monthlyLogs: List<DailyLog>,
    summary: MonthlySummary,
    savedLocations: List<SavedLocation>,
    notes: List<CourierNote> = emptyList(),
    targetAmount: Double = 3_600_000.0,
    wageMode: WageMode = WageMode.PER_PACKAGE,
    flatDailyAmount: Double = 2_500.0,
    wagePeriod: WagePeriod = WagePeriod.MONTHLY,
    paydayDate: Int = 25,
    appVersion: String = "-",
    latestRelease: ReleaseInfo? = null,
    checkingRelease: Boolean = false,
    onCheckUpdate: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenRekap: () -> Unit,
    onOpenLocations: () -> Unit,
    onOpenNotes: () -> Unit,
    onUpdateTodayLog: (DailyLog) -> Unit,
    onQuickNote: (title: String, content: String) -> Unit = { _, _ -> },
    onShiftDate: (Long) -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val periodLabel = wagePeriodLabel(wagePeriod)
    val activeToday = todayLog.sanitized()
    val todayObj = runCatching { LocalDate.parse(activeToday.date) }.getOrElse { LocalDate.now() }

    val logsByDate = remember(monthlyLogs) { monthlyLogs.associate { it.date to it.sanitized() } }
    val avgDeliveredPerDay = if (summary.totalWorkingDays > 0) {
        summary.totalDelivered.toDouble() / summary.totalWorkingDays
    } else {
        0.0
    }
    val avgCarriedPerDay = if (summary.totalWorkingDays > 0) {
        monthlyLogs.sumOf { if (it.isWorkingDay) it.safeCarried else 0 }.toDouble() / summary.totalWorkingDays
    } else {
        0.0
    }
    val dailyPaceText = remember(activeToday, avgDeliveredPerDay) {
        if (!activeToday.isWorkingDay) {
            "Status libur"
        } else if (activeToday.safeDelivered >= avgDeliveredPerDay) {
            "Di atas target harian"
        } else {
            "Mengejar target harian"
        }
    }
    val pinnedNotes = remember(notes) { notes.filter { it.isPinned && !it.isResolved } }
    val yesterdayStr = todayObj.minusDays(1).toString()
    val yesterdayLog = logsByDate[yesterdayStr]
    val yesterdayNet = yesterdayLog?.let { WageCalculator.netIncomeOf(it, wageMode, flatDailyAmount) } ?: 0.0
    val todayNet = WageCalculator.netIncomeOf(activeToday, wageMode, flatDailyAmount)
    val dayOverDayText = remember(todayNet, yesterdayNet) {
        when {
            yesterdayNet <= 0.0 -> null
            todayNet > yesterdayNet -> "Lebih tinggi dari kemarin"
            todayNet < yesterdayNet -> "Di bawah kemarin"
            else -> "Sesuai tren kemarin"
        }
    }

    val p1Net = remember(monthlyLogs, wageMode, flatDailyAmount) {
        HomeScreenLogic.p1Net(monthlyLogs, wageMode, flatDailyAmount)
    }
    val p2Net = remember(monthlyLogs, wageMode, flatDailyAmount) {
        HomeScreenLogic.p2Net(monthlyLogs, wageMode, flatDailyAmount)
    }
    val gajian1 = HomeScreenLogic.gajian1(p1Net)
    val gajian2 = HomeScreenLogic.gajian2(p1Net, p2Net)

    val sentPct = HomeScreenLogic.sentPct(activeToday)

    val periodTargetAmount = HomeScreenLogic.periodTargetAmount(targetAmount, wagePeriod)
    val periodIncome = remember(monthlyLogs, todayObj, wageMode, flatDailyAmount, wagePeriod) {
        HomeScreenLogic.periodIncome(monthlyLogs, todayObj, wageMode, flatDailyAmount, wagePeriod)
    }
    val targetPct = HomeScreenLogic.targetPct(periodIncome, periodTargetAmount)

    val nextLoc = savedLocations.firstOrNull()
    val last7Days = remember(todayObj, logsByDate) {
        (-6L..0L).map { offset ->
            val dt = todayObj.plusDays(offset)
            val l = logsByDate[dt.toString()]
            val sentVal = if (l != null && l.isWorkingDay) l.safeDelivered else 0
            val lbl = dt.format(homeShortDayFmt).replaceFirstChar { it.titlecase(homeIdLocale) }
            Triple(dt.toString(), lbl, sentVal)
        }
    }
    val max7 = last7Days.maxOfOrNull { it.third }?.coerceAtLeast(1) ?: 1
    var selectedBarIndex by rememberSaveable { mutableIntStateOf(last7Days.lastIndex) }
    val selectedBar = last7Days.getOrNull(selectedBarIndex) ?: last7Days.last()
    var pendingPause by remember { mutableStateOf(false) }
    var carriedText by remember(activeToday.date, activeToday.safeCarried) {
        mutableStateOf(activeToday.safeCarried.toString())
    }
    var deliveredText by remember(activeToday.date, activeToday.safeDelivered) {
        mutableStateOf(activeToday.safeDelivered.toString())
    }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var quickNoteTemplate by remember { mutableStateOf<Pair<String, String>?>(null) }

    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    LaunchedEffect(activeToday.safeCarried, activeToday.safeDelivered) {
        carriedText = activeToday.safeCarried.toString()
        deliveredText = activeToday.safeDelivered.toString()
    }

    fun commitPackageCounts() {
        keyboardController?.hide()
        focusManager.clearFocus()
        onUpdateTodayLog(HomeScreenLogic.buildUpdatedTodayLog(activeToday, carriedText, deliveredText))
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
        // Header > Home
        item {
            TrackifyTopBar(
                title = "Trackify",
                actions = {
                    TrackifyIconButton(
                        onClick = {
                            showUpdateDialog = true
                            onCheckUpdate()
                        },
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(
                            imageVector = TrackifyIcons.Bell,
                            contentDescription = stringResource(R.string.home_check_updates),
                            tint = scheme.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(scheme.surface)
                            .border(1.dp, scheme.outlineVariant, CircleShape)
                            .clickable(onClick = onOpenSettings),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = TrackifyIcons.Settings,
                            contentDescription = stringResource(R.string.settings_title),
                            tint = scheme.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                },
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = todayObj.format(DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", homeIdLocale))
                        .replaceFirstChar { it.titlecase(homeIdLocale) },
                    fontSize = 13.sp,
                    color = scheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TrackifyIconButton(
                        onClick = { onShiftDate(-1L) },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = TrackifyIcons.ChevronLeft,
                            contentDescription = "Prev",
                            tint = scheme.onSurface,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    TrackifyIconButton(
                        onClick = { onShiftDate(1L) },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = TrackifyIcons.ChevronRight,
                            contentDescription = "Next",
                            tint = scheme.onSurface,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        // Hero > Today card
        item {
            // Hero uses a custom gradient; its text is always white in both themes.
            val hero = scheme.copy(
                onSurface = TrackifyGradients.HeroInk,
                onSurfaceVariant = TrackifyGradients.HeroMute,
                surface = TrackifyGradients.HeroChipInk,
                surfaceVariant = TrackifyGradients.HeroTrack,
                outline = TrackifyGradients.HeroLine,
                outlineVariant = TrackifyGradients.HeroLine,
            )
            val heroFieldColors = trackifyFieldColors(
                borderColor = hero.outlineVariant,
                contentColor = hero.onSurface,
                secondaryColor = hero.onSurfaceVariant,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TrackifyGradients.hero(), RoundedCornerShape(20.dp))
                    .border(1.dp, TrackifyGradients.HeroLine, RoundedCornerShape(20.dp)),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.home_today_delivered),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = hero.onSurfaceVariant,
                            )
                            val yesterdayStr = todayObj.minusDays(1).toString()
                            val yesterdayLog = logsByDate[yesterdayStr]
                            val yesterdayRemaining = if (yesterdayLog != null &&
                                yesterdayLog.isWorkingDay
                            ) {
                                yesterdayLog.remainingPackages
                            } else {
                                0
                            }
                            if (yesterdayRemaining > 0) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(hero.surfaceVariant)
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = "Sisa kemarin: $yesterdayRemaining pkt",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = hero.onSurface,
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (activeToday.isWorkingDay) hero.onSurface else TrackifyColors.Transparent,
                                )
                                .then(
                                    if (!activeToday.isWorkingDay) {
                                        Modifier.border(1.dp, hero.outline, CircleShape)
                                    } else {
                                        Modifier
                                    },
                                )
                                .clickable {
                                    if (activeToday.isWorkingDay) {
                                        pendingPause = true
                                    } else {
                                        onUpdateTodayLog(activeToday.copy(isWorkingDay = true).sanitized())
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = stringResource(
                                    if (activeToday.isWorkingDay) R.string.home_clock_in else R.string.home_day_off,
                                ),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (activeToday.isWorkingDay) hero.surface else hero.onSurfaceVariant,
                            )
                        }
                    }

                    if (activeToday.isWorkingDay) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "${activeToday.safeDelivered}",
                                style = TabularFigures,
                                fontSize = 54.sp,
                                lineHeight = 56.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = (-1.8).sp,
                                color = hero.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.home_of_packages, activeToday.safeCarried),
                                fontSize = 13.sp,
                                color = hero.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(hero.surfaceVariant)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = dailyPaceText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = hero.onSurface,
                            )
                        }

                        if (dayOverDayText != null) {
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(hero.surfaceVariant)
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    text = dayOverDayText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = hero.onSurfaceVariant,
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(CircleShape)
                                .background(hero.surfaceVariant),
                        ) {
                            val frac = (sentPct / 100f).coerceIn(0f, 1f)
                            if (frac > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(frac)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(hero.outline, hero.onSurface),
                                            ),
                                        ),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.home_sent_pct, sentPct),
                                fontSize = 12.sp,
                                color = hero.onSurfaceVariant,
                            )
                            Text(
                                text = stringResource(R.string.home_remaining_packages, activeToday.remainingPackages),
                                fontSize = 12.sp,
                                color = hero.onSurfaceVariant,
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.home_day_off),
                            fontSize = 54.sp,
                            lineHeight = 56.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = (-1.8).sp,
                            color = hero.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.home_day_off_body),
                            fontSize = 13.sp,
                            color = hero.onSurfaceVariant,
                        )
                    }

                    HorizontalDivider(thickness = 1.dp, color = hero.outlineVariant)

                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = WageCalculator.netIncomeOf(activeToday, wageMode, flatDailyAmount).homeIdr(),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = hero.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(R.string.home_net_today),
                                fontSize = 12.sp,
                                color = hero.onSurfaceVariant,
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 12.dp),
                        ) {
                            Text(
                                text = "${activeToday.remainingPackages}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = hero.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.home_remaining),
                                fontSize = 12.sp,
                                color = hero.onSurfaceVariant,
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 12.dp),
                        ) {
                            Text(
                                text = "%.1f".format(homeIdLocale, avgCarriedPerDay),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = hero.onSurface,
                            )
                            Text(
                                text = "Rata-rata bawa",
                                fontSize = 12.sp,
                                color = hero.onSurfaceVariant,
                            )
                        }
                    }

                    if (activeToday.isWorkingDay) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = carriedText,
                                onValueChange = { value -> carriedText = value.filter { c -> c.isDigit() } },
                                label = { Text(stringResource(R.string.field_carried)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(onDone = { commitPackageCounts() }),
                                shape = RoundedCornerShape(12.dp),
                                colors = heroFieldColors,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = deliveredText,
                                onValueChange = { value -> deliveredText = value.filter { c -> c.isDigit() } },
                                label = { Text(stringResource(R.string.field_delivered)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(onDone = { commitPackageCounts() }),
                                shape = RoundedCornerShape(12.dp),
                                colors = heroFieldColors,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(11.dp))
                                .background(hero.onSurface)
                                .border(1.dp, hero.outlineVariant, RoundedCornerShape(11.dp))
                                .clickable {
                                    onUpdateTodayLog(activeToday.copy(isWorkingDay = true).sanitized())
                                }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.home_start_day),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = hero.surface,
                            )
                        }
                    }
                }
            }
        }

        // Section > Twice-a-month pay & monthly target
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
                        text = stringResource(R.string.home_summary),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onBackground,
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(scheme.surfaceVariant)
                            .border(1.dp, scheme.outlineVariant, CircleShape)
                            .clickable(onClick = onOpenRekap)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.action_open),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface,
                        )
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = scheme.surface,
                    border = BorderStroke(1.dp, scheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        val totG = (abs(gajian1) + abs(gajian2)).coerceAtLeast(1.0)
                        val w1 = (abs(gajian1) / totG).toFloat().coerceIn(0.25f, 0.75f)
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
                                    text = stringResource(R.string.home_period_1),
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
                                    text = stringResource(R.string.home_period_2),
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = gajian1.homeIdr(),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = stringResource(R.string.home_payday_15),
                                    fontSize = 12.sp,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = gajian2.homeIdr(),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = stringResource(R.string.home_payday_end),
                                    fontSize = 12.sp,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(R.string.home_target_period, periodLabel),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    TargetProgressRing(progress = (targetPct / 100f).coerceIn(0f, 1f))
                                    Text(
                                        text = "$targetPct%",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = scheme.onSurface,
                                    )
                                }
                            }
                            Text(
                                text = stringResource(
                                    R.string.home_target_meta,
                                    periodIncome.homeIdr(),
                                    periodTargetAmount.homeIdr(),
                                ) + if (wagePeriod == WagePeriod.MONTHLY) {
                                    stringResource(R.string.home_target_payday, paydayDate)
                                } else {
                                    ""
                                },
                                fontSize = 11.sp,
                                color = scheme.onSurfaceVariant,
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(CircleShape)
                                    .background(scheme.surfaceVariant),
                            ) {
                                val tFrac = (targetPct / 100f).coerceIn(0f, 1f)
                                if (tFrac > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(tFrac)
                                            .fillMaxHeight()
                                            .clip(CircleShape)
                                            .background(scheme.onSurface),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section > Pinned Notes
        if (pinnedNotes.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Catatan Disematkan",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onBackground,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenNotes),
                        shape = RoundedCornerShape(20.dp),
                        color = scheme.surface,
                        border = BorderStroke(1.dp, scheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            pinnedNotes.forEachIndexed { idx, note ->
                                if (idx > 0) HorizontalDivider(thickness = 0.5.dp, color = scheme.outlineVariant)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = note.title.ifBlank { "Catatan Penting" },
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = scheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (note.content.isNotBlank()) {
                                            Text(
                                                text = note.content,
                                                fontSize = 12.sp,
                                                color = scheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = TrackifyIcons.ChevronRight,
                                        contentDescription = null,
                                        tint = scheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section > Quick Earnings Estimator
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Simulasi Gaji Cepat",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onBackground,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = scheme.surface,
                    border = BorderStroke(1.dp, scheme.outlineVariant),
                ) {
                    var simCountText by remember { mutableStateOf("50") }
                    val simPkts = simCountText.toIntOrNull() ?: 0
                    val simIncome = (simPkts * activeToday.ratePerPackage.coerceAtLeast(0.0)) + activeToday.bonus
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = simCountText,
                                onValueChange = { simCountText = it.filter { c -> c.isDigit() } },
                                label = { Text("Jumlah Paket") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(onDone = {
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                }),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = simIncome.homeIdr(),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "Estimasi Gaji",
                                    fontSize = 11.sp,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section > Quick Notes
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Catatan Cepat",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onBackground,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = scheme.surface,
                    border = BorderStroke(1.dp, scheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(scheme.surfaceVariant)
                                .border(1.dp, scheme.outlineVariant, RoundedCornerShape(12.dp))
                                .clickable {
                                    quickNoteTemplate =
                                        "Kendala Kirim" to "Alamat tidak ditemukan / penerima tidak ada di tempat."
                                }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Kendala Kirim",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(scheme.surfaceVariant)
                                .border(1.dp, scheme.outlineVariant, RoundedCornerShape(12.dp))
                                .clickable {
                                    quickNoteTemplate = "Titipan Paket" to "Titip di satpam / tetangga sebelah."
                                }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Titipan Paket",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        // Section > Next goal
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
                        text = stringResource(R.string.home_locations),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onBackground,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(scheme.surfaceVariant)
                                .border(1.dp, scheme.outlineVariant, CircleShape)
                                .clickable(onClick = onOpenNotes)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.home_notes),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(scheme.surfaceVariant)
                                .border(1.dp, scheme.outlineVariant, CircleShape)
                                .clickable(onClick = onOpenLocations)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.action_open),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface,
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = scheme.surface,
                    border = BorderStroke(1.dp, scheme.outlineVariant),
                ) {
                    if (nextLoc != null) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(scheme.surfaceVariant),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.home_location_badge),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.onSurface,
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = nextLoc.customerName.ifBlank { stringResource(R.string.home_customer) },
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = nextLoc.landmarkNote.ifBlank { "${nextLoc.latitude}, ${nextLoc.longitude}" },
                                    fontSize = 13.sp,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(scheme.onSurface)
                                        .border(1.dp, scheme.outlineVariant, RoundedCornerShape(12.dp))
                                        .clickable {
                                            val query = "${nextLoc.latitude},${nextLoc.longitude}"
                                            val intent = Intent(
                                                Intent.ACTION_VIEW,
                                                Uri.parse(
                                                    "https://www.google.com/maps/dir/?api=1&destination=${Uri.encode(
                                                        query,
                                                    )}&travelmode=two-wheeler",
                                                ),
                                            )
                                            context.startActivity(intent)
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = stringResource(R.string.action_navigate),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = scheme.surface,
                                    )
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.home_no_locations),
                                fontSize = 13.sp,
                                color = scheme.onSurfaceVariant,
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(scheme.surfaceVariant)
                                    .border(1.dp, scheme.outlineVariant, RoundedCornerShape(12.dp))
                                    .clickable(onClick = onOpenLocations)
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.action_save),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section > Last 7 days
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.home_chart),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onBackground,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = scheme.surface,
                    border = BorderStroke(1.dp, scheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(84.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            last7Days.forEachIndexed { index, (dStr, _, sentVal) ->
                                val isToday = dStr == activeToday.date
                                val frac = if (sentVal > 0) {
                                    (sentVal.toFloat() / max7).coerceIn(0.08f, 1f)
                                } else {
                                    0.03f
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clickable { selectedBarIndex = index },
                                    contentAlignment = Alignment.BottomCenter,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight(frac)
                                            .clip(
                                                RoundedCornerShape(
                                                    topStart = 7.dp,
                                                    topEnd = 7.dp,
                                                    bottomStart = 3.dp,
                                                    bottomEnd = 3.dp,
                                                ),
                                            )
                                            .background(
                                                when {
                                                    selectedBarIndex == index -> scheme.primary
                                                    isToday -> scheme.onSurface
                                                    else -> scheme.onSurfaceVariant
                                                },
                                            ),
                                    )
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth()) {
                            last7Days.forEachIndexed { index, (_, lbl, _) ->
                                val isSelected = selectedBarIndex == index
                                Text(
                                    text = lbl,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isSelected) scheme.onSurface else scheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        Text(
                            text = stringResource(
                                R.string.home_chart_selected,
                                selectedBar.second,
                                selectedBar.first.takeLast(5),
                                selectedBar.third,
                            ),
                            fontSize = 12.sp,
                            color = scheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }

    if (pendingPause) {
        TrackifyDialog(
            onDismissRequest = { pendingPause = false },
            title = { Text(stringResource(R.string.home_pause_title)) },
            text = { Text(stringResource(R.string.home_pause_body)) },
            confirmButton = {
                TrackifyTextButton(
                    onClick = {
                        pendingPause = false
                        onUpdateTodayLog(
                            activeToday.copy(
                                isWorkingDay = false,
                                packagesCarried = 0,
                                packagesDelivered = 0,
                                expense = 0.0,
                            ).sanitized(),
                        )
                    },
                ) { Text(stringResource(R.string.action_yes_day_off)) }
            },
            dismissButton = {
                TrackifyTextButton(onClick = { pendingPause = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showUpdateDialog) {
        val release = latestRelease
        val downloadUrl = release?.downloadUrl
        val hasNewer = release?.isNewerThan(appVersion) == true
        TrackifyDialog(
            onDismissRequest = { showUpdateDialog = false },
            title = {
                Text(
                    if (hasNewer) stringResource(R.string.update_dialog_title) else stringResource(R.string.home_update_title),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        stringResource(R.string.home_installed_version, appVersion),
                        fontSize = 13.sp,
                        color = scheme.onSurfaceVariant,
                    )
                    when {
                        checkingRelease -> Text(stringResource(R.string.home_checking), fontSize = 13.sp)

                        release == null -> Text(stringResource(R.string.home_check_failed), fontSize = 13.sp)

                        else -> {
                            Text(
                                if (hasNewer) {
                                    stringResource(R.string.home_latest_release, release.name, release.tag)
                                } else {
                                    stringResource(R.string.home_up_to_date, release.tag)
                                },
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface,
                            )
                            if (hasNewer && release.body.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = scheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            stringResource(R.string.update_changelog_header, release.tag),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = scheme.onSurface,
                                        )
                                        Text(
                                            release.body,
                                            fontSize = 12.sp,
                                            color = scheme.onSurfaceVariant,
                                            lineHeight = 16.sp,
                                        )
                                    }
                                }
                            }
                            if (hasNewer) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = scheme.secondaryContainer.copy(alpha = 0.4f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        stringResource(R.string.guide_play_protect_tip),
                                        fontSize = 11.sp,
                                        color = scheme.onSecondaryContainer,
                                        modifier = Modifier.padding(8.dp),
                                        lineHeight = 15.sp,
                                    )
                                }
                            }
                            TrackifyTextButton(onClick = { openExternalUrl(context, release.url) }) {
                                Text(stringResource(R.string.action_open_github))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (hasNewer) {
                    TrackifyButton(onClick = {
                        showUpdateDialog = false
                        ApkInstaller.downloadAndInstall(context, downloadUrl, release?.url ?: "")
                    }) {
                        Text(stringResource(R.string.update_download_btn))
                    }
                } else {
                    TrackifyTextButton(onClick = { showUpdateDialog = false }) {
                        Text(stringResource(R.string.action_close))
                    }
                }
            },
            dismissButton = if (hasNewer) {
                {
                    TrackifyTextButton(onClick = { showUpdateDialog = false }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }
            } else {
                null
            },
        )
    }

    val activeQuickNote = quickNoteTemplate
    if (activeQuickNote != null) {
        var noteTitle by remember(activeQuickNote) { mutableStateOf(activeQuickNote.first) }
        var noteContent by remember(activeQuickNote) { mutableStateOf(activeQuickNote.second) }
        TrackifyDialog(
            onDismissRequest = { quickNoteTemplate = null },
            title = { Text("Catatan Cepat") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = noteTitle,
                        onValueChange = { noteTitle = it },
                        label = { Text("Judul") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = trackifyFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = noteContent,
                        onValueChange = { noteContent = it },
                        label = { Text("Isi Catatan") },
                        shape = RoundedCornerShape(12.dp),
                        colors = trackifyFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TrackifyTextButton(
                    onClick = {
                        if (noteTitle.isNotBlank()) {
                            onQuickNote(noteTitle.trim(), noteContent.trim())
                            android.widget.Toast.makeText(
                                context,
                                "Catatan tersimpan",
                                android.widget.Toast.LENGTH_SHORT,
                            ).show()
                        }
                        quickNoteTemplate = null
                    },
                ) { Text("Simpan") }
            },
            dismissButton = {
                TrackifyTextButton(onClick = { quickNoteTemplate = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun TargetProgressRing(
    progress: Float,
    modifier: Modifier = Modifier.size(38.dp),
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    progressColor: Color = MaterialTheme.colorScheme.onSurface,
    strokeWidth: Dp = 4.dp,
) {
    val density = LocalDensity.current
    val strokeWidthPx = with(density) { strokeWidth.toPx() }
    Canvas(modifier = modifier) {
        val sweepAngle = (progress.coerceIn(0f, 1f)) * 360f
        drawArc(
            color = trackColor,
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round),
        )
        if (sweepAngle > 0f) {
            drawArc(
                color = progressColor,
                startAngle = -90f,
                sweepAngle = sweepAngle,
                useCenter = false,
                style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round),
            )
        }
    }
}
