package com.blankpages.trackify.ui

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.blankpages.trackify.data.MAX_PHOTOS_PER_NOTE
import com.blankpages.trackify.data.TrackifyRepository
import com.blankpages.trackify.data.notification.DailyReminderScheduler
import com.blankpages.trackify.domain.BackupPayload
import com.blankpages.trackify.domain.CourierNote
import com.blankpages.trackify.domain.DailyLog
import com.blankpages.trackify.domain.EngineResult
import com.blankpages.trackify.domain.MonthlySummary
import com.blankpages.trackify.domain.NotePhoto
import com.blankpages.trackify.domain.ReminderTime
import com.blankpages.trackify.domain.SavedLocation
import com.blankpages.trackify.domain.TrackifyEngine
import com.blankpages.trackify.domain.WageMode
import com.blankpages.trackify.domain.WagePeriod
import com.blankpages.trackify.domain.toWageSummary
import com.blankpages.trackify.update.ReleaseInfo
import com.blankpages.trackify.update.ReleaseUpdateChecker
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Immutable
data class AppSettings(
    /** Legacy: still read for backup compatibility, but not used for theming. */
    val themeMode: Int = 0,
    val defaultBonus: Double = 0.0,
    val targetAmount: Double = 3_600_000.0,
    val dailyReminderEnabled: Boolean = true,
    val wageMode: WageMode = WageMode.PER_PACKAGE,
    val flatDailyAmount: Double = 2_500.0,
    val wagePeriod: WagePeriod = WagePeriod.MONTHLY,
    val paydayDate: Int = 25,
    val reminderTime: ReminderTime = ReminderTime.DEFAULT,
    val lastBackupTimestamp: Long = 0L,
    val courierName: String = "",
    val logisticsProvider: String = "",
)

@Immutable
data class TrackifyUiState(
    val defaultRate: Double = 2500.0,
    val settings: AppSettings = AppSettings(),
    val selectedMonth: YearMonth = YearMonth.now(),
    val todayLog: DailyLog = DailyLog(date = LocalDate.now().toString()),
    val yesterdayRemaining: Int = 0,
    /** Log for the month currently open in the Rekap tab. */
    val monthlyLogs: List<DailyLog> = emptyList(),
    val summary: MonthlySummary = MonthlySummary(),
    /** Log for the current month, always this month (for Beranda), regardless of the month selected in Rekap. */
    val currentMonthLogs: List<DailyLog> = emptyList(),
    val currentMonthSummary: MonthlySummary = MonthlySummary(),
    val locations: List<SavedLocation> = emptyList(),
    val favoriteLocationIds: Set<Int> = emptySet(),
    val notes: List<CourierNote> = emptyList(),
    /** Photo path per note id, already sorted. */
    val notePhotos: Map<Int, List<String>> = emptyMap(),
    val activeNotesCount: Int = 0,
    /** Latest GitHub release; `null` means not checked yet or failed. */
    val latestRelease: ReleaseInfo? = null,
    val checkingRelease: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TrackifyViewModel @Inject constructor(private val repository: TrackifyRepository, app: Application) :
    AndroidViewModel(app) {

    private fun readSettings() = repository.readSettings().let { saved ->
        AppSettings(
            themeMode = saved.themeMode,
            defaultBonus = saved.defaultBonus,
            targetAmount = saved.targetAmount,
            dailyReminderEnabled = saved.dailyReminderEnabled,
            wageMode = saved.wageMode,
            flatDailyAmount = saved.flatDailyAmount,
            wagePeriod = saved.wagePeriod,
            paydayDate = saved.paydayDate,
            reminderTime = saved.reminderTime,
            lastBackupTimestamp = saved.lastBackupTimestamp,
            courierName = saved.courierName,
            logisticsProvider = saved.logisticsProvider,
        )
    }

    // Startup > Single prefs snapshot; avoid repeated SharedPreferences reads.
    private val initialSettings = readSettings()
    private val initialDefaultRate = repository.defaultRate

    init {
        // Alarm > Schedule off-main so binder calls do not block the first frame.
        viewModelScope.launch(Dispatchers.Default) {
            DailyReminderScheduler.schedule(app, initialSettings.dailyReminderEnabled)
        }
    }

    private val currentDateFlow = MutableStateFlow(LocalDate.now().toString())
    private val selectedMonthFlow = MutableStateFlow(YearMonth.now())
    private val defaultRateFlow = MutableStateFlow(initialDefaultRate)
    private val settingsFlow = MutableStateFlow(initialSettings)
    private val overrideTodayLogFlow = MutableStateFlow<DailyLog?>(null)
    private val latestReleaseFlow = MutableStateFlow<ReleaseInfo?>(null)
    private val checkingReleaseFlow = MutableStateFlow(false)
    private val favoriteLocationIdsFlow = MutableStateFlow(repository.favoriteLocationIds)

    private val todayDbLogFlow: Flow<DailyLog> = currentDateFlow
        .flatMapLatest { dateStr ->
            repository.logByDate(dateStr).map { existing ->
                (
                    existing ?: DailyLog(
                        date = dateStr,
                        ratePerPackage = repository.defaultRate,
                        bonus = repository.readSettings().defaultBonus,
                    )
                    ).sanitized()
            }
        }
        .distinctUntilChanged()

    private val activeTodayLogFlow: Flow<DailyLog> = combine(
        todayDbLogFlow,
        overrideTodayLogFlow,
    ) { dbLog, override ->
        when {
            override == null -> dbLog

            override.date != dbLog.date -> dbLog

            dbLog.isWorkingDay == override.isWorkingDay &&
                dbLog.packagesCarried == override.packagesCarried &&
                dbLog.packagesDelivered == override.packagesDelivered -> dbLog

            else -> override.sanitized()
        }
    }.distinctUntilChanged()

    private val currentMonthLogsFlow: Flow<List<DailyLog>> = currentDateFlow
        .map { it.take(7) }
        .distinctUntilChanged()
        .flatMapLatest { ym -> repository.logsByMonth(ym) }
        .distinctUntilChanged()

    private val selectedMonthLogsFlow: Flow<List<DailyLog>> = selectedMonthFlow
        .flatMapLatest { ym -> repository.logsByMonth(ym.toString()) }
        .distinctUntilChanged()

    val uiState: StateFlow<TrackifyUiState> = combine(
        defaultRateFlow,
        selectedMonthFlow,
        activeTodayLogFlow,
        selectedMonthLogsFlow,
        repository.allLocations().distinctUntilChanged(),
        repository.allNotes().distinctUntilChanged(),
        settingsFlow,
        currentMonthLogsFlow,
        repository.allNotePhotos().distinctUntilChanged(),
        latestReleaseFlow,
        checkingReleaseFlow,
        favoriteLocationIdsFlow,
    ) { args ->
        val rate = args[0] as Double
        val month = args[1] as YearMonth
        val today = args[2] as DailyLog

        val settings = args[6] as AppSettings

        @Suppress("UNCHECKED_CAST")
        val logs = (args[3] as List<DailyLog>).map { it.sanitized() }
        val sum = logs.toWageSummary(settings.wageMode, settings.flatDailyAmount)

        @Suppress("UNCHECKED_CAST")
        val locs = args[4] as List<SavedLocation>

        @Suppress("UNCHECKED_CAST")
        val notesList = args[5] as List<CourierNote>

        @Suppress("UNCHECKED_CAST")
        val nowLogs = (args[7] as List<DailyLog>).map { it.sanitized() }

        @Suppress("UNCHECKED_CAST")
        val photos = (args[8] as List<NotePhoto>).groupBy({ it.noteId }, { it.path })
            .mapValues { entry -> entry.value.take(MAX_PHOTOS_PER_NOTE) }
        val latestRelease = args[9] as ReleaseInfo?
        val checkingRelease = args[10] as Boolean

        @Suppress("UNCHECKED_CAST")
        val favoriteIds = args[11] as Set<Int>

        val todayDate = runCatching { LocalDate.parse(today.date) }.getOrDefault(LocalDate.now())
        val yesterdayStr = todayDate.minusDays(1).toString()
        val yLog = nowLogs.find { it.date == yesterdayStr } ?: logs.find { it.date == yesterdayStr }
        val yRem = if (yLog != null && yLog.isWorkingDay) yLog.remainingPackages else 0
        val activeNotes = notesList.count { !it.isResolved }

        TrackifyUiState(
            defaultRate = rate,
            settings = settings,
            selectedMonth = month,
            todayLog = today,
            yesterdayRemaining = yRem,
            monthlyLogs = logs,
            summary = sum,
            currentMonthLogs = nowLogs,
            currentMonthSummary = nowLogs.toWageSummary(settings.wageMode, settings.flatDailyAmount),
            locations = locs,
            favoriteLocationIds = favoriteIds,
            notes = notesList,
            notePhotos = photos,
            activeNotesCount = activeNotes,
            latestRelease = latestRelease,
            checkingRelease = checkingRelease,
        )
    }.distinctUntilChanged().flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TrackifyUiState(
            defaultRate = initialDefaultRate,
            settings = initialSettings,
        ),
    )

    // Section > Dates & months

    fun syncCurrentDate() {
        val nowStr = LocalDate.now().toString()
        if (currentDateFlow.value != nowStr) {
            overrideTodayLogFlow.value = null
            currentDateFlow.value = nowStr
        }
    }

    fun shiftDate(days: Long) {
        val curr = runCatching { LocalDate.parse(currentDateFlow.value) }.getOrDefault(LocalDate.now())
        val next = curr.plusDays(days).toString()
        overrideTodayLogFlow.value = null
        currentDateFlow.value = next
    }

    // Section > Update checker

    /** Called from Home. One request per tap; the result is read in the UI dialog. */
    fun checkForUpdate() {
        if (checkingReleaseFlow.value) return
        viewModelScope.launch {
            checkingReleaseFlow.value = true
            val release = withContext(Dispatchers.IO) { ReleaseUpdateChecker.fetchLatest() }
            latestReleaseFlow.value = release
            checkingReleaseFlow.value = false
        }
    }

    fun shiftMonth(deltaMonths: Long) {
        selectedMonthFlow.value = selectedMonthFlow.value.plusMonths(deltaMonths)
    }

    // Section > Settings

    fun updateDefaultRate(newRate: Double) {
        val clean = newRate.coerceAtLeast(0.0)
        repository.setDefaultRate(clean)
        defaultRateFlow.value = clean
    }

    fun updateDefaultBonus(newBonus: Double) {
        repository.setDefaultBonus(newBonus)
        settingsFlow.value = settingsFlow.value.copy(defaultBonus = repository.readSettings().defaultBonus)
    }

    fun updateTargetAmount(newTarget: Double) {
        repository.setTargetAmount(newTarget)
        settingsFlow.value = settingsFlow.value.copy(targetAmount = repository.readSettings().targetAmount)
    }

    fun setDailyReminder(enabled: Boolean) {
        repository.setDailyReminder(enabled)
        settingsFlow.value = settingsFlow.value.copy(dailyReminderEnabled = enabled)
        viewModelScope.launch(Dispatchers.Default) {
            DailyReminderScheduler.schedule(getApplication(), enabled)
        }
    }

    fun updateReminderTime(time: ReminderTime) {
        repository.setReminderTime(time)
        settingsFlow.value = settingsFlow.value.copy(reminderTime = time)
        viewModelScope.launch(Dispatchers.Default) {
            // The scheduler reads the time from prefs, so the old alarm is replaced automatically.
            DailyReminderScheduler.schedule(getApplication(), settingsFlow.value.dailyReminderEnabled)
        }
    }

    fun updateWageMode(mode: WageMode) {
        repository.setWageMode(mode)
        settingsFlow.value = settingsFlow.value.copy(wageMode = mode)
    }

    fun updateFlatDailyAmount(value: Double) {
        repository.setFlatDailyAmount(value)
        settingsFlow.value = settingsFlow.value.copy(flatDailyAmount = repository.readSettings().flatDailyAmount)
    }

    fun updateWagePeriod(period: WagePeriod) {
        repository.setWagePeriod(period)
        settingsFlow.value = settingsFlow.value.copy(wagePeriod = period)
    }

    fun updatePaydayDate(value: Int) {
        repository.setPaydayDate(value)
        settingsFlow.value = settingsFlow.value.copy(paydayDate = repository.readSettings().paydayDate)
    }

    fun updateCourierProfile(name: String, provider: String) {
        repository.setCourierProfile(name, provider)
        settingsFlow.value = settingsFlow.value.copy(
            courierName = name,
            logisticsProvider = provider,
        )
    }

    fun clearUnusedPhotoCache(onDone: (Int) -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            val locPhotos = repository.dumpLocations().mapNotNull { it.photoPath.takeIf { p -> p.isNotBlank() } }
            val notePhotos = repository.dumpNotePhotos().map { it.path }
            val active = (locPhotos + notePhotos).toSet()
            val deleted = com.blankpages.trackify.ui.locations.LocationPhotoStore.cleanUnusedPhotos(getApplication(), active)
            withContext(Dispatchers.Main) {
                onDone(deleted)
            }
        }
    }

    // Section > Daily logs

    fun upsertLog(log: DailyLog) {
        val clean = log.sanitized()
        if (clean.date == currentDateFlow.value) {
            overrideTodayLogFlow.value = clean
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.upsertLog(clean)
            // State > Skip equal DB re-emits so pending updates are not overwritten.
            if (overrideTodayLogFlow.value == clean) {
                overrideTodayLogFlow.value = null
            }
        }
    }

    fun deleteLog(log: DailyLog) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteLog(log)
        }
    }

    fun carryoverYesterdayRemaining() {
        val rem = uiState.value.yesterdayRemaining
        if (rem <= 0) return
        val current = uiState.value.todayLog
        upsertLog(
            current.copy(
                isWorkingDay = true,
                packagesCarried = current.packagesCarried + rem,
            ),
        )
    }

    // Section > Locations & notes

    fun saveLocation(location: SavedLocation, isEdit: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveLocation(location, isEdit)
        }
    }

    fun deleteLocation(location: SavedLocation) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteLocation(location)
            favoriteLocationIdsFlow.value = repository.favoriteLocationIds
        }
    }

    fun toggleFavoriteLocation(locationId: Int) {
        favoriteLocationIdsFlow.value = repository.toggleFavoriteLocation(locationId)
    }

    fun upsertNote(note: CourierNote, photoPaths: List<String> = emptyList()) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.upsertNoteWithPhotos(note, photoPaths)
        }
    }

    fun deleteNote(note: CourierNote, photoPaths: List<String> = emptyList()) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteNoteWithPhotos(note, photoPaths)
        }
    }

    fun resolveNotes(notes: List<CourierNote>) {
        if (notes.isEmpty()) return
        val today = LocalDate.now().toString()
        viewModelScope.launch(Dispatchers.IO) {
            repository.upsertNotesBatch(notes.map { it.copy(isResolved = true, updatedAt = today) })
        }
    }

    fun deleteNotes(notes: List<CourierNote>, photosByNote: Map<Int, List<String>>) {
        if (notes.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteNotesWithPhotos(notes, photosByNote)
        }
    }

    // Section > Export, backup & reset

    fun exportMonthlyCsv(uri: Uri, onResult: (DataTaskResult) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val csv = TrackifyEngine.encodeMonthlyCsv(uiState.value.monthlyLogs)
                if (writeText(uri, csv)) DataTaskResult.CsvExported else DataTaskResult.CsvExportFailed
            }
            onResult(result)
        }
    }

    fun exportCsvForMonth(uri: Uri, month: YearMonth, onResult: (DataTaskResult) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val prefix = month.toString()
                val logs = repository.dumpLogs().filter { it.date.startsWith(prefix) }
                val ok = writeText(uri, TrackifyEngine.encodeMonthlyCsv(logs))
                if (ok) DataTaskResult.CsvExported else DataTaskResult.CsvExportFailed
            }
            onResult(result)
        }
    }

    /** Called from Dispatchers.IO; UI callbacks are still delivered on the main dispatcher. */
    private fun writeText(uri: Uri, text: String): Boolean = runCatching {
        getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
            out.write(text.toByteArray(Charsets.UTF_8))
        } != null
    }.getOrDefault(false)

    fun exportBackup(uri: Uri, onResult: (DataTaskResult) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                // Backup > Export all data, not only the open month.
                val payload = BackupPayload(
                    logs = repository.dumpLogs(),
                    locations = repository.dumpLocations(),
                    notes = repository.dumpNotes(),
                    notePhotos = repository.dumpNotePhotos(),
                    settings = repository.readBackupSettings(),
                )
                when (val res = TrackifyEngine.encodeBackup(LocalDate.now().toString(), payload)) {
                    is EngineResult.Ok ->
                        if (writeText(uri, res.value)) {
                            val now = System.currentTimeMillis()
                            repository.setLastBackupTimestamp(now)
                            settingsFlow.value = settingsFlow.value.copy(lastBackupTimestamp = now)
                            DataTaskResult.BackupExported
                        } else {
                            DataTaskResult.BackupExportFailed
                        }

                    is EngineResult.Err -> DataTaskResult.BackupExportFailed
                }
            }
            onResult(result)
        }
    }

    fun importBackup(uri: Uri, onResult: (DataTaskResult) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val raw = runCatching {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                        it.readText()
                    }
                }.getOrNull()
                if (raw.isNullOrBlank()) {
                    DataTaskResult.BackupUnreadable
                } else {
                    when (val decoded = TrackifyEngine.decodeBackup(raw, LocalDate.now().toString())) {
                        is EngineResult.Ok -> {
                            repository.restoreSnapshot(decoded.value)
                            repository.restoreBackupSettings(decoded.value.settings)
                            overrideTodayLogFlow.value = null
                            defaultRateFlow.value = repository.defaultRate
                            settingsFlow.value = readSettings()
                            DailyReminderScheduler.schedule(
                                getApplication(),
                                settingsFlow.value.dailyReminderEnabled,
                            )
                            DataTaskResult.BackupRestored(decoded.value.logs.size)
                        }

                        is EngineResult.Err -> DataTaskResult.BackupRestoreFailed(decoded.message)
                    }
                }
            }
            onResult(result)
        }
    }

    fun resetAllData(onResult: (DataTaskResult) -> Unit = {}) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    repository.clearAllData()
                    repository.resetPreferences()
                    overrideTodayLogFlow.value = null
                    defaultRateFlow.value = repository.defaultRate
                    settingsFlow.value = readSettings()
                    favoriteLocationIdsFlow.value = emptySet()
                    DailyReminderScheduler.schedule(
                        getApplication(),
                        settingsFlow.value.dailyReminderEnabled,
                    )
                }.fold(
                    onSuccess = { DataTaskResult.DataReset },
                    onFailure = { DataTaskResult.DataResetFailed(it.message) },
                )
            }
            onResult(result)
        }
    }
}
