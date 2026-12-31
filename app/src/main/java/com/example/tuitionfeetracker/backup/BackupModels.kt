package com.example.tuitionfeetracker.backup

import com.example.tuitionfeetracker.data.entity.FeeStatus
import com.example.tuitionfeetracker.data.entity.MonthlyFeeEntity
import com.example.tuitionfeetracker.data.entity.StudentEntity
import com.example.tuitionfeetracker.data.entity.StudentStatus
import com.example.tuitionfeetracker.data.repository.AppSettings
import kotlinx.serialization.Serializable

const val CURRENT_BACKUP_VERSION = 2

@Serializable
data class BackupPayload(
    val backupVersion: Int = CURRENT_BACKUP_VERSION,
    val createdAt: Long,
    val createdAtIso: String,
    val appSettings: BackupSettingsDto = BackupSettingsDto(),
    val students: List<StudentBackupDto>,
    val monthlyFees: List<MonthlyFeeBackupDto>
)

@Serializable
data class BackupSettingsDto(
    val lastBackupAt: Long? = null,
    val lastRestoreAt: Long? = null,
    val currencyCode: String = "INR"
) {
    fun toAppSettings(): AppSettings = AppSettings(
        lastBackupAt = lastBackupAt,
        lastRestoreAt = lastRestoreAt,
        currencyCode = currencyCode.ifBlank { "INR" }
    )

    companion object {
        fun from(settings: AppSettings): BackupSettingsDto = BackupSettingsDto(
            lastBackupAt = settings.lastBackupAt,
            lastRestoreAt = settings.lastRestoreAt,
            currencyCode = settings.currencyCode
        )
    }
}

@Serializable
data class StudentBackupDto(
    val id: Long,
    val name: String,
    val mobileNumber: String,
    val classGrade: String,
    val board: String = "",
    val monthlyFeePaise: Long,
    val joiningDate: String,
    val status: String,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toEntity(): StudentEntity = StudentEntity(
        id = id,
        name = name.trim(),
        mobileNumber = mobileNumber.trim(),
        classGrade = classGrade.trim(),
        board = board.trim(),
        monthlyFeePaise = monthlyFeePaise,
        joiningDate = joiningDate.trim(),
        status = StudentStatus.fromStringOrNull(status)
            ?: throw BackupValidationException("Invalid student status '$status' for student '$name'."),
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    companion object {
        fun from(entity: StudentEntity): StudentBackupDto = StudentBackupDto(
            id = entity.id,
            name = entity.name,
            mobileNumber = entity.mobileNumber,
            classGrade = entity.classGrade,
            board = entity.board,
            monthlyFeePaise = entity.monthlyFeePaise,
            joiningDate = entity.joiningDate,
            status = entity.status.name,
            createdAt = entity.createdAt,
            updatedAt = entity.updatedAt
        )
    }
}

@Serializable
data class MonthlyFeeBackupDto(
    val id: Long,
    val studentId: Long,
    val feeMonth: Int,
    val feeYear: Int,
    val expectedFeePaise: Long,
    val status: String,
    val paidDate: Long? = null,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toEntity(): MonthlyFeeEntity {
        val parsedStatus = FeeStatus.fromStringOrNull(status)
            ?: throw BackupValidationException("Invalid fee status '$status' for fee record #$id.")
        return MonthlyFeeEntity(
            id = id,
            studentId = studentId,
            feeMonth = feeMonth,
            feeYear = feeYear,
            expectedFeePaise = expectedFeePaise,
            status = parsedStatus,
            paidDate = if (parsedStatus == FeeStatus.PAID) paidDate else null,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    companion object {
        fun from(entity: MonthlyFeeEntity): MonthlyFeeBackupDto = MonthlyFeeBackupDto(
            id = entity.id,
            studentId = entity.studentId,
            feeMonth = entity.feeMonth,
            feeYear = entity.feeYear,
            expectedFeePaise = entity.expectedFeePaise,
            status = entity.status.name,
            paidDate = entity.paidDate,
            createdAt = entity.createdAt,
            updatedAt = entity.updatedAt
        )
    }
}

data class ValidatedBackup(
    val payload: BackupPayload,
    val students: List<StudentEntity>,
    val monthlyFees: List<MonthlyFeeEntity>,
    val settings: AppSettings
)

class BackupValidationException(message: String, cause: Throwable? = null) :
    IllegalArgumentException(message, cause)
