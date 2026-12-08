package com.blankpages.trackify
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.blankpages.trackify.data.performance.PerformanceRuntime
import com.blankpages.trackify.navigation.FrostedBottomBar
import com.blankpages.trackify.navigation.TrackifyNavigator
import com.blankpages.trackify.navigation.TrackifyTab
import com.blankpages.trackify.navigation.WideBar
import com.blankpages.trackify.performance.FrameHealthMonitor
import com.blankpages.trackify.ui.TrackifyUiState
import com.blankpages.trackify.ui.TrackifyViewModel
import com.blankpages.trackify.ui.home.HomeScreen
import com.blankpages.trackify.ui.locations.LocationsScreen
import com.blankpages.trackify.ui.message
import com.blankpages.trackify.ui.notes.NotesScreen
import com.blankpages.trackify.ui.onboarding.OnboardingScreen
import com.blankpages.trackify.ui.settings.SettingsScreen
import com.blankpages.trackify.ui.spreadsheet.SpreadsheetScreen
import com.blankpages.trackify.ui.theme.LocalTrackifyDarkTheme
import com.blankpages.trackify.ui.theme.PinnedBottomScaffold
import com.blankpages.trackify.ui.theme.TrackifyColors
import com.blankpages.trackify.ui.theme.TrackifyTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlin.math.roundToInt

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val vm: TrackifyViewModel by viewModels()

    /** App version read from the manifest; BuildConfig is intentionally not enabled. */
    private val appVersion: String by lazy {
        runCatching {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(packageName, 0).versionName ?: "-"
        }.getOrDefault("-")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
        )
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }

        com.blankpages.trackify.update.ApkInstaller.resumePendingInstall(applicationContext)
        setContent {
            val state by vm.uiState.collectAsState()

            // TPG > Track frames only while the Activity is in the foreground.
            LifecycleEventEffect(Lifecycle.Event.ON_START) {
                FrameHealthMonitor.start(PerformanceRuntime.governor)
            }
            LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
                FrameHealthMonitor.stop()
            }
            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                vm.syncCurrentDate()
            }

            // Theme & System bar > Follow the device via SystemBarStyle.auto.
            TrackifyTheme {
                if (!state.settings.onboardingDone) {
                    OnboardingScreen(
                        onFinish = { name, logistics, rate, target, reminder ->
                            vm.completeOnboarding(name, logistics, rate, target, reminder)
                        },
                    )
                } else {
                    val stateHolder = rememberSaveableStateHolder()
                    val scheme = MaterialTheme.colorScheme
                    val navController = rememberNavController()
                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val currentRoute = navBackStackEntry?.destination?.route
                    val currentTab = currentRoute?.let { route -> TrackifyTab.entries.firstOrNull { it.name == route } }
                        ?: TrackifyTab.HOME

                    var inSettings by rememberSaveable { mutableStateOf(false) }
                    var scrollToTopTick by remember { mutableStateOf(0) }

                    fun navigateToTab(tab: TrackifyTab) = TrackifyNavigator.navigateToTab(navController, tab)
                    fun scrollToTop(tab: TrackifyTab) {
                        scrollToTopTick += 1
                    }

                    BackHandler(inSettings) {
                        inSettings = false
                    }
                    BackHandler(!inSettings && currentTab != TrackifyTab.HOME) {
                        TrackifyNavigator.navigateToTab(navController, TrackifyTab.HOME)
                    }

                    PinnedBottomScaffold(
                        // Insets > Edge-to-edge; screens handle top inset so blur can draw behind status bar.
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        bottomBar = {
                            if (!inSettings) {
                                val isWide = LocalConfiguration.current.screenWidthDp >= 600
                                val onSelect: (TrackifyTab) -> Unit = { tab ->
                                    TrackifyNavigator.onTabTapped(
                                        navController = navController,
                                        tab = tab,
                                        isSelected = tab == currentTab,
                                        scrollToTop = { scrollToTop(tab) },
                                    )
                                }
                                if (isWide) {
                                    WideBar(
                                        currentTab = currentTab,
                                        onSelectTab = onSelect,
                                        onReselect = { scrollToTop(it) },
                                    )
                                } else {
                                    FrostedBottomBar(
                                        currentTab = currentTab,
                                        onSelectTab = onSelect,
                                        onReselect = { scrollToTop(it) },
                                    )
                                }
                            }
                        },
                    ) { padding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    start = padding.calculateStartPadding(LocalLayoutDirection.current),
                                    top = padding.calculateTopPadding(),
                                    end = padding.calculateEndPadding(LocalLayoutDirection.current),
                                ),
                        ) {
                            if (inSettings) {
                                val breakdown = com.blankpages.trackify.domain.TrackifyEngine.computePeriodBreakdown(
                                    state.currentMonthLogs,
                                    state.currentMonthSummary.totalWorkingDays,
                                )
                                val period1Amount = breakdown.p1NetIncome * 0.5
                                val period2Amount = breakdown.p2NetIncome + (breakdown.p1NetIncome * 0.5)
                                SettingsScreen(
                                    defaultRate = state.defaultRate,
                                    defaultBonus = state.settings.defaultBonus,
                                    targetAmount = state.settings.targetAmount,
                                    monthlyIncome = state.currentMonthSummary.totalNetIncome,
                                    period1Amount = period1Amount,
                                    period2Amount = period2Amount,
                                    dailyReminderEnabled = state.settings.dailyReminderEnabled,
                                    updateNotificationsEnabled = state.settings.updateNotificationsEnabled,
                                    autoBackupEnabled = state.settings.autoBackupEnabled,
                                    autoBackupStatus = state.settings.autoBackupStatus,
                                    wageMode = state.settings.wageMode,
                                    flatDailyAmount = state.settings.flatDailyAmount,
                                    wagePeriod = state.settings.wagePeriod,
                                    paydayDate = state.settings.paydayDate,
                                    reminderTime = state.settings.reminderTime,
                                    lastBackupTimestamp = state.settings.lastBackupTimestamp,
                                    appVersion = appVersion,
                                    onBack = {
                                        inSettings = false
                                    },
                                    onUpdateRate = vm::updateDefaultRate,
                                    onUpdateBonus = vm::updateDefaultBonus,
                                    onUpdateTarget = vm::updateTargetAmount,
                                    onToggleReminder = vm::setDailyReminder,
                                    onToggleUpdateNotifications = vm::setUpdateNotificationsEnabled,
                                    onToggleAutoBackup = vm::setAutoBackupEnabled,
                                    onUpdateWageMode = vm::updateWageMode,
                                    onUpdateFlatDailyAmount = vm::updateFlatDailyAmount,
                                    onUpdateWagePeriod = vm::updateWagePeriod,
                                    onUpdatePaydayDate = vm::updatePaydayDate,
                                    onUpdateReminderTime = vm::updateReminderTime,
                                    onExportCsv = vm::exportCsvForMonth,
                                    onBackupData = vm::exportBackup,
                                    onInspectBackup = vm::inspectBackup,
                                    onRestoreBackup = vm::restoreBackup,
                                    courierName = state.settings.courierName,
                                    logisticsProvider = state.settings.logisticsProvider,
                                    onUpdateCourierProfile = vm::updateCourierProfile,
                                    onClearPhotoCache = vm::clearUnusedPhotoCache,
                                    onResetData = {
                                        vm.resetAllData { result ->
                                            Toast.makeText(
                                                this@MainActivity,
                                                result.message(this@MainActivity),
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        }
                                    },
                                )
                            } else {
                                NavHost(navController = navController, startDestination = TrackifyTab.HOME.name) {
                                    for (tab in TrackifyTab.entries) {
                                        composable(tab.name) {
                                            stateHolder.SaveableStateProvider(tab.name) {
                                                TabContent(
                                                    tab = tab,
                                                    state = state,
                                                    onOpenSettings = { inSettings = true },
                                                    onNavigateTab = ::navigateToTab,
                                                    vm = vm,
                                                    appVersion = appVersion,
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
    }
}

@Composable
private fun TabContent(
    tab: TrackifyTab,
    state: TrackifyUiState,
    onOpenSettings: () -> Unit,
    onNavigateTab: (TrackifyTab) -> Unit,
    vm: TrackifyViewModel,
    appVersion: String,
) {
    when (tab) {
        TrackifyTab.HOME -> HomeScreen(
            todayLog = state.todayLog,
            monthlyLogs = state.currentMonthLogs,
            summary = state.currentMonthSummary,
            savedLocations = state.locations,
            notes = state.notes,
            targetAmount = state.settings.targetAmount,
            wageMode = state.settings.wageMode,
            flatDailyAmount = state.settings.flatDailyAmount,
            wagePeriod = state.settings.wagePeriod,
            paydayDate = state.settings.paydayDate,
            appVersion = appVersion,
            latestRelease = state.latestRelease,
            checkingRelease = state.checkingRelease,
            onCheckUpdate = vm::checkForUpdate,
            onOpenSettings = onOpenSettings,
            onOpenRekap = { onNavigateTab(TrackifyTab.REKAP) },
            onOpenLocations = { onNavigateTab(TrackifyTab.LOKASI) },
            onOpenNotes = { onNavigateTab(TrackifyTab.CATATAN) },
            onUpdateTodayLog = vm::upsertLog,
            onShiftDate = vm::shiftDate,
            onQuickNote = { title, content ->
                vm.upsertNote(
                    com.blankpages.trackify.domain.CourierNote(
                        title = title,
                        content = content,
                        updatedAt = java.time.LocalDate.now().toString(),
                    ),
                )
            },
        )

        TrackifyTab.REKAP -> SpreadsheetScreen(
            todayLog = state.todayLog,
            yesterdayRemaining = state.yesterdayRemaining,
            defaultRate = state.defaultRate,
            selectedMonth = state.selectedMonth,
            monthlyLogs = state.monthlyLogs,
            summary = state.summary,
            targetAmount = state.settings.targetAmount,
            wageMode = state.settings.wageMode,
            flatDailyAmount = state.settings.flatDailyAmount,
            wagePeriod = state.settings.wagePeriod,
            onUpdateTarget = vm::updateTargetAmount,
            onShiftMonth = vm::shiftMonth,
            onCarryoverYesterday = vm::carryoverYesterdayRemaining,
            onExportCsv = vm::exportMonthlyCsv,
            onUpdateLog = vm::upsertLog,
            onDeleteLog = vm::deleteLog,
        )

        TrackifyTab.LOKASI -> LocationsScreen(
            locations = state.locations,
            favoriteLocationIds = state.favoriteLocationIds,
            onSaveLocation = vm::saveLocation,
            onDeleteLocation = vm::deleteLocation,
            onToggleFavorite = vm::toggleFavoriteLocation,
        )

        TrackifyTab.CATATAN -> NotesScreen(
            notes = state.notes,
            locations = state.locations,
            notePhotos = state.notePhotos,
            onSaveNote = { note, isNew, paths ->
                vm.upsertNote(if (isNew) note.copy(id = 0) else note, paths)
            },
            onDeleteNote = { note -> vm.deleteNote(note, state.notePhotos[note.id].orEmpty()) },
            onResolveNotes = vm::resolveNotes,
            onDeleteNotes = { notes -> vm.deleteNotes(notes, state.notePhotos) },
        )
    }
}
