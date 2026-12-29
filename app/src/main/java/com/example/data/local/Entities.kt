package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.ExecutionMethod
import com.example.data.model.ExecutionStatus
import com.example.data.model.ScheduleMode
import com.example.util.PersianFormat

@Entity(tableName = "schedules")
data class ScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val mode: String = ScheduleMode.ON_AND_OFF.name,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val daysCsv: String = PersianFormat.allDaysCsv,
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
) {
    val scheduleMode: ScheduleMode
        get() = runCatching { ScheduleMode.valueOf(mode) }.getOrDefault(ScheduleMode.ON_AND_OFF)
}

@Entity(tableName = "execution_logs")
data class ExecutionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val scheduleLabel: String,
    val targetTurnOn: Boolean,
    val methodUsed: String = ExecutionMethod.NOTIFICATION_FALLBACK.name,
    val status: String = ExecutionStatus.NEEDS_MANUAL_ACTION.name,
    val message: String
) {
    val method: ExecutionMethod
        get() = runCatching { ExecutionMethod.valueOf(methodUsed) }
            .getOrDefault(ExecutionMethod.NOTIFICATION_FALLBACK)

    val executionStatus: ExecutionStatus
        get() = runCatching { ExecutionStatus.valueOf(status) }
            .getOrDefault(ExecutionStatus.NEEDS_MANUAL_ACTION)
}
