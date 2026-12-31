package com.example.tuitionfeetracker.ui.fees

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tuitionfeetracker.data.entity.FeeStatus
import com.example.tuitionfeetracker.data.entity.MonthlyFeeWithStudent
import com.example.tuitionfeetracker.data.entity.StudentStatus
import com.example.tuitionfeetracker.ui.components.AppCard
import com.example.tuitionfeetracker.ui.components.ClassFilterDropdown
import com.example.tuitionfeetracker.ui.components.EmptyStateView
import com.example.tuitionfeetracker.ui.components.FeeStatusBadge
import com.example.tuitionfeetracker.ui.components.MonthYearPickerDialog
import com.example.tuitionfeetracker.ui.components.MonthYearSelectorBar
import com.example.tuitionfeetracker.ui.components.SearchInputField
import com.example.tuitionfeetracker.ui.components.StudentStatusBadge
import com.example.tuitionfeetracker.ui.theme.TuitionFeeTrackerTheme
import com.example.tuitionfeetracker.ui.theme.TuitionTheme
import com.example.tuitionfeetracker.utils.AcademicOptions
import com.example.tuitionfeetracker.utils.CurrencyUtils
import com.example.tuitionfeetracker.utils.DateUtils
import com.example.tuitionfeetracker.viewmodel.FeeListFilter
import com.example.tuitionfeetracker.viewmodel.FeesUiState
import com.example.tuitionfeetracker.viewmodel.FeesViewModel

@Composable
fun FeesRoute(
    viewModel: FeesViewModel,
    onStudentClick: (Long) -> Unit,
    onAddStudentClick: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    FeesScreen(
        state = state,
        onPreviousMonth = viewModel::previousMonth,
        onNextMonth = viewModel::nextMonth,
        onSelectMonthYear = viewModel::selectMonthYear,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onClassFilterChange = viewModel::onClassFilterChange,
        onFilterChange = viewModel::onFilterChange,
        onToggleFeeStatus = viewModel::toggleFeeStatus,
        onUndoLastChange = viewModel::undoLastStatusChange,
        onRefreshGeneration = viewModel::refreshGeneration,
        onStudentClick = onStudentClick,
        onAddStudentClick = onAddStudentClick,
        onClearMessage = viewModel::clearMessage
    )
}

@Composable
fun FeesScreen(
    state: FeesUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectMonthYear: (Int, Int) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClassFilterChange: (String?) -> Unit,
    onFilterChange: (FeeListFilter) -> Unit,
    onToggleFeeStatus: (MonthlyFeeWithStudent) -> Unit,
    onUndoLastChange: () -> Unit,
    onRefreshGeneration: () -> Unit,
    onStudentClick: (Long) -> Unit,
    onAddStudentClick: () -> Unit,
    onClearMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showMonthPicker by remember { mutableStateOf(false) }

    LaunchedEffect(state.userMessage) {
        val message = state.userMessage ?: return@LaunchedEffect
        val showUndo = state.lastUpdatedFeeId != null && state.lastPreviousStatus != null
        val result = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = if (showUndo) "Undo" else null,
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed && showUndo) {
            onUndoLastChange()
        } else {
            onClearMessage()
        }
    }

    if (showMonthPicker) {
        MonthYearPickerDialog(
            initialMonth = state.selectedMonth,
            initialYear = state.selectedYear,
            onDismiss = { showMonthPicker = false },
            onConfirm = { m, y ->
                showMonthPicker = false
                onSelectMonthYear(m, y)
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Monthly Fees",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                IconButton(onClick = onRefreshGeneration) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Sync eligible students for this month",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MonthYearSelectorBar(
                    month = state.selectedMonth,
                    year = state.selectedYear,
                    onPrevious = onPreviousMonth,
                    onNext = onNextMonth,
                    onMonthYearClick = { showMonthPicker = true }
                )

                FeeCountStrip(
                    total = state.totalCount,
                    paid = state.paidCount,
                    unpaid = state.unpaidCount
                )

                SearchInputField(
                    query = state.searchQuery,
                    onQueryChange = onSearchQueryChange,
                    placeholder = "Search student, board, or mobile"
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ClassFilterDropdown(
                    selectedClass = state.selectedClass,
                    onClassSelected = onClassFilterChange
                )
                LazyRow(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(end = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(FeeListFilter.entries) { filter ->
                        val selected = state.selectedFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { onFilterChange(filter) },
                            label = { Text(filter.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(50)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (state.items.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val emptyMonth = state.allMonthCount == 0
                    val emptyClass = !emptyMonth && state.selectedClass != null && state.totalCount == 0
                    EmptyStateView(
                        icon = Icons.AutoMirrored.Rounded.FactCheck,
                        title = when {
                            emptyMonth ->
                                "No fee records for ${DateUtils.formatShortMonthYear(state.selectedMonth, state.selectedYear)}"
                            emptyClass -> "No fee records in ${state.selectedClass}"
                            else -> "No matching records"
                        },
                        subtitle = when {
                            emptyMonth ->
                                "Active students who joined on or before this month receive fee records automatically."
                            emptyClass -> "Switch to All Classes to see other students."
                            else -> "Try changing the search text, class, or filter chip."
                        },
                        actionLabel = when {
                            emptyMonth -> "Add Student"
                            emptyClass -> "Show All Classes"
                            else -> null
                        },
                        onAction = when {
                            emptyMonth -> onAddStudentClick
                            emptyClass -> {
                                { onClassFilterChange(null) }
                            }
                            else -> null
                        }
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.items, key = { it.feeId }) { item ->
                        FeeRowCard(
                            item = item,
                            onRowClick = { onStudentClick(item.studentId) },
                            onToggleStatus = { onToggleFeeStatus(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FeeCountStrip(
    total: Int,
    paid: Int,
    unpaid: Int
) {
    val semantic = TuitionTheme.semanticColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CountChipBox(
            label = "Total",
            count = total,
            bgColor = MaterialTheme.colorScheme.primaryContainer,
            fgColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.weight(1f)
        )
        CountChipBox(
            label = "Paid",
            count = paid,
            bgColor = semantic.paidContainer,
            fgColor = semantic.paidText,
            modifier = Modifier.weight(1f)
        )
        CountChipBox(
            label = "Unpaid",
            count = unpaid,
            bgColor = semantic.unpaidContainer,
            fgColor = semantic.unpaidText,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun CountChipBox(
    label: String,
    count: Int,
    bgColor: Color,
    fgColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = bgColor
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = fgColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fgColor
            )
        }
    }
}

@Composable
private fun FeeRowCard(
    item: MonthlyFeeWithStudent,
    onRowClick: () -> Unit,
    onToggleStatus: () -> Unit
) {
    val isPaid = item.feeStatus == FeeStatus.PAID
    val semantic = TuitionTheme.semanticColors

    AppCard(
        onClick = onRowClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.studentName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (item.studentStatus == StudentStatus.INACTIVE) {
                        StudentStatusBadge(status = StudentStatus.INACTIVE)
                    }
                }

                Text(
                    text = "${AcademicOptions.formatClassAndBoard(item.classGrade, item.board)}  •  ${CurrencyUtils.formatPaise(item.expectedFeePaise)}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FeeStatusBadge(status = item.feeStatus, compact = true)
                    if (isPaid && item.paidDate != null) {
                        Text(
                            text = DateUtils.formatShortDate(item.paidDate),
                            style = MaterialTheme.typography.labelSmall,
                            color = semantic.paidText,
                            maxLines = 1
                        )
                    }
                }
            }

            if (isPaid) {
                OutlinedButton(
                    onClick = onToggleStatus,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, semantic.unpaidText.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = semantic.unpaidText
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("Mark Unpaid", style = MaterialTheme.typography.labelMedium)
                }
            } else {
                Button(
                    onClick = onToggleStatus,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = semantic.paidButtonContainer,
                        contentColor = semantic.paidButtonContent
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("Mark Paid", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Preview(name = "Monthly Fees", showSystemUi = true)
@Composable
private fun FeesPreview() {
    TuitionFeeTrackerTheme {
        FeesScreen(
            state = FeesUiState(
                selectedMonth = 1,
                selectedYear = 2027,
                items = listOf(
                    MonthlyFeeWithStudent(
                        1, 1, "Rahul Sharma", "9876543210", "Class 10", "CBSE", StudentStatus.ACTIVE,
                        1, 2027, 150000L, FeeStatus.PAID, 1798761600000L, 1798700000000L, 1798761600000L
                    ),
                    MonthlyFeeWithStudent(
                        2, 2, "Priya Das", "9812345678", "Class 10", "ICSE", StudentStatus.ACTIVE,
                        1, 2027, 200000L, FeeStatus.UNPAID, null, 1798700000000L, 1798700000000L
                    )
                ),
                allMonthCount = 2,
                totalCount = 2,
                paidCount = 1,
                unpaidCount = 1,
                selectedClass = "Class 10",
                isLoading = false
            ),
            onPreviousMonth = {},
            onNextMonth = {},
            onSelectMonthYear = { _, _ -> },
            onSearchQueryChange = {},
            onClassFilterChange = {},
            onFilterChange = {},
            onToggleFeeStatus = {},
            onUndoLastChange = {},
            onRefreshGeneration = {},
            onStudentClick = {},
            onAddStudentClick = {},
            onClearMessage = {}
        )
    }
}
