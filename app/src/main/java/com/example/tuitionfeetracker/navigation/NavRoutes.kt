package com.example.tuitionfeetracker.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.People
import androidx.compose.ui.graphics.vector.ImageVector

enum class BottomNavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD(
        route = NavRoutes.DASHBOARD,
        label = "Dashboard",
        selectedIcon = Icons.Rounded.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard
    ),
    STUDENTS(
        route = NavRoutes.STUDENTS,
        label = "Students",
        selectedIcon = Icons.Rounded.People,
        unselectedIcon = Icons.Outlined.People
    ),
    FEES(
        route = NavRoutes.FEES,
        label = "Fees",
        selectedIcon = Icons.AutoMirrored.Rounded.FactCheck,
        unselectedIcon = Icons.AutoMirrored.Outlined.FactCheck
    ),
    CALENDAR(
        route = NavRoutes.CALENDAR,
        label = "Calendar",
        selectedIcon = Icons.Rounded.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth
    ),
    REPORTS(
        route = NavRoutes.REPORTS,
        label = "Reports",
        selectedIcon = Icons.Rounded.Assessment,
        unselectedIcon = Icons.Outlined.Assessment
    )
}

object NavRoutes {
    const val DASHBOARD = "dashboard"
    const val STUDENTS = "students"
    const val FEES = "fees"
    const val CALENDAR = "calendar"
    const val REPORTS = "reports"

    const val STUDENT_ADD = "student/add"
    const val STUDENT_EDIT = "student/edit/{studentId}"
    const val STUDENT_DETAIL = "student/detail/{studentId}"
    const val BACKUP = "backup"

    const val ARG_STUDENT_ID = "studentId"

    fun studentEditRoute(studentId: Long): String = "student/edit/$studentId"
    fun studentDetailRoute(studentId: Long): String = "student/detail/$studentId"

    val bottomNavRoutes: Set<String> = setOf(
        DASHBOARD,
        STUDENTS,
        FEES,
        CALENDAR,
        REPORTS
    )
}
