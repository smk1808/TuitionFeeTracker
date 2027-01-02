package com.example.tuitionfeetracker.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.tuitionfeetracker.data.entity.FeeStatus
import com.example.tuitionfeetracker.data.entity.MonthlyFeeEntity
import com.example.tuitionfeetracker.data.entity.MonthlyFeeWithStudent
import kotlinx.coroutines.flow.Flow

@Dao
interface MonthlyFeeDao {
    @Query("SELECT * FROM monthly_fees ORDER BY feeYear DESC, feeMonth DESC, id ASC")
    suspend fun getAllFees(): List<MonthlyFeeEntity>

    @Query(
        """
        SELECT 
            f.id AS feeId,
            s.id AS studentId,
            s.name AS studentName,
            s.mobileNumber AS mobileNumber,
            s.classGrade AS classGrade,
            s.board AS board,
            s.status AS studentStatus,
            f.feeMonth AS feeMonth,
            f.feeYear AS feeYear,
            f.expectedFeePaise AS expectedFeePaise,
            f.status AS feeStatus,
            f.paidDate AS paidDate,
            f.createdAt AS createdAt,
            f.updatedAt AS updatedAt
        FROM monthly_fees f
        INNER JOIN students s ON s.id = f.studentId
        WHERE f.feeYear = :year AND f.feeMonth = :month
        ORDER BY s.name COLLATE NOCASE ASC
        """
    )
    fun observeFeesForMonth(year: Int, month: Int): Flow<List<MonthlyFeeWithStudent>>

    @Query(
        """
        SELECT 
            f.id AS feeId,
            s.id AS studentId,
            s.name AS studentName,
            s.mobileNumber AS mobileNumber,
            s.classGrade AS classGrade,
            s.board AS board,
            s.status AS studentStatus,
            f.feeMonth AS feeMonth,
            f.feeYear AS feeYear,
            f.expectedFeePaise AS expectedFeePaise,
            f.status AS feeStatus,
            f.paidDate AS paidDate,
            f.createdAt AS createdAt,
            f.updatedAt AS updatedAt
        FROM monthly_fees f
        INNER JOIN students s ON s.id = f.studentId
        WHERE f.feeYear = :year AND f.feeMonth = :month
        ORDER BY s.name COLLATE NOCASE ASC
        """
    )
    suspend fun getFeesForMonth(year: Int, month: Int): List<MonthlyFeeWithStudent>

    @Query(
        """
        SELECT * FROM monthly_fees
        WHERE studentId = :studentId
        ORDER BY feeYear DESC, feeMonth DESC
        """
    )
    fun observeFeesForStudent(studentId: Long): Flow<List<MonthlyFeeEntity>>

    @Query("SELECT COUNT(*) FROM monthly_fees WHERE studentId = :studentId")
    suspend fun countFeesForStudent(studentId: Long): Int

    @Query("SELECT COUNT(*) FROM monthly_fees WHERE studentId IN (:studentIds)")
    suspend fun countFeesForStudents(studentIds: List<Long>): Int

    @Query("SELECT * FROM monthly_fees WHERE id = :feeId LIMIT 1")
    suspend fun getFeeById(feeId: Long): MonthlyFeeEntity?

    @Query(
        """
        SELECT * FROM monthly_fees
        WHERE studentId = :studentId AND feeMonth = :month AND feeYear = :year
        LIMIT 1
        """
    )
    suspend fun getFeeByStudentAndMonth(studentId: Long, month: Int, year: Int): MonthlyFeeEntity?

    @Query(
        """
        SELECT 
            f.id AS feeId,
            s.id AS studentId,
            s.name AS studentName,
            s.mobileNumber AS mobileNumber,
            s.classGrade AS classGrade,
            s.board AS board,
            s.status AS studentStatus,
            f.feeMonth AS feeMonth,
            f.feeYear AS feeYear,
            f.expectedFeePaise AS expectedFeePaise,
            f.status AS feeStatus,
            f.paidDate AS paidDate,
            f.createdAt AS createdAt,
            f.updatedAt AS updatedAt
        FROM monthly_fees f
        INNER JOIN students s ON s.id = f.studentId
        WHERE (f.status = 'PAID' AND f.paidDate IS NOT NULL)
           OR (f.status = 'UNPAID' AND f.updatedAt > f.createdAt)
        ORDER BY COALESCE(f.paidDate, f.updatedAt) DESC
        LIMIT :limit
        """
    )
    fun observeRecentStatusUpdates(limit: Int = 10): Flow<List<MonthlyFeeWithStudent>>

    @Query(
        """
        SELECT 
            f.id AS feeId,
            s.id AS studentId,
            s.name AS studentName,
            s.mobileNumber AS mobileNumber,
            s.classGrade AS classGrade,
            s.board AS board,
            s.status AS studentStatus,
            f.feeMonth AS feeMonth,
            f.feeYear AS feeYear,
            f.expectedFeePaise AS expectedFeePaise,
            f.status AS feeStatus,
            f.paidDate AS paidDate,
            f.createdAt AS createdAt,
            f.updatedAt AS updatedAt
        FROM monthly_fees f
        INNER JOIN students s ON s.id = f.studentId
        WHERE (f.status = 'PAID' AND f.paidDate BETWEEN :startMillis AND :endMillis)
           OR (f.status = 'UNPAID' AND f.updatedAt > f.createdAt AND f.updatedAt BETWEEN :startMillis AND :endMillis)
        ORDER BY COALESCE(f.paidDate, f.updatedAt) DESC
        """
    )
    fun observeStatusUpdatesInRange(
        startMillis: Long,
        endMillis: Long
    ): Flow<List<MonthlyFeeWithStudent>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFeesIgnore(fees: List<MonthlyFeeEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertFeesAbort(fees: List<MonthlyFeeEntity>)

    @Query(
        """
        UPDATE monthly_fees
        SET status = :status,
            paidDate = :paidDate,
            updatedAt = :updatedAt
        WHERE id = :feeId
        """
    )
    suspend fun updateFeeStatus(
        feeId: Long,
        status: FeeStatus,
        paidDate: Long?,
        updatedAt: Long
    )

    @Query(
        """
        UPDATE monthly_fees
        SET expectedFeePaise = :expectedFeePaise
        WHERE studentId = :studentId
          AND feeMonth = :month
          AND feeYear = :year
          AND status = 'UNPAID'
        """
    )
    suspend fun updateCurrentUnpaidExpectedFee(
        studentId: Long,
        month: Int,
        year: Int,
        expectedFeePaise: Long
    )

    @Query("DELETE FROM monthly_fees WHERE studentId IN (:studentIds)")
    suspend fun deleteFeesForStudents(studentIds: List<Long>)

    @Query("DELETE FROM monthly_fees")
    suspend fun deleteAllFees()
}
