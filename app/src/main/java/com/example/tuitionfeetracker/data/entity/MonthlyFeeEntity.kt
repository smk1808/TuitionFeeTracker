package com.example.tuitionfeetracker.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "monthly_fees",
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["studentId", "feeMonth", "feeYear"], unique = true),
        Index(value = ["feeYear", "feeMonth"]),
        Index(value = ["paidDate"]),
        Index(value = ["updatedAt"])
    ]
)
data class MonthlyFeeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val studentId: Long,
    val feeMonth: Int,
    val feeYear: Int,
    val expectedFeePaise: Long,
    val status: FeeStatus,
    /** Epoch millis when teacher marked the fee as PAID; null when UNPAID. */
    val paidDate: Long? = null,
    val createdAt: Long,
    val updatedAt: Long
)
