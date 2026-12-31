package com.example.tuitionfeetracker.data.entity

enum class StudentStatus {
    ACTIVE,
    INACTIVE;

    val displayName: String
        get() = when (this) {
            ACTIVE -> "Active"
            INACTIVE -> "Inactive"
        }

    companion object {
        fun fromStringOrNull(value: String): StudentStatus? =
            entries.firstOrNull { it.name.equals(value.trim(), ignoreCase = true) }
    }
}

enum class FeeStatus {
    PAID,
    UNPAID;

    val displayName: String
        get() = when (this) {
            PAID -> "PAID"
            UNPAID -> "UNPAID"
        }

    companion object {
        fun fromStringOrNull(value: String): FeeStatus? =
            entries.firstOrNull { it.name.equals(value.trim(), ignoreCase = true) }
    }
}
