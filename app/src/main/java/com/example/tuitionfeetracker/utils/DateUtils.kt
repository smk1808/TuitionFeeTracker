package com.example.tuitionfeetracker.utils

import java.time.Instant
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

object DateUtils {
    private val displayDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)

    private val shortDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH)

    private val dateTimeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a", Locale.ENGLISH)

    private val isoDateFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    private val fileTimestampFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyyMMdd_HHmm", Locale.ENGLISH)

    fun parseIsoDate(isoDate: String): LocalDate? =
        runCatching { LocalDate.parse(isoDate.trim(), isoDateFormatter) }.getOrNull()

    fun toIsoDate(date: LocalDate): String = date.format(isoDateFormatter)

    fun epochMillisUtcToLocalDate(millis: Long): LocalDate =
        Instant.ofEpochMilli(millis).atZone(ZoneId.of("UTC")).toLocalDate()

    fun localDateToEpochMillisUtc(date: LocalDate): Long =
        date.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()

    fun epochMillisToLocalDate(
        millis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): LocalDate = Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate()

    fun formatDisplayDate(isoDate: String): String =
        parseIsoDate(isoDate)?.format(displayDateFormatter) ?: isoDate

    fun formatDisplayDate(date: LocalDate): String = date.format(displayDateFormatter)

    fun formatShortDate(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(millis).atZone(zoneId).format(shortDateFormatter)

    fun formatDateTime(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(millis).atZone(zoneId).format(dateTimeFormatter)

    fun formatFileTimestamp(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(millis).atZone(zoneId).format(fileTimestampFormatter)

    fun monthName(month: Int): String =
        if (month in 1..12) {
            Month.of(month).getDisplayName(TextStyle.FULL, Locale.ENGLISH)
        } else {
            "Month $month"
        }

    fun shortMonthName(month: Int): String =
        if (month in 1..12) {
            Month.of(month).getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
        } else {
            "M$month"
        }

    fun formatMonthYear(month: Int, year: Int): String = "${monthName(month)} $year"

    fun formatShortMonthYear(month: Int, year: Int): String = "${shortMonthName(month)} $year"

    fun isEligibleForFeeMonth(joiningDateIso: String, targetMonth: Int, targetYear: Int): Boolean {
        val joiningDate = parseIsoDate(joiningDateIso) ?: return false
        val joiningYearMonth = YearMonth.from(joiningDate)
        val targetYearMonth = YearMonth.of(targetYear, targetMonth)
        return !targetYearMonth.isBefore(joiningYearMonth)
    }

    fun monthRangeMillis(
        year: Int,
        month: Int,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Pair<Long, Long> {
        val ym = YearMonth.of(year, month)
        val start = ym.atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val end = ym.plusMonths(1).atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
        return start to end
    }

    fun currentYearMonth(zoneId: ZoneId = ZoneId.systemDefault()): YearMonth =
        YearMonth.now(zoneId)

    fun today(zoneId: ZoneId = ZoneId.systemDefault()): LocalDate = LocalDate.now(zoneId)
}
