package com.example.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.ScheduleEntity
import com.example.ui.components.CustomTimerDialog
import com.example.ui.components.ScheduleEditorSheet
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.SchedulesScreen
import com.example.ui.screens.SettingsScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AirplaneSchedulerRoot(viewModel: MainViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val capabilities by viewModel.capabilities.collectAsStateWithLifecycle()
    val schedules by viewModel.schedules.collectAsStateWithLifecycle()
    val nextEvent by viewModel.nextUpcomingEvent.collectAsStateWithLifecycle()
    val allLogs by viewModel.allLogs.collectAsStateWithLifecycle()
    val filteredLogs by viewModel.filteredLogs.collectAsStateWithLifecycle()
    val historyFilter by viewModel.historyFilter.collectAsStateWithLifecycle()
    val themePreference by viewModel.themePreference.collectAsStateWithLifecycle()
    val quickTimerEnd by viewModel.quickTimerEndMillis.collectAsStateWithLifecycle()
    val quickTimerDuration by viewModel.quickTimerDurationMinutes.collectAsStateWithLifecycle()
    val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
    val isCheckingRoot by viewModel.isCheckingRoot.collectAsStateWithLifecycle()
    val isExecutingAction by viewModel.isExecutingAction.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showEditorSheet by remember { mutableStateOf(false) }
    var editingSchedule by remember { mutableStateOf<ScheduleEntity?>(null) }
    var showCustomTimerDialog by remember { mutableStateOf(false) }

    // Return to primary tab on back press from secondary tabs
    BackHandler(enabled = selectedTab != AppTab.SCHEDULES) {
        viewModel.selectTab(AppTab.SCHEDULES)
    }

    // Collect one-shot feedback snackbars
    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Refresh real permission/state diagnostics when returning from system Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshDiagnostics(probeRoot = false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Listen live to actual OS Airplane Mode broadcasts
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_AIRPLANE_MODE_CHANGED) {
                    viewModel.refreshDiagnostics(probeRoot = false)
                }
            }
        }
        val filter = IntentFilter(Intent.ACTION_AIRPLANE_MODE_CHANGED)
        runCatching {
            androidx.core.content.ContextCompat.registerReceiver(
                context,
                receiver,
                filter,
                androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                if (selectedTab == AppTab.SCHEDULES) {
                    CenterAlignedTopAppBar(
                        title = {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge
                            )
                        },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            titleContentColor = MaterialTheme.colorScheme.onBackground
                        )
                    )
                }
            },
            floatingActionButton = {
                if (selectedTab == AppTab.SCHEDULES) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            editingSchedule = null
                            showEditorSheet = true
                        },
                        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                        text = { Text(stringResource(R.string.add_schedule)) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("add_schedule_fab")
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        AppTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.labelFa
                                    )
                                },
                                label = { Text(tab.labelFa) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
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
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        AppTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.labelFa
                                    )
                                },
                                label = { Text(tab.labelFa) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                when (selectedTab) {
                    AppTab.SCHEDULES -> SchedulesScreen(
                        capabilities = capabilities,
                        schedules = schedules,
                        nextEvent = nextEvent,
                        quickTimerEndMillis = quickTimerEnd,
                        quickTimerDurationMinutes = quickTimerDuration,
                        nowMillis = nowMillis,
                        isExecutingAction = isExecutingAction,
                        onAddSchedule = {
                            editingSchedule = null
                            showEditorSheet = true
                        },
                        onEditSchedule = { schedule ->
                            editingSchedule = schedule
                            showEditorSheet = true
                        },
                        onToggleSchedule = { schedule, enabled ->
                            viewModel.toggleScheduleEnabled(schedule, enabled)
                        },
                        onDeleteSchedule = { viewModel.deleteSchedule(it) },
                        onStartQuickTimer = { minutes -> viewModel.startQuickTimer(minutes) },
                        onOpenCustomTimer = { showCustomTimerDialog = true },
                        onCancelQuickTimer = { viewModel.cancelQuickTimer() },
                        onOpenSettingsTab = { viewModel.selectTab(AppTab.SETTINGS) },
                        modifier = Modifier.weight(1f)
                    )

                    AppTab.HISTORY -> HistoryScreen(
                        allLogs = allLogs,
                        filteredLogs = filteredLogs,
                        selectedFilter = historyFilter,
                        onSelectFilter = { viewModel.selectHistoryFilter(it) },
                        onClearHistory = { viewModel.clearHistory() },
                        modifier = Modifier.weight(1f)
                    )

                    AppTab.SETTINGS -> SettingsScreen(
                        capabilities = capabilities,
                        themePreference = themePreference,
                        adbCommand = viewModel.adbCommand(),
                        isCheckingRoot = isCheckingRoot,
                        isExecutingAction = isExecutingAction,
                        onRefreshDiagnostics = { probeRoot -> viewModel.refreshDiagnostics(probeRoot) },
                        onSelectTheme = { viewModel.setThemePreference(it) },
                        onLiveTest = { turnOn -> viewModel.runLiveTest(turnOn) },
                        onShowMessage = { viewModel.notifyMessage(it) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (showEditorSheet) {
        ScheduleEditorSheet(
            editingSchedule = editingSchedule,
            onDismiss = { showEditorSheet = false },
            onSave = { id, label, mode, sh, sm, eh, em, daysCsv, enabled ->
                viewModel.saveSchedule(
                    existingId = id,
                    label = label,
                    mode = mode,
                    startHour = sh,
                    startMinute = sm,
                    endHour = eh,
                    endMinute = em,
                    daysCsv = daysCsv,
                    isEnabled = enabled
                )
                showEditorSheet = false
            }
        )
    }

    if (showCustomTimerDialog) {
        CustomTimerDialog(
            onDismiss = { showCustomTimerDialog = false },
            onStart = { minutes ->
                viewModel.startQuickTimer(minutes)
                showCustomTimerDialog = false
            }
        )
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.SCHEDULES -> if (selected) Icons.Rounded.Schedule else Icons.Outlined.Schedule
    AppTab.HISTORY -> if (selected) Icons.Rounded.History else Icons.Outlined.History
    AppTab.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
}
