package com.example.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.ScheduleEntity
import com.example.data.model.ScheduleMode
import com.example.util.PersianFormat
import java.util.Calendar

object AlarmScheduler {
    const val ACTION_SCHEDULE_TRIGGER = "com.example.action.SCHEDULE_TRIGGER"
    const val ACTION_QUICK_TIMER_END = "com.example.action.QUICK_TIMER_END"

    const val EXTRA_SCHEDULE_ID = "extra_schedule_id"
    const val EXTRA_SCHEDULE_LABEL = "extra_schedule_label"
    const val EXTRA_TURN_ON = "extra_turn_on"
    const val EXTRA_IS_QUICK_TIMER = "extra_is_quick_timer"

    private const val QUICK_TIMER_REQUEST_CODE = 900_901

    fun scheduleAllForEntity(context: Context, schedule: ScheduleEntity) {
        cancelAllForEntity(context, schedule.id)
        if (!schedule.isEnabled) return

        val days = PersianFormat.parseDays(schedule.daysCsv)
        when (schedule.scheduleMode) {
            ScheduleMode.ON_AND_OFF -> {
                scheduleSingleTrigger(
                    context = context,
                    schedule = schedule,
                    hour = schedule.startHour,
                    minute = schedule.startMinute,
                    turnOn = true,
                    days = days,
                    requestCode = requestCodeFor(schedule.id, turnOn = true)
                )
                scheduleSingleTrigger(
                    context = context,
                    schedule = schedule,
                    hour = schedule.endHour,
                    minute = schedule.endMinute,
                    turnOn = false,
                    days = days,
                    requestCode = requestCodeFor(schedule.id, turnOn = false)
                )
            }
            ScheduleMode.TURN_ON_ONLY -> {
                scheduleSingleTrigger(
                    context = context,
                    schedule = schedule,
                    hour = schedule.startHour,
                    minute = schedule.startMinute,
                    turnOn = true,
                    days = days,
                    requestCode = requestCodeFor(schedule.id, turnOn = true)
                )
            }
            ScheduleMode.TURN_OFF_ONLY -> {
                scheduleSingleTrigger(
                    context = context,
                    schedule = schedule,
                    hour = schedule.endHour,
                    minute = schedule.endMinute,
                    turnOn = false,
                    days = days,
                    requestCode = requestCodeFor(schedule.id, turnOn = false)
                )
            }
        }
    }

    fun cancelAllForEntity(context: Context, scheduleId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        listOf(true, false).forEach { turnOn ->
            val intent = Intent(context, AirplaneAlarmReceiver::class.java).apply {
                action = ACTION_SCHEDULE_TRIGGER
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCodeFor(scheduleId, turnOn),
                intent,
                PendingIntent.FLAG_NO_CREATE or immutableFlag()
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
    }

    fun scheduleQuickTimerEnd(context: Context, endMillis: Long) {
        cancelQuickTimerEnd(context)
        val intent = Intent(context, AirplaneAlarmReceiver::class.java).apply {
            action = ACTION_QUICK_TIMER_END
            putExtra(EXTRA_TURN_ON, false)
            putExtra(EXTRA_SCHEDULE_LABEL, "تایمر سریع")
            putExtra(EXTRA_IS_QUICK_TIMER, true)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            QUICK_TIMER_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or immutableFlag()
        )
        setExactSafely(context, endMillis, pendingIntent)
    }

    fun cancelQuickTimerEnd(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, AirplaneAlarmReceiver::class.java).apply {
            action = ACTION_QUICK_TIMER_END
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            QUICK_TIMER_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or immutableFlag()
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun computeNextTriggerMillis(
        hour: Int,
        minute: Int,
        daysOfWeek: Set<Int>,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val now = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val candidate = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (daysOfWeek.isEmpty()) {
            if (candidate.timeInMillis <= now.timeInMillis + 1_000L) {
                candidate.add(Calendar.DAY_OF_YEAR, 1)
            }
            return candidate.timeInMillis
        }

        for (offset in 0..7) {
            val check = (candidate.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset)
            }
            if (check.get(Calendar.DAY_OF_WEEK) in daysOfWeek &&
                check.timeInMillis > now.timeInMillis + 1_000L
            ) {
                return check.timeInMillis
            }
        }
        candidate.add(Calendar.DAY_OF_YEAR, 1)
        return candidate.timeInMillis
    }

    data class NextUpcomingEvent(
        val triggerMillis: Long,
        val scheduleLabel: String,
        val turnOn: Boolean
    )

    fun findNextUpcomingEvent(
        schedules: List<ScheduleEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): NextUpcomingEvent? {
        var earliest: NextUpcomingEvent? = null
        for (schedule in schedules) {
            if (!schedule.isEnabled) continue
            val days = PersianFormat.parseDays(schedule.daysCsv)
            val candidates = when (schedule.scheduleMode) {
                ScheduleMode.ON_AND_OFF -> listOf(
                    computeNextTriggerMillis(schedule.startHour, schedule.startMinute, days, nowMillis) to true,
                    computeNextTriggerMillis(schedule.endHour, schedule.endMinute, days, nowMillis) to false
                )
                ScheduleMode.TURN_ON_ONLY -> listOf(
                    computeNextTriggerMillis(schedule.startHour, schedule.startMinute, days, nowMillis) to true
                )
                ScheduleMode.TURN_OFF_ONLY -> listOf(
                    computeNextTriggerMillis(schedule.endHour, schedule.endMinute, days, nowMillis) to false
                )
            }
            for ((time, turnOn) in candidates) {
                if (earliest == null || time < earliest.triggerMillis) {
                    earliest = NextUpcomingEvent(time, schedule.label, turnOn)
                }
            }
        }
        return earliest
    }

    private fun scheduleSingleTrigger(
        context: Context,
        schedule: ScheduleEntity,
        hour: Int,
        minute: Int,
        turnOn: Boolean,
        days: Set<Int>,
        requestCode: Int
    ) {
        val triggerMillis = computeNextTriggerMillis(hour, minute, days)
        val intent = Intent(context, AirplaneAlarmReceiver::class.java).apply {
            action = ACTION_SCHEDULE_TRIGGER
            putExtra(EXTRA_SCHEDULE_ID, schedule.id)
            putExtra(EXTRA_SCHEDULE_LABEL, schedule.label)
            putExtra(EXTRA_TURN_ON, turnOn)
            putExtra(EXTRA_IS_QUICK_TIMER, false)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or immutableFlag()
        )
        setExactSafely(context, triggerMillis, pendingIntent)
    }

    private fun setExactSafely(
        context: Context,
        triggerMillis: Long,
        pendingIntent: PendingIntent
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        runCatching {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    pendingIntent
                )
            }
        }.onFailure {
            runCatching {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
            }
        }
    }

    private fun requestCodeFor(scheduleId: Long, turnOn: Boolean): Int {
        val base = ((scheduleId and 0x0FFFFF) * 2L).toInt()
        return if (turnOn) base + 1 else base + 2
    }

    private fun immutableFlag(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
}
