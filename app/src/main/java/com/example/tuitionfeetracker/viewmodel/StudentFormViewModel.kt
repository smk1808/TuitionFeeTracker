package com.example.tuitionfeetracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tuitionfeetracker.data.entity.StudentStatus
import com.example.tuitionfeetracker.data.repository.StudentDraft
import com.example.tuitionfeetracker.data.repository.TuitionRepository
import com.example.tuitionfeetracker.utils.AcademicOptions
import com.example.tuitionfeetracker.utils.CurrencyUtils
import com.example.tuitionfeetracker.utils.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StudentFormUiState(
    val isEditMode: Boolean = false,
    val studentId: Long? = null,
    val name: String = "",
    val mobileNumber: String = "",
    val classGrade: String = "",
    val board: String = "",
    val customBoardInput: String = "",
    val monthlyFeeInput: String = "",
    val joiningDateIso: String = DateUtils.toIsoDate(DateUtils.today()),
    val status: StudentStatus = StudentStatus.ACTIVE,
    val nameError: String? = null,
    val mobileError: String? = null,
    val classGradeError: String? = null,
    val boardError: String? = null,
    val monthlyFeeError: String? = null,
    val joiningDateError: String? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val saveSuccess: Boolean = false,
    val generalError: String? = null
)

class StudentFormViewModel(
    private val repository: TuitionRepository,
    editingStudentId: Long?
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        StudentFormUiState(
            isEditMode = editingStudentId != null,
            studentId = editingStudentId,
            isLoading = editingStudentId != null
        )
    )
    val uiState: StateFlow<StudentFormUiState> = _uiState.asStateFlow()

    init {
        if (editingStudentId != null) {
            loadStudent(editingStudentId)
        }
    }

    private fun loadStudent(id: Long) {
        viewModelScope.launch {
            val student = repository.getStudentById(id)
            if (student == null) {
                _uiState.update {
                    it.copy(isLoading = false, generalError = "Student not found.")
                }
            } else {
                val existingBoard = student.board.trim()
                val (selectedBoard, customBoard) = when {
                    existingBoard.isEmpty() -> "" to ""
                    AcademicOptions.BOARD_OPTIONS.any {
                        it != AcademicOptions.OTHER_BOARD && it.equals(existingBoard, ignoreCase = true)
                    } -> AcademicOptions.BOARD_OPTIONS.first {
                        it.equals(existingBoard, ignoreCase = true)
                    } to ""
                    else -> AcademicOptions.OTHER_BOARD to existingBoard
                }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        name = student.name,
                        mobileNumber = student.mobileNumber,
                        classGrade = student.classGrade,
                        board = selectedBoard,
                        customBoardInput = customBoard,
                        monthlyFeeInput = CurrencyUtils.paiseToEditableRupees(student.monthlyFeePaise),
                        joiningDateIso = student.joiningDate,
                        status = student.status
                    )
                }
            }
        }
    }

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value, nameError = null, generalError = null) }
    }

    fun onMobileChange(value: String) {
        val filtered = value.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' }
        _uiState.update { it.copy(mobileNumber = filtered, mobileError = null, generalError = null) }
    }

    fun onClassGradeChange(value: String) {
        _uiState.update { it.copy(classGrade = value, classGradeError = null, generalError = null) }
    }

    fun onBoardChange(value: String) {
        _uiState.update {
            it.copy(
                board = value,
                customBoardInput = if (value == AcademicOptions.OTHER_BOARD) it.customBoardInput else "",
                boardError = null,
                generalError = null
            )
        }
    }

    fun onCustomBoardChange(value: String) {
        _uiState.update { it.copy(customBoardInput = value, boardError = null, generalError = null) }
    }

    fun onMonthlyFeeChange(value: String) {
        val cleaned = value.filter { it.isDigit() || it == '.' }
        if (cleaned.count { it == '.' } <= 1) {
            _uiState.update {
                it.copy(monthlyFeeInput = cleaned, monthlyFeeError = null, generalError = null)
            }
        }
    }

    fun onJoiningDateChange(isoDate: String) {
        _uiState.update { it.copy(joiningDateIso = isoDate, joiningDateError = null, generalError = null) }
    }

    fun onStatusChange(status: StudentStatus) {
        _uiState.update { it.copy(status = status, generalError = null) }
    }

    fun saveStudent() {
        val current = _uiState.value
        if (current.isSaving || current.isLoading) return

        val trimmedName = current.name.trim()
        val trimmedMobile = current.mobileNumber.trim()
        val digitsOnlyMobile = trimmedMobile.filter(Char::isDigit)
        val trimmedClass = current.classGrade.trim()
        val resolvedBoard = if (current.board == AcademicOptions.OTHER_BOARD) {
            current.customBoardInput.trim()
        } else {
            current.board.trim()
        }
        val feePaise = CurrencyUtils.parseRupeesToPaise(current.monthlyFeeInput)
        val validDate = DateUtils.parseIsoDate(current.joiningDateIso)

        val nameError = if (trimmedName.isEmpty()) "Enter student name." else null
        val mobileError = when {
            trimmedMobile.isEmpty() -> "Enter mobile number."
            digitsOnlyMobile.length < 7 || digitsOnlyMobile.length > 15 ->
                "Enter a valid mobile number (7–15 digits)."
            else -> null
        }
        val classError = if (trimmedClass.isEmpty()) "Select a class (Class 8 to Class 12)." else null
        val boardError = when {
            current.board.isEmpty() -> "Select a board."
            current.board == AcademicOptions.OTHER_BOARD && resolvedBoard.isEmpty() ->
                "Enter the board name."
            else -> null
        }
        val feeError = if (feePaise == null) "Enter a valid monthly fee greater than 0." else null
        val dateError = if (validDate == null) "Select a valid joining date." else null

        if (listOf(nameError, mobileError, classError, boardError, feeError, dateError).any { it != null }) {
            _uiState.update {
                it.copy(
                    nameError = nameError,
                    mobileError = mobileError,
                    classGradeError = classError,
                    boardError = boardError,
                    monthlyFeeError = feeError,
                    joiningDateError = dateError
                )
            }
            return
        }

        val draft = StudentDraft(
            name = trimmedName,
            mobileNumber = trimmedMobile,
            classGrade = trimmedClass,
            board = resolvedBoard,
            monthlyFeePaise = feePaise!!,
            joiningDate = current.joiningDateIso,
            status = current.status
        )

        _uiState.update { it.copy(isSaving = true, generalError = null) }
        viewModelScope.launch {
            runCatching {
                val id = current.studentId
                if (id == null) {
                    repository.addStudent(draft)
                } else {
                    repository.updateStudent(id, draft)
                }
            }.onSuccess {
                _uiState.update { it.copy(isSaving = false, saveSuccess = true) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        generalError = err.message ?: "Unable to save student. Please try again."
                    )
                }
            }
        }
    }
}
