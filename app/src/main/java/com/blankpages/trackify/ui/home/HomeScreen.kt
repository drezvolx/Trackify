package com.blankpages.trackify.ui.home
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import com.blankpages.trackify.ui.theme.BackdropBlur
import com.blankpages.trackify.ui.theme.BlurFade
import com.blankpages.trackify.ui.theme.GlassState
import com.blankpages.trackify.ui.theme.LocalGlassState
import com.blankpages.trackify.ui.theme.LocalPinnedBottomPadding
import com.blankpages.trackify.ui.theme.TabularFigures
import com.blankpages.trackify.ui.theme.TrackifyButton
import com.blankpages.trackify.ui.theme.TrackifyColors
import com.blankpages.trackify.ui.theme.TrackifyDialog
import com.blankpages.trackify.ui.theme.TrackifyGradients
import com.blankpages.trackify.ui.theme.TrackifyIconButton
import com.blankpages.trackify.ui.theme.TrackifyIcons
import com.blankpages.trackify.ui.theme.TrackifyTextButton
import com.blankpages.trackify.ui.theme.glassRoot
import com.blankpages.trackify.ui.theme.trackifyFieldColors
import com.blankpages.trackify.ui.update.UpdateScreen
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
        } else if (avgDeliveredPerDay <= 0.0) {
            "Belum ada rata-rata"
        } else if (activeToday.safeDelivered >= avgDeliveredPerDay) {
            "Di atas target harian"
        } else {
            "Mengejar target harian"
        }
    }

    val pinnedNotes = remember(notes) { notes.filter { it.isPinned && !it.isResolved } }
    val yesterdayStr = todayObj.minusDays(1).toString()
    val yesterdayLog = logsByDate[yesterdayStr]
    val yesterdayRemaining = if (yesterdayLog != null &&
        yesterdayLog.isWorkingDay
    ) {
        yesterdayLog.remainingPackages
    } else {
        0
    }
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

    val p1Net =
        remember(monthlyLogs, wageMode, flatDailyAmount) {
            HomeScreenLogic.p1Net(monthlyLogs, wageMode, flatDailyAmount)
        }
    val p2Net =
        remember(monthlyLogs, wageMode, flatDailyAmount) {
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
    val listState = rememberLazyListState()
    val scrolled by remember(listState) {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8 }
    }
    val glassState = remember { GlassState() }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    LaunchedEffect(activeToday.safeCarried, activeToday.safeDelivered) {
        carriedText = activeToday.safeCarried.toString()
        deliveredText = activeToday.safeDelivered.toString()
    }

    fun commitPackageCounts() {
        keyboardController?.hide()
        focusManager.clearFocus()
        onUpdateTodayLog(HomeScreenLogic.buildUpdatedTodayLog(activeToday, carriedText, deliveredText))
    }

    Box(modifier = Modifier.fillMaxSize().background(TrackifyGradients.background())) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .glassRoot(glassState)
                .then(
                    if (pendingPause || showUpdateDialog ||
                        quickNoteTemplate != null
                    ) {
                        Modifier.blur(10.dp)
                    } else {
                        Modifier
                    },
                ),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = statusTop + 64.dp,
                bottom = LocalPinnedBottomPadding.current.calculateBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Date + day navigation (centered)
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = todayObj.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", homeIdLocale))
                            .replaceFirstChar { it.titlecase(homeIdLocale) },
                        fontSize = 13.sp,
                        color = scheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            Box(
                                modifier = Modifier.size(
                                    36.dp,
                                ).clip(
                                    CircleShape,
                                ).background(
                                    scheme.surface,
                                ).border(1.dp, scheme.outlineVariant, CircleShape).clickable {
                                    onShiftDate(-1L)
                                },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    TrackifyIcons.ChevronLeft,
                                    contentDescription = stringResource(R.string.home_prev_day),
                                    tint = scheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            val realToday = LocalDate.now()
                            val dayDiff = todayObj.toEpochDay() - realToday.toEpochDay()
                            val dayLabel = if (dayDiff == 0L) {
                                stringResource(R.string.home_today)
                            } else {
                                todayObj.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", homeIdLocale))
                                    .replaceFirstChar { it.titlecase(homeIdLocale) }
                            }
                            Text(
                                text = dayLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier.basicMarquee(),
                            )
                        }
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                            Box(
                                modifier = Modifier.size(
                                    36.dp,
                                ).clip(
                                    CircleShape,
                                ).background(
                                    scheme.surface,
                                ).border(1.dp, scheme.outlineVariant, CircleShape).clickable {
                                    onShiftDate(1L)
                                },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    TrackifyIcons.ChevronRight,
                                    contentDescription = stringResource(R.string.home_next_day),
                                    tint = scheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Hero utama (dashboard + input paket)
            item {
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
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.home_workday),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = hero.onSurfaceVariant,
                                letterSpacing = 0.4.sp,
                            )
                            Text(
                                text = stringResource(
                                    if (activeToday.isWorkingDay) {
                                        R.string.home_status_working
                                    } else {
                                        R.string.home_status_day_off
                                    },
                                ),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = hero.onSurfaceVariant,
                            )
                        }

                        if (activeToday.isWorkingDay) {
                            if (yesterdayRemaining > 0) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(hero.surfaceVariant)
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = "Sisa kemarin: $yesterdayRemaining pkt",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = hero.onSurface,
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.home_packages_delivered),
                                    fontSize = 13.sp,
                                    color = hero.onSurfaceVariant,
                                )
                                Text(text = "Rata-rata bawa", fontSize = 11.sp, color = hero.onSurfaceVariant)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = "${activeToday.safeDelivered}",
                                        style = TabularFigures,
                                        fontSize = 52.sp,
                                        lineHeight = 54.sp,
                                        fontWeight = FontWeight.Medium,
                                        letterSpacing = (-1.6).sp,
                                        color = hero.onSurface,
                                    )
                                    Text(
                                        text = stringResource(R.string.home_of_packages, activeToday.safeCarried),
                                        fontSize = 13.sp,
                                        color = hero.onSurfaceVariant,
                                        modifier = Modifier.padding(bottom = 8.dp),
                                    )
                                }
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = String.format(java.util.Locale.getDefault(), "%.0f", avgCarriedPerDay),
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = hero.onSurface,
                                    )
                                    val avgVal = avgCarriedPerDay.toFloat().coerceAtLeast(0f)
                                    val todayVal = activeToday.safeCarried.toFloat().coerceAtLeast(0f)
                                    val maxVal = maxOf(avgVal, todayVal, 1f)
                                    Row(
                                        modifier = Modifier.height(40.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.Bottom,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(14.dp)
                                                .fillMaxHeight((avgVal / maxVal).coerceIn(0.08f, 1f))
                                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                                .background(hero.onSurfaceVariant.copy(alpha = 0.55f)),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .width(14.dp)
                                                .fillMaxHeight((todayVal / maxVal).coerceIn(0.08f, 1f))
                                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                                .background(hero.onSurface),
                                        )
                                    }
                                }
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

                            Box(
                                modifier = Modifier.fillMaxWidth().height(
                                    10.dp,
                                ).clip(CircleShape).background(hero.surfaceVariant),
                            ) {
                                val frac = (sentPct / 100f).coerceIn(0f, 1f)
                                if (frac > 0f) {
                                    Box(
                                        modifier = Modifier.fillMaxWidth(frac).fillMaxHeight().clip(CircleShape)
                                            .background(Brush.horizontalGradient(listOf(hero.outline, hero.onSurface))),
                                    )
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    text = stringResource(R.string.home_sent_pct, sentPct),
                                    fontSize = 12.sp,
                                    color = hero.onSurfaceVariant,
                                )
                                Text(
                                    text = stringResource(
                                        R.string.home_remaining_packages,
                                        activeToday.remainingPackages,
                                    ),
                                    fontSize = 12.sp,
                                    color = hero.onSurfaceVariant,
                                )
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.home_day_off),
                                fontSize = 52.sp,
                                lineHeight = 54.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = (-1.6).sp,
                                color = hero.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.home_day_off_body),
                                fontSize = 13.sp,
                                color = hero.onSurfaceVariant,
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(hero.surfaceVariant)
                                .border(1.dp, hero.outlineVariant, RoundedCornerShape(10.dp))
                                .clickable {
                                    if (activeToday.isWorkingDay) {
                                        pendingPause = true
                                    } else {
                                        onUpdateTodayLog(activeToday.copy(isWorkingDay = true).sanitized())
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.home_change_work_status),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = hero.onSurface,
                            )
                        }

                        HorizontalDivider(thickness = 1.dp, color = hero.outlineVariant)

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(text = "Pendapatan hari ini", fontSize = 11.sp, color = hero.onSurfaceVariant)
                                Text(
                                    text = todayNet.homeIdr(),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = hero.onSurface,
                                    maxLines = 1,
                                    modifier = Modifier.basicMarquee(),
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(text = "Insight", fontSize = 11.sp, color = hero.onSurfaceVariant)
                                Text(
                                    text = dayOverDayText ?: dailyPaceText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = hero.onSurface,
                                    maxLines = 1,
                                    modifier = Modifier.basicMarquee(),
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
                                    .clickable { onUpdateTodayLog(activeToday.copy(isWorkingDay = true).sanitized()) }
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

            // Sub-hero (kartu kecil angka hasil)
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MiniStatCard(
                        label = "Paket terkirim",
                        value = activeToday.safeDelivered.toString(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            TrackifyIcons.PackageBox,
                            contentDescription = null,
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    MiniStatCard(
                        label = "Sisa paket",
                        value = activeToday.remainingPackages.toString(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            TrackifyIcons.PackageBox,
                            contentDescription = null,
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    MiniStatCard(
                        label = "Progress hari ini",
                        value = "$sentPct%",
                        modifier = Modifier.weight(1f),
                    ) {
                        TargetProgressRing(
                            progress = (sentPct / 100f).coerceIn(0f, 1f),
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 3.dp,
                        )
                    }
                }
            }

            // Section > Periode gaji & target
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.home_pay_period),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface,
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

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(18.dp),
                            color = scheme.surface,
                            border = BorderStroke(1.dp, scheme.outlineVariant),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.home_period_1),
                                    fontSize = 12.sp,
                                    color = scheme.onSurfaceVariant,
                                )
                                Text(
                                    text = gajian1.homeIdr(),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    modifier = Modifier.basicMarquee(),
                                )
                                Text(
                                    text = stringResource(R.string.home_payday_15),
                                    fontSize = 11.sp,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(18.dp),
                            color = scheme.surface,
                            border = BorderStroke(1.dp, scheme.outlineVariant),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.home_period_2),
                                    fontSize = 12.sp,
                                    color = scheme.onSurfaceVariant,
                                )
                                Text(
                                    text = gajian2.homeIdr(),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    modifier = Modifier.basicMarquee(),
                                )
                                Text(
                                    text = stringResource(R.string.home_payday_end),
                                    fontSize = 11.sp,
                                    color = scheme.onSurfaceVariant,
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
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = periodLabel.replaceFirstChar {
                                        it.titlecase(homeIdLocale)
                                    },
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface,
                                )
                                Text(
                                    text = "${periodIncome.homeIdr()} / ${periodTargetAmount.homeIdr()}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = scheme.onSurfaceVariant,
                                    textAlign = TextAlign.End,
                                )
                            }
                            Box(
                                modifier = Modifier.fillMaxWidth().height(
                                    8.dp,
                                ).clip(CircleShape).background(scheme.surfaceVariant),
                            ) {
                                val tFrac = (targetPct / 100f).coerceIn(0f, 1f)
                                if (tFrac > 0f) {
                                    Box(
                                        modifier = Modifier.fillMaxWidth(
                                            tFrac,
                                        ).fillMaxHeight().clip(CircleShape).background(scheme.onSurface),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quick access + quick actions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Akses cepat",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickAccessCard(
                            modifier = Modifier.weight(1f),
                            icon = {
                                Icon(
                                    TrackifyIcons.MapPin,
                                    contentDescription = null,
                                    tint = scheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            title = "Lokasi",
                            subtitle = "${savedLocations.size} tersimpan",
                            onClick = onOpenLocations,
                        )
                        QuickAccessCard(
                            modifier = Modifier.weight(1f),
                            icon = {
                                Icon(
                                    TrackifyIcons.PageText,
                                    contentDescription = null,
                                    tint = scheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            title = "Catatan",
                            subtitle = if (pinnedNotes.isNotEmpty()) {
                                "${pinnedNotes.size} disematkan"
                            } else {
                                "${notes.size} catatan"
                            },
                            onClick = onOpenNotes,
                        )
                        QuickAccessCard(
                            modifier = Modifier.weight(1f),
                            icon = {
                                Icon(
                                    TrackifyIcons.ChartBar,
                                    contentDescription = null,
                                    tint = scheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            title = "Rekap",
                            subtitle = "$targetPct% target",
                            onClick = onOpenRekap,
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier.weight(
                                1f,
                            ).clip(RoundedCornerShape(10.dp)).background(scheme.surfaceVariant).clickable {
                                quickNoteTemplate =
                                    "Kendala Kirim" to "Alamat tidak ditemukan / penerima tidak ada di tempat."
                            }.padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "Kendala Kirim",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = scheme.onSurface,
                            )
                        }
                        Box(
                            modifier = Modifier.weight(
                                1f,
                            ).clip(RoundedCornerShape(10.dp)).background(scheme.surfaceVariant).clickable {
                                quickNoteTemplate =
                                    "Titipan Paket" to "Titip di satpam / tetangga sebelah."
                            }.padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "Titipan Paket",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = scheme.onSurface,
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = scheme.surface,
                        border = BorderStroke(1.dp, scheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Simulasi pendapatan",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = scheme.onSurface,
                            )
                            var simCountText by remember { mutableStateOf("50") }
                            val simCount = simCountText.toIntOrNull() ?: 0
                            val simIncome =
                                (simCount * activeToday.ratePerPackage.coerceAtLeast(0.0)) + activeToday.bonus
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedTextField(
                                    value = simCountText,
                                    onValueChange = { simCountText = it.filter { c -> c.isDigit() } },
                                    label = { Text("Jumlah paket") },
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
                                    modifier = Modifier.weight(0.9f),
                                )
                                Text(text = "→", fontSize = 16.sp, color = scheme.onSurfaceVariant)
                                Column(
                                    modifier = Modifier.weight(1.1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = simIncome.homeIdr(),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = scheme.onSurface,
                                        maxLines = 1,
                                        modifier = Modifier.basicMarquee(),
                                    )
                                    Text(text = "Estimasi", fontSize = 11.sp, color = scheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            // 7 hari terakhir (chart + ringkasan tren/riwayat)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.home_this_week),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface,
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
                                text = stringResource(R.string.home_view_chart),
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
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${selectedBar.third} paket",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface,
                                )
                                Text(
                                    text = "${selectedBar.second}, ${selectedBar.first.takeLast(5)}",
                                    fontSize = 12.sp,
                                    color = scheme.onSurfaceVariant,
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth().height(120.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                last7Days.forEachIndexed { index, (dStr, _, sentVal) ->
                                    val isToday = dStr == activeToday.date
                                    val isSelected = selectedBarIndex == index
                                    val frac = if (sentVal >
                                        0
                                    ) {
                                        (sentVal.toFloat() / max7).coerceIn(0.10f, 1f)
                                    } else {
                                        0.05f
                                    }
                                    Box(
                                        modifier = Modifier.weight(1f).fillMaxHeight().clickable {
                                            selectedBarIndex =
                                                index
                                        },
                                        contentAlignment = Alignment.BottomCenter,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.72f)
                                                .fillMaxHeight(frac)
                                                .clip(
                                                    RoundedCornerShape(
                                                        topStart = 8.dp,
                                                        topEnd = 8.dp,
                                                        bottomStart = 4.dp,
                                                        bottomEnd = 4.dp,
                                                    ),
                                                )
                                                .background(
                                                    when {
                                                        isSelected -> scheme.onSurface
                                                        isToday -> scheme.onSurface.copy(alpha = 0.45f)
                                                        else -> scheme.onSurface.copy(alpha = 0.14f)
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
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isSelected) scheme.onSurface else scheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }

                            HorizontalDivider(thickness = 0.5.dp, color = scheme.outlineVariant)
                            val total7 = last7Days.sumOf { it.third }
                            val workDays7 = (-6L..0L).count { offset ->
                                val l = logsByDate[todayObj.plusDays(offset).toString()]
                                l != null && l.isWorkingDay
                            }
                            val avg7 = if (workDays7 > 0) total7.toFloat() / workDays7 else 0f
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                SmallMeta(label = "Total 7 hari", value = "$total7 pkt", modifier = Modifier.weight(1f))
                                SmallMeta(
                                    label = "Rata-rata",
                                    value = String.format(Locale.getDefault(), "%.1f", avg7),
                                    modifier = Modifier.weight(1f),
                                )
                                SmallMeta(label = "Target", value = "$targetPct%", modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            // Nearest location (compact)
            if (nextLoc != null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Lokasi terdekat",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = scheme.surface,
                            border = BorderStroke(1.dp, scheme.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = nextLoc.customerName.ifBlank {
                                            stringResource(R.string.home_customer)
                                        },
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = scheme.onSurface,
                                        maxLines = 1,
                                        modifier = Modifier.basicMarquee(),
                                    )
                                    Text(
                                        text = nextLoc.landmarkNote.ifBlank {
                                            "${nextLoc.latitude}, ${nextLoc.longitude}"
                                        },
                                        fontSize = 12.sp,
                                        color = scheme.onSurfaceVariant,
                                        maxLines = 1,
                                        modifier = Modifier.basicMarquee(),
                                    )
                                }
                                Box(
                                    modifier = Modifier.clip(
                                        RoundedCornerShape(10.dp),
                                    ).background(scheme.onSurface).clickable {
                                        val query = "${nextLoc.latitude},${nextLoc.longitude}"
                                        val intent =
                                            Intent(
                                                Intent.ACTION_VIEW,
                                                Uri.parse(
                                                    "https://www.google.com/maps/dir/?api=1&destination=${Uri.encode(
                                                        query,
                                                    )}&travelmode=two-wheeler",
                                                ),
                                            )
                                        context.startActivity(intent)
                                    }.padding(horizontal = 14.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.action_navigate),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = scheme.surface,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Pinned notes
            if (pinnedNotes.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Catatan disematkan",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenNotes),
                            shape = RoundedCornerShape(20.dp),
                            color = scheme.surface,
                            border = BorderStroke(1.dp, scheme.outlineVariant),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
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
                                                text = note.title.ifBlank {
                                                    "Catatan Penting"
                                                },
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = scheme.onSurface,
                                                maxLines = 1,
                                                modifier = Modifier.basicMarquee(),
                                            )
                                            if (note.content.isNotBlank()) {
                                                Text(
                                                    text = note.content,
                                                    fontSize = 12.sp,
                                                    color = scheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    modifier = Modifier.basicMarquee(),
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
        }

        // Sticky header
        Box(modifier = Modifier.fillMaxWidth()) {
            BackdropBlur(
                modifier = Modifier.fillMaxWidth().height(statusTop + 150.dp),
                state = glassState,
                blurRadius = 24f,
                fade = BlurFade.TOP_DOWN,
            )
            Column(modifier = Modifier.fillMaxWidth().padding(top = statusTop + 8.dp, bottom = 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(40.dp).padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Trackify",
                        fontSize = 34.sp,
                        lineHeight = 40.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface.copy(alpha = if (scrolled) 0f else 1f),
                        modifier = Modifier.weight(1f),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val hasUpdate = latestRelease?.isNewerThan(appVersion) == true
                        if (hasUpdate) {
                            val bellRotation by androidx.compose.animation.core.rememberInfiniteTransition(
                                label = "bell",
                            ).animateFloat(
                                initialValue = -10f,
                                targetValue = 10f,
                                animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                                    animation = androidx.compose.animation.core.keyframes {
                                        durationMillis = 900
                                        -10f at 0
                                        10f at 100
                                        -8f at 200
                                        8f at 300
                                        -4f at 400
                                        4f at 500
                                        0f at 600
                                        0f at 900
                                    },
                                    repeatMode = androidx.compose.animation.core.RepeatMode.Restart,
                                ),
                                label = "bellRot",
                            )
                            TrackifyIconButton(onClick = {
                                showUpdateDialog = true
                                onCheckUpdate()
                            }, modifier = Modifier.size(38.dp)) {
                                Icon(
                                    imageVector = TrackifyIcons.Bell,
                                    contentDescription = stringResource(R.string.home_check_updates),
                                    tint = scheme.onSurface,
                                    modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = bellRotation },
                                )
                            }
                        }
                        Box(
                            modifier = Modifier.size(
                                38.dp,
                            ).clip(
                                CircleShape,
                            ).background(
                                scheme.surface,
                            ).border(1.dp, scheme.outlineVariant, CircleShape).clickable(onClick = onOpenSettings),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = TrackifyIcons.Settings,
                                contentDescription = stringResource(R.string.settings_title),
                                tint = scheme.onSurface,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        // Bottom blur (above pinned nav bar)
        BackdropBlur(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(180.dp),
            state = glassState,
            blurRadius = 24f,
            tint = TrackifyColors.Transparent,
            fade = BlurFade.BOTTOM_UP,
        )
    }

    // Dialogs (logic unchanged)
    if (pendingPause) {
        TrackifyDialog(
            onDismissRequest = { pendingPause = false },
            title = { Text(stringResource(R.string.home_pause_title)) },
            text = { Text(stringResource(R.string.home_pause_body)) },
            confirmButton = {
                TrackifyTextButton(onClick = {
                    pendingPause = false
                    onUpdateTodayLog(
                        activeToday.copy(
                            isWorkingDay = false,
                            packagesCarried = 0,
                            packagesDelivered = 0,
                            expense = 0.0,
                        ).sanitized(),
                    )
                }) { Text(stringResource(R.string.action_yes_day_off)) }
            },
            dismissButton = {
                TrackifyTextButton(onClick = { pendingPause = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    if (showUpdateDialog) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showUpdateDialog = false },
            properties = androidx.compose.ui.window.DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = scheme.background) {
                UpdateScreen(
                    appVersion = appVersion,
                    latestRelease = latestRelease,
                    checkingRelease = checkingRelease,
                    onCheckUpdate = onCheckUpdate,
                    onBack = { showUpdateDialog = false },
                )
            }
        }
    }

    val activeQuickNote = quickNoteTemplate
    if (activeQuickNote != null) {
        var noteTitle by remember(activeQuickNote) { mutableStateOf(activeQuickNote.first) }
        var noteContent by remember(activeQuickNote) { mutableStateOf(activeQuickNote.second) }
        TrackifyDialog(
            onDismissRequest = { quickNoteTemplate = null },
            title = { Text("Catatan cepat") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = noteTitle,
                        onValueChange = {
                            noteTitle = it
                        },
                        label = {
                            Text("Judul")
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(
                            12.dp,
                        ),
                        colors = trackifyFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = noteContent,
                        onValueChange = {
                            noteContent = it
                        },
                        label = {
                            Text("Isi catatan")
                        },
                        shape = RoundedCornerShape(
                            12.dp,
                        ),
                        colors = trackifyFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TrackifyTextButton(onClick = {
                    if (noteTitle.isNotBlank()) {
                        onQuickNote(noteTitle.trim(), noteContent.trim())
                        android.widget.Toast.makeText(
                            context,
                            "Catatan tersimpan",
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    }
                    quickNoteTemplate = null
                }) { Text("Simpan") }
            },
            dismissButton = {
                TrackifyTextButton(onClick = {
                    quickNoteTemplate = null
                }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun MiniStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = scheme.surface,
        border = BorderStroke(1.dp, scheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(12.dp).height(72.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    fontSize = 11.sp,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.weight(1f).basicMarquee(),
                )
                Box(modifier = Modifier.padding(start = 6.dp)) { trailing() }
            }
            Text(
                text = value,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface,
                maxLines = 1,
                modifier = Modifier.basicMarquee(),
            )
        }
    }
}

@Composable
private fun QuickAccessCard(
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = scheme.surface,
        border = BorderStroke(1.dp, scheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(12.dp).height(84.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Box(
                modifier = Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(scheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) { icon() }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(),
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(),
                )
            }
        }
    }
}

@Composable
private fun QuickActionCard(modifier: Modifier = Modifier, title: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = scheme.surface,
        border = BorderStroke(1.dp, scheme.outlineVariant),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface,
                maxLines = 1,
                modifier = Modifier.basicMarquee(),
            )
        }
    }
}

@Composable
private fun SmallMeta(label: String, value: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
        Text(text = label, fontSize = 11.sp, color = scheme.onSurfaceVariant)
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
