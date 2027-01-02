package com.example.tuitionfeetracker.data.repository

import com.example.tuitionfeetracker.data.entity.FeeStatus
import com.example.tuitionfeetracker.data.entity.MonthlyFeeEntity
import com.example.tuitionfeetracker.data.entity.MonthlyFeeWithStudent
import com.example.tuitionfeetracker.data.entity.StudentEntity
import com.example.tuitionfeetracker.data.entity.StudentStatus
import kotlinx.coroutines.flow.Flow

sealed interface DeleteStudentResult {
    data object Deleted : DeleteStudentResult
    data class HasFeeHistory(val feeRecordCount: Int) : DeleteStudentResult
    data object NotFound : DeleteStudentResult
}

data class StudentDraft(
    val name: String,
    val mobileNumber: String,
    val classGrade: String,
    val board: String = "",
    val monthlyFeePaise: Long,
    val joiningDate: String,
    val status: StudentStatus
)

interface TuitionRepository {
    fun observeAllStudents(): Flow<List<StudentEntity>>
    fun observeStudentById(studentId: Long): Flow<StudentEntity?>
    fun observeFeesForMonth(year: Int, month: Int): Flow<List<MonthlyFeeWithStudent>>
    fun observeFeesForStudent(studentId: Long): Flow<List<MonthlyFeeEntity>>
    fun observeRecentStatusUpdates(limit: Int = 8): Flow<List<MonthlyFeeWithStudent>>
    fun observeStatusUpdatesInRange(startMillis: Long, endMillis: Long): Flow<List<MonthlyFeeWithStudent>>

    suspend fun getAllStudents(): List<StudentEntity>
    suspend fun getStudentById(studentId: Long): StudentEntity?
    suspend fun getAllFees(): List<MonthlyFeeEntity>
    suspend fun getFeesForMonth(year: Int, month: Int): List<MonthlyFeeWithStudent>
    suspend fun countFeesForStudent(studentId: Long): Int
    suspend fun countFeesForStudents(studentIds: Collection<Long>): Int

    suspend fun addStudent(draft: StudentDraft): Long
    suspend fun updateStudent(studentId: Long, draft: StudentDraft)
    suspend fun setStudentStatus(studentId: Long, status: StudentStatus)
    suspend fun setStudentsStatus(studentIds: Collection<Long>, status: StudentStatus)
    suspend fun deleteStudentIfNoHistory(studentId: Long): DeleteStudentResult

    /**
     * Permanently deletes the specified student(s) and any associated monthly fee history
     * inside a single atomic transaction. Returns the number of students requested for deletion.
     */
    suspend fun deleteStudentsPermanently(studentIds: Collection<Long>): Int

    /**
     * Safely and idempotently generates UNPAID monthly fee records for eligible active students.
     * Returns the number of newly created records.
     */
    suspend fun generateMonthlyFees(month: Int, year: Int): Int

    /**
     * Updates a fee record's status atomically.
     * - When marking PAID, sets paidDate to the current timestamp.
     * - When marking UNPAID, clears paidDate to null.
     */
    suspend fun updateFeeStatus(feeId: Long, newStatus: FeeStatus)

    /**
     * Atomically replaces all local student and monthly fee records with backup data.
     */
    suspend fun replaceAllData(students: List<StudentEntity>, fees: List<MonthlyFeeEntity>)
}
