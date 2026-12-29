package com.example.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.AirplaneSchedulerApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootRescheduleReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val supported = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            "android.intent.action.QUICKBOOT_POWERON",
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED
        )
        if (action !in supported) return

        val app = context.applicationContext as? AirplaneSchedulerApp ?: return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val enabledSchedules = app.container.repository.getEnabledSchedules()
                enabledSchedules.forEach { schedule ->
                    AlarmScheduler.scheduleAllForEntity(context, schedule)
                }

                val timerEnd = app.container.preferences.getQuickTimerEndOnce()
                if (timerEnd > System.currentTimeMillis()) {
                    AlarmScheduler.scheduleQuickTimerEnd(context, timerEnd)
                } else if (timerEnd > 0L) {
                    app.container.preferences.clearQuickTimer()
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
