package com.example.tuitionfeetracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tuitionfeetracker.data.entity.StudentEntity
import com.example.tuitionfeetracker.data.entity.StudentStatus
import com.example.tuitionfeetracker.data.repository.DeleteStudentResult
import com.example.tuitionfeetracker.data.repository.TuitionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class StudentFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    INACTIVE("Inactive")
}

data class DeleteStudentDialogState(
    val student: StudentEntity,
    val feeRecordCount: Int
)

data class StudentsUiState(
    val students: List<StudentEntity> = emptyList(),
    val allStudentsCount: Int = 0,
    val totalCount: Int = 0,
    val activeCount: Int = 0,
    val inactiveCount: Int = 0,
    val searchQuery: String = "",
    val selectedClass: String? = null,
    val selectedFilter: StudentFilter = StudentFilter.ALL,
    val deleteDialog: DeleteStudentDialogState? = null,
    val userMessage: String? = null,
    val isLoading: Boolean = true
)

private data class StudentsControlsState(
    val query: String,
    val selectedClass: String?,
    val filter: StudentFilter,
    val dialog: DeleteStudentDialogState?,
    val message: String?
)

class StudentsViewModel(
    private val repository: TuitionRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedClass = MutableStateFlow<String?>(null)
    private val selectedFilter = MutableStateFlow(StudentFilter.ALL)
    private val deleteDialog = MutableStateFlow<DeleteStudentDialogState?>(null)
    private val userMessage = MutableStateFlow<String?>(null)

    private val controlsFlow = combine(
        searchQuery,
        selectedClass,
        selectedFilter,
        deleteDialog,
        userMessage
    ) { query, classFilter, filter, dialog, message ->
        StudentsControlsState(query, classFilter, filter, dialog, message)
    }

    val uiState: StateFlow<StudentsUiState> = combine(
        repository.observeAllStudents(),
        controlsFlow
    ) { allStudents, controls ->
        // Filter by selected class across ALL boards.
        val classScoped = if (controls.selectedClass == null) {
            allStudents
        } else {
            allStudents.filter { it.classGrade.equals(controls.selectedClass, ignoreCase = true) }
        }

        val trimmedQuery = controls.query.trim()
        val filtered = classScoped.filter { student ->
            val matchesStatus = when (controls.filter) {
                StudentFilter.ALL -> true
                StudentFilter.ACTIVE -> student.status == StudentStatus.ACTIVE
                StudentFilter.INACTIVE -> student.status == StudentStatus.INACTIVE
            }
            val matchesQuery = if (trimmedQuery.isEmpty()) {
                true
            } else {
                student.name.contains(trimmedQuery, ignoreCase = true) ||
                    student.mobileNumber.contains(trimmedQuery, ignoreCase = true) ||
                    student.board.contains(trimmedQuery, ignoreCase = true)
            }
            matchesStatus && matchesQuery
        }

        StudentsUiState(
            students = filtered,
            allStudentsCount = allStudents.size,
            totalCount = classScoped.size,
            activeCount = classScoped.count { it.status == StudentStatus.ACTIVE },
            inactiveCount = classScoped.count { it.status == StudentStatus.INACTIVE },
            searchQuery = controls.query,
            selectedClass = controls.selectedClass,
            selectedFilter = controls.filter,
            deleteDialog = controls.dialog,
            userMessage = controls.message,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StudentsUiState()
    )

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onClassFilterChange(classGrade: String?) {
        selectedClass.value = classGrade
    }

    fun onFilterChange(filter: StudentFilter) {
        selectedFilter.value = filter
    }

    fun toggleStudentStatus(student: StudentEntity) {
        val nextStatus = if (student.status == StudentStatus.ACTIVE) {
            StudentStatus.INACTIVE
        } else {
            StudentStatus.ACTIVE
        }
        viewModelScope.launch {
            repository.setStudentStatus(student.id, nextStatus)
            userMessage.value = "${student.name} marked as ${nextStatus.displayName}."
        }
    }

    fun requestDeleteStudent(student: StudentEntity) {
        viewModelScope.launch {
            val feeCount = repository.countFeesForStudent(student.id)
            deleteDialog.value = DeleteStudentDialogState(student = student, feeRecordCount = feeCount)
        }
    }

    fun dismissDeleteDialog() {
        deleteDialog.value = null
    }

    fun confirmDeleteStudent() {
        val pending = deleteDialog.value ?: return
        viewModelScope.launch {
            when (val result = repository.deleteStudentIfNoHistory(pending.student.id)) {
                is DeleteStudentResult.Deleted -> {
                    userMessage.value = "${pending.student.name} deleted."
                }
                is DeleteStudentResult.HasFeeHistory -> {
                    userMessage.value =
                        "Cannot delete ${pending.student.name}: ${result.feeRecordCount} fee record(s) exist. Mark inactive to keep history."
                }
                is DeleteStudentResult.NotFound -> {
                    userMessage.value = "Student no longer exists."
                }
            }
            deleteDialog.value = null
        }
    }

    fun deactivateFromDeleteDialog() {
        val pending = deleteDialog.value ?: return
        viewModelScope.launch {
            repository.setStudentStatus(pending.student.id, StudentStatus.INACTIVE)
            userMessage.value = "${pending.student.name} marked Inactive. Fee history preserved."
            deleteDialog.value = null
        }
    }

    fun clearMessage() {
        userMessage.value = null
    }
}
