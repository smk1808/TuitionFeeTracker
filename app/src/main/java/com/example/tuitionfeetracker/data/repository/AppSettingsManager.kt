package com.example.tuitionfeetracker.data.repository

import android.content.Context
import androidx.core.content.edit

data class AppSettings(
    val lastBackupAt: Long? = null,
    val lastRestoreAt: Long? = null,
    val currencyCode: String = "INR"
)

interface SettingsStore {
    fun getSettings(): AppSettings
    fun setLastBackupAt(timestampMillis: Long)
    fun setLastRestoreAt(timestampMillis: Long)
    fun applySettings(settings: AppSettings)
}

class AppSettingsManager(context: Context) : SettingsStore {
    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    override fun getSettings(): AppSettings {
        val lastBackup = if (prefs.contains(KEY_LAST_BACKUP_AT)) {
            prefs.getLong(KEY_LAST_BACKUP_AT, 0L).takeIf { it > 0L }
        } else {
            null
        }
        val lastRestore = if (prefs.contains(KEY_LAST_RESTORE_AT)) {
            prefs.getLong(KEY_LAST_RESTORE_AT, 0L).takeIf { it > 0L }
        } else {
            null
        }
        val currency = prefs.getString(KEY_CURRENCY_CODE, "INR") ?: "INR"
        return AppSettings(
            lastBackupAt = lastBackup,
            lastRestoreAt = lastRestore,
            currencyCode = currency
        )
    }

    override fun setLastBackupAt(timestampMillis: Long) {
        prefs.edit { putLong(KEY_LAST_BACKUP_AT, timestampMillis) }
    }

    override fun setLastRestoreAt(timestampMillis: Long) {
        prefs.edit { putLong(KEY_LAST_RESTORE_AT, timestampMillis) }
    }

    override fun applySettings(settings: AppSettings) {
        prefs.edit {
            putString(KEY_CURRENCY_CODE, settings.currencyCode)
            if (settings.lastBackupAt != null && settings.lastBackupAt > 0L) {
                putLong(KEY_LAST_BACKUP_AT, settings.lastBackupAt)
            } else {
                remove(KEY_LAST_BACKUP_AT)
            }
            if (settings.lastRestoreAt != null && settings.lastRestoreAt > 0L) {
                putLong(KEY_LAST_RESTORE_AT, settings.lastRestoreAt)
            } else {
                remove(KEY_LAST_RESTORE_AT)
            }
        }
    }

    companion object {
        private const val PREFS_NAME = "tuition_fee_tracker_settings"
        private const val KEY_LAST_BACKUP_AT = "last_backup_at"
        private const val KEY_LAST_RESTORE_AT = "last_restore_at"
        private const val KEY_CURRENCY_CODE = "currency_code"
    }
}
