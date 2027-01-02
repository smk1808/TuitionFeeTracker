package com.example.tuitionfeetracker

import com.example.tuitionfeetracker.data.dao.MonthlyFeeDao
import com.example.tuitionfeetracker.data.dao.StudentDao
import com.example.tuitionfeetracker.data.entity.FeeStatus
import com.example.tuitionfeetracker.data.entity.MonthlyFeeEntity
import com.example.tuitionfeetracker.data.entity.MonthlyFeeWithStudent
import com.example.tuitionfeetracker.data.entity.StudentEntity
import com.example.tuitionfeetracker.data.entity.StudentStatus
import com.example.tuitionfeetracker.data.repository.AppSettings
import com.example.tuitionfeetracker.data.repository.SettingsStore
import com.example.tuitionfeetracker.data.repository.TransactionRunner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class FakeDatabaseState {
    val students = MutableStateFlow<List<StudentEntity>>(emptyList())
    val fees = MutableStateFlow<List<MonthlyFeeEntity>>(emptyList())
    var nextStudentId: Long = 1L
    var nextFeeId: Long = 1L

    fun snapshot(): Snapshot = Snapshot(
        students = students.value,
        fees = fees.value,
        nextStudentId = nextStudentId,
        nextFeeId = nextFeeId
    )

    fun restore(snapshot: Snapshot) {
        students.value = snapshot.students
        fees.value = snapshot.fees
        nextStudentId = snapshot.nextStudentId
        nextFeeId = snapshot.nextFeeId
    }

    data class Snapshot(
        val students: List<StudentEntity>,
        val fees: List<MonthlyFeeEntity>,
        val nextStudentId: Long,
        val nextFeeId: Long
    )
}

class FakeTransactionRunner(private val db: FakeDatabaseState) : TransactionRunner {
    override suspend fun <T> run(block: suspend () -> T): T {
        val snap = db.snapshot()
        return try {
            block()
        } catch (t: Throwable) {
            db.restore(snap)
            throw t
        }
    }
}

class FakeStudentDao(private val db: FakeDatabaseState) : StudentDao {
    override fun observeAllStudents(): Flow<List<StudentEntity>> =
        db.students.map { list -> list.sortedBy { it.name.lowercase() } }

    override suspend fun getAllStudents(): List<StudentEntity> =
        db.students.value.sortedBy { it.name.lowercase() }

    override suspend fun getStudentsByStatus(status: StudentStatus): List<StudentEntity> =
        db.students.value.filter { it.status == status }.sortedBy { it.name.lowercase() }

    override fun observeStudentById(studentId: Long): Flow<StudentEntity?> =
        db.students.map { list -> list.firstOrNull { it.id == studentId } }

    override suspend fun getStudentById(studentId: Long): StudentEntity? =
        db.students.value.firstOrNull { it.id == studentId }

    override suspend fun insertStudent(student: StudentEntity): Long {
        val assignedId = if (student.id > 0L) student.id else db.nextStudentId++
        if (db.students.value.any { it.id == assignedId }) {
            throw IllegalStateException("Duplicate student ID: $assignedId")
        }
        val toInsert = student.copy(id = assignedId)
        db.nextStudentId = maxOf(db.nextStudentId, assignedId + 1L)
        db.students.value = db.students.value + toInsert
        return assignedId
    }

    override suspend fun insertStudents(students: List<StudentEntity>) {
        students.forEach { insertStudent(it) }
    }

    override suspend fun updateStudent(student: StudentEntity) {
        db.students.value = db.students.value.map { if (it.id == student.id) student else it }
    }

    override suspend fun updateStudentStatus(studentId: Long, status: StudentStatus, updatedAt: Long) {
        db.students.value = db.students.value.map {
            if (it.id == studentId) it.copy(status = status, updatedAt = updatedAt) else it
        }
    }

    override suspend fun updateStudentsStatus(
        studentIds: List<Long>,
        status: StudentStatus,
        updatedAt: Long
    ) {
        val idSet = studentIds.toSet()
        db.students.value = db.students.value.map {
            if (it.id in idSet) it.copy(status = status, updatedAt = updatedAt) else it
        }
    }

    override suspend fun deleteStudentById(studentId: Long) {
        if (db.fees.value.any { it.studentId == studentId }) {
            throw IllegalStateException("FOREIGN KEY constraint failed (RESTRICT)")
        }
        db.students.value = db.students.value.filterNot { it.id == studentId }
    }

    override suspend fun deleteStudentsByIds(studentIds: List<Long>) {
        val idSet = studentIds.toSet()
        if (db.fees.value.any { it.studentId in idSet }) {
            throw IllegalStateException("FOREIGN KEY constraint failed (RESTRICT)")
        }
        db.students.value = db.students.value.filterNot { it.id in idSet }
    }

    override suspend fun deleteAllStudents() {
        if (db.fees.value.isNotEmpty()) {
            throw IllegalStateException("FOREIGN KEY constraint failed (RESTRICT)")
        }
        db.students.value = emptyList()
    }
}

class FakeMonthlyFeeDao(private val db: FakeDatabaseState) : MonthlyFeeDao {
    private fun join(
        fees: List<MonthlyFeeEntity>,
        students: List<StudentEntity>
    ): List<MonthlyFeeWithStudent> {
        val byId = students.associateBy { it.id }
        return fees.mapNotNull { fee ->
            val s = byId[fee.studentId] ?: return@mapNotNull null
            MonthlyFeeWithStudent(
                feeId = fee.id,
                studentId = s.id,
                studentName = s.name,
                mobileNumber = s.mobileNumber,
                classGrade = s.classGrade,
                board = s.board,
                studentStatus = s.status,
                feeMonth = fee.feeMonth,
                feeYear = fee.feeYear,
                expectedFeePaise = fee.expectedFeePaise,
                feeStatus = fee.status,
                paidDate = fee.paidDate,
                createdAt = fee.createdAt,
                updatedAt = fee.updatedAt
            )
        }
    }

    override suspend fun getAllFees(): List<MonthlyFeeEntity> =
        db.fees.value.sortedWith(
            compareByDescending<MonthlyFeeEntity> { it.feeYear }
                .thenByDescending { it.feeMonth }
                .thenBy { it.id }
        )

    override fun observeFeesForMonth(year: Int, month: Int): Flow<List<MonthlyFeeWithStudent>> =
        combine(db.fees, db.students) { fees, students ->
            join(fees.filter { it.feeYear == year && it.feeMonth == month }, students)
                .sortedBy { it.studentName.lowercase() }
        }

    override suspend fun getFeesForMonth(year: Int, month: Int): List<MonthlyFeeWithStudent> =
        join(db.fees.value.filter { it.feeYear == year && it.feeMonth == month }, db.students.value)
            .sortedBy { it.studentName.lowercase() }

    override fun observeFeesForStudent(studentId: Long): Flow<List<MonthlyFeeEntity>> =
        db.fees.map { list ->
            list.filter { it.studentId == studentId }
                .sortedWith(compareByDescending<MonthlyFeeEntity> { it.feeYear }.thenByDescending { it.feeMonth })
        }

    override suspend fun countFeesForStudent(studentId: Long): Int =
        db.fees.value.count { it.studentId == studentId }

    override suspend fun countFeesForStudents(studentIds: List<Long>): Int {
        val idSet = studentIds.toSet()
        return db.fees.value.count { it.studentId in idSet }
    }

    override suspend fun getFeeById(feeId: Long): MonthlyFeeEntity? =
        db.fees.value.firstOrNull { it.id == feeId }

    override suspend fun getFeeByStudentAndMonth(
        studentId: Long,
        month: Int,
        year: Int
    ): MonthlyFeeEntity? = db.fees.value.firstOrNull {
        it.studentId == studentId && it.feeMonth == month && it.feeYear == year
    }

    override fun observeRecentStatusUpdates(limit: Int): Flow<List<MonthlyFeeWithStudent>> =
        combine(db.fees, db.students) { fees, students ->
            join(
                fees.filter {
                    (it.status == FeeStatus.PAID && it.paidDate != null) ||
                        (it.status == FeeStatus.UNPAID && it.updatedAt > it.createdAt)
                },
                students
            )
                .sortedByDescending { it.paidDate ?: it.updatedAt }
                .take(limit)
        }

    override fun observeStatusUpdatesInRange(
        startMillis: Long,
        endMillis: Long
    ): Flow<List<MonthlyFeeWithStudent>> =
        combine(db.fees, db.students) { fees, students ->
            join(
                fees.filter {
                    (it.status == FeeStatus.PAID && it.paidDate != null && it.paidDate in startMillis..endMillis) ||
                        (it.status == FeeStatus.UNPAID && it.updatedAt > it.createdAt && it.updatedAt in startMillis..endMillis)
                },
                students
            ).sortedByDescending { it.paidDate ?: it.updatedAt }
        }

    override suspend fun insertFeesIgnore(fees: List<MonthlyFeeEntity>): List<Long> {
        val current = db.fees.value.toMutableList()
        val results = mutableListOf<Long>()
        for (fee in fees) {
            val duplicate = current.any {
                it.studentId == fee.studentId &&
                    it.feeMonth == fee.feeMonth &&
                    it.feeYear == fee.feeYear
            }
            if (duplicate) {
                results.add(-1L)
            } else {
                val id = if (fee.id > 0L) fee.id else db.nextFeeId++
                db.nextFeeId = maxOf(db.nextFeeId, id + 1L)
                current.add(fee.copy(id = id))
                results.add(id)
            }
        }
        db.fees.value = current
        return results
    }

    override suspend fun insertFeesAbort(fees: List<MonthlyFeeEntity>) {
        val current = db.fees.value.toMutableList()
        val studentIds = db.students.value.map { it.id }.toSet()
        for (fee in fees) {
            if (fee.studentId !in studentIds) {
                throw IllegalStateException("FOREIGN KEY constraint failed for student ${fee.studentId}")
            }
            val duplicate = current.any {
                it.studentId == fee.studentId &&
                    it.feeMonth == fee.feeMonth &&
                    it.feeYear == fee.feeYear
            }
            if (duplicate) {
                throw IllegalStateException("UNIQUE constraint failed on (studentId, feeMonth, feeYear)")
            }
            val id = if (fee.id > 0L) fee.id else db.nextFeeId++
            db.nextFeeId = maxOf(db.nextFeeId, id + 1L)
            current.add(fee.copy(id = id))
        }
        db.fees.value = current
    }

    override suspend fun updateFeeStatus(
        feeId: Long,
        status: FeeStatus,
        paidDate: Long?,
        updatedAt: Long
    ) {
        db.fees.value = db.fees.value.map {
            if (it.id == feeId) it.copy(status = status, paidDate = paidDate, updatedAt = updatedAt)
            else it
        }
    }

    override suspend fun updateCurrentUnpaidExpectedFee(
        studentId: Long,
        month: Int,
        year: Int,
        expectedFeePaise: Long
    ) {
        db.fees.value = db.fees.value.map {
            if (it.studentId == studentId && it.feeMonth == month && it.feeYear == year && it.status == FeeStatus.UNPAID) {
                it.copy(expectedFeePaise = expectedFeePaise)
            } else {
                it
            }
        }
    }

    override suspend fun deleteFeesForStudents(studentIds: List<Long>) {
        val idSet = studentIds.toSet()
        db.fees.value = db.fees.value.filterNot { it.studentId in idSet }
    }

    override suspend fun deleteAllFees() {
        db.fees.value = emptyList()
    }
}

class FakeSettingsStore : SettingsStore {
    private var settings = AppSettings()
    override fun getSettings(): AppSettings = settings
    override fun setLastBackupAt(timestampMillis: Long) {
        settings = settings.copy(lastBackupAt = timestampMillis)
    }
    override fun setLastRestoreAt(timestampMillis: Long) {
        settings = settings.copy(lastRestoreAt = timestampMillis)
    }
    override fun applySettings(settings: AppSettings) {
        this.settings = settings
    }
}
