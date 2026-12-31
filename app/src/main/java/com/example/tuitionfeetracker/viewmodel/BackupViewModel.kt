package com.example.tuitionfeetracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tuitionfeetracker.backup.BackupManager
import com.example.tuitionfeetracker.backup.ValidatedBackup
import com.example.tuitionfeetracker.data.repository.SettingsStore
import com.example.tuitionfeetracker.data.repository.TuitionRepository
import com.example.tuitionfeetracker.utils.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream

data class BackupUiState(
    val studentCount: Int = 0,
    val feeRecordCount: Int = 0,
    val lastBackupAt: Long? = null,
    val lastRestoreAt: Long? = null,
    val pendingRestore: ValidatedBackup? = null,
    val isBusy: Boolean = false,
    val userMessage: String? = null,
    val errorMessage: String? = null
)

class BackupViewModel(
    private val repository: TuitionRepository,
    private val backupManager: BackupManager,
    private val settingsStore: SettingsStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(BackupUiState())
    val uiState: StateFlow<BackupUiState> = _uiState.asStateFlow()

    init {
        refreshSummary()
    }

    fun refreshSummary() {
        viewModelScope.launch {
            val students = withContext(Dispatchers.IO) { repository.getAllStudents() }
            val fees = withContext(Dispatchers.IO) { repository.getAllFees() }
            val settings = settingsStore.getSettings()
            _uiState.update {
                it.copy(
                    studentCount = students.size,
                    feeRecordCount = fees.size,
                    lastBackupAt = settings.lastBackupAt,
                    lastRestoreAt = settings.lastRestoreAt
                )
            }
        }
    }

    fun suggestedBackupFileName(): String =
        "tuition_fee_backup_${DateUtils.formatFileTimestamp(System.currentTimeMillis())}.json"

    fun exportBackup(outputStreamProvider: () -> OutputStream?) {
        _uiState.update { it.copy(isBusy = true, errorMessage = null, userMessage = null) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val stream = outputStreamProvider()
                        ?: error("Unable to open the selected location to save backup.")
                    backupManager.writeBackupToStream(stream)
                }
            }
            val settings = settingsStore.getSettings()
            _uiState.update {
                result.fold(
                    onSuccess = { _ ->
                        it.copy(
                            isBusy = false,
                            lastBackupAt = settings.lastBackupAt,
                            userMessage = "JSON backup saved successfully."
                        )
                    },
                    onFailure = { error ->
                        it.copy(
                            isBusy = false,
                            errorMessage = error.message ?: "Failed to save backup."
                        )
                    }
                )
            }
        }
    }

    fun inspectBackupForRestore(inputStreamProvider: () -> InputStream?) {
        _uiState.update { it.copy(isBusy = true, errorMessage = null, userMessage = null) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val stream = inputStreamProvider()
                        ?: error("Unable to read the selected backup file.")
                    backupManager.readAndValidateBackup(stream)
                }
            }
            _uiState.update {
                result.fold(
                    onSuccess = { validated ->
                        it.copy(isBusy = false, pendingRestore = validated)
                    },
                    onFailure = { error ->
                        it.copy(
                            isBusy = false,
                            pendingRestore = null,
                            errorMessage = error.message ?: "Backup validation failed."
                        )
                    }
                )
            }
        }
    }

    fun confirmRestore() {
        val pending = _uiState.value.pendingRestore ?: return
        _uiState.update { it.copy(isBusy = true, errorMessage = null, userMessage = null) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { backupManager.restoreBackup(pending) }
            }
            result.fold(
                onSuccess = {
                    val settings = settingsStore.getSettings()
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            pendingRestore = null,
                            studentCount = pending.students.size,
                            feeRecordCount = pending.monthlyFees.size,
                            lastBackupAt = settings.lastBackupAt,
                            lastRestoreAt = settings.lastRestoreAt,
                            userMessage = "Restored ${pending.students.size} student(s) and ${pending.monthlyFees.size} fee record(s)."
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            pendingRestore = null,
                            errorMessage = "Restore failed; existing data was kept safe. ${error.message.orEmpty()}"
                        )
                    }
                }
            )
        }
    }

    fun cancelPendingRestore() {
        _uiState.update { it.copy(pendingRestore = null) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(userMessage = null, errorMessage = null) }
    }
}
