package com.example.tuitionfeetracker

import android.app.Application
import com.example.tuitionfeetracker.backup.BackupManager
import com.example.tuitionfeetracker.data.database.TuitionDatabase
import com.example.tuitionfeetracker.data.repository.AppSettingsManager
import com.example.tuitionfeetracker.data.repository.RoomTuitionRepository
import com.example.tuitionfeetracker.data.repository.SettingsStore
import com.example.tuitionfeetracker.data.repository.TuitionRepository
import com.example.tuitionfeetracker.utils.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TuitionFeeTrackerApp : Application() {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: TuitionDatabase
        private set

    lateinit var repository: TuitionRepository
        private set

    lateinit var settingsStore: SettingsStore
        private set

    lateinit var backupManager: BackupManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = TuitionDatabase.getInstance(this)
        repository = RoomTuitionRepository(database)
        settingsStore = AppSettingsManager(this)
        backupManager = BackupManager(repository, settingsStore)

        // Safely and idempotently ensure current month fee records exist for active eligible students.
        applicationScope.launch {
            val currentYm = DateUtils.currentYearMonth()
            repository.generateMonthlyFees(currentYm.monthValue, currentYm.year)
        }
    }
}
