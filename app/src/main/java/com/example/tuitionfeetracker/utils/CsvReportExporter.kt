package com.example.tuitionfeetracker.utils

import com.example.tuitionfeetracker.data.entity.FeeStatus
import java.io.OutputStream

data class SimpleReportRow(
    val studentName: String,
    val classGrade: String,
    val feeStatus: FeeStatus
)

object CsvReportExporter {
    fun buildCsv(
        month: Int,
        year: Int,
        rows: List<SimpleReportRow>,
        paidCount: Int,
        unpaidCount: Int
    ): String {
        val sb = StringBuilder()
        sb.appendLine("Selected Month,${escapeCsv(DateUtils.formatMonthYear(month, year))}")
        sb.appendLine("Total Paid,$paidCount")
        sb.appendLine("Total Unpaid,$unpaidCount")
        sb.appendLine()
        sb.appendLine("Student Name,Class,Fee Status")
        for (row in rows) {
            sb.append(escapeCsv(row.studentName))
            sb.append(',')
            sb.append(escapeCsv(row.classGrade))
            sb.append(',')
            sb.appendLine(row.feeStatus.displayName)
        }
        return sb.toString()
    }

    fun writeToStream(
        outputStream: OutputStream,
        month: Int,
        year: Int,
        rows: List<SimpleReportRow>,
        paidCount: Int,
        unpaidCount: Int
    ) {
        val csv = buildCsv(month, year, rows, paidCount, unpaidCount)
        outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
            // Write UTF-8 BOM so spreadsheet apps open names cleanly.
            writer.write("\uFEFF")
            writer.write(csv)
            writer.flush()
        }
    }

    private fun escapeCsv(value: String): String {
        val needsQuoting = value.contains(',') ||
            value.contains('"') ||
            value.contains('\n') ||
            value.contains('\r')
        if (!needsQuoting) return value
        return "\"${value.replace("\"", "\"\"")}\""
    }
}
