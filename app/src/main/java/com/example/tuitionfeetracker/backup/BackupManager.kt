package com.example.tuitionfeetracker.backup

import com.example.tuitionfeetracker.data.entity.FeeStatus
import com.example.tuitionfeetracker.data.entity.MonthlyFeeEntity
import com.example.tuitionfeetracker.data.entity.StudentEntity
import com.example.tuitionfeetracker.data.entity.StudentStatus
import com.example.tuitionfeetracker.data.repository.AppSettings
import com.example.tuitionfeetracker.data.repository.SettingsStore
import com.example.tuitionfeetracker.data.repository.TuitionRepository
import com.example.tuitionfeetracker.utils.DateUtils
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream
import java.time.Instant

class BackupManager(
    private val repository: TuitionRepository,
    private val settingsStore: SettingsStore,
    private val clock: () -> Long = System::currentTimeMillis
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun createBackupJson(): String {
        val now = clock()
        val students = repository.getAllStudents()
        val fees = repository.getAllFees()
        val settings = settingsStore.getSettings().copy(lastBackupAt = now)
        val payload = BackupPayload(
            backupVersion = CURRENT_BACKUP_VERSION,
            createdAt = now,
            createdAtIso = Instant.ofEpochMilli(now).toString(),
            appSettings = BackupSettingsDto.from(settings),
            students = students.map(StudentBackupDto::from),
            monthlyFees = fees.map(MonthlyFeeBackupDto::from)
        )
        return json.encodeToString(payload)
    }

    suspend fun writeBackupToStream(outputStream: OutputStream) {
        val content = createBackupJson()
        outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.write(content)
            writer.flush()
        }
        settingsStore.setLastBackupAt(clock())
    }

    fun readAndValidateBackup(inputStream: InputStream): ValidatedBackup {
        val rawText = inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        return parseAndValidate(rawText)
    }

    fun parseAndValidate(rawJson: String): ValidatedBackup {
        if (rawJson.isBlank()) {
            throw BackupValidationException("The selected backup file is empty.")
        }

        val payload = try {
            json.decodeFromString<BackupPayload>(rawJson)
        } catch (e: Exception) {
            throw BackupValidationException(
                "Invalid JSON backup format. Please select a valid PHYSY backup file.",
                e
            )
        }

        if (payload.backupVersion !in 1..CURRENT_BACKUP_VERSION) {
            throw BackupValidationException(
                "Unsupported backup version (${payload.backupVersion}). Maximum supported version is $CURRENT_BACKUP_VERSION."
            )
        }

        if (payload.createdAt <= 0L) {
            throw BackupValidationException("Backup creation timestamp is invalid.")
        }

        val seenStudentIds = mutableSetOf<Long>()
        val studentEntities = mutableListOf<StudentEntity>()
        for (dto in payload.students) {
            if (dto.id <= 0L) {
                throw BackupValidationException("Invalid student ID (${dto.id}) found in backup.")
            }
            if (!seenStudentIds.add(dto.id)) {
                throw BackupValidationException("Duplicate student ID (${dto.id}) found in backup.")
            }
            if (dto.name.isBlank()) {
                throw BackupValidationException("Student #${dto.id} has an empty name.")
            }
            if (dto.mobileNumber.isBlank()) {
                throw BackupValidationException("Student '${dto.name}' has an empty mobile number.")
            }
            if (dto.classGrade.isBlank()) {
                throw BackupValidationException("Student '${dto.name}' has an empty class/grade.")
            }
            if (dto.monthlyFeePaise <= 0L) {
                throw BackupValidationException(
                    "Student '${dto.name}' has an invalid monthly fee amount."
                )
            }
            if (DateUtils.parseIsoDate(dto.joiningDate) == null) {
                throw BackupValidationException(
                    "Student '${dto.name}' has an invalid joining date ('${dto.joiningDate}')."
                )
            }
            if (StudentStatus.fromStringOrNull(dto.status) == null) {
                throw BackupValidationException(
                    "Student '${dto.name}' has an invalid status ('${dto.status}')."
                )
            }
            studentEntities.add(dto.toEntity())
        }

        val seenFeeIds = mutableSetOf<Long>()
        val seenCompositeKeys = mutableSetOf<Triple<Long, Int, Int>>()
        val feeEntities = mutableListOf<MonthlyFeeEntity>()
        for (dto in payload.monthlyFees) {
            if (dto.id <= 0L) {
                throw BackupValidationException("Invalid fee record ID (${dto.id}) found in backup.")
            }
            if (!seenFeeIds.add(dto.id)) {
                throw BackupValidationException("Duplicate fee record ID (${dto.id}) found in backup.")
            }
            if (dto.studentId !in seenStudentIds) {
                throw BackupValidationException(
                    "Fee record #${dto.id} references missing student ID (${dto.studentId})."
                )
            }
            if (dto.feeMonth !in 1..12) {
                throw BackupValidationException(
                    "Fee record #${dto.id} has an invalid month (${dto.feeMonth})."
                )
            }
            if (dto.feeYear !in 2000..2100) {
                throw BackupValidationException(
                    "Fee record #${dto.id} has an invalid year (${dto.feeYear})."
                )
            }
            val key = Triple(dto.studentId, dto.feeMonth, dto.feeYear)
            if (!seenCompositeKeys.add(key)) {
                throw BackupValidationException(
                    "Duplicate monthly fee record found for student #${dto.studentId} (${dto.feeMonth}/${dto.feeYear})."
                )
            }
            if (dto.expectedFeePaise <= 0L) {
                throw BackupValidationException(
                    "Fee record #${dto.id} has an invalid expected fee amount."
                )
            }
            val status = FeeStatus.fromStringOrNull(dto.status)
                ?: throw BackupValidationException(
                    "Fee record #${dto.id} has an invalid status ('${dto.status}')."
                )
            if (status == FeeStatus.PAID && (dto.paidDate == null || dto.paidDate <= 0L)) {
                throw BackupValidationException(
                    "PAID fee record #${dto.id} is missing a valid paid date."
                )
            }
            feeEntities.add(dto.toEntity())
        }

        val settings: AppSettings = payload.appSettings.toAppSettings()
        return ValidatedBackup(
            payload = payload,
            students = studentEntities,
            monthlyFees = feeEntities,
            settings = settings
        )
    }

    suspend fun restoreBackup(validated: ValidatedBackup) {
        repository.replaceAllData(
            students = validated.students,
            fees = validated.monthlyFees
        )
        val now = clock()
        settingsStore.applySettings(
            validated.settings.copy(lastRestoreAt = now)
        )
    }
}
