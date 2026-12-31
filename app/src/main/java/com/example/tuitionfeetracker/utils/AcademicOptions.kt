package com.example.tuitionfeetracker.utils

object AcademicOptions {
    val CLASS_OPTIONS: List<String> = listOf(
        "Class 8",
        "Class 9",
        "Class 10",
        "Class 11",
        "Class 12"
    )

    val BOARD_OPTIONS: List<String> = listOf(
        "CBSE",
        "ICSE",
        "ISC",
        "WBBSE",
        "WBCHSE",
        "State Board",
        "NIOS",
        "Other"
    )

    const val OTHER_BOARD = "Other"

    fun formatClassAndBoard(classGrade: String, board: String): String {
        val cleanClass = classGrade.trim()
        val cleanBoard = board.trim()
        return if (cleanBoard.isEmpty()) cleanClass else "$cleanClass • $cleanBoard"
    }

    fun formatClassWithBoardParens(classGrade: String, board: String): String {
        val cleanClass = classGrade.trim()
        val cleanBoard = board.trim()
        return if (cleanBoard.isEmpty()) cleanClass else "$cleanClass ($cleanBoard)"
    }
}
