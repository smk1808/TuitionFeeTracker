package com.example.tuitionfeetracker.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SettingsBackupRestore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tuitionfeetracker.data.entity.FeeStatus
import com.example.tuitionfeetracker.data.entity.MonthlyFeeWithStudent
import com.example.tuitionfeetracker.data.entity.StudentStatus
import com.example.tuitionfeetracker.ui.components.AppCard
import com.example.tuitionfeetracker.ui.components.EmptyStateView
import com.example.tuitionfeetracker.ui.components.FeeStatusBadge
import com.example.tuitionfeetracker.ui.components.SectionHeader
import com.example.tuitionfeetracker.ui.components.StudentInitialAvatar
import com.example.tuitionfeetracker.ui.theme.TuitionFeeTrackerTheme
import com.example.tuitionfeetracker.ui.theme.TuitionTheme
import com.example.tuitionfeetracker.utils.AcademicOptions
import com.example.tuitionfeetracker.utils.CurrencyUtils
import com.example.tuitionfeetracker.utils.DateUtils
import com.example.tuitionfeetracker.viewmodel.DashboardUiState
import com.example.tuitionfeetracker.viewmodel.DashboardViewModel

@Composable
fun DashboardRoute(
    viewModel: DashboardViewModel,
    onAddStudentClick: () -> Unit,
    onMarkFeeClick: () -> Unit,
    onViewAllStudentsClick: () -> Unit,
    onBackupClick: () -> Unit,
    onStudentClick: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    DashboardScreen(
        state = state,
        onAddStudentClick = onAddStudentClick,
        onMarkFeeClick = onMarkFeeClick,
        onViewAllStudentsClick = onViewAllStudentsClick,
        onBackupClick = onBackupClick,
        onStudentClick = onStudentClick
    )
}

@Composable
fun DashboardScreen(
    state: DashboardUiState,
    onAddStudentClick: () -> Unit,
    onMarkFeeClick: () -> Unit,
    onViewAllStudentsClick: () -> Unit,
    onBackupClick: () -> Unit,
    onStudentClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            DashboardHeader(
                monthYearLabel = state.currentMonthYearLabel,
                onBackupClick = onBackupClick,
                modifier = Modifier.statusBarsPadding().padding(top = 12.dp)
            )
        }

        item {
            MonthlyOverviewHeroCard(state = state)
        }

        item {
            QuickActionsRow(
                onAddStudentClick = onAddStudentClick,
                onMarkFeeClick = onMarkFeeClick
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = "Student Summary",
                    actionLabel = "View All",
                    onActionClick = onViewAllStudentsClick
                )
                StudentSummaryRow(
                    activeCount = state.totalActiveStudents,
                    inactiveCount = state.totalInactiveStudents,
                    totalCount = state.totalStudents
                )
            }
        }

        item {
            SectionHeader(title = "Recently Updated Fee Statuses")
        }

        if (state.recentUpdates.isEmpty()) {
            item {
                AppCard(contentPadding = PaddingValues(8.dp)) {
                    EmptyStateView(
                        icon = Icons.Rounded.History,
                        title = "No recent updates yet",
                        subtitle = if (state.totalStudents == 0) {
                            "Add your first student to start tracking monthly tuition fee status."
                        } else {
                            "Mark a student's fee as PAID or UNPAID and it will appear here."
                        },
                        actionLabel = if (state.totalStudents == 0) "Add Student" else "Open Fee Tracker",
                        onAction = if (state.totalStudents == 0) onAddStudentClick else onMarkFeeClick
                    )
                }
            }
        } else {
            items(state.recentUpdates, key = { it.feeId }) { item ->
                RecentUpdateCard(
                    item = item,
                    onClick = { onStudentClick(item.studentId) }
                )
            }
        }
    }
}

@Composable
private fun DashboardHeader(
    monthYearLabel: String,
    onBackupClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "PHYSY",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = monthYearLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.size(48.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp
        ) {
            IconButton(
                onClick = onBackupClick,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SettingsBackupRestore,
                    contentDescription = "Backup and Restore",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun MonthlyOverviewHeroCard(state: DashboardUiState) {
    val semantic = TuitionTheme.semanticColors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(semantic.heroGradientStart, semantic.heroGradientEnd)
                )
            )
            .padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Expected Monthly Collection",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = CurrencyUtils.formatPaise(state.expectedCollectionPaise),
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF072D61).copy(alpha = 0.45f)
                ) {
                    Text(
                        text = "${state.completionPercent}%",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LinearProgressIndicator(
                    progress = { state.completionFraction.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    color = Color.White,
                    trackColor = Color(0xFF072D61).copy(alpha = 0.40f),
                    strokeCap = StrokeCap.Round,
                    gapSize = 0.dp,
                    drawStopIndicator = {}
                )
                Text(
                    text = "Monthly fee payment completion",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeroCountPill(
                    icon = Icons.Rounded.CheckCircle,
                    label = "Paid",
                    value = state.paidCount.toString(),
                    modifier = Modifier.weight(1f)
                )
                HeroCountPill(
                    icon = Icons.Rounded.Schedule,
                    label = "Unpaid",
                    value = state.unpaidCount.toString(),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HeroCountPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF072D61).copy(alpha = 0.42f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun QuickActionsRow(
    onAddStudentClick: () -> Unit,
    onMarkFeeClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Button(
            onClick = onAddStudentClick,
            modifier = Modifier.weight(1f).height(48.dp),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.PersonAdd,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Add Student",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        OutlinedButton(
            onClick = onMarkFeeClick,
            modifier = Modifier.weight(1f).height(48.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary
            ),
            contentPadding = PaddingValues(horizontal = 12.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.FactCheck,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Mark Fee Paid",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StudentSummaryRow(
    activeCount: Int,
    inactiveCount: Int,
    totalCount: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StudentCountCard(
            label = "Active",
            value = activeCount,
            icon = Icons.Rounded.CheckCircle,
            tint = MaterialTheme.colorScheme.primary,
            container = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.weight(1f)
        )
        StudentCountCard(
            label = "Inactive",
            value = inactiveCount,
            icon = Icons.Rounded.PersonOff,
            tint = TuitionTheme.semanticColors.inactiveText,
            container = TuitionTheme.semanticColors.inactiveContainer,
            modifier = Modifier.weight(1f)
        )
        StudentCountCard(
            label = "Total",
            value = totalCount,
            icon = Icons.Rounded.Group,
            tint = MaterialTheme.colorScheme.secondary,
            container = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun StudentCountCard(
    label: String,
    value: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    container: Color,
    modifier: Modifier = Modifier
) {
    AppCard(
        modifier = modifier,
        contentPadding = PaddingValues(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(container),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun RecentUpdateCard(
    item: MonthlyFeeWithStudent,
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
                name = item.studentName,
                isActive = item.studentStatus == StudentStatus.ACTIVE
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.studentName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${AcademicOptions.formatClassAndBoard(item.classGrade, item.board)}  •  ${DateUtils.formatShortMonthYear(item.feeMonth, item.feeYear)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                item.statusChangeTimestamp?.let { ts ->
                    Text(
                        text = DateUtils.formatDateTime(ts),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
            FeeStatusBadge(status = item.feeStatus, compact = true)
        }
    }
}

@Preview(name = "Dashboard (Populated)", showSystemUi = true)
@Composable
private fun DashboardPreview() {
    TuitionFeeTrackerTheme {
        DashboardScreen(
            state = DashboardUiState(
                currentMonth = 12,
                currentYear = 2026,
                currentMonthYearLabel = "December 2026",
                totalActiveStudents = 18,
                totalInactiveStudents = 2,
                totalStudents = 20,
                expectedCollectionPaise = 2700000L,
                paidCount = 12,
                unpaidCount = 6,
                completionPercent = 67,
                completionFraction = 0.67f,
                recentUpdates = listOf(
                    MonthlyFeeWithStudent(
                        feeId = 1,
                        studentId = 1,
                        studentName = "Rahul Sharma",
                        mobileNumber = "9876543210",
                        classGrade = "Class 10",
                        board = "CBSE",
                        studentStatus = StudentStatus.ACTIVE,
                        feeMonth = 12,
                        feeYear = 2026,
                        expectedFeePaise = 150000L,
                        feeStatus = FeeStatus.PAID,
                        paidDate = 1798700000000L,
                        createdAt = 1798600000000L,
                        updatedAt = 1798700000000L
                    )
                ),
                isLoading = false
            ),
            onAddStudentClick = {},
            onMarkFeeClick = {},
            onViewAllStudentsClick = {},
            onBackupClick = {},
            onStudentClick = {}
        )
    }
}
