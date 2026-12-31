package com.example.tuitionfeetracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tuitionfeetracker.data.entity.FeeStatus
import com.example.tuitionfeetracker.data.entity.MonthlyFeeEntity
import com.example.tuitionfeetracker.data.entity.StudentEntity
import com.example.tuitionfeetracker.data.entity.StudentStatus
import com.example.tuitionfeetracker.data.repository.DeleteStudentResult
import com.example.tuitionfeetracker.data.repository.TuitionRepository
import com.example.tuitionfeetracker.utils.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StudentDetailUiState(
    val student: StudentEntity? = null,
    val feeHistory: List<MonthlyFeeEntity> = emptyList(),
    val showDeleteDialog: Boolean = false,
    val deleted: Boolean = false,
    val userMessage: String? = null,
    val isLoading: Boolean = true
)

class StudentDetailViewModel(
    private val repository: TuitionRepository,
    private val studentId: Long
) : ViewModel() {

    private val showDeleteDialog = MutableStateFlow(false)
    private val deleted = MutableStateFlow(false)
    private val userMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<StudentDetailUiState> = combine(
        repository.observeStudentById(studentId),
        repository.observeFeesForStudent(studentId),
        showDeleteDialog,
        deleted,
        userMessage
    ) { student, fees, deleteDialog, isDeleted, message ->
        StudentDetailUiState(
            student = student,
            feeHistory = fees,
            showDeleteDialog = deleteDialog,
            deleted = isDeleted,
            userMessage = message,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StudentDetailUiState()
    )

    fun toggleStudentStatus() {
        val student = uiState.value.student ?: return
        val next = if (student.status == StudentStatus.ACTIVE) {
            StudentStatus.INACTIVE
        } else {
            StudentStatus.ACTIVE
        }
        viewModelScope.launch {
            repository.setStudentStatus(student.id, next)
            userMessage.value = "Student marked as ${next.displayName}."
        }
    }

    fun toggleFeeStatus(fee: MonthlyFeeEntity) {
        val next = if (fee.status == FeeStatus.PAID) FeeStatus.UNPAID else FeeStatus.PAID
        viewModelScope.launch {
            repository.updateFeeStatus(fee.id, next)
            val label = DateUtils.formatMonthYear(fee.feeMonth, fee.feeYear)
            userMessage.value = "$label marked as ${next.displayName}."
        }
    }

    fun requestDelete() {
        showDeleteDialog.value = true
    }

    fun dismissDeleteDialog() {
        showDeleteDialog.value = false
    }

    fun confirmDelete() {
        val student = uiState.value.student ?: return
        viewModelScope.launch {
            when (val result = repository.deleteStudentIfNoHistory(student.id)) {
                is DeleteStudentResult.Deleted -> {
                    showDeleteDialog.value = false
                    deleted.value = true
                }
                is DeleteStudentResult.HasFeeHistory -> {
                    showDeleteDialog.value = false
                    userMessage.value =
                        "Cannot delete: ${result.feeRecordCount} fee record(s) exist. Mark inactive to keep history."
                }
                is DeleteStudentResult.NotFound -> {
                    showDeleteDialog.value = false
                    deleted.value = true
                }
            }
        }
    }

    fun deactivateInsteadOfDelete() {
        val student = uiState.value.student ?: return
        viewModelScope.launch {
            repository.setStudentStatus(student.id, StudentStatus.INACTIVE)
            showDeleteDialog.value = false
            userMessage.value = "${student.name} marked Inactive. Fee history preserved."
        }
    }

    fun clearMessage() {
        userMessage.value = null
    }
}
