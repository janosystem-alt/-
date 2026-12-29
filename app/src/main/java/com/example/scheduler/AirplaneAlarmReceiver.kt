package com.example.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.AirplaneSchedulerApp
import com.example.util.PersianFormat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AirplaneAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? AirplaneSchedulerApp ?: return
        val pendingResult = goAsync()

        val turnOn = intent.getBooleanExtra(AlarmScheduler.EXTRA_TURN_ON, false)
        val label = intent.getStringExtra(AlarmScheduler.EXTRA_SCHEDULE_LABEL) ?: "برنامه زمان‌بندی"
        val isQuickTimer = intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_QUICK_TIMER, false)
        val scheduleId = intent.getLongExtra(AlarmScheduler.EXTRA_SCHEDULE_ID, -1L)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.container.controller.setAirplaneMode(
                    desiredTurnOn = turnOn,
                    scheduleLabel = label,
                    notifyUser = true
                )

                if (isQuickTimer) {
                    app.container.preferences.clearQuickTimer()
                } else if (scheduleId > 0L) {
                    val entity = app.container.repository.getScheduleById(scheduleId)
                    if (entity != null && entity.isEnabled) {
                        val days = PersianFormat.parseDays(entity.daysCsv)
                        if (days.isNotEmpty()) {
                            AlarmScheduler.scheduleAllForEntity(context, entity)
                        } else {
                            // One-shot schedule: disable after firing the final trigger
                            val shouldDisable = when (entity.scheduleMode) {
                                com.example.data.model.ScheduleMode.ON_AND_OFF -> !turnOn
                                com.example.data.model.ScheduleMode.TURN_ON_ONLY -> true
                                com.example.data.model.ScheduleMode.TURN_OFF_ONLY -> true
                            }
                            if (shouldDisable) {
                                app.container.repository.setScheduleEnabled(entity.id, false)
                            }
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
