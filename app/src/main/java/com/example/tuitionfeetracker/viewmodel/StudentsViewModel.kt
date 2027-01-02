package com.example.tuitionfeetracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tuitionfeetracker.data.entity.StudentEntity
import com.example.tuitionfeetracker.data.entity.StudentStatus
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

data class DeleteStudentsDialogState(
    val students: List<StudentEntity>,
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
    val selectedStudentIds: Set<Long> = emptySet(),
    val areAllVisibleSelected: Boolean = false,
    val deleteDialog: DeleteStudentsDialogState? = null,
    val userMessage: String? = null,
    val isLoading: Boolean = true
) {
    val selectedCount: Int get() = selectedStudentIds.size
    val isSelectionMode: Boolean get() = selectedStudentIds.isNotEmpty()
}

private data class StudentsControlsState(
    val query: String,
    val selectedClass: String?,
    val filter: StudentFilter,
    val selectedIds: Set<Long>,
    val dialog: DeleteStudentsDialogState?,
    val message: String?
)

private data class StudentsSelectionState(
    val selectedIds: Set<Long>,
    val dialog: DeleteStudentsDialogState?,
    val message: String?
)

class StudentsViewModel(
    private val repository: TuitionRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedClass = MutableStateFlow<String?>(null)
    private val selectedFilter = MutableStateFlow(StudentFilter.ALL)
    private val selectedStudentIds = MutableStateFlow<Set<Long>>(emptySet())
    private val deleteDialog = MutableStateFlow<DeleteStudentsDialogState?>(null)
    private val userMessage = MutableStateFlow<String?>(null)

    private val selectionFlow = combine(
        selectedStudentIds,
        deleteDialog,
        userMessage
    ) { ids, dialog, message ->
        StudentsSelectionState(ids, dialog, message)
    }

    private val controlsFlow = combine(
        searchQuery,
        selectedClass,
        selectedFilter,
        selectionFlow
    ) { query, classFilter, filter, selection ->
        StudentsControlsState(
            query = query,
            selectedClass = classFilter,
            filter = filter,
            selectedIds = selection.selectedIds,
            dialog = selection.dialog,
            message = selection.message
        )
    }

    val uiState: StateFlow<StudentsUiState> = combine(
        repository.observeAllStudents(),
        controlsFlow
    ) { allStudents, controls ->
        val validIds = allStudents.map { it.id }.toSet()
        val prunedSelectedIds = controls.selectedIds.intersect(validIds)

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

        val visibleIds = filtered.map { it.id }.toSet()
        val allVisibleSelected = visibleIds.isNotEmpty() && visibleIds.all { it in prunedSelectedIds }

        StudentsUiState(
            students = filtered,
            allStudentsCount = allStudents.size,
            totalCount = classScoped.size,
            activeCount = classScoped.count { it.status == StudentStatus.ACTIVE },
            inactiveCount = classScoped.count { it.status == StudentStatus.INACTIVE },
            searchQuery = controls.query,
            selectedClass = controls.selectedClass,
            selectedFilter = controls.filter,
            selectedStudentIds = prunedSelectedIds,
            areAllVisibleSelected = allVisibleSelected,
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

    fun toggleStudentSelection(studentId: Long) {
        val current = selectedStudentIds.value
        selectedStudentIds.value = if (studentId in current) {
            current - studentId
        } else {
            current + studentId
        }
    }

    fun toggleSelectAllVisible() {
        val visibleIds = uiState.value.students.map { it.id }.toSet()
        if (visibleIds.isEmpty()) return
        val current = selectedStudentIds.value
        selectedStudentIds.value = if (visibleIds.all { it in current }) {
            current - visibleIds
        } else {
            current + visibleIds
        }
    }

    fun clearSelection() {
        selectedStudentIds.value = emptySet()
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
            deleteDialog.value = DeleteStudentsDialogState(
                students = listOf(student),
                feeRecordCount = feeCount
            )
        }
    }

    fun requestDeleteSelected() {
        val selectedIds = uiState.value.selectedStudentIds
        if (selectedIds.isEmpty()) return
        viewModelScope.launch {
            val allStudents = repository.getAllStudents()
            val selectedStudents = allStudents.filter { it.id in selectedIds }
            if (selectedStudents.isEmpty()) {
                selectedStudentIds.value = emptySet()
                return@launch
            }
            val feeCount = repository.countFeesForStudents(selectedStudents.map { it.id })
            deleteDialog.value = DeleteStudentsDialogState(
                students = selectedStudents,
                feeRecordCount = feeCount
            )
        }
    }

    fun dismissDeleteDialog() {
        deleteDialog.value = null
    }

    fun confirmDeleteStudents() {
        val pending = deleteDialog.value ?: return
        val ids = pending.students.map { it.id }
        viewModelScope.launch {
            val deletedCount = repository.deleteStudentsPermanently(ids)
            selectedStudentIds.value = selectedStudentIds.value - ids.toSet()
            deleteDialog.value = null
            userMessage.value = if (deletedCount == 1) {
                "${pending.students.first().name} deleted."
            } else {
                "$deletedCount students deleted."
            }
        }
    }

    fun deactivateFromDeleteDialog() {
        val pending = deleteDialog.value ?: return
        val ids = pending.students.map { it.id }
        viewModelScope.launch {
            repository.setStudentsStatus(ids, StudentStatus.INACTIVE)
            selectedStudentIds.value = selectedStudentIds.value - ids.toSet()
            deleteDialog.value = null
            userMessage.value = if (pending.students.size == 1) {
                "${pending.students.first().name} marked Inactive. Fee history preserved."
            } else {
                "${pending.students.size} students marked Inactive. Fee history preserved."
            }
        }
    }

    fun clearMessage() {
        userMessage.value = null
    }
}
