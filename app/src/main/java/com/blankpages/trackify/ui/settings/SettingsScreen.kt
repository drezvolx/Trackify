package com.blankpages.trackify.ui.settings

import android.Manifest
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blankpages.trackify.R
import com.blankpages.trackify.data.notification.DailyReminderScheduler
import com.blankpages.trackify.domain.ReminderTime
import com.blankpages.trackify.domain.WageCalculator
import com.blankpages.trackify.domain.WageMode
import com.blankpages.trackify.domain.WagePeriod
import com.blankpages.trackify.ui.DataTaskResult
import com.blankpages.trackify.ui.locations.LocationPhotoStore
import com.blankpages.trackify.ui.message
import com.blankpages.trackify.ui.theme.LocalPinnedBottomPadding
import com.blankpages.trackify.ui.theme.ScreenTitle
import com.blankpages.trackify.ui.theme.TrackifyButton
import com.blankpages.trackify.ui.theme.TrackifyCard
import com.blankpages.trackify.ui.theme.TrackifyDialog
import com.blankpages.trackify.ui.theme.TrackifyGradients
import com.blankpages.trackify.ui.theme.TrackifyIcons
import com.blankpages.trackify.ui.theme.TrackifyTextButton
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    defaultRate: Double,
    defaultBonus: Double = 0.0,
    targetAmount: Double = 3_600_000.0,
    dailyReminderEnabled: Boolean = true,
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
    onUpdateWageMode: (WageMode) -> Unit = {},
    onUpdateFlatDailyAmount: (Double) -> Unit = {},
    onUpdateWagePeriod: (WagePeriod) -> Unit = {},
    onUpdatePaydayDate: (Int) -> Unit = {},
    onUpdateReminderTime: (ReminderTime) -> Unit = {},
    onExportCsv: (Uri, YearMonth, (DataTaskResult) -> Unit) -> Unit = { _, _, _ -> },
    onBackupData: (Uri, (DataTaskResult) -> Unit) -> Unit = { _, _ -> },
    onRestoreData: (Uri, (DataTaskResult) -> Unit) -> Unit = { _, _ -> },
    onResetData: () -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val periodLabel = wagePeriodLabel(wagePeriod)

    var rateVal by rememberSaveable(defaultRate) { mutableDoubleStateOf(defaultRate) }
    var bonusVal by rememberSaveable(defaultBonus) { mutableDoubleStateOf(defaultBonus) }
    var targetVal by rememberSaveable(targetAmount) { mutableDoubleStateOf(targetAmount) }
    var flatText by rememberSaveable(flatDailyAmount) { mutableStateOf(flatDailyAmount.toLong().toString()) }
    var paydayText by rememberSaveable(paydayDate) { mutableStateOf(paydayDate.toString()) }
    var remVal by rememberSaveable(dailyReminderEnabled) { mutableStateOf(dailyReminderEnabled) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showRestoreConfirm by remember { mutableStateOf(false) }
    var showQris by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var csvMonthText by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    val csvMonth = runCatching { YearMonth.parse(csvMonthText) }.getOrDefault(YearMonth.now())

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
        if (uri != null) {
            onRestoreData(uri) { result ->
                Toast.makeText(context, result.message(context), Toast.LENGTH_SHORT).show()
            }
        }
    }

    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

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
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(scheme.surface)
                        .border(1.dp, scheme.outlineVariant, CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = TrackifyIcons.ChevronLeft,
                        contentDescription = stringResource(R.string.action_back),
                        tint = scheme.onSurface,
                    )
                }
                ScreenTitle(text = stringResource(R.string.settings_title))
            }
        }

        // Section > Pay scheme
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(R.string.settings_pay_scheme),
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
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MockupStepperRow(
                            title = stringResource(R.string.settings_rate_title),
                            subtitle = stringResource(R.string.settings_rate_subtitle),
                            valueText = rateVal.setIdr(),
                            onDec = {
                                rateVal = (rateVal - 100.0).coerceAtLeast(0.0)
                                onUpdateRate(rateVal)
                            },
                            onInc = {
                                rateVal += 100.0
                                onUpdateRate(rateVal)
                            },
                        )
                        HorizontalDivider(thickness = 1.dp, color = scheme.outlineVariant)
                        MockupStepperRow(
                            title = stringResource(R.string.settings_bonus_title),
                            subtitle = stringResource(R.string.settings_bonus_subtitle),
                            valueText = bonusVal.setIdr(),
                            onDec = {
                                bonusVal = (bonusVal - 1000.0).coerceAtLeast(0.0)
                                onUpdateBonus(bonusVal)
                            },
                            onInc = {
                                bonusVal += 1000.0
                                onUpdateBonus(bonusVal)
                            },
                        )
                        HorizontalDivider(thickness = 1.dp, color = scheme.outlineVariant)
                        MockupStepperRow(
                            title = stringResource(R.string.settings_target_title),
                            subtitle = stringResource(R.string.settings_target_subtitle),
                            valueText = targetVal.setIdr(),
                            onDec = {
                                targetVal = (targetVal - 100_000.0).coerceAtLeast(0.0)
                                onUpdateTarget(targetVal)
                            },
                            onInc = {
                                targetVal += 100_000.0
                                onUpdateTarget(targetVal)
                            },
                        )
                        HorizontalDivider(thickness = 1.dp, color = scheme.outlineVariant)
                        Text(
                            text = stringResource(R.string.settings_income_mode),
                            fontSize = 12.sp,
                            color = scheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                WageMode.PER_PACKAGE to R.string.wage_mode_per_package,
                                WageMode.FLAT_DAILY to R.string.wage_mode_flat_daily,
                            ).forEach { (mode, labelRes) ->
                                val selected = wageMode == mode
                                TrackifyButton(
                                    onClick = { onUpdateWageMode(mode) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        stringResource(labelRes),
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        if (wageMode == WageMode.FLAT_DAILY) {
                            OutlinedTextField(
                                value = flatText,
                                onValueChange = { value ->
                                    flatText = value.filter { it.isDigit() }
                                    flatText.toDoubleOrNull()?.let(onUpdateFlatDailyAmount)
                                },
                                label = { Text(stringResource(R.string.settings_flat_amount)) },
                                prefix = { Text("Rp ") },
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
                                colors = trackifyFieldColors(),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Text(
                            text = stringResource(R.string.settings_pay_period),
                            fontSize = 12.sp,
                            color = scheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WagePeriod.entries.forEach { period ->
                                val selected = wagePeriod == period
                                TrackifyButton(
                                    onClick = { onUpdateWagePeriod(period) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        wagePeriodLabel(period),
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        if (wagePeriod == WagePeriod.MONTHLY) {
                            OutlinedTextField(
                                value = paydayText,
                                onValueChange = { value ->
                                    val digits = value.filter { it.isDigit() }.take(2)
                                    paydayText = digits
                                    digits.toIntOrNull()?.coerceIn(1, 31)?.let(onUpdatePaydayDate)
                                },
                                label = { Text(stringResource(R.string.settings_payday)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(12.dp),
                                colors = trackifyFieldColors(),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Text(
                            text = stringResource(
                                R.string.settings_period_info,
                                periodLabel,
                                WageCalculator.targetForPeriod(targetVal, wagePeriod).setIdr(),
                                paydayDate,
                            ),
                            fontSize = 11.sp,
                            color = scheme.onSurfaceVariant,
                        )
                        HorizontalDivider(thickness = 1.dp, color = scheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    stringResource(R.string.settings_split_title),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = scheme.onSurface,
                                )
                                Text(
                                    stringResource(R.string.settings_split_subtitle),
                                    fontSize = 12.sp,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                stringResource(R.string.settings_split_badge),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Section > Reminders & data
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(R.string.settings_reminder_section),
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.settings_reminder_title),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = scheme.onSurface,
                            )
                            Text(
                                stringResource(R.string.settings_reminder_time, reminderTime.label),
                                fontSize = 12.sp,
                                color = scheme.onSurfaceVariant,
                            )
                            TrackifyButton(
                                onClick = { showTimePicker = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.padding(top = 8.dp),
                            ) {
                                Text(stringResource(R.string.settings_set_time), fontSize = 12.sp)
                            }
                        }
                        Switch(
                            checked = remVal,
                            onCheckedChange = { enabled ->
                                if (enabled && !DailyReminderScheduler.hasNotificationPermission(context)) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    remVal = enabled
                                    onToggleReminder(enabled)
                                }
                            },
                        )
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(R.string.settings_data),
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
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { csvMonthText = csvMonth.minusMonths(1).toString() }
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                ) {
                                    Text("\u2039", fontSize = 18.sp, color = scheme.onSurfaceVariant)
                                }
                                Text(
                                    csvMonth.format(settingsMonthFmt),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { csvMonthText = csvMonth.plusMonths(1).toString() }
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                ) {
                                    Text("\u203A", fontSize = 18.sp, color = scheme.onSurfaceVariant)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    stringResource(R.string.settings_export_csv),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = scheme.onSurface,
                                )
                                Text(
                                    stringResource(
                                        R.string.settings_export_month,
                                        csvMonth.format(settingsMonthFmt),
                                    ),
                                    fontSize = 12.sp,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(scheme.surfaceVariant)
                                    .border(1.dp, scheme.outlineVariant, CircleShape)
                                    .clickable { csvLauncher.launch("Trackify_Rekap.csv") }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    stringResource(R.string.action_export),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface,
                                )
                            }
                        }
                        HorizontalDivider(thickness = 1.dp, color = scheme.outlineVariant)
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    stringResource(R.string.settings_backup_title),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = scheme.onSurface,
                                )
                                Text(
                                    stringResource(R.string.settings_backup_subtitle),
                                    fontSize = 12.sp,
                                    color = scheme.onSurfaceVariant,
                                )
                                Text(
                                    stringResource(R.string.settings_last_backup, backupStatusText),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = scheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(scheme.surfaceVariant)
                                    .border(1.dp, scheme.outlineVariant, CircleShape)
                                    .clickable { backupLauncher.launch("Trackify_Backup.json") }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    stringResource(R.string.action_backup),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface,
                                )
                            }
                        }
                        HorizontalDivider(thickness = 1.dp, color = scheme.outlineVariant)
                        var photoSizeText by remember { mutableStateOf("...") }
                        var cachedCount by remember { mutableIntStateOf(LocationPhotoStore.cachedCount()) }
                        LaunchedEffect(Unit) {
                            photoSizeText = withContext(Dispatchers.IO) {
                                LocationPhotoStore.getStorageSize(context)
                            }
                            cachedCount = LocationPhotoStore.cachedCount()
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_storage_title),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = scheme.onSurface,
                                )
                                Text(
                                    text = stringResource(
                                        R.string.settings_storage_subtitle,
                                        photoSizeText,
                                        cachedCount,
                                    ),
                                    fontSize = 12.sp,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(scheme.surfaceVariant)
                                    .border(1.dp, scheme.outlineVariant, CircleShape)
                                    .clickable {
                                        LocationPhotoStore.clearMemoryCache()
                                        cachedCount = LocationPhotoStore.cachedCount()
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.settings_cache_cleared),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_clear_cache),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface,
                                )
                            }
                        }
                        HorizontalDivider(thickness = 1.dp, color = scheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    stringResource(R.string.settings_restore_title),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = scheme.onSurface,
                                )
                                Text(
                                    stringResource(R.string.settings_restore_subtitle),
                                    fontSize = 12.sp,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(scheme.surfaceVariant)
                                    .border(1.dp, scheme.outlineVariant, CircleShape)
                                    .clickable { showRestoreConfirm = true }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    stringResource(R.string.action_restore),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface,
                                )
                            }
                        }
                        HorizontalDivider(thickness = 1.dp, color = scheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    stringResource(R.string.settings_reset_title),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = scheme.error,
                                )
                                Text(
                                    stringResource(R.string.settings_reset_subtitle),
                                    fontSize = 12.sp,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(scheme.error.copy(alpha = 0.12f))
                                    .border(1.dp, scheme.outlineVariant, CircleShape)
                                    .clickable { showResetConfirm = true }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    stringResource(R.string.action_delete),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section > Developer support
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(R.string.settings_support),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onBackground,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                TrackifyCard(onClick = { showQris = true }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.settings_support_title),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = scheme.onSurface,
                            )
                            Text(
                                stringResource(R.string.settings_support_subtitle),
                                fontSize = 12.sp,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                        Text("\u203A", fontSize = 20.sp, color = scheme.onSurfaceVariant)
                    }
                }
                TrackifyCard {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            stringResource(R.string.settings_credits),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface,
                        )
                        Text("Drezvolx", fontSize = 14.sp, color = scheme.onSurface)
                        Text(
                            stringResource(R.string.settings_app_version, appVersion),
                            fontSize = 12.sp,
                            color = scheme.onSurfaceVariant,
                        )
                        Text("https://github.com/drezvolx", fontSize = 12.sp, color = scheme.onSurfaceVariant)
                        TrackifyTextButton(onClick = { openExternalUrl(context, "https://github.com/drezvolx") }) {
                            Text(stringResource(R.string.action_open_github))
                        }
                        Text(
                            "https://discord.com/users/1182612195419369562",
                            fontSize = 12.sp,
                            color = scheme.onSurfaceVariant,
                        )
                        TrackifyTextButton(
                            onClick = {
                                openExternalUrl(context, "https://discord.com/users/1182612195419369562")
                            },
                        ) { Text(stringResource(R.string.action_open_discord)) }
                    }
                }
            }
        }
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

    if (showQris) {
        TrackifyDialog(
            onDismissRequest = { showQris = false },
            title = { Text(stringResource(R.string.settings_support_title)) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Image(
                        painter = painterResource(R.drawable.qris_support),
                        contentDescription = stringResource(R.string.settings_qris_desc),
                        modifier = Modifier
                            .size(300.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Fit,
                    )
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
private fun MockupStepperRow(title: String, subtitle: String, valueText: String, onDec: () -> Unit, onInc: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = scheme.onSurface)
            Text(subtitle, fontSize = 12.sp, color = scheme.onSurfaceVariant)
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(scheme.surfaceVariant)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(scheme.surface)
                    .border(1.dp, scheme.outlineVariant, RoundedCornerShape(9.dp))
                    .clickable(onClick = onDec),
                contentAlignment = Alignment.Center,
            ) {
                Text("\u2212", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
            }
            Text(
                text = valueText,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 82.dp),
            )
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(scheme.surface)
                    .border(1.dp, scheme.outlineVariant, RoundedCornerShape(9.dp))
                    .clickable(onClick = onInc),
                contentAlignment = Alignment.Center,
            ) {
                Text("+", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
            }
        }
    }
}
