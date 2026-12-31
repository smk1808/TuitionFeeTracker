package com.example.tuitionfeetracker

import com.example.tuitionfeetracker.backup.BackupManager
import com.example.tuitionfeetracker.backup.BackupValidationException
import com.example.tuitionfeetracker.data.entity.FeeStatus
import com.example.tuitionfeetracker.data.entity.StudentStatus
import com.example.tuitionfeetracker.data.repository.DeleteStudentResult
import com.example.tuitionfeetracker.data.repository.RoomTuitionRepository
import com.example.tuitionfeetracker.data.repository.StudentDraft
import com.example.tuitionfeetracker.utils.CsvReportExporter
import com.example.tuitionfeetracker.utils.CurrencyUtils
import com.example.tuitionfeetracker.utils.SimpleReportRow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.YearMonth

class TuitionFeeTrackerUnitTest {

    private lateinit var db: FakeDatabaseState
    private lateinit var studentDao: FakeStudentDao
    private lateinit var feeDao: FakeMonthlyFeeDao
    private lateinit var settingsStore: FakeSettingsStore
    private lateinit var repository: RoomTuitionRepository
    private lateinit var backupManager: BackupManager
    private var nowMillis: Long = 1_798_700_000_000L

    @Before
    fun setUp() {
        db = FakeDatabaseState()
        studentDao = FakeStudentDao(db)
        feeDao = FakeMonthlyFeeDao(db)
        settingsStore = FakeSettingsStore()
        repository = RoomTuitionRepository(
            studentDao = studentDao,
            monthlyFeeDao = feeDao,
            transactionRunner = FakeTransactionRunner(db),
            clock = { nowMillis },
            currentYearMonthProvider = { YearMonth.of(2027, 1) }
        )
        backupManager = BackupManager(
            repository = repository,
            settingsStore = settingsStore,
            clock = { nowMillis }
        )
    }

    @Test
    fun studentRegistration_autoGeneratesCurrentMonthFeeOnlyWhenActiveAndEligible() = runTest {
        val activeId = repository.addStudent(
            StudentDraft("Rahul Sharma", "9876543210", "Class 8", 150000L, "2026-12-10", StudentStatus.ACTIVE)
        )
        val futureId = repository.addStudent(
            StudentDraft("Aman Roy", "9800000001", "Class 7", 120000L, "2027-02-01", StudentStatus.ACTIVE)
        )
        val inactiveId = repository.addStudent(
            StudentDraft("Priya Das", "9812345678", "Class 10", 200000L, "2026-11-01", StudentStatus.INACTIVE)
        )

        val janFees = repository.getFeesForMonth(2027, 1)
        assertEquals(1, janFees.size)
        assertEquals(activeId, janFees.first().studentId)
        assertEquals(FeeStatus.UNPAID, janFees.first().feeStatus)
        assertEquals(0, repository.countFeesForStudent(futureId))
        assertEquals(0, repository.countFeesForStudent(inactiveId))
    }

    @Test
    fun studentEditing_syncsCurrentUnpaidAmountWithoutBumpingUpdatedAtOrMutatingPaidHistory() = runTest {
        val id = repository.addStudent(
            StudentDraft("Rahul Sharma", "9876543210", "Class 8", 150000L, "2026-12-01", StudentStatus.ACTIVE)
        )
        repository.generateMonthlyFees(month = 12, year = 2026)
        val decFee = feeDao.getFeeByStudentAndMonth(id, 12, 2026)!!
        nowMillis += 5_000L
        repository.updateFeeStatus(decFee.id, FeeStatus.PAID)

        val janBefore = feeDao.getFeeByStudentAndMonth(id, 1, 2027)!!
        nowMillis += 5_000L
        repository.updateStudent(
            id,
            StudentDraft("Rahul K. Sharma", "9876543210", "Class 9", 180000L, "2026-12-01", StudentStatus.ACTIVE)
        )

        val updatedStudent = repository.getStudentById(id)!!
        assertEquals("Rahul K. Sharma", updatedStudent.name)
        assertEquals("Class 9", updatedStudent.classGrade)
        assertEquals(180000L, updatedStudent.monthlyFeePaise)

        // Past PAID record stays protected at original amount.
        val decAfter = feeDao.getFeeByStudentAndMonth(id, 12, 2026)!!
        assertEquals(150000L, decAfter.expectedFeePaise)
        assertEquals(FeeStatus.PAID, decAfter.status)

        // Current UNPAID record updates amount without falsely bumping updatedAt.
        val janAfter = feeDao.getFeeByStudentAndMonth(id, 1, 2027)!!
        assertEquals(180000L, janAfter.expectedFeePaise)
        assertEquals(janBefore.updatedAt, janAfter.updatedAt)
        assertEquals(janAfter.createdAt, janAfter.updatedAt)
    }

    @Test
    fun monthlyFeeGeneration_isIdempotentAndPreventsDuplicates() = runTest {
        repository.addStudent(
            StudentDraft("Rahul Sharma", "9876543210", "Class 8", 150000L, "2027-01-15", StudentStatus.ACTIVE)
        )
        repository.addStudent(
            StudentDraft("Aman Roy", "9800000002", "Class 7", 120000L, "2027-03-01", StudentStatus.ACTIVE)
        )

        val createdDec = repository.generateMonthlyFees(12, 2026)
        assertEquals(0, createdDec)

        val createdJanAgain = repository.generateMonthlyFees(1, 2027)
        assertEquals(0, createdJanAgain)

        val createdFebFirst = repository.generateMonthlyFees(2, 2027)
        val createdFebSecond = repository.generateMonthlyFees(2, 2027)
        assertEquals(1, createdFebFirst)
        assertEquals(0, createdFebSecond)

        val createdMarFirst = repository.generateMonthlyFees(3, 2027)
        assertEquals(2, createdMarFirst)
        assertEquals(2, repository.getFeesForMonth(2027, 3).size)
    }

    @Test
    fun deactivationAndDeletion_preserveHistoricalFeeRecords() = runTest {
        val withHistoryId = repository.addStudent(
            StudentDraft("Priya Das", "9812345678", "Class 10", 200000L, "2026-12-01", StudentStatus.ACTIVE)
        )
        val noHistoryId = repository.addStudent(
            StudentDraft("Future Student", "9999999999", "Class 6", 100000L, "2027-05-01", StudentStatus.ACTIVE)
        )

        // Deactivate Priya: existing Jan 2027 record remains, Feb 2027 is NOT generated.
        repository.setStudentStatus(withHistoryId, StudentStatus.INACTIVE)
        val febCreated = repository.generateMonthlyFees(2, 2027)
        assertEquals(0, febCreated)
        assertEquals(1, repository.countFeesForStudent(withHistoryId))
        assertNull(feeDao.getFeeByStudentAndMonth(withHistoryId, 2, 2027))

        // Deleting student with history is blocked safely.
        val blockedResult = repository.deleteStudentIfNoHistory(withHistoryId)
        assertEquals(DeleteStudentResult.HasFeeHistory(1), blockedResult)
        assertNotNull(repository.getStudentById(withHistoryId))

        // Deleting student with no history succeeds.
        val deletedResult = repository.deleteStudentIfNoHistory(noHistoryId)
        assertEquals(DeleteStudentResult.Deleted, deletedResult)
        assertNull(repository.getStudentById(noHistoryId))
    }

    @Test
    fun markPaidAndRevertToUnpaid_setsAndClearsPaidDateCorrectly() = runTest {
        val id = repository.addStudent(
            StudentDraft("Rahul Sharma", "9876543210", "Class 8", 150000L, "2027-01-01", StudentStatus.ACTIVE)
        )
        val janFee = feeDao.getFeeByStudentAndMonth(id, 1, 2027)!!
        assertNull(janFee.paidDate)

        // Mark PAID
        val paidTime = nowMillis + 60_000L
        nowMillis = paidTime
        repository.updateFeeStatus(janFee.id, FeeStatus.PAID)
        val afterPaid = feeDao.getFeeById(janFee.id)!!
        assertEquals(FeeStatus.PAID, afterPaid.status)
        assertEquals(paidTime, afterPaid.paidDate)

        // Revert to UNPAID -> paidDate must be cleared, updatedAt > createdAt
        val revertTime = nowMillis + 60_000L
        nowMillis = revertTime
        repository.updateFeeStatus(janFee.id, FeeStatus.UNPAID)
        val afterUnpaid = feeDao.getFeeById(janFee.id)!!
        assertEquals(FeeStatus.UNPAID, afterUnpaid.status)
        assertNull(afterUnpaid.paidDate)
        assertTrue(afterUnpaid.updatedAt > afterUnpaid.createdAt)

        // Still appears in calendar updates range as reverted to UNPAID
        val updates = repository.observeStatusUpdatesInRange(0L, revertTime + 1000L).first()
        assertEquals(1, updates.size)
        assertEquals(FeeStatus.UNPAID, updates.first().feeStatus)
    }

    @Test
    fun backupAndRestore_roundTripsAndValidatesCorruption() = runTest {
        val id1 = repository.addStudent(
            StudentDraft("Rahul Sharma", "9876543210", "Class 8", 150000L, "2027-01-01", StudentStatus.ACTIVE)
        )
        val id2 = repository.addStudent(
            StudentDraft("Priya Das", "9812345678", "Class 10", 200000L, "2027-01-01", StudentStatus.ACTIVE)
        )
        val fee1 = feeDao.getFeeByStudentAndMonth(id1, 1, 2027)!!
        nowMillis += 1_000L
        repository.updateFeeStatus(fee1.id, FeeStatus.PAID)

        val jsonBackup = backupManager.createBackupJson()
        assertTrue(jsonBackup.contains("Rahul Sharma"))
        assertTrue(jsonBackup.contains("\"backupVersion\": 1"))

        // Wipe DB and add unrelated student
        repository.replaceAllData(emptyList(), emptyList())
        repository.addStudent(
            StudentDraft("Temp Student", "9000000000", "Class 5", 80000L, "2027-01-01", StudentStatus.ACTIVE)
        )
        assertEquals(1, repository.getAllStudents().size)

        // Validate and restore
        val validated = backupManager.parseAndValidate(jsonBackup)
        assertEquals(2, validated.students.size)
        assertEquals(2, validated.monthlyFees.size)
        backupManager.restoreBackup(validated)

        assertEquals(2, repository.getAllStudents().size)
        assertEquals(2, repository.getAllFees().size)
        val restoredFee1 = feeDao.getFeeByStudentAndMonth(id1, 1, 2027)!!
        val restoredFee2 = feeDao.getFeeByStudentAndMonth(id2, 1, 2027)!!
        assertEquals(FeeStatus.PAID, restoredFee1.status)
        assertNotNull(restoredFee1.paidDate)
        assertEquals(FeeStatus.UNPAID, restoredFee2.status)
        assertNull(restoredFee2.paidDate)
    }

    @Test(expected = BackupValidationException::class)
    fun backupValidation_rejectsBrokenJson() {
        backupManager.parseAndValidate("{not valid json")
    }

    @Test(expected = BackupValidationException::class)
    fun backupValidation_rejectsUnsupportedVersion() {
        backupManager.parseAndValidate(
            """{"backupVersion":99,"createdAt":1700000000000,"createdAtIso":"2027-01-01T00:00:00Z","students":[],"monthlyFees":[]}"""
        )
    }

    @Test(expected = BackupValidationException::class)
    fun backupValidation_rejectsOrphanFeeRecord() {
        backupManager.parseAndValidate(
            """
            {
              "backupVersion": 1,
              "createdAt": 1700000000000,
              "createdAtIso": "2027-01-01T00:00:00Z",
              "students": [],
              "monthlyFees": [
                {"id":1,"studentId":999,"feeMonth":1,"feeYear":2027,"expectedFeePaise":150000,"status":"UNPAID","paidDate":null,"createdAt":1700000000000,"updatedAt":1700000000000}
              ]
            }
            """.trimIndent()
        )
    }

    @Test(expected = BackupValidationException::class)
    fun backupValidation_rejectsDuplicateStudentMonthYear() {
        backupManager.parseAndValidate(
            """
            {
              "backupVersion": 1,
              "createdAt": 1700000000000,
              "createdAtIso": "2027-01-01T00:00:00Z",
              "students": [
                {"id":1,"name":"Rahul","mobileNumber":"9876543210","classGrade":"Class 8","monthlyFeePaise":150000,"joiningDate":"2027-01-01","status":"ACTIVE","createdAt":1700000000000,"updatedAt":1700000000000}
              ],
              "monthlyFees": [
                {"id":1,"studentId":1,"feeMonth":1,"feeYear":2027,"expectedFeePaise":150000,"status":"UNPAID","paidDate":null,"createdAt":1700000000000,"updatedAt":1700000000000},
                {"id":2,"studentId":1,"feeMonth":1,"feeYear":2027,"expectedFeePaise":150000,"status":"UNPAID","paidDate":null,"createdAt":1700000000000,"updatedAt":1700000000000}
              ]
            }
            """.trimIndent()
        )
    }

    @Test(expected = BackupValidationException::class)
    fun backupValidation_rejectsPaidStatusWithoutPaidDate() {
        backupManager.parseAndValidate(
            """
            {
              "backupVersion": 1,
              "createdAt": 1700000000000,
              "createdAtIso": "2027-01-01T00:00:00Z",
              "students": [
                {"id":1,"name":"Rahul","mobileNumber":"9876543210","classGrade":"Class 8","monthlyFeePaise":150000,"joiningDate":"2027-01-01","status":"ACTIVE","createdAt":1700000000000,"updatedAt":1700000000000}
              ],
              "monthlyFees": [
                {"id":1,"studentId":1,"feeMonth":1,"feeYear":2027,"expectedFeePaise":150000,"status":"PAID","paidDate":null,"createdAt":1700000000000,"updatedAt":1700000000000}
              ]
            }
            """.trimIndent()
        )
    }

    @Test
    fun csvReportExporter_outputsSimpleThreeColumnsAndEscapesCommasQuotes() {
        val csv = CsvReportExporter.buildCsv(
            month = 1,
            year = 2027,
            rows = listOf(
                SimpleReportRow("Rahul Sharma", "Class 8", FeeStatus.PAID),
                SimpleReportRow("Das, \"Priya\"", "Class 10", FeeStatus.UNPAID)
            ),
            paidCount = 1,
            unpaidCount = 1
        )
        assertTrue(csv.contains("Selected Month,January 2027"))
        assertTrue(csv.contains("Total Paid,1"))
        assertTrue(csv.contains("Total Unpaid,1"))
        assertTrue(csv.contains("Student Name,Class,Fee Status"))
        assertTrue(csv.contains("Rahul Sharma,Class 8,PAID"))
        assertTrue(csv.contains("\"Das, \"\"Priya\"\"\",Class 10,UNPAID"))
    }

    @Test
    fun currencyUtils_parsesAndFormatsExactPaise() {
        assertEquals(150000L, CurrencyUtils.parseRupeesToPaise("1500"))
        assertEquals(150050L, CurrencyUtils.parseRupeesToPaise("1,500.50"))
        assertEquals(120025L, CurrencyUtils.parseRupeesToPaise("₹1200.25"))
        assertNull(CurrencyUtils.parseRupeesToPaise("0"))
        assertNull(CurrencyUtils.parseRupeesToPaise("-50"))
        assertNull(CurrencyUtils.parseRupeesToPaise("10.123"))
        assertEquals("1500", CurrencyUtils.paiseToEditableRupees(150000L))
        assertEquals("1500.5", CurrencyUtils.paiseToEditableRupees(150050L))
        assertEquals("₹1,500", CurrencyUtils.formatPaise(150000L))
        assertEquals("₹1,50,000.50", CurrencyUtils.formatPaise(15000050L))
    }
}
