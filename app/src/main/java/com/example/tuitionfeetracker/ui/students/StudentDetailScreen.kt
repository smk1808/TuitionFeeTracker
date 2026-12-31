package com.example.tuitionfeetracker.ui.students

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tuitionfeetracker.data.entity.FeeStatus
import com.example.tuitionfeetracker.data.entity.MonthlyFeeEntity
import com.example.tuitionfeetracker.data.entity.StudentEntity
import com.example.tuitionfeetracker.data.entity.StudentStatus
import com.example.tuitionfeetracker.ui.components.AppCard
import com.example.tuitionfeetracker.ui.components.DeleteStudentProtectionDialog
import com.example.tuitionfeetracker.ui.components.EmptyStateView
import com.example.tuitionfeetracker.ui.components.FeeStatusBadge
import com.example.tuitionfeetracker.ui.components.SectionHeader
import com.example.tuitionfeetracker.ui.components.StudentInitialAvatar
import com.example.tuitionfeetracker.ui.components.StudentStatusBadge
import com.example.tuitionfeetracker.ui.theme.TuitionFeeTrackerTheme
import com.example.tuitionfeetracker.ui.theme.TuitionTheme
import com.example.tuitionfeetracker.utils.CurrencyUtils
import com.example.tuitionfeetracker.utils.DateUtils
import com.example.tuitionfeetracker.viewmodel.StudentDetailUiState
import com.example.tuitionfeetracker.viewmodel.StudentDetailViewModel

@Composable
fun StudentDetailRoute(
    viewModel: StudentDetailViewModel,
    onNavigateBack: () -> Unit,
    onEditClick: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.deleted) {
        if (state.deleted) {
            onNavigateBack()
        }
    }

    StudentDetailScreen(
        state = state,
        onNavigateBack = onNavigateBack,
        onEditClick = { state.student?.id?.let(onEditClick) },
        onToggleStudentStatus = viewModel::toggleStudentStatus,
        onToggleFeeStatus = viewModel::toggleFeeStatus,
        onRequestDelete = viewModel::requestDelete,
        onDismissDelete = viewModel::dismissDeleteDialog,
        onConfirmDelete = viewModel::confirmDelete,
        onDeactivateInstead = viewModel::deactivateInsteadOfDelete,
        onClearMessage = viewModel::clearMessage
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentDetailScreen(
    state: StudentDetailUiState,
    onNavigateBack: () -> Unit,
    onEditClick: () -> Unit,
    onToggleStudentStatus: () -> Unit,
    onToggleFeeStatus: (MonthlyFeeEntity) -> Unit,
    onRequestDelete: () -> Unit,
    onDismissDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    onDeactivateInstead: () -> Unit,
    onClearMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.userMessage) {
        state.userMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            onClearMessage()
        }
    }

    val student = state.student
    if (state.showDeleteDialog && student != null) {
        DeleteStudentProtectionDialog(
            studentName = student.name,
            feeRecordCount = state.feeHistory.size,
            onDismiss = onDismissDelete,
            onConfirmDelete = onConfirmDelete,
            onMarkInactive = onDeactivateInstead
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Student Details") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    if (student != null) {
                        IconButton(onClick = onEditClick) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit student"
                            )
                        }
                        IconButton(onClick = onRequestDelete) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete student",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            student == null -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStateView(
                        icon = Icons.Rounded.PersonOutline,
                        title = "Student not found",
                        subtitle = "This student record may have been removed.",
                        actionLabel = "Go Back",
                        onAction = onNavigateBack
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        StudentProfileCard(
                            student = student,
                            onEditClick = onEditClick,
                            onToggleStatus = onToggleStudentStatus
                        )
                    }

                    item {
                        val paidMonths = state.feeHistory.count { it.status == FeeStatus.PAID }
                        val unpaidMonths = state.feeHistory.count { it.status == FeeStatus.UNPAID }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionHeader(
                                title = "Monthly Fee History",
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "$paidMonths paid  •  $unpaidMonths unpaid",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (state.feeHistory.isEmpty()) {
                        item {
                            AppCard(contentPadding = PaddingValues(8.dp)) {
                                EmptyStateView(
                                    icon = Icons.Rounded.History,
                                    title = "No monthly fee records yet",
                                    subtitle = if (student.status == StudentStatus.INACTIVE) {
                                        "Inactive students do not receive new monthly fee records."
                                    } else {
                                        "Fee records are generated starting from the student's joining month."
                                    }
                                )
                            }
                        }
                    } else {
                        items(state.feeHistory, key = { it.id }) { fee ->
                            StudentFeeHistoryCard(
                                fee = fee,
                                onToggleStatus = { onToggleFeeStatus(fee) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentProfileCard(
    student: StudentEntity,
    onEditClick: () -> Unit,
    onToggleStatus: () -> Unit
) {
    val isActive = student.status == StudentStatus.ACTIVE
    AppCard(contentPadding = PaddingValues(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            StudentInitialAvatar(
                name = student.name,
                isActive = isActive,
                modifier = Modifier.size(56.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = student.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                StudentStatusBadge(status = student.status)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(color = TuitionTheme.semanticColors.cardBorder)
        Spacer(modifier = Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DetailMetaRow(Icons.Rounded.Phone, "Mobile", student.mobileNumber)
            DetailMetaRow(Icons.Rounded.School, "Class", student.classGrade)
            DetailMetaRow(
                Icons.AutoMirrored.Rounded.MenuBook,
                "Board",
                student.board.ifBlank { "Not specified" }
            )
            DetailMetaRow(
                Icons.Rounded.CurrencyRupee,
                "Monthly Tuition Fee",
                CurrencyUtils.formatPaise(student.monthlyFeePaise)
            )
            DetailMetaRow(
                Icons.Rounded.CalendarMonth,
                "Joining Date",
                DateUtils.formatDisplayDate(student.joiningDate)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onEditClick,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Edit")
            }
            Button(
                onClick = onToggleStatus,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isActive) {
                        TuitionTheme.semanticColors.inactiveContainer
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    contentColor = if (isActive) {
                        TuitionTheme.semanticColors.inactiveText
                    } else {
                        MaterialTheme.colorScheme.onPrimary
                    }
                )
            ) {
                Icon(
                    imageVector = if (isActive) Icons.Rounded.PersonOff else Icons.Rounded.PersonOutline,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isActive) "Deactivate" else "Activate")
            }
        }
    }
}

@Composable
private fun DetailMetaRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun StudentFeeHistoryCard(
    fee: MonthlyFeeEntity,
    onToggleStatus: () -> Unit
) {
    val isPaid = fee.status == FeeStatus.PAID
    AppCard(contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = DateUtils.formatMonthYear(fee.feeMonth, fee.feeYear),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FeeStatusBadge(status = fee.status, compact = true)
                }
                Text(
                    text = CurrencyUtils.formatPaise(fee.expectedFeePaise),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.primary
                )
                if (isPaid && fee.paidDate != null) {
                    Text(
                        text = "Marked paid: ${DateUtils.formatDateTime(fee.paidDate)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TuitionTheme.semanticColors.paidText
                    )
                } else {
                    Text(
                        text = "Pending payment confirmation",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isPaid) {
                TextButton(onClick = onToggleStatus) {
                    Text(
                        text = "Mark Unpaid",
                        color = TuitionTheme.semanticColors.unpaidText
                    )
                }
            } else {
                Button(
                    onClick = onToggleStatus,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TuitionTheme.semanticColors.paidButtonContainer,
                        contentColor = TuitionTheme.semanticColors.paidButtonContent
                    )
                ) {
                    Text("Mark Paid", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Preview(name = "Student Detail", showSystemUi = true)
@Composable
private fun StudentDetailPreview() {
    TuitionFeeTrackerTheme {
        StudentDetailScreen(
            state = StudentDetailUiState(
                student = StudentEntity(
                    id = 1,
                    name = "Rahul Sharma",
                    mobileNumber = "9876543210",
                    classGrade = "Class 10",
                    board = "CBSE",
                    monthlyFeePaise = 150000L,
                    joiningDate = "2026-10-01",
                    status = StudentStatus.ACTIVE,
                    createdAt = 1L,
                    updatedAt = 1L
                ),
                feeHistory = listOf(
                    MonthlyFeeEntity(1, 1, 12, 2026, 150000L, FeeStatus.UNPAID, null, 1L, 1L),
                    MonthlyFeeEntity(2, 1, 11, 2026, 150000L, FeeStatus.PAID, 1794000000000L, 1L, 1L)
                ),
                isLoading = false
            ),
            onNavigateBack = {},
            onEditClick = {},
            onToggleStudentStatus = {},
            onToggleFeeStatus = {},
            onRequestDelete = {},
            onDismissDelete = {},
            onConfirmDelete = {},
            onDeactivateInstead = {},
            onClearMessage = {}
        )
    }
}
