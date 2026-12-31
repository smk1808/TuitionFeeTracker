package com.example.tuitionfeetracker.data.entity

/**
 * Joined projection pairing a monthly fee record with its student's details.
 */
data class MonthlyFeeWithStudent(
    val feeId: Long,
    val studentId: Long,
    val studentName: String,
    val mobileNumber: String,
    val classGrade: String,
    val board: String = "",
    val studentStatus: StudentStatus,
    val feeMonth: Int,
    val feeYear: Int,
    val expectedFeePaise: Long,
    val feeStatus: FeeStatus,
    val paidDate: Long?,
    val createdAt: Long,
    val updatedAt: Long
) {
    /**
     * Timestamp representing the most recent teacher-initiated status change,
     * or null if the record is still in its auto-generated UNPAID state.
     */
    val statusChangeTimestamp: Long?
        get() = when {
            feeStatus == FeeStatus.PAID && paidDate != null -> paidDate
            feeStatus == FeeStatus.UNPAID && updatedAt > createdAt -> updatedAt
            else -> null
        }
}
