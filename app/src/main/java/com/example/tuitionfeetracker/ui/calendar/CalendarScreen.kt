package com.example.tuitionfeetracker.ui.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tuitionfeetracker.data.entity.FeeStatus
import com.example.tuitionfeetracker.data.entity.MonthlyFeeWithStudent
import com.example.tuitionfeetracker.data.entity.StudentStatus
import com.example.tuitionfeetracker.ui.components.AppCard
import com.example.tuitionfeetracker.ui.components.EmptyStateView
import com.example.tuitionfeetracker.ui.components.FeeStatusBadge
import com.example.tuitionfeetracker.ui.components.MonthYearPickerDialog
import com.example.tuitionfeetracker.ui.components.MonthYearSelectorBar
import com.example.tuitionfeetracker.ui.components.SectionHeader
import com.example.tuitionfeetracker.ui.components.StudentInitialAvatar
import com.example.tuitionfeetracker.ui.theme.TuitionFeeTrackerTheme
import com.example.tuitionfeetracker.ui.theme.TuitionTheme
import com.example.tuitionfeetracker.utils.AcademicOptions
import com.example.tuitionfeetracker.utils.DateUtils
import com.example.tuitionfeetracker.viewmodel.CalendarDaySummary
import com.example.tuitionfeetracker.viewmodel.CalendarUiState
import com.example.tuitionfeetracker.viewmodel.CalendarViewModel
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CalendarRoute(
    viewModel: CalendarViewModel,
    onStudentClick: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CalendarScreen(
        state = state,
        onSelectDate = viewModel::selectDate,
        onPreviousMonth = viewModel::previousMonth,
        onNextMonth = viewModel::nextMonth,
        onSelectMonthYear = viewModel::selectMonthYear,
        onStudentClick = onStudentClick
    )
}

@Composable
fun CalendarScreen(
    state: CalendarUiState,
    onSelectDate: (LocalDate) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectMonthYear: (Int, Int) -> Unit,
    onStudentClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showMonthPicker by remember { mutableStateOf(false) }

    if (showMonthPicker) {
        MonthYearPickerDialog(
            initialMonth = state.displayMonth,
            initialYear = state.displayYear,
            onDismiss = { showMonthPicker = false },
            onConfirm = { m, y ->
                showMonthPicker = false
                onSelectMonthYear(m, y)
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Calendar",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = TuitionTheme.semanticColors.paidContainer
                ) {
                    Text(
                        text = "${state.totalPaidUpdatesInMonth} marked paid",
                        style = MaterialTheme.typography.labelMedium,
                        color = TuitionTheme.semanticColors.paidText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }

        item {
            MonthYearSelectorBar(
                month = state.displayMonth,
                year = state.displayYear,
                onPrevious = onPreviousMonth,
                onNext = onNextMonth,
                onMonthYearClick = { showMonthPicker = true }
            )
        }

        item {
            MonthCalendarCard(
                month = state.displayMonth,
                year = state.displayYear,
                selectedDate = state.selectedDate,
                daySummaries = state.daySummaries,
                onSelectDate = onSelectDate
            )
        }

        item {
            SectionHeader(
                title = "Updates on ${DateUtils.formatDisplayDate(state.selectedDate)}"
            )
        }

        if (state.selectedDateEntries.isEmpty()) {
            item {
                AppCard(contentPadding = PaddingValues(8.dp)) {
                    EmptyStateView(
                        icon = Icons.AutoMirrored.Rounded.EventNote,
                        title = "No status updates on this date",
                        subtitle = "Dates highlighted with green counts show when fees were marked as PAID."
                    )
                }
            }
        } else {
            items(state.selectedDateEntries, key = { it.feeId }) { entry ->
                CalendarActivityCard(
                    entry = entry,
                    onClick = { onStudentClick(entry.studentId) }
                )
            }
        }
    }
}

@Composable
private fun MonthCalendarCard(
    month: Int,
    year: Int,
    selectedDate: LocalDate,
    daySummaries: Map<LocalDate, CalendarDaySummary>,
    onSelectDate: (LocalDate) -> Unit
) {
    val today = remember { DateUtils.today() }
    val yearMonth = remember(year, month) { YearMonth.of(year, month) }
    val firstDayOfWeekOffset = remember(yearMonth) {
        // Sunday = 0 .. Saturday = 6
        yearMonth.atDay(1).dayOfWeek.value % 7
    }
    val daysInMonth = yearMonth.lengthOfMonth()
    val totalCells = ((firstDayOfWeekOffset + daysInMonth + 6) / 7) * 7
    val dayHeaders = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
    val semantic = TuitionTheme.semanticColors

    AppCard(contentPadding = PaddingValues(14.dp)) {
        // Weekday labels
        Row(modifier = Modifier.fillMaxWidth()) {
            dayHeaders.forEach { dayName ->
                Text(
                    text = dayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Week rows
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (rowStart in 0 until totalCells step 7) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (col in 0 until 7) {
                        val cellIndex = rowStart + col
                        val dayNumber = cellIndex - firstDayOfWeekOffset + 1
                        if (dayNumber !in 1..daysInMonth) {
                            Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                        } else {
                            val cellDate = yearMonth.atDay(dayNumber)
                            val summary = daySummaries[cellDate]
                            val isSelected = cellDate == selectedDate
                            val isToday = cellDate == today

                            CalendarDayCell(
                                day = dayNumber,
                                summary = summary,
                                isSelected = isSelected,
                                isToday = isToday,
                                onClick = { onSelectDate(cellDate) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Compact legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendItem(color = semantic.paidText, label = "Paid count")
            LegendItem(color = semantic.unpaidText, label = "Reverted to Unpaid")
        }
    }
}

@Composable
private fun CalendarDayCell(
    day: Int,
    summary: CalendarDaySummary?,
    isSelected: Boolean,
    isToday: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = TuitionTheme.semanticColors
    val bgColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        summary != null && summary.paidCount > 0 -> semantic.paidContainer.copy(alpha = 0.7f)
        summary != null && summary.unpaidRevertCount > 0 -> semantic.unpaidContainer.copy(alpha = 0.65f)
        else -> Color.Transparent
    }
    val border = if (isToday && !isSelected) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else {
        null
    }
    val textColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        modifier = modifier
            .aspectRatio(0.95f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = border
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = day.toString(),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium
                ),
                color = textColor
            )
            if (summary != null && summary.hasUpdates) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (summary.paidCount > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (isSelected) Color.White else semantic.paidText
                                )
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = summary.paidCount.toString(),
                                fontSize = 9.sp,
                                lineHeight = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White
                            )
                        }
                    }
                    if (summary.unpaidRevertCount > 0) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) Color.White else semantic.unpaidText
                                )
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CalendarActivityCard(
    entry: MonthlyFeeWithStudent,
    onClick: () -> Unit
) {
    AppCard(
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StudentInitialAvatar(
                name = entry.studentName,
                isActive = entry.studentStatus == StudentStatus.ACTIVE
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = entry.studentName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${AcademicOptions.formatClassAndBoard(entry.classGrade, entry.board)}  •  Fee Month: ${DateUtils.formatMonthYear(entry.feeMonth, entry.feeYear)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                entry.statusChangeTimestamp?.let { ts ->
                    Text(
                        text = DateUtils.formatDateTime(ts),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            FeeStatusBadge(status = entry.feeStatus, compact = true)
        }
    }
}

@Preview(name = "Calendar", showSystemUi = true)
@Composable
private fun CalendarPreview() {
    val sampleDate = LocalDate.of(2026, 12, 31)
    TuitionFeeTrackerTheme {
        CalendarScreen(
            state = CalendarUiState(
                displayMonth = 12,
                displayYear = 2026,
                selectedDate = sampleDate,
                daySummaries = mapOf(
                    LocalDate.of(2026, 12, 10) to CalendarDaySummary(LocalDate.of(2026, 12, 10), 4, 0),
                    sampleDate to CalendarDaySummary(sampleDate, 2, 1)
                ),
                selectedDateEntries = listOf(
                    MonthlyFeeWithStudent(
                        1, 1, "Rahul Sharma", "9876543210", "Class 10", "CBSE", StudentStatus.ACTIVE,
                        12, 2026, 150000L, FeeStatus.PAID, 1798700000000L, 1798600000000L, 1798700000000L
                    )
                ),
                totalPaidUpdatesInMonth = 6,
                isLoading = false
            ),
            onSelectDate = {},
            onPreviousMonth = {},
            onNextMonth = {},
            onSelectMonthYear = { _, _ -> },
            onStudentClick = {}
        )
    }
}
