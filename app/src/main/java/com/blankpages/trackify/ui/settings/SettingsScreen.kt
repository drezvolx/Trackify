package com.blankpages.trackify.ui.settings

import android.Manifest
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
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
import com.blankpages.trackify.ui.guide.AppGuideDialog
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
    courierName: String = "",
    logisticsProvider: String = "",
    onUpdateCourierProfile: (String, String) -> Unit = { _, _ -> },
    onClearPhotoCache: ((Int) -> Unit) -> Unit = {},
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
    var courierNameText by rememberSaveable(courierName) { mutableStateOf(courierName) }
    var logisticsText by rememberSaveable(logisticsProvider) { mutableStateOf(logisticsProvider) }
    var photoStorageSize by remember { mutableStateOf(LocationPhotoStore.getStorageSize(context)) }
    var showGuide by remember { mutableStateOf(false) }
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
                        var rateInputText by rememberSaveable(defaultRate) { mutableStateOf(defaultRate.toLong().toString()) }
                        var bonusInputText by rememberSaveable(defaultBonus) { mutableStateOf(defaultBonus.toLong().toString()) }
                        var targetInputText by rememberSaveable(targetAmount) { mutableStateOf(targetAmount.toLong().toString()) }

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
                        HorizontalDivider(thickness = 1.dp, color = scheme.outlineVariant)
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
                        HorizontalDivider(thickness = 1.dp, color = scheme.outlineVariant)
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

        // Section > Courier Operational Profile
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(R.string.settings_section_profile),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onBackground,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                TrackifyCard {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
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
                                        onClearPhotoCache { count ->
                                            photoStorageSize = LocationPhotoStore.getStorageSize(context)
                                            cachedCount = LocationPhotoStore.cachedCount()
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.settings_cache_cleared),
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        }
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

        // Section > Help & Guide
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(R.string.settings_section_help),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onBackground,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                TrackifyCard(onClick = { showGuide = true }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.settings_app_guide),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = scheme.onSurface,
                            )
                            Text(
                                stringResource(R.string.guide_slide1_title),
                                fontSize = 12.sp,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                        Text("\u203A", fontSize = 20.sp, color = scheme.onSurfaceVariant)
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
                AuthorProfileCard(
                    appVersion = appVersion,
                    onOpenQris = { showQris = true },
                    onOpenGithub = { openExternalUrl(context, "https://github.com/drezvolx") },
                    onOpenDiscord = { openExternalUrl(context, "https://discord.com/users/1182612195419369562") },
                )
            }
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
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = scheme.onSurface)
            Text(subtitle, fontSize = 12.sp, color = scheme.onSurfaceVariant)
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = {
                    onCommit()
                    keyboardController?.hide()
                    focusManager.clearFocus()
                },
            ),
            colors = trackifyFieldColors(),
            modifier = Modifier.widthIn(max = 120.dp),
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

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = scheme.surface,
        border = BorderStroke(1.dp, scheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color.Gray),
                    )
                    Text(
                        "Available for Open Source",
                        fontSize = 12.sp,
                        color = scheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = scheme.surfaceVariant,
                ) {
                    Text(
                        "v$appVersion",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(scheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    if (avatarBitmap != null) {
                        androidx.compose.foundation.Image(
                            bitmap = avatarBitmap,
                            contentDescription = "GitHub Avatar",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    } else {
                        Text(
                            "DX",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onPrimaryContainer,
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                    Text(
                        "Drezvolx (dre)",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                    )
                    Text(
                        "Android Developer & Open Source Creator",
                        fontSize = 13.sp,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenQris),
                    shape = RoundedCornerShape(14.dp),
                    color = scheme.primary,
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "QRIS Support",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onPrimary,
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, scheme.outlineVariant, RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenGithub),
                    shape = RoundedCornerShape(14.dp),
                    color = scheme.surfaceVariant.copy(alpha = 0.6f),
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "GitHub Profile",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface,
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, scheme.outlineVariant, RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenDiscord),
                shape = RoundedCornerShape(14.dp),
                color = scheme.secondaryContainer.copy(alpha = 0.3f),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Connect on Discord (@drezvolx)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = scheme.onSecondaryContainer,
                    )
                    Text("›", fontSize = 16.sp, color = scheme.onSecondaryContainer)
                }
            }
        }
    }
}
