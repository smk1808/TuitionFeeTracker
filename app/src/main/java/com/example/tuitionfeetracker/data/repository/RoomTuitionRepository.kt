package com.example.tuitionfeetracker.data.repository

import androidx.room.withTransaction
import com.example.tuitionfeetracker.data.dao.MonthlyFeeDao
import com.example.tuitionfeetracker.data.dao.StudentDao
import com.example.tuitionfeetracker.data.database.TuitionDatabase
import com.example.tuitionfeetracker.data.entity.FeeStatus
import com.example.tuitionfeetracker.data.entity.MonthlyFeeEntity
import com.example.tuitionfeetracker.data.entity.MonthlyFeeWithStudent
import com.example.tuitionfeetracker.data.entity.StudentEntity
import com.example.tuitionfeetracker.data.entity.StudentStatus
import com.example.tuitionfeetracker.utils.DateUtils
import kotlinx.coroutines.flow.Flow
import java.time.YearMonth

interface TransactionRunner {
    suspend fun <T> run(block: suspend () -> T): T
}

class RoomTuitionRepository(
    private val studentDao: StudentDao,
    private val monthlyFeeDao: MonthlyFeeDao,
    private val transactionRunner: TransactionRunner,
    private val clock: () -> Long = System::currentTimeMillis,
    private val currentYearMonthProvider: () -> YearMonth = { DateUtils.currentYearMonth() }
) : TuitionRepository {

    constructor(database: TuitionDatabase) : this(
        studentDao = database.studentDao(),
        monthlyFeeDao = database.monthlyFeeDao(),
        transactionRunner = object : TransactionRunner {
            override suspend fun <T> run(block: suspend () -> T): T =
                database.withTransaction(block)
        }
    )

    override fun observeAllStudents(): Flow<List<StudentEntity>> =
        studentDao.observeAllStudents()

    override fun observeStudentById(studentId: Long): Flow<StudentEntity?> =
        studentDao.observeStudentById(studentId)

    override fun observeFeesForMonth(year: Int, month: Int): Flow<List<MonthlyFeeWithStudent>> =
        monthlyFeeDao.observeFeesForMonth(year, month)

    override fun observeFeesForStudent(studentId: Long): Flow<List<MonthlyFeeEntity>> =
        monthlyFeeDao.observeFeesForStudent(studentId)

    override fun observeRecentStatusUpdates(limit: Int): Flow<List<MonthlyFeeWithStudent>> =
        monthlyFeeDao.observeRecentStatusUpdates(limit)

    override fun observeStatusUpdatesInRange(
        startMillis: Long,
        endMillis: Long
    ): Flow<List<MonthlyFeeWithStudent>> =
        monthlyFeeDao.observeStatusUpdatesInRange(startMillis, endMillis)

    override suspend fun getAllStudents(): List<StudentEntity> =
        studentDao.getAllStudents()

    override suspend fun getStudentById(studentId: Long): StudentEntity? =
        studentDao.getStudentById(studentId)

    override suspend fun getAllFees(): List<MonthlyFeeEntity> =
        monthlyFeeDao.getAllFees()

    override suspend fun getFeesForMonth(year: Int, month: Int): List<MonthlyFeeWithStudent> =
        monthlyFeeDao.getFeesForMonth(year, month)

    override suspend fun countFeesForStudent(studentId: Long): Int =
        monthlyFeeDao.countFeesForStudent(studentId)

    override suspend fun countFeesForStudents(studentIds: Collection<Long>): Int {
        val ids = studentIds.distinct()
        if (ids.isEmpty()) return 0
        return monthlyFeeDao.countFeesForStudents(ids)
    }

    override suspend fun addStudent(draft: StudentDraft): Long = transactionRunner.run {
        val now = clock()
        val entity = StudentEntity(
            name = draft.name.trim(),
            mobileNumber = draft.mobileNumber.trim(),
            classGrade = draft.classGrade.trim(),
            board = draft.board.trim(),
            monthlyFeePaise = draft.monthlyFeePaise,
            joiningDate = draft.joiningDate.trim(),
            status = draft.status,
            createdAt = now,
            updatedAt = now
        )
        val studentId = studentDao.insertStudent(entity)
        val currentYm = currentYearMonthProvider()
        if (entity.status == StudentStatus.ACTIVE &&
            DateUtils.isEligibleForFeeMonth(entity.joiningDate, currentYm.monthValue, currentYm.year)
        ) {
            monthlyFeeDao.insertFeesIgnore(
                listOf(
                    MonthlyFeeEntity(
                        studentId = studentId,
                        feeMonth = currentYm.monthValue,
                        feeYear = currentYm.year,
                        expectedFeePaise = entity.monthlyFeePaise,
                        status = FeeStatus.UNPAID,
                        paidDate = null,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            )
        }
        studentId
    }

    override suspend fun updateStudent(studentId: Long, draft: StudentDraft) =
        transactionRunner.run {
            val existing = studentDao.getStudentById(studentId)
                ?: throw IllegalArgumentException("Student not found")
            val now = clock()
            val updated = existing.copy(
                name = draft.name.trim(),
                mobileNumber = draft.mobileNumber.trim(),
                classGrade = draft.classGrade.trim(),
                board = draft.board.trim(),
                monthlyFeePaise = draft.monthlyFeePaise,
                joiningDate = draft.joiningDate.trim(),
                status = draft.status,
                updatedAt = now
            )
            studentDao.updateStudent(updated)

            val currentYm = currentYearMonthProvider()
            if (updated.status == StudentStatus.ACTIVE &&
                DateUtils.isEligibleForFeeMonth(
                    updated.joiningDate,
                    currentYm.monthValue,
                    currentYm.year
                )
            ) {
                val inserted = monthlyFeeDao.insertFeesIgnore(
                    listOf(
                        MonthlyFeeEntity(
                            studentId = updated.id,
                            feeMonth = currentYm.monthValue,
                            feeYear = currentYm.year,
                            expectedFeePaise = updated.monthlyFeePaise,
                            status = FeeStatus.UNPAID,
                            paidDate = null,
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                )
                // If an unpaid record already exists for the current month, keep its amount in sync
                // without bumping updatedAt (preserves true calendar status-change history).
                if (inserted.firstOrNull() == -1L) {
                    monthlyFeeDao.updateCurrentUnpaidExpectedFee(
                        studentId = updated.id,
                        month = currentYm.monthValue,
                        year = currentYm.year,
                        expectedFeePaise = updated.monthlyFeePaise
                    )
                }
            }
        }

    override suspend fun setStudentStatus(studentId: Long, status: StudentStatus) =
        transactionRunner.run {
            val existing = studentDao.getStudentById(studentId) ?: return@run
            val now = clock()
            studentDao.updateStudentStatus(studentId, status, now)
            if (status == StudentStatus.ACTIVE) {
                val currentYm = currentYearMonthProvider()
                if (DateUtils.isEligibleForFeeMonth(
                        existing.joiningDate,
                        currentYm.monthValue,
                        currentYm.year
                    )
                ) {
                    monthlyFeeDao.insertFeesIgnore(
                        listOf(
                            MonthlyFeeEntity(
                                studentId = existing.id,
                                feeMonth = currentYm.monthValue,
                                feeYear = currentYm.year,
                                expectedFeePaise = existing.monthlyFeePaise,
                                status = FeeStatus.UNPAID,
                                paidDate = null,
                                createdAt = now,
                                updatedAt = now
                            )
                        )
                    )
                }
            }
        }

    override suspend fun setStudentsStatus(
        studentIds: Collection<Long>,
        status: StudentStatus
    ) = transactionRunner.run {
        val ids = studentIds.distinct()
        if (ids.isEmpty()) return@run
        val now = clock()
        studentDao.updateStudentsStatus(ids, status, now)
        if (status == StudentStatus.ACTIVE) {
            val currentYm = currentYearMonthProvider()
            val candidates = ids.mapNotNull { id ->
                val student = studentDao.getStudentById(id) ?: return@mapNotNull null
                if (!DateUtils.isEligibleForFeeMonth(
                        student.joiningDate,
                        currentYm.monthValue,
                        currentYm.year
                    )
                ) {
                    return@mapNotNull null
                }
                MonthlyFeeEntity(
                    studentId = student.id,
                    feeMonth = currentYm.monthValue,
                    feeYear = currentYm.year,
                    expectedFeePaise = student.monthlyFeePaise,
                    status = FeeStatus.UNPAID,
                    paidDate = null,
                    createdAt = now,
                    updatedAt = now
                )
            }
            if (candidates.isNotEmpty()) {
                monthlyFeeDao.insertFeesIgnore(candidates)
            }
        }
    }

    override suspend fun deleteStudentIfNoHistory(studentId: Long): DeleteStudentResult =
        transactionRunner.run {
            studentDao.getStudentById(studentId) ?: return@run DeleteStudentResult.NotFound
            val feeCount = monthlyFeeDao.countFeesForStudent(studentId)
            if (feeCount > 0) {
                DeleteStudentResult.HasFeeHistory(feeCount)
            } else {
                studentDao.deleteStudentById(studentId)
                DeleteStudentResult.Deleted
            }
        }

    override suspend fun deleteStudentsPermanently(studentIds: Collection<Long>): Int =
        transactionRunner.run {
            val ids = studentIds.distinct()
            if (ids.isEmpty()) return@run 0
            monthlyFeeDao.deleteFeesForStudents(ids)
            studentDao.deleteStudentsByIds(ids)
            ids.size
        }

    override suspend fun generateMonthlyFees(month: Int, year: Int): Int =
        transactionRunner.run {
            require(month in 1..12) { "Invalid month: $month" }
            require(year in 2000..2100) { "Invalid year: $year" }

            val activeStudents = studentDao.getStudentsByStatus(StudentStatus.ACTIVE)
            val eligible = activeStudents.filter { student ->
                DateUtils.isEligibleForFeeMonth(student.joiningDate, month, year)
            }
            if (eligible.isEmpty()) return@run 0

            val now = clock()
            val candidates = eligible.map { student ->
                MonthlyFeeEntity(
                    studentId = student.id,
                    feeMonth = month,
                    feeYear = year,
                    expectedFeePaise = student.monthlyFeePaise,
                    status = FeeStatus.UNPAID,
                    paidDate = null,
                    createdAt = now,
                    updatedAt = now
                )
            }
            val results = monthlyFeeDao.insertFeesIgnore(candidates)
            results.count { it != -1L }
        }

    override suspend fun updateFeeStatus(feeId: Long, newStatus: FeeStatus) =
        transactionRunner.run {
            val existing = monthlyFeeDao.getFeeById(feeId) ?: return@run
            if (existing.status == newStatus) return@run
            val rawNow = clock()
            // Ensure updatedAt strictly advances past createdAt when reverting to UNPAID
            // even if toggled within the same millisecond (e.g., in fast tests or quick taps).
            val now = maxOf(rawNow, existing.createdAt + 1L)
            val paidDate = if (newStatus == FeeStatus.PAID) now else null
            monthlyFeeDao.updateFeeStatus(
                feeId = feeId,
                status = newStatus,
                paidDate = paidDate,
                updatedAt = now
            )
        }

    override suspend fun replaceAllData(
        students: List<StudentEntity>,
        fees: List<MonthlyFeeEntity>
    ) = transactionRunner.run {
        monthlyFeeDao.deleteAllFees()
        studentDao.deleteAllStudents()
        if (students.isNotEmpty()) {
            studentDao.insertStudents(students)
        }
        if (fees.isNotEmpty()) {
            monthlyFeeDao.insertFeesAbort(fees)
        }
    }
}
