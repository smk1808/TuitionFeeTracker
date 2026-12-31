package com.example.tuitionfeetracker

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.tuitionfeetracker.data.database.TuitionDatabase
import com.example.tuitionfeetracker.data.entity.FeeStatus
import com.example.tuitionfeetracker.data.entity.MonthlyFeeEntity
import com.example.tuitionfeetracker.data.entity.StudentEntity
import com.example.tuitionfeetracker.data.entity.StudentStatus
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TuitionDatabaseTest {
    private lateinit var database: TuitionDatabase

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            TuitionDatabase::class.java
        ).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun uniqueConstraint_preventsDuplicateStudentMonthYear() = runBlocking {
        val studentId = database.studentDao().insertStudent(
            StudentEntity(
                name = "Rahul Sharma",
                mobileNumber = "9876543210",
                classGrade = "Class 8",
                monthlyFeePaise = 150000L,
                joiningDate = "2027-01-01",
                status = StudentStatus.ACTIVE,
                createdAt = 1_000L,
                updatedAt = 1_000L
            )
        )
        val row = MonthlyFeeEntity(
            studentId = studentId,
            feeMonth = 1,
            feeYear = 2027,
            expectedFeePaise = 150000L,
            status = FeeStatus.UNPAID,
            paidDate = null,
            createdAt = 1_000L,
            updatedAt = 1_000L
        )
        val inserted = database.monthlyFeeDao().insertFeesIgnore(listOf(row, row))
        assertEquals(2, inserted.size)
        assertEquals(-1L, inserted[1])
        assertEquals(1, database.monthlyFeeDao().getAllFees().size)
    }

    @Test(expected = SQLiteConstraintException::class)
    fun foreignKeyRestrict_blocksDeletingStudentWithFeeHistory() = runBlocking {
        val studentId = database.studentDao().insertStudent(
            StudentEntity(
                name = "Priya Das",
                mobileNumber = "9812345678",
                classGrade = "Class 10",
                monthlyFeePaise = 200000L,
                joiningDate = "2027-01-01",
                status = StudentStatus.ACTIVE,
                createdAt = 1_000L,
                updatedAt = 1_000L
            )
        )
        database.monthlyFeeDao().insertFeesAbort(
            listOf(
                MonthlyFeeEntity(
                    studentId = studentId,
                    feeMonth = 1,
                    feeYear = 2027,
                    expectedFeePaise = 200000L,
                    status = FeeStatus.PAID,
                    paidDate = 2_000L,
                    createdAt = 1_000L,
                    updatedAt = 2_000L
                )
            )
        )
        database.studentDao().deleteStudentById(studentId)
    }
}
