package com.example.tuitionfeetracker.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "students",
    indices = [
        Index(value = ["status"]),
        Index(value = ["name"])
    ]
)
data class StudentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val mobileNumber: String,
    val classGrade: String,
    val monthlyFeePaise: Long,
    /** Stored as ISO-8601 date string (yyyy-MM-dd) to avoid timezone drift. */
    val joiningDate: String,
    val status: StudentStatus,
    val createdAt: Long,
    val updatedAt: Long
)
