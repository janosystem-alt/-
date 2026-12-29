package com.example.data.repository

import com.example.data.local.ExecutionLogDao
import com.example.data.local.ExecutionLogEntity
import com.example.data.local.ScheduleDao
import com.example.data.local.ScheduleEntity
import kotlinx.coroutines.flow.Flow

class SchedulerRepository(
    private val scheduleDao: ScheduleDao,
    private val executionLogDao: ExecutionLogDao
) {
    val schedules: Flow<List<ScheduleEntity>> = scheduleDao.observeAll()
    val logs: Flow<List<ExecutionLogEntity>> = executionLogDao.observeAll()

    suspend fun getEnabledSchedules(): List<ScheduleEntity> = scheduleDao.getEnabledOnce()

    suspend fun getScheduleById(id: Long): ScheduleEntity? = scheduleDao.getById(id)

    suspend fun saveSchedule(schedule: ScheduleEntity): Long = scheduleDao.insert(schedule)

    suspend fun updateSchedule(schedule: ScheduleEntity) = scheduleDao.update(schedule)

    suspend fun deleteSchedule(schedule: ScheduleEntity) = scheduleDao.delete(schedule)

    suspend fun setScheduleEnabled(id: Long, enabled: Boolean) =
        scheduleDao.setEnabled(id, enabled)

    suspend fun addLog(log: ExecutionLogEntity): Long = executionLogDao.insert(log)

    suspend fun clearLogs() = executionLogDao.clearAll()
}
