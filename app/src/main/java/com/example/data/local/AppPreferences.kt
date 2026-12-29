package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.ThemePreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("airplane_scheduler_prefs", Context.MODE_PRIVATE)

    private val _themePreference = MutableStateFlow(readTheme())
    val themePreference: StateFlow<ThemePreference> = _themePreference.asStateFlow()

    private val _quickTimerEndMillis = MutableStateFlow(readQuickTimerEnd())
    val quickTimerEndMillis: StateFlow<Long> = _quickTimerEndMillis.asStateFlow()

    private val _quickTimerDurationMinutes = MutableStateFlow(readQuickTimerDuration())
    val quickTimerDurationMinutes: StateFlow<Int> = _quickTimerDurationMinutes.asStateFlow()

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when (key) {
            KEY_THEME -> _themePreference.value = readTheme()
            KEY_TIMER_END -> _quickTimerEndMillis.value = readQuickTimerEnd()
            KEY_TIMER_DURATION -> _quickTimerDurationMinutes.value = readQuickTimerDuration()
        }
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    private fun readTheme(): ThemePreference {
        val raw = prefs.getString(KEY_THEME, ThemePreference.SYSTEM.name)
        return runCatching { ThemePreference.valueOf(raw ?: ThemePreference.SYSTEM.name) }
            .getOrDefault(ThemePreference.SYSTEM)
    }

    private fun readQuickTimerEnd(): Long = prefs.getLong(KEY_TIMER_END, 0L)

    private fun readQuickTimerDuration(): Int = prefs.getInt(KEY_TIMER_DURATION, 0)

    fun setThemePreference(preference: ThemePreference) {
        prefs.edit().putString(KEY_THEME, preference.name).apply()
        _themePreference.value = preference
    }

    fun setQuickTimer(endMillis: Long, durationMinutes: Int) {
        prefs.edit()
            .putLong(KEY_TIMER_END, endMillis)
            .putInt(KEY_TIMER_DURATION, durationMinutes)
            .apply()
        _quickTimerEndMillis.value = endMillis
        _quickTimerDurationMinutes.value = durationMinutes
    }

    fun clearQuickTimer() {
        prefs.edit()
            .putLong(KEY_TIMER_END, 0L)
            .putInt(KEY_TIMER_DURATION, 0)
            .apply()
        _quickTimerEndMillis.value = 0L
        _quickTimerDurationMinutes.value = 0
    }

    fun getQuickTimerEndOnce(): Long = readQuickTimerEnd()

    companion object {
        private const val KEY_THEME = "theme_preference"
        private const val KEY_TIMER_END = "quick_timer_end_millis"
        private const val KEY_TIMER_DURATION = "quick_timer_duration_minutes"
    }
}
