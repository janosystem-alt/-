package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AirplaneSchedulerApp
import com.example.automation.SystemDiagnostics
import com.example.data.local.ExecutionLogEntity
import com.example.data.local.ScheduleEntity
import com.example.data.model.CapabilityStatus
import com.example.data.model.HistoryFilter
import com.example.data.model.ScheduleMode
import com.example.data.model.ThemePreference
import com.example.scheduler.AlarmScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab(val labelFa: String) {
    SCHEDULES("زمان‌بندی"),
    HISTORY("تاریخچه"),
    SETTINGS("تنظیمات")
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as AirplaneSchedulerApp
    private val repository = app.container.repository
    private val preferences = app.container.preferences
    private val controller = app.container.controller

    private val _selectedTab = MutableStateFlow(AppTab.SCHEDULES)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _historyFilter = MutableStateFlow(HistoryFilter.ALL)
    val historyFilter: StateFlow<HistoryFilter> = _historyFilter.asStateFlow()

    private val _capabilities = MutableStateFlow(SystemDiagnostics.snapshot(app, knownRootAvailable = false))
    val capabilities: StateFlow<CapabilityStatus> = _capabilities.asStateFlow()

    private val _isCheckingRoot = MutableStateFlow(false)
    val isCheckingRoot: StateFlow<Boolean> = _isCheckingRoot.asStateFlow()

    private val _isExecutingAction = MutableStateFlow(false)
    val isExecutingAction: StateFlow<Boolean> = _isExecutingAction.asStateFlow()

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    val themePreference: StateFlow<ThemePreference> = preferences.themePreference
    val quickTimerEndMillis: StateFlow<Long> = preferences.quickTimerEndMillis
    val quickTimerDurationMinutes: StateFlow<Int> = preferences.quickTimerDurationMinutes

    val schedules: StateFlow<List<ScheduleEntity>> = repository.schedules
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val allLogs: StateFlow<List<ExecutionLogEntity>> = repository.logs
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val filteredLogs: StateFlow<List<ExecutionLogEntity>> =
        combine(allLogs, _historyFilter) { logs, filter ->
            when (filter) {
                HistoryFilter.ALL -> logs
                HistoryFilter.SUCCESS -> logs.filter { it.executionStatus == com.example.data.model.ExecutionStatus.SUCCESS }
                HistoryFilter.NEEDS_ACTION -> logs.filter { it.executionStatus == com.example.data.model.ExecutionStatus.NEEDS_MANUAL_ACTION }
                HistoryFilter.FAILED -> logs.filter { it.executionStatus == com.example.data.model.ExecutionStatus.FAILED }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val nextUpcomingEvent: StateFlow<AlarmScheduler.NextUpcomingEvent?> =
        combine(schedules, _nowMillis) { list, now ->
            AlarmScheduler.findNextUpcomingEvent(list, now)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    private var cachedRootStatus: Boolean = false

    init {
        refreshDiagnostics(probeRoot = false)
        startTicker()
    }

    private fun startTicker() {
        viewModelScope.launch {
            while (true) {
                val now = System.currentTimeMillis()
                _nowMillis.value = now
                val end = preferences.getQuickTimerEndOnce()
                if (end in 1L..now) {
                    // Wait briefly for AlarmManager receiver; if still expired after 4s, clear indicator
                    if (now - end > 4_000L) {
                        preferences.clearQuickTimer()
                    }
                }
                delay(1_000L)
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun selectHistoryFilter(filter: HistoryFilter) {
        _historyFilter.value = filter
    }

    fun setThemePreference(preference: ThemePreference) {
        preferences.setThemePreference(preference)
    }

    fun refreshDiagnostics(probeRoot: Boolean = false) {
        viewModelScope.launch {
            if (probeRoot) {
                _isCheckingRoot.value = true
                cachedRootStatus = withContext(Dispatchers.IO) {
                    SystemDiagnostics.checkRootAccessInteractive()
                }
                _isCheckingRoot.value = false
                val msg = if (cachedRootStatus) {
                    "دسترسی روت (Root) تایید شد."
                } else {
                    "دسترسی روت روی این دستگاه در دسترس نیست."
                }
                _events.tryEmit(msg)
            }
            _capabilities.value = SystemDiagnostics.snapshot(app, knownRootAvailable = cachedRootStatus)
        }
    }

    fun saveSchedule(
        existingId: Long,
        label: String,
        mode: ScheduleMode,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        daysCsv: String,
        isEnabled: Boolean
    ) {
        viewModelScope.launch {
            val cleanLabel = label.trim().ifBlank {
                when (mode) {
                    ScheduleMode.ON_AND_OFF -> "بازه حالت پرواز"
                    ScheduleMode.TURN_ON_ONLY -> "روشن کردن پرواز"
                    ScheduleMode.TURN_OFF_ONLY -> "خاموش کردن پرواز"
                }
            }
            val entity = ScheduleEntity(
                id = existingId,
                label = cleanLabel,
                mode = mode.name,
                startHour = startHour,
                startMinute = startMinute,
                endHour = endHour,
                endMinute = endMinute,
                daysCsv = daysCsv,
                isEnabled = isEnabled
            )
            val savedId = repository.saveSchedule(entity)
            val finalEntity = entity.copy(id = if (existingId > 0L) existingId else savedId)
            AlarmScheduler.scheduleAllForEntity(app, finalEntity)
            _events.tryEmit(if (existingId > 0L) "برنامه به‌روزرسانی شد." else "برنامه جدید ذخیره و زمان‌بندی شد.")
        }
    }

    fun toggleScheduleEnabled(schedule: ScheduleEntity, enabled: Boolean) {
        viewModelScope.launch {
            val updated = schedule.copy(isEnabled = enabled)
            repository.updateSchedule(updated)
            if (enabled) {
                AlarmScheduler.scheduleAllForEntity(app, updated)
                _events.tryEmit("زمان‌بندی «${schedule.label}» فعال شد.")
            } else {
                AlarmScheduler.cancelAllForEntity(app, schedule.id)
                _events.tryEmit("زمان‌بندی «${schedule.label}» متوقف شد.")
            }
        }
    }

    fun deleteSchedule(schedule: ScheduleEntity) {
        viewModelScope.launch {
            AlarmScheduler.cancelAllForEntity(app, schedule.id)
            repository.deleteSchedule(schedule)
            _events.tryEmit("برنامه «${schedule.label}» حذف شد.")
        }
    }

    fun startQuickTimer(durationMinutes: Int) {
        if (durationMinutes <= 0) return
        viewModelScope.launch {
            val endMillis = System.currentTimeMillis() + durationMinutes * 60_000L
            preferences.setQuickTimer(endMillis, durationMinutes)
            AlarmScheduler.scheduleQuickTimerEnd(app, endMillis)

            _isExecutingAction.value = true
            val result = controller.setAirplaneMode(
                desiredTurnOn = true,
                scheduleLabel = "تایمر سریع",
                notifyUser = false
            )
            _isExecutingAction.value = false
            refreshDiagnostics(probeRoot = false)
            _events.tryEmit(result.message)
        }
    }

    fun cancelQuickTimer() {
        viewModelScope.launch {
            AlarmScheduler.cancelQuickTimerEnd(app)
            preferences.clearQuickTimer()
            _events.tryEmit("تایمر سریع لغو شد.")
        }
    }

    fun runLiveTest(turnOn: Boolean) {
        viewModelScope.launch {
            _isExecutingAction.value = true
            val label = if (turnOn) "تست دستی (روشن)" else "تست دستی (خاموش)"
            val result = controller.setAirplaneMode(
                desiredTurnOn = turnOn,
                scheduleLabel = label,
                notifyUser = false
            )
            _isExecutingAction.value = false
            refreshDiagnostics(probeRoot = false)
            _events.tryEmit(result.message)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearLogs()
            _events.tryEmit("تاریخچه اجراها پاک شد.")
        }
    }

    fun notifyMessage(message: String) {
        _events.tryEmit(message)
    }

    fun adbCommand(): String = SystemDiagnostics.adbGrantCommand(app)
}
