package com.blankpages.trackify.ui.settings

import android.Manifest
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.blankpages.trackify.R
import com.blankpages.trackify.data.notification.DailyReminderScheduler
import com.blankpages.trackify.domain.BackupPayload
import com.blankpages.trackify.domain.EngineResult
import com.blankpages.trackify.domain.ReminderTime
import com.blankpages.trackify.domain.WageCalculator
import com.blankpages.trackify.domain.WageMode
import com.blankpages.trackify.domain.WagePeriod
import com.blankpages.trackify.ui.DataTaskResult
import com.blankpages.trackify.ui.guide.AppGuideDialog
import com.blankpages.trackify.ui.locations.LocationPhotoStore
import com.blankpages.trackify.ui.message
import com.blankpages.trackify.ui.theme.BackdropBlur
import com.blankpages.trackify.ui.theme.BlurFade
import com.blankpages.trackify.ui.theme.GlassState
import com.blankpages.trackify.ui.theme.LocalGlassState
import com.blankpages.trackify.ui.theme.LocalPinnedBottomPadding
import com.blankpages.trackify.ui.theme.TrackifyButton
import com.blankpages.trackify.ui.theme.TrackifyCard
import com.blankpages.trackify.ui.theme.TrackifyChevron
import com.blankpages.trackify.ui.theme.TrackifyColors
import com.blankpages.trackify.ui.theme.TrackifyDialog
import com.blankpages.trackify.ui.theme.TrackifyDivider
import com.blankpages.trackify.ui.theme.TrackifyGradients
import com.blankpages.trackify.ui.theme.TrackifyIconButton
import com.blankpages.trackify.ui.theme.TrackifyIcons
import com.blankpages.trackify.ui.theme.TrackifyRow
import com.blankpages.trackify.ui.theme.TrackifySection
import com.blankpages.trackify.ui.theme.TrackifySegmentedControl
import com.blankpages.trackify.ui.theme.TrackifySpacing
import com.blankpages.trackify.ui.theme.TrackifyTextButton
import com.blankpages.trackify.ui.theme.TrackifyTopBar
import com.blankpages.trackify.ui.theme.glassRoot
import com.blankpages.trackify.ui.theme.trackifyFieldColors
import com.blankpages.trackify.ui.wagePeriodLabel
import com.blankpages.trackify.update.openExternalUrl
import java.text.NumberFormat
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val setIdLocale = Locale.forLanguageTag("id-ID")
private val settingsMonthFmt = DateTimeFormatter.ofPattern("MMMM yyyy", setIdLocale)
private fun Double.setIdr(): String {
    val nf = NumberFormat.getCurrencyInstance(setIdLocale)
    nf.maximumFractionDigits = 0
    nf.minimumFractionDigits = 0
    return nf.format(this).replace("Rp", "Rp").replace("\u00a0", "")
}

private const val SETTINGS_OVERVIEW = "overview"
private const val SETTINGS_PAY = "pay"
private const val SETTINGS_REMINDERS = "reminders"
private const val SETTINGS_PROFILE = "profile"
private const val SETTINGS_DATA = "data"
private const val SETTINGS_HELP = "help"
private const val SETTINGS_SUPPORT = "support"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    defaultRate: Double,
    defaultBonus: Double = 0.0,
    targetAmount: Double = 3_600_000.0,
    monthlyIncome: Double = 0.0,
    period1Amount: Double = 0.0,
    period2Amount: Double = 0.0,
    dailyReminderEnabled: Boolean = true,
    updateNotificationsEnabled: Boolean = true,
    autoBackupEnabled: Boolean = true,
    autoBackupStatus: String = "",
    wageMode: WageMode = WageMode.PER_PACKAGE,
    flatDailyAmount: Double = 2_500.0,
    wagePeriod: WagePeriod = WagePeriod.MONTHLY,
    paydayDate: Int = 25,
    reminderTime: ReminderTime = ReminderTime.DEFAULT,
    lastBackupTimestamp: Long = 0L,
    appVersion: String = "-",
    onBack: () -> Unit,
    onUpdateRate: (Double) -> Unit,
    onUpdateBonus: (Double) -> Unit = {},
    onUpdateTarget: (Double) -> Unit = {},
    onToggleReminder: (Boolean) -> Unit = {},
    onToggleUpdateNotifications: (Boolean) -> Unit = {},
    onToggleAutoBackup: (Boolean) -> Unit = {},
    onUpdateWageMode: (WageMode) -> Unit = {},
    onUpdateFlatDailyAmount: (Double) -> Unit = {},
    onUpdateWagePeriod: (WagePeriod) -> Unit = {},
    onUpdatePaydayDate: (Int) -> Unit = {},
    onUpdateReminderTime: (ReminderTime) -> Unit = {},
    onExportCsv: (Uri, YearMonth, (DataTaskResult) -> Unit) -> Unit = { _, _, _ -> },
    onBackupData: (Uri, (DataTaskResult) -> Unit) -> Unit = { _, _ -> },
    onInspectBackup: (
        Uri,
        (EngineResult<BackupPayload>) -> Unit,
    ) -> Unit = { _, cb -> cb(EngineResult.Err("Unavailable")) },
    onRestoreBackup: (BackupPayload, (DataTaskResult) -> Unit) -> Unit = { _, _ -> },
    onResetData: () -> Unit = {},
    courierName: String = "",
    logisticsProvider: String = "",
    onUpdateCourierProfile: (String, String) -> Unit = { _, _ -> },
    onClearPhotoCache: ((Int) -> Unit) -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val periodLabel = wagePeriodLabel(wagePeriod)

    LaunchedEffect(wageMode, wagePeriod) {
        if (wageMode != WageMode.PER_PACKAGE) onUpdateWageMode(WageMode.PER_PACKAGE)
        if (wagePeriod != WagePeriod.MONTHLY) onUpdateWagePeriod(WagePeriod.MONTHLY)
    }

    var page by rememberSaveable { mutableStateOf(SETTINGS_OVERVIEW) }
    var rateVal by rememberSaveable(defaultRate) { mutableDoubleStateOf(defaultRate) }
    var bonusVal by rememberSaveable(defaultBonus) { mutableDoubleStateOf(defaultBonus) }
    var targetVal by rememberSaveable(targetAmount) { mutableDoubleStateOf(targetAmount) }
    var rateInputText by rememberSaveable(defaultRate) { mutableStateOf(defaultRate.toLong().toString()) }
    var bonusInputText by rememberSaveable(defaultBonus) { mutableStateOf(defaultBonus.toLong().toString()) }
    var targetInputText by rememberSaveable(targetAmount) { mutableStateOf(targetAmount.toLong().toString()) }
    var flatText by rememberSaveable(flatDailyAmount) { mutableStateOf(flatDailyAmount.toLong().toString()) }
    var paydayText by rememberSaveable(paydayDate) { mutableStateOf(paydayDate.toString()) }
    var remVal by rememberSaveable(dailyReminderEnabled) { mutableStateOf(dailyReminderEnabled) }
    var updateNotifVal by rememberSaveable(updateNotificationsEnabled) { mutableStateOf(updateNotificationsEnabled) }
    var courierNameText by rememberSaveable(courierName) { mutableStateOf(courierName) }
    var logisticsText by rememberSaveable(logisticsProvider) { mutableStateOf(logisticsProvider) }
    var photoSizeText by remember { mutableStateOf("...") }
    var cachedCount by remember { mutableIntStateOf(LocationPhotoStore.cachedCount()) }
    var showGuide by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showRestoreConfirm by remember { mutableStateOf(false) }
    var pendingRestore by remember { mutableStateOf<BackupPayload?>(null) }
    var showQris by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var csvMonthText by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    val csvMonth = runCatching { YearMonth.parse(csvMonthText) }.getOrDefault(YearMonth.now())

    LaunchedEffect(Unit) {
        photoSizeText = withContext(Dispatchers.IO) {
            LocationPhotoStore.getStorageSize(context)
        }
        cachedCount = LocationPhotoStore.cachedCount()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            remVal = true
            onToggleReminder(true)
        } else {
            remVal = false
            onToggleReminder(false)
            Toast.makeText(
                context,
                context.getString(R.string.settings_notification_denied),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            onExportCsv(uri, csvMonth) { result ->
                Toast.makeText(context, result.message(context), Toast.LENGTH_SHORT).show()
            }
        }
    }
    val backupLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri != null) {
                onBackupData(uri) { result ->
                    Toast.makeText(context, result.message(context), Toast.LENGTH_SHORT).show()
                }
            }
        }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        onInspectBackup(uri) { result ->
            when (result) {
                is EngineResult.Ok -> pendingRestore = result.value

                is EngineResult.Err -> Toast.makeText(
                    context,
                    DataTaskResult.BackupRestoreFailed(result.message).message(context),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val notSet = stringResource(R.string.settings_overview_not_set)

    val pageTitle = when (page) {
        SETTINGS_PAY -> stringResource(R.string.settings_pay_scheme)
        SETTINGS_REMINDERS -> stringResource(R.string.settings_reminder_section)
        SETTINGS_PROFILE -> stringResource(R.string.settings_section_profile)
        SETTINGS_DATA -> stringResource(R.string.settings_data)
        SETTINGS_HELP -> stringResource(R.string.settings_section_help)
        SETTINGS_SUPPORT -> stringResource(R.string.settings_support)
        else -> stringResource(R.string.settings_title)
    }
    val backAction: () -> Unit = if (page == SETTINGS_OVERVIEW) {
        onBack
    } else {
        { page = SETTINGS_OVERVIEW }
    }

    BackHandler(enabled = page != SETTINGS_OVERVIEW) {
        page = SETTINGS_OVERVIEW
    }
    val listState = rememberLazyListState()
    LaunchedEffect(page) {
        listState.scrollToItem(0)
    }

    val scrolled by remember(listState) {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8 }
    }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val glassState = remember { GlassState() }

    Box(modifier = Modifier.fillMaxSize().background(TrackifyGradients.background())) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = TrackifySpacing.MaxContentWidth)
                    .glassRoot(glassState),
                contentPadding = PaddingValues(
                    start = TrackifySpacing.ScreenHorizontal,
                    end = TrackifySpacing.ScreenHorizontal,
                    top = statusTop + 76.dp,
                    bottom = LocalPinnedBottomPadding.current.calculateBottomPadding(),
                ),
                verticalArrangement = Arrangement.spacedBy(TrackifySpacing.SectionGap),
            ) {
                if (page == SETTINGS_OVERVIEW) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = scheme.surface,
                            border = BorderStroke(1.dp, scheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth().clickable { page = SETTINGS_PROFILE },
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(scheme.surfaceVariant),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = courierNameText.trim().take(1).ifBlank { "T" }.uppercase(),
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.onSurface,
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = courierNameText.ifBlank {
                                            stringResource(R.string.settings_section_profile)
                                        },
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = scheme.onSurface,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = logisticsText.ifBlank { notSet },
                                        fontSize = 12.sp,
                                        color = scheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    )
                                }
                                TrackifyChevron()
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "UMUM",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = scheme.surface,
                                border = BorderStroke(1.dp, scheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column {
                                    SettingsMenuRow(
                                        icon = TrackifyIcons.Wallet,
                                        title = stringResource(R.string.settings_pay_scheme),
                                        subtitle = "${rateVal.setIdr()} · ${targetVal.setIdr()}",
                                        onClick = { page = SETTINGS_PAY },
                                    )
                                    TrackifyDivider()
                                    SettingsMenuRow(
                                        icon = TrackifyIcons.Bell,
                                        title = stringResource(R.string.settings_reminder_section),
                                        subtitle = if (remVal) {
                                            stringResource(R.string.settings_overview_reminders_on, reminderTime.label)
                                        } else {
                                            stringResource(R.string.settings_overview_reminders_off)
                                        },
                                        onClick = { page = SETTINGS_REMINDERS },
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "DATA",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = scheme.surface,
                                border = BorderStroke(1.dp, scheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column {
                                    SettingsMenuRow(
                                        icon = TrackifyIcons.Backup,
                                        title = stringResource(R.string.settings_data),
                                        subtitle = stringResource(R.string.settings_overview_data_subtitle),
                                        onClick = { page = SETTINGS_DATA },
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "LAINNYA",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = scheme.surface,
                                border = BorderStroke(1.dp, scheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column {
                                    SettingsMenuRow(
                                        icon = TrackifyIcons.Info,
                                        title = stringResource(R.string.settings_app_guide),
                                        subtitle = stringResource(R.string.guide_slide1_title),
                                        onClick = { page = SETTINGS_HELP },
                                    )
                                    TrackifyDivider()
                                    SettingsMenuRow(
                                        icon = TrackifyIcons.Link,
                                        title = stringResource(R.string.settings_support),
                                        subtitle = stringResource(R.string.settings_support_subtitle),
                                        onClick = { page = SETTINGS_SUPPORT },
                                    )
                                }
                            }
                        }
                    }

                    item {
                        val context = LocalContext.current
                        val appIcon =
                            remember(context) {
                                runCatching {
                                    context.packageManager.getApplicationIcon(
                                        context.packageName,
                                    ).toBitmap().asImageBitmap()
                                }.getOrNull()
                            }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = scheme.surface,
                            border = BorderStroke(1.dp, scheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (appIcon != null) {
                                        Image(
                                            bitmap = appIcon,
                                            contentDescription = null,
                                            modifier = Modifier.size(48.dp),
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        "Trackify",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = scheme.onSurface,
                                    )
                                    Text("Versi $appVersion", fontSize = 13.sp, color = scheme.onSurfaceVariant)
                                }
                                Text("Aplikasi", fontSize = 12.sp, color = scheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                if (page == SETTINGS_PAY) {
                    item {
                        val estPayout = monthlyIncome.coerceAtLeast(0.0)
                        val pct = if (targetVal > 0.0) (monthlyIncome / targetVal).coerceIn(0.0, 1.0) else 0.0
                        val gaji1 = period1Amount.coerceAtLeast(0.0)
                        val gaji2 = period2Amount.coerceAtLeast(0.0)

                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text(
                                text = "SKEMA GAJI",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = scheme.surface,
                                border = BorderStroke(1.dp, scheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(modifier = Modifier.size(96.dp), contentAlignment = Alignment.Center) {
                                        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                                            val stroke = 9.dp.toPx()
                                            val pad = stroke / 2f
                                            val arcSize = androidx.compose.ui.geometry.Size(
                                                size.width - stroke,
                                                size.height - stroke,
                                            )
                                            drawArc(
                                                color = scheme.surfaceVariant,
                                                startAngle = -90f,
                                                sweepAngle = 360f,
                                                useCenter = false,
                                                topLeft = androidx.compose.ui.geometry.Offset(pad, pad),
                                                size = arcSize,
                                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                                    width = stroke,
                                                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                                ),
                                            )
                                            drawArc(
                                                color = scheme.onSurface,
                                                startAngle = -90f,
                                                sweepAngle = 360f * pct.toFloat(),
                                                useCenter = false,
                                                topLeft = androidx.compose.ui.geometry.Offset(pad, pad),
                                                size = arcSize,
                                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                                    width = stroke,
                                                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                                ),
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "${(pct * 100).toInt()}%",
                                                fontSize = 20.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = scheme.onSurface,
                                            )
                                            Text(text = "target", fontSize = 10.sp, color = scheme.onSurfaceVariant)
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(text = "Target bulanan", fontSize = 13.sp, color = scheme.onSurfaceVariant)
                                        Text(
                                            text = if (targetVal >
                                                0
                                            ) {
                                                targetVal.setIdr()
                                            } else {
                                                "Belum diatur"
                                            },
                                            fontSize = 26.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = scheme.onSurface,
                                            maxLines = 1,
                                        )
                                        Text(
                                            text = when {
                                                targetVal <= 0.0 && rateVal <= 0.0 ->
                                                    "Isi tarif dan target untuk melihat estimasi."

                                                targetVal <= 0.0 -> "Isi target bulanan supaya progres lebih jelas."

                                                rateVal <= 0.0 -> "Isi tarif per paket untuk hitung estimasi paket."

                                                else -> "Sekitar ${kotlin.math.ceil(
                                                    targetVal / rateVal,
                                                ).toInt()} paket/bulan (sebelum bonus)."
                                            },
                                            fontSize = 13.sp,
                                            color = scheme.onSurfaceVariant,
                                            lineHeight = 18.sp,
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = scheme.surface,
                                    border = BorderStroke(1.dp, scheme.outlineVariant),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text("Gajian 1", fontSize = 13.sp, color = scheme.onSurfaceVariant)
                                        Text(
                                            gaji1.setIdr(),
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = scheme.onSurface,
                                            maxLines = 1,
                                        )
                                        Text("Periode 1–15", fontSize = 12.sp, color = scheme.onSurfaceVariant)
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = scheme.surface,
                                    border = BorderStroke(1.dp, scheme.outlineVariant),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text("Gajian 2", fontSize = 13.sp, color = scheme.onSurfaceVariant)
                                        Text(
                                            gaji2.setIdr(),
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = scheme.onSurface,
                                            maxLines = 1,
                                        )
                                        Text("Periode 16–akhir", fontSize = 12.sp, color = scheme.onSurfaceVariant)
                                    }
                                }
                            }
                            Text(
                                "Pembagian gajian ditampilkan rata dari target bulanan sebagai acuan. Hitungan aktual tetap mengikuti paket yang kamu catat.",
                                fontSize = 13.sp,
                                color = scheme.onSurfaceVariant,
                                lineHeight = 18.sp,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "PENDAPATAN",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = scheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                )
                                TrackifyCard(contentPadding = PaddingValues(0.dp)) {
                                    Column {
                                        SettingInputRow(
                                            title = stringResource(R.string.settings_rate_title),
                                            subtitle = stringResource(R.string.settings_rate_subtitle),
                                            value = rateInputText,
                                            onValueChange = {
                                                rateInputText = it.filter { c -> c.isDigit() }
                                                val parsed = rateInputText.toDoubleOrNull() ?: 0.0
                                                rateVal = parsed
                                                onUpdateRate(parsed)
                                            },
                                            onCommit = {
                                                val parsed = rateInputText.toDoubleOrNull() ?: 0.0
                                                onUpdateRate(parsed)
                                            },
                                        )
                                        TrackifyDivider()
                                        SettingInputRow(
                                            title = stringResource(R.string.settings_bonus_title),
                                            subtitle = stringResource(R.string.settings_bonus_subtitle),
                                            value = bonusInputText,
                                            onValueChange = {
                                                bonusInputText = it.filter { c -> c.isDigit() }
                                                val parsed = bonusInputText.toDoubleOrNull() ?: 0.0
                                                bonusVal = parsed
                                                onUpdateBonus(parsed)
                                            },
                                            onCommit = {
                                                val parsed = bonusInputText.toDoubleOrNull() ?: 0.0
                                                onUpdateBonus(parsed)
                                            },
                                        )
                                        TrackifyDivider()
                                        SettingInputRow(
                                            title = stringResource(R.string.settings_target_title),
                                            subtitle = stringResource(R.string.settings_target_subtitle),
                                            value = targetInputText,
                                            onValueChange = {
                                                targetInputText = it.filter { c -> c.isDigit() }
                                                val parsed = targetInputText.toDoubleOrNull() ?: 0.0
                                                targetVal = parsed
                                                onUpdateTarget(parsed)
                                            },
                                            onCommit = {
                                                val parsed = targetInputText.toDoubleOrNull() ?: 0.0
                                                onUpdateTarget(parsed)
                                            },
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "ATURAN BERJALAN",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = scheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                )
                                TrackifyCard(contentPadding = PaddingValues(0.dp)) {
                                    Column {
                                        SettingsInfoRow(
                                            title = "Mode pendapatan",
                                            subtitle = "Tarif per paket",
                                            value = "Aktif",
                                        )
                                        TrackifyDivider()
                                        SettingsOverviewRow(
                                            title = "Periode gaji",
                                            subtitle = "Bulanan (1-15 & 16-akhir bulan)",
                                            value = "Aktif",
                                            onClick = {},
                                        )
                                        TrackifyDivider()
                                        SettingsInfoRow(
                                            title = stringResource(R.string.settings_split_title),
                                            subtitle = stringResource(R.string.settings_split_subtitle),
                                            value = stringResource(R.string.settings_split_badge),
                                        )
                                    }
                                }
                                Text(
                                    "Info saja. Hitungan tetap mengikuti paket yang kamu catat.",
                                    fontSize = 13.sp,
                                    color = scheme.onSurfaceVariant,
                                    lineHeight = 18.sp,
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                )
                            }
                        }
                    }
                }

                if (page == SETTINGS_REMINDERS) {
                    item {
                        Text(
                            text = "PENGINGAT",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                    item {
                        TrackifyCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        stringResource(R.string.settings_reminder_title),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = scheme.onSurface,
                                    )
                                    Text(
                                        stringResource(R.string.settings_reminder_time, reminderTime.label),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSurfaceVariant,
                                    )
                                    TrackifyButton(
                                        onClick = { showTimePicker = true },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.padding(top = TrackifySpacing.Small),
                                    ) {
                                        Text(stringResource(R.string.settings_set_time), fontSize = 12.sp)
                                    }
                                }
                                Switch(
                                    checked = remVal,
                                    onCheckedChange = { enabled ->
                                        if (enabled && !DailyReminderScheduler.hasNotificationPermission(context)) {
                                            notificationPermissionLauncher.launch(
                                                Manifest.permission.POST_NOTIFICATIONS,
                                            )
                                        } else {
                                            remVal = enabled
                                            onToggleReminder(enabled)
                                        }
                                    },
                                )
                            }
                        }
                    }

                    item {
                        TrackifyCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        stringResource(R.string.settings_update_notif_title),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = scheme.onSurface,
                                    )
                                    Text(
                                        stringResource(R.string.settings_update_notif_subtitle),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = updateNotifVal,
                                    onCheckedChange = { enabled ->
                                        if (enabled && !DailyReminderScheduler.hasNotificationPermission(context)) {
                                            notificationPermissionLauncher.launch(
                                                Manifest.permission.POST_NOTIFICATIONS,
                                            )
                                        }
                                        updateNotifVal = enabled
                                        onToggleUpdateNotifications(enabled)
                                    },
                                )
                            }
                        }
                    }
                }

                if (page == SETTINGS_PROFILE) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "PROFIL",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            TrackifyCard(contentPadding = PaddingValues(20.dp)) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(84.dp)
                                            .clip(CircleShape)
                                            .background(scheme.surfaceVariant)
                                            .border(1.dp, scheme.outlineVariant, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        val initials = courierNameText.trim().split(Regex("\\s+")).filter {
                                            it.isNotBlank()
                                        }.take(2).map { it.first().uppercaseChar() }.joinToString("").ifBlank { "?" }
                                        Text(
                                            text = initials,
                                            fontSize = 28.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = scheme.onSurface,
                                        )
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = courierNameText.ifBlank {
                                                stringResource(R.string.settings_courier_name)
                                            },
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = scheme.onSurface,
                                        )
                                        Text(
                                            text = logisticsText.ifBlank {
                                                stringResource(R.string.settings_logistics_provider)
                                            },
                                            fontSize = 13.sp,
                                            color = scheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "INFO KURIR",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            TrackifyCard {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(TrackifySpacing.Medium),
                                ) {
                                    OutlinedTextField(
                                        value = courierNameText,
                                        onValueChange = {
                                            courierNameText = it
                                            onUpdateCourierProfile(it, logisticsText)
                                        },
                                        label = { Text(stringResource(R.string.settings_courier_name)) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = trackifyFieldColors(),
                                    )
                                    OutlinedTextField(
                                        value = logisticsText,
                                        onValueChange = {
                                            logisticsText = it
                                            onUpdateCourierProfile(courierNameText, it)
                                        },
                                        label = { Text(stringResource(R.string.settings_logistics_provider)) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = trackifyFieldColors(),
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            "Pilih cepat",
                                            fontSize = 13.sp,
                                            color = scheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        val companies = listOf("Sicepat", "J&T", "JNE", "SPX", "Ninja", "AnterAja")
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            companies.take(3).forEach { c ->
                                                CompanyPickChip(
                                                    text = c,
                                                    selected = logisticsText.equals(
                                                        c,
                                                        true,
                                                    ),
                                                    onClick = {
                                                        logisticsText = c
                                                        onUpdateCourierProfile(courierNameText, c)
                                                    },
                                                )
                                            }
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            companies.drop(3).forEach { c ->
                                                CompanyPickChip(
                                                    text = c,
                                                    selected = logisticsText.equals(
                                                        c,
                                                        true,
                                                    ),
                                                    onClick = {
                                                        logisticsText = c
                                                        onUpdateCourierProfile(courierNameText, c)
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "TAMPILAN DI RINGKASAN",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            TrackifyCard(contentPadding = PaddingValues(16.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier.size(
                                            44.dp,
                                        ).clip(
                                            CircleShape,
                                        ).background(
                                            scheme.surfaceVariant,
                                        ).border(1.dp, scheme.outlineVariant, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        val initials = courierNameText.trim().split(Regex("\\s+")).filter {
                                            it.isNotBlank()
                                        }.take(2).map { it.first().uppercaseChar() }.joinToString("").ifBlank { "?" }
                                        Text(
                                            text = initials,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = scheme.onSurface,
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = courierNameText.ifBlank {
                                                stringResource(R.string.settings_courier_name)
                                            },
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = scheme.onSurface,
                                        )
                                        Text(
                                            text = logisticsText.ifBlank {
                                                stringResource(R.string.settings_logistics_provider)
                                            },
                                            fontSize = 12.sp,
                                            color = scheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            Text(
                                text =
                                    "Nama dan perusahaan dipakai di ringkasan dan tampilan profil. " +
                                        "Perubahan tersimpan otomatis.",
                                fontSize = 13.sp,
                                color = scheme.onSurfaceVariant,
                                lineHeight = 18.sp,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }
                    }
                }

                if (page == SETTINGS_DATA) {
                    item {
                        val uiLocale = LocalConfiguration.current.locales.get(0) ?: Locale.getDefault()
                        val backupStatusText = remember(lastBackupTimestamp, uiLocale) {
                            if (lastBackupTimestamp <= 0L) {
                                context.getString(R.string.settings_last_backup_never)
                            } else {
                                val fmt = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", uiLocale)
                                Instant.ofEpochMilli(lastBackupTimestamp)
                                    .atZone(ZoneId.systemDefault())
                                    .format(fmt)
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "DATA",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            TrackifyCard(contentPadding = PaddingValues(0.dp)) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(
                                            horizontal = 16.dp,
                                            vertical = 14.dp,
                                        ),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            stringResource(R.string.settings_csv_month),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = scheme.onSurface,
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier.clip(CircleShape).clickable {
                                                    csvMonthText =
                                                        csvMonth.minusMonths(1).toString()
                                                }.padding(horizontal = 10.dp, vertical = 4.dp),
                                            ) {
                                                Text("\u2039", fontSize = 18.sp, color = scheme.onSurfaceVariant)
                                            }
                                            Text(
                                                csvMonth.format(settingsMonthFmt),
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = scheme.onSurface,
                                            )
                                            Box(
                                                modifier = Modifier.clip(CircleShape).clickable {
                                                    csvMonthText =
                                                        csvMonth.plusMonths(1).toString()
                                                }.padding(horizontal = 10.dp, vertical = 4.dp),
                                            ) {
                                                Text("\u203A", fontSize = 18.sp, color = scheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                    TrackifyDivider()
                                    SettingsActionRow(
                                        title = stringResource(R.string.settings_export_csv),
                                        subtitle = stringResource(
                                            R.string.settings_export_month,
                                            csvMonth.format(settingsMonthFmt),
                                        ),
                                        actionLabel = stringResource(R.string.action_export),
                                        onClick = { csvLauncher.launch("Trackify_Rekap.csv") },
                                    )
                                }
                            }
                        }
                    }

                    item {
                        val uiLocale = LocalConfiguration.current.locales.get(0) ?: Locale.getDefault()
                        val backupStatusText = remember(lastBackupTimestamp, uiLocale) {
                            if (lastBackupTimestamp <= 0L) {
                                context.getString(R.string.settings_last_backup_never)
                            } else {
                                val fmt = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", uiLocale)
                                Instant.ofEpochMilli(lastBackupTimestamp)
                                    .atZone(ZoneId.systemDefault())
                                    .format(fmt)
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "BACKUP",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            TrackifyCard(contentPadding = PaddingValues(0.dp)) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(
                                            horizontal = 16.dp,
                                            vertical = 14.dp,
                                        ),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = "Backup otomatis",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = scheme.onSurface,
                                            )
                                            val statusLine =
                                                if (autoBackupStatus.isNotBlank()) {
                                                    " Status: $autoBackupStatus"
                                                } else {
                                                    " Status: belum ada."
                                                }
                                            Text(
                                                text =
                                                    "Simpan otomatis ke Download/TrackifyBackup (1x sehari)." +
                                                        statusLine,
                                                fontSize = 12.sp,
                                                color = scheme.onSurfaceVariant,
                                                lineHeight = 17.sp,
                                            )
                                        }
                                        Switch(checked = autoBackupEnabled, onCheckedChange = onToggleAutoBackup)
                                    }
                                    TrackifyDivider()
                                    SettingsActionRow(
                                        title = stringResource(R.string.settings_backup_title),
                                        subtitle = stringResource(R.string.settings_last_backup, backupStatusText),
                                        actionLabel = stringResource(R.string.action_backup),
                                        onClick = { backupLauncher.launch("Trackify_Backup.json") },
                                    )
                                    TrackifyDivider()
                                    SettingsActionRow(
                                        title = stringResource(R.string.settings_restore_title),
                                        subtitle = stringResource(R.string.settings_restore_subtitle),
                                        actionLabel = stringResource(R.string.action_restore),
                                        onClick = { showRestoreConfirm = true },
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "PENYIMPANAN",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            TrackifyCard(contentPadding = PaddingValues(0.dp)) {
                                Column {
                                    SettingsActionRow(
                                        title = stringResource(R.string.settings_storage_title),
                                        subtitle = stringResource(
                                            R.string.settings_storage_subtitle,
                                            photoSizeText,
                                            cachedCount,
                                        ),
                                        actionLabel = stringResource(R.string.settings_clear_cache),
                                        onClick = {
                                            onClearPhotoCache {
                                                photoSizeText = LocationPhotoStore.getStorageSize(context)
                                                cachedCount = LocationPhotoStore.cachedCount()
                                                Toast.makeText(
                                                    context,
                                                    context.getString(R.string.settings_cache_cleared),
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "BERBAHAYA",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            TrackifyCard(contentPadding = PaddingValues(0.dp)) {
                                Column {
                                    SettingsActionRow(
                                        title = stringResource(R.string.settings_reset_title),
                                        subtitle = stringResource(R.string.settings_reset_subtitle),
                                        actionLabel = stringResource(R.string.action_delete),
                                        onClick = { showResetConfirm = true },
                                        destructive = true,
                                    )
                                }
                            }
                        }
                    }
                }

                if (page == SETTINGS_HELP) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "BANTUAN",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            TrackifyCard(onClick = { showGuide = true }, contentPadding = PaddingValues(0.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            stringResource(R.string.settings_app_guide),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = scheme.onSurface,
                                        )
                                        Text(
                                            stringResource(R.string.guide_slide1_title),
                                            fontSize = 12.sp,
                                            color = scheme.onSurfaceVariant,
                                        )
                                    }
                                    TrackifyChevron()
                                }
                            }
                        }
                    }
                }

                if (page == SETTINGS_SUPPORT) {
                    item {
                        AuthorProfileCard(
                            appVersion = appVersion,
                            onOpenQris = { showQris = true },
                            onOpenGithub = { openExternalUrl(context, "https://github.com/drezvolx") },
                            onOpenDiscord = {
                                openExternalUrl(context, "https://discord.com/users/1182612195419369562")
                            },
                        )
                    }
                }
            }
        }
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

    BackdropBlur(
        state = glassState,
        modifier = Modifier
            .fillMaxWidth()
            .height(statusTop + 150.dp),
        blurRadius = 24f,
        fade = BlurFade.TOP_DOWN,
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = statusTop + 8.dp, bottom = 16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(scheme.surfaceVariant)
                    .border(1.dp, scheme.outlineVariant, CircleShape)
                    .clickable(onClick = backAction),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = TrackifyIcons.ChevronLeft,
                    contentDescription = stringResource(R.string.action_back),
                    tint = scheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = pageTitle,
                fontSize = 34.sp,
                lineHeight = 40.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface.copy(alpha = if (scrolled) 0f else 1f),
                modifier = Modifier.weight(1f),
                maxLines = 1,
            )
        }
    }

    if (showGuide) {
        AppGuideDialog(onDismiss = { showGuide = false })
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = reminderTime.hour,
            initialMinute = reminderTime.minute,
            is24Hour = true,
        )
        TrackifyDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(stringResource(R.string.settings_time_title)) },
            text = { TimePicker(timeState) },
            confirmButton = {
                TrackifyTextButton(
                    onClick = {
                        onUpdateReminderTime(ReminderTime.of(timeState.hour, timeState.minute))
                        showTimePicker = false
                    },
                ) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TrackifyTextButton(onClick = { showTimePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showResetConfirm) {
        TrackifyDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(stringResource(R.string.settings_reset_confirm_title)) },
            text = {
                Text(stringResource(R.string.settings_reset_confirm_body))
            },
            confirmButton = {
                TrackifyButton(
                    onClick = {
                        showResetConfirm = false
                        onResetData()
                    },
                    contentColor = scheme.error,
                ) { Text(stringResource(R.string.action_delete_permanent)) }
            },
            dismissButton = {
                TrackifyTextButton(onClick = { showResetConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showRestoreConfirm) {
        TrackifyDialog(
            onDismissRequest = { showRestoreConfirm = false },
            title = { Text(stringResource(R.string.settings_restore_confirm_title)) },
            text = {
                Text(stringResource(R.string.settings_restore_confirm_body))
            },
            confirmButton = {
                TrackifyButton(
                    onClick = {
                        showRestoreConfirm = false
                        restoreLauncher.launch(arrayOf("application/json", "text/*"))
                    },
                ) { Text(stringResource(R.string.action_choose_backup)) }
            },
            dismissButton = {
                TrackifyTextButton(onClick = { showRestoreConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    val backupPreview = pendingRestore
    if (backupPreview != null) {
        TrackifyDialog(
            onDismissRequest = { pendingRestore = null },
            title = { Text("Pratinjau backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("File backup siap dipulihkan. Cek ringkasan sebelum lanjut.")
                    Text("Log harian: ${backupPreview.logs.size}")
                    Text("Lokasi: ${backupPreview.locations.size}")
                    Text("Catatan: ${backupPreview.notes.size}")
                    Text("Foto catatan: ${backupPreview.notePhotos.size}")
                }
            },
            confirmButton = {
                TrackifyButton(onClick = {
                    val payload = backupPreview
                    pendingRestore = null
                    onRestoreBackup(payload) { result ->
                        Toast.makeText(context, result.message(context), Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Restore") }
            },
            dismissButton = {
                TrackifyTextButton(onClick = { pendingRestore = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showQris) {
        TrackifyDialog(
            onDismissRequest = { showQris = false },
            title = { Text("Dukung via QRIS", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(TrackifySpacing.Medium),
                ) {
                    QrisPaymentCard()
                }
            },
            confirmButton = {
                TrackifyTextButton(onClick = { showQris = false }) {
                    Text(stringResource(R.string.action_close))
                }
            },
        )
    }
}

@Composable
private fun CompanyPickChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) scheme.onSurface else scheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            color = if (selected) scheme.surface else scheme.onSurface,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun SettingsMenuRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String? = null,
    value: String? = null,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(scheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = scheme.onSurface,
                modifier = Modifier.size(18.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
            }
        }
        if (value != null) {
            Text(text = value, fontSize = 12.sp, color = scheme.onSurfaceVariant)
        }
        TrackifyChevron()
    }
}

@Composable
private fun SettingsOverviewRow(title: String, subtitle: String, value: String?, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    TrackifyRow(
        title = title,
        subtitle = subtitle,
        onClick = onClick,
        trailing = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(TrackifySpacing.XSmall),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!value.isNullOrBlank()) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
                TrackifyChevron()
            }
        },
    )
}

@Composable
private fun SettingsInfoRow(title: String, subtitle: String, value: String) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = scheme.onSurface)
            Text(subtitle, fontSize = 12.sp, color = scheme.onSurfaceVariant, lineHeight = 16.sp)
        }
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = scheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    actionLabel: String,
    onClick: () -> Unit,
    destructive: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (destructive) scheme.error else scheme.onSurface,
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = scheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(8.dp))
        TrackifyButton(
            onClick = onClick,
            shape = RoundedCornerShape(10.dp),
            contentColor = if (destructive) scheme.error else scheme.onSurface,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Text(
                text = actionLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun SettingInputRow(
    title: String,
    subtitle: String,
    value: String,
    onValueChange: (String) -> Unit,
    onCommit: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = scheme.onSurface,
            )
            Text(
                subtitle,
                fontSize = 12.sp,
                color = scheme.onSurfaceVariant,
                lineHeight = 16.sp,
            )
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = {
                    onCommit()
                    keyboardController?.hide()
                    focusManager.clearFocus()
                },
            ),
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = scheme.onSurface),
            colors = trackifyFieldColors(),
            modifier = Modifier.width(112.dp),
        )
    }
}

@Composable
fun rememberNetworkBitmap(url: String): androidx.compose.ui.graphics.ImageBitmap? {
    var bitmap by remember(url) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    LaunchedEffect(url) {
        bitmap = withContext(Dispatchers.IO) {
            kotlin.runCatching {
                val conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
                conn.connectTimeout = 5000
                conn.readTimeout = 5000
                conn.inputStream.use { stream ->
                    android.graphics.BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }
    return bitmap
}

@Composable
fun AuthorProfileCard(
    appVersion: String,
    onOpenQris: () -> Unit,
    onOpenGithub: () -> Unit,
    onOpenDiscord: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val avatarBitmap = rememberNetworkBitmap("https://github.com/drezvolx.png")

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TrackifyCard(contentPadding = PaddingValues(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(scheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    if (avatarBitmap != null) {
                        androidx.compose.foundation.Image(
                            bitmap = avatarBitmap,
                            contentDescription = stringResource(R.string.settings_avatar_desc),
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    } else {
                        Text("DX", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = scheme.onSurface)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Drezvolx (dre)", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = scheme.onSurface)
                    Text(
                        "Pengembang Android & pembuat open source",
                        fontSize = 13.sp,
                        color = scheme.onSurfaceVariant,
                        lineHeight = 18.sp,
                    )
                    Text("Terbuka untuk open source", fontSize = 12.sp, color = scheme.onSurfaceVariant)
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "DUKUNGAN QRIS",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            TrackifyCard(contentPadding = PaddingValues(0.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenQris)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.size(
                                40.dp,
                            ).clip(RoundedCornerShape(12.dp)).background(scheme.surfaceVariant),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                TrackifyIcons.Wallet,
                                contentDescription = null,
                                tint = scheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "Dukung via QRIS",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface,
                            )
                            Text("Scan dari e-wallet atau m-banking", fontSize = 12.sp, color = scheme.onSurfaceVariant)
                        }
                    }
                    TrackifyChevron()
                }
            }
            Text(
                text =
                    "Gratis dan terbuka. Dukungan kamu membantu aplikasi ini terus diperbarui " +
                        "dan tetap bebas iklan.",
                fontSize = 13.sp,
                color = scheme.onSurfaceVariant,
                lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "HUBUNGI",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            TrackifyCard(contentPadding = PaddingValues(0.dp)) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable(
                            onClick = onOpenDiscord,
                        ).padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier.size(
                                    40.dp,
                                ).clip(RoundedCornerShape(12.dp)).background(scheme.surfaceVariant),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    TrackifyIcons.Discord,
                                    contentDescription = null,
                                    tint = scheme.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "Terhubung di Discord",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface,
                                )
                                Text("@drezvolx", fontSize = 12.sp, color = scheme.onSurfaceVariant)
                            }
                        }
                        TrackifyChevron()
                    }
                    TrackifyDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable(
                            onClick = onOpenGithub,
                        ).padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier.size(
                                    40.dp,
                                ).clip(RoundedCornerShape(12.dp)).background(scheme.surfaceVariant),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (avatarBitmap != null) {
                                    androidx.compose.foundation.Image(
                                        bitmap = avatarBitmap,
                                        contentDescription = stringResource(R.string.settings_avatar_desc),
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop,
                                    )
                                } else {
                                    Text("GH", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = scheme.onSurface)
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "Profil GitHub",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface,
                                )
                                Text("Kode sumber dan proyek lain", fontSize = 12.sp, color = scheme.onSurfaceVariant)
                            }
                        }
                        TrackifyChevron()
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "TENTANG",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            TrackifyCard(contentPadding = PaddingValues(0.dp)) {
                val context = LocalContext.current
                val appIcon =
                    remember(context) {
                        runCatching {
                            context.packageManager.getApplicationIcon(context.packageName).toBitmap().asImageBitmap()
                        }.getOrNull()
                    }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (appIcon != null) {
                            Image(bitmap = appIcon, contentDescription = null, modifier = Modifier.size(44.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Trackify", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
                        Text("Versi $appVersion", fontSize = 13.sp, color = scheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
