package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.ActivityEntity
import com.example.data.model.CompletionStatus
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SmartPlannerScreen
import com.example.ui.screens.TimetableCreatorScreen
import com.example.ui.screens.WeeklyCalendarScreen
import com.example.ui.theme.MyDayTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object Routes {
    const val DASHBOARD = "dashboard"
    const val WEEKLY = "weekly"
    const val PLANNER = "planner"
    const val ANALYTICS = "analytics"
    const val SETTINGS = "settings"
    const val CREATOR = "creator"
}

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val mainTabs = listOf(
    NavTab(Routes.DASHBOARD, "Today", Icons.Rounded.Today, Icons.Outlined.Today, "nav_today"),
    NavTab(Routes.WEEKLY, "Week", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_week"),
    NavTab(Routes.PLANNER, "Planner", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_planner"),
    NavTab(Routes.ANALYTICS, "Stats", Icons.Rounded.Insights, Icons.Outlined.Insights, "nav_stats"),
    NavTab(Routes.SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
)

@Composable
fun MyDayAppRoot(viewModel: MyDayViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val plannerParams by viewModel.plannerParams.collectAsStateWithLifecycle()
    val generatedPlan by viewModel.generatedPlan.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    var editingActivity by remember { mutableStateOf<ActivityEntity?>(null) }

    // Refresh OxygenOS / permission diagnostics whenever user returns from system settings
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshDeviceStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Snackbar feedback
    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    // Runtime notification permission launcher (Android 13+)
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.refreshDeviceStatus()
    }

    // Zero-permission SAF Backup / Restore / CSV launchers
    val backupJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.buildBackupJson()
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                        true
                    }.getOrDefault(false)
                }
                snackbarHostState.showSnackbar(
                    if (ok) "Backup saved successfully" else "Could not write backup file"
                )
            }
        }
    }

    val restoreJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                }
                if (!text.isNullOrBlank()) {
                    viewModel.restoreFromJson(text)
                } else {
                    snackbarHostState.showSnackbar("Could not read backup file")
                }
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val csv = viewModel.buildExportCsv()
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(csv.toByteArray(Charsets.UTF_8))
                        }
                        true
                    }.getOrDefault(false)
                }
                snackbarHostState.showSnackbar(
                    if (ok) "CSV timetable exported" else "Could not export CSV file"
                )
            }
        }
    }

    MyDayTheme(themeMode = state.settings.themeMode) {
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: Routes.DASHBOARD
        val showChrome = currentRoute != Routes.CREATOR
        val showFab = currentRoute == Routes.DASHBOARD || currentRoute == Routes.WEEKLY

        fun navigateTab(route: String) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        fun openCreator(activity: ActivityEntity?) {
            editingActivity = activity
            navController.navigate(Routes.CREATOR)
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                floatingActionButton = {
                    if (showFab) {
                        FloatingActionButton(
                            onClick = { openCreator(null) },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_quick_add")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Quick add activity"
                            )
                        }
                    }
                },
                bottomBar = {
                    if (showChrome && !useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            mainTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (showChrome && useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            mainTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = Routes.DASHBOARD,
                        enterTransition = { fadeIn() },
                        exitTransition = { fadeOut() },
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(Routes.DASHBOARD) {
                            DashboardScreen(
                                state = state,
                                onToggleDone = { viewModel.toggleActivityCompletion(it) },
                                onMarkSkipped = { viewModel.markActivityStatus(it, CompletionStatus.SKIPPED) },
                                onRescheduleNextFree = { viewModel.rescheduleToNextFreeSlot(it) },
                                onEditActivity = { openCreator(it) },
                                onOpenSettings = { navigateTab(Routes.SETTINGS) },
                                onDismissOxygenBanner = { viewModel.dismissOxygenBanner() },
                                onOpenSmartPlanner = { navigateTab(Routes.PLANNER) }
                            )
                        }
                        composable(Routes.WEEKLY) {
                            WeeklyCalendarScreen(
                                state = state,
                                onSelectDay = { viewModel.selectWeekDay(it) },
                                onEditActivity = { openCreator(it) },
                                onDeleteActivity = { viewModel.deleteActivity(it) },
                                onCopyDay = { src, targets, replace ->
                                    viewModel.copyDayTimetable(src, targets, replace)
                                }
                            )
                        }
                        composable(Routes.PLANNER) {
                            SmartPlannerScreen(
                                state = state,
                                params = plannerParams,
                                generatedPlan = generatedPlan,
                                onUpdateParams = { viewModel.updatePlannerParams(it) },
                                onGenerate = { viewModel.generateSmartPlan() },
                                onApplyPlan = { replace -> viewModel.applyGeneratedPlan(replace) },
                                onDiscardPlan = { viewModel.clearGeneratedPlan() }
                            )
                        }
                        composable(Routes.ANALYTICS) {
                            AnalyticsScreen(state = state)
                        }
                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                state = state,
                                onSetThemeMode = { viewModel.setThemeMode(it) },
                                onSetUse24Hour = { viewModel.setUse24Hour(it) },
                                onSetNotificationsEnabled = { viewModel.setNotificationsEnabled(it) },
                                onSetSoundEnabled = { viewModel.setSoundEnabled(it) },
                                onSetVibrationEnabled = { viewModel.setVibrationEnabled(it) },
                                onSetLockScreenVisible = { viewModel.setLockScreenVisible(it) },
                                onSetSnoozeMinutes = { viewModel.setSnoozeDurationMinutes(it) },
                                onSetDailySummaryEnabled = { viewModel.setDailySummaryEnabled(it) },
                                onSetDailySummaryTime = { h, m -> viewModel.setDailySummaryTime(h, m) },
                                onSetLocalPrivacy = { viewModel.setLocalOnlyPrivacy(it) },
                                onRequestNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onSendTestNotification = { viewModel.sendTestNotification() },
                                onBackupJson = { backupJsonLauncher.launch("myday_backup.json") },
                                onRestoreJson = { restoreJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                                onExportCsv = { exportCsvLauncher.launch("myday_timetable.csv") },
                                onShareSchedule = { viewModel.shareTodaySchedule(context) },
                                onResetDefault = { viewModel.resetToDefaultTimetable() },
                                onClearAll = { viewModel.clearAllData() }
                            )
                        }
                        composable(Routes.CREATOR) {
                            TimetableCreatorScreen(
                                existingActivity = editingActivity,
                                allActivities = state.allActivities,
                                use24Hour = state.settings.use24HourFormat,
                                defaultReminderMinutes = state.settings.defaultReminderMinutes,
                                initialDayIndex = state.selectedWeekDayIndex,
                                onSave = { saved ->
                                    viewModel.saveActivity(saved) {
                                        navController.popBackStack()
                                    }
                                },
                                onDelete = { act ->
                                    viewModel.deleteActivity(act)
                                    navController.popBackStack()
                                },
                                onReorder = { reordered ->
                                    viewModel.reorderActivities(reordered)
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
