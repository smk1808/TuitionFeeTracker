package com.example.tuitionfeetracker.data.database

import androidx.room.TypeConverter
import com.example.tuitionfeetracker.data.entity.FeeStatus
import com.example.tuitionfeetracker.data.entity.StudentStatus

class Converters {
    @TypeConverter
    fun fromStudentStatus(status: StudentStatus): String = status.name

    @TypeConverter
    fun toStudentStatus(value: String): StudentStatus =
        StudentStatus.fromStringOrNull(value) ?: StudentStatus.ACTIVE

    @TypeConverter
    fun fromFeeStatus(status: FeeStatus): String = status.name

    @TypeConverter
    fun toFeeStatus(value: String): FeeStatus =
        FeeStatus.fromStringOrNull(value) ?: FeeStatus.UNPAID
}
