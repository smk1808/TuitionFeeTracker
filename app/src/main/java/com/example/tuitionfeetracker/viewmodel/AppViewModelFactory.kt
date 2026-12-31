package com.example.tuitionfeetracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.tuitionfeetracker.TuitionFeeTrackerApp

class AppViewModelFactory(
    private val app: TuitionFeeTrackerApp,
    private val studentId: Long? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(DashboardViewModel::class.java) ->
                DashboardViewModel(app.repository) as T
            modelClass.isAssignableFrom(StudentsViewModel::class.java) ->
                StudentsViewModel(app.repository) as T
            modelClass.isAssignableFrom(StudentFormViewModel::class.java) ->
                StudentFormViewModel(app.repository, studentId) as T
            modelClass.isAssignableFrom(StudentDetailViewModel::class.java) ->
                StudentDetailViewModel(
                    app.repository,
                    requireNotNull(studentId) { "studentId is required for StudentDetailViewModel" }
                ) as T
            modelClass.isAssignableFrom(FeesViewModel::class.java) ->
                FeesViewModel(app.repository) as T
            modelClass.isAssignableFrom(CalendarViewModel::class.java) ->
                CalendarViewModel(app.repository) as T
            modelClass.isAssignableFrom(ReportsViewModel::class.java) ->
                ReportsViewModel(app.repository) as T
            modelClass.isAssignableFrom(BackupViewModel::class.java) ->
                BackupViewModel(app.repository, app.backupManager, app.settingsStore) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
