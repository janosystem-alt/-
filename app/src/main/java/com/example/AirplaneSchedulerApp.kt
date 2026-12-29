package com.example

import android.app.Application
import com.example.automation.AirplaneModeController
import com.example.automation.NotificationHelper
import com.example.data.local.AppDatabase
import com.example.data.local.AppPreferences
import com.example.data.repository.SchedulerRepository

class AppContainer(app: Application) {
    val database: AppDatabase = AppDatabase.getInstance(app)
    val preferences: AppPreferences = AppPreferences(app)
    val repository: SchedulerRepository = SchedulerRepository(
        scheduleDao = database.scheduleDao(),
        executionLogDao = database.executionLogDao()
    )
    val controller: AirplaneModeController = AirplaneModeController(app, repository)
}

class AirplaneSchedulerApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.ensureChannels(this)
    }
}
