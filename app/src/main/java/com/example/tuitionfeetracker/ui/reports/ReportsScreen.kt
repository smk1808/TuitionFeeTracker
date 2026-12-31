package com.example.tuitionfeetracker.ui.reports

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tuitionfeetracker.data.entity.FeeStatus
import com.example.tuitionfeetracker.ui.components.AppCard
import com.example.tuitionfeetracker.ui.components.ClassFilterDropdown
import com.example.tuitionfeetracker.ui.components.EmptyStateView
import com.example.tuitionfeetracker.ui.components.FeeStatusBadge
import com.example.tuitionfeetracker.ui.components.MonthYearPickerDialog
import com.example.tuitionfeetracker.ui.components.MonthYearSelectorBar
import com.example.tuitionfeetracker.ui.components.SearchInputField
import com.example.tuitionfeetracker.ui.theme.TuitionFeeTrackerTheme
import com.example.tuitionfeetracker.ui.theme.TuitionTheme
import com.example.tuitionfeetracker.utils.DateUtils
import com.example.tuitionfeetracker.utils.SimpleReportRow
import com.example.tuitionfeetracker.viewmodel.ReportFilter
import com.example.tuitionfeetracker.viewmodel.ReportsUiState
import com.example.tuitionfeetracker.viewmodel.ReportsViewModel

@Composable
fun ReportsRoute(
    viewModel: ReportsViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            viewModel.exportPdf { context.contentResolver.openOutputStream(uri) }
        }
    }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            viewModel.exportCsv { context.contentResolver.openOutputStream(uri) }
        }
    }

    ReportsScreen(
        state = state,
        onPreviousMonth = viewModel::previousMonth,
        onNextMonth = viewModel::nextMonth,
        onSelectMonthYear = viewModel::selectMonthYear,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onClassFilterChange = viewModel::onClassFilterChange,
        onFilterChange = viewModel::onFilterChange,
        onExportPdfClick = {
            pdfLauncher.launch(viewModel.suggestedFileName("pdf"))
        },
        onExportCsvClick = {
            csvLauncher.launch(viewModel.suggestedFileName("csv"))
        },
        onClearMessage = viewModel::clearMessage
    )
}

@Composable
fun ReportsScreen(
    state: ReportsUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectMonthYear: (Int, Int) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClassFilterChange: (String?) -> Unit,
    onFilterChange: (ReportFilter) -> Unit,
    onExportPdfClick: () -> Unit,
    onExportCsvClick: () -> Unit,
    onClearMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showMonthPicker by remember { mutableStateOf(false) }

    LaunchedEffect(state.userMessage) {
        state.userMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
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

    val semantic = TuitionTheme.semanticColors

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
            Column(
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Reports",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )

                MonthYearSelectorBar(
                    month = state.selectedMonth,
                    year = state.selectedYear,
                    onPrevious = onPreviousMonth,
                    onNext = onNextMonth,
                    onMonthYearClick = { showMonthPicker = true }
                )

                // Simple Paid & Unpaid counts only (no revenue analytics).
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SimpleCountBanner(
                        label = "Total Paid",
                        count = state.totalPaid,
                        bgColor = semantic.paidContainer,
                        fgColor = semantic.paidText,
                        modifier = Modifier.weight(1f)
                    )
                    SimpleCountBanner(
                        label = "Total Unpaid",
                        count = state.totalUnpaid,
                        bgColor = semantic.unpaidContainer,
                        fgColor = semantic.unpaidText,
                        modifier = Modifier.weight(1f)
                    )
                }

                SearchInputField(
                    query = state.searchQuery,
                    onQueryChange = onSearchQueryChange,
                    placeholder = "Search student name or board"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ClassFilterDropdown(
                        selectedClass = state.selectedClass,
                        onClassSelected = onClassFilterChange
                    )
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(ReportFilter.entries) { filter ->
                            FilterChip(
                                selected = state.selectedFilter == filter,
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onExportPdfClick,
                        enabled = !state.isExporting,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export PDF")
                    }
                    OutlinedButton(
                        onClick = onExportCsvClick,
                        enabled = !state.isExporting,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TableChart,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export CSV")
                    }
                }

                if (state.isExporting) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Printable 3-column table card: Student Name | Class | Fee Status
            if (state.rows.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStateView(
                        icon = Icons.Rounded.Description,
                        title = "No records for this report",
                        subtitle = "No students match ${DateUtils.formatMonthYear(state.selectedMonth, state.selectedYear)} with the current filter."
                    )
                }
            } else {
                AppCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primary)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Student Name",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.weight(0.38f)
                        )
                        Text(
                            text = "Class",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.weight(0.35f)
                        )
                        Text(
                            text = "Fee Status",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.weight(0.27f)
                        )
                    }

                    LazyColumn(modifier = Modifier.fillMaxWidth()) {
                        itemsIndexed(state.rows) { index, row ->
                            val rowBg = if (index % 2 == 0) {
                                MaterialTheme.colorScheme.surface
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(rowBg)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = row.studentName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(0.38f).padding(end = 6.dp)
                                )
                                Text(
                                    text = row.classGrade,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(0.35f).padding(end = 6.dp)
                                )
                                Box(modifier = Modifier.weight(0.27f)) {
                                    FeeStatusBadge(status = row.feeStatus, compact = true)
                                }
                            }
                            if (index < state.rows.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = TuitionTheme.semanticColors.cardBorder
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SimpleCountBanner(
    label: String,
    count: Int,
    bgColor: Color,
    fgColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = bgColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = fgColor
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = fgColor
            )
        }
    }
}

@Preview(name = "Simple Report", showSystemUi = true)
@Composable
private fun ReportsPreview() {
    TuitionFeeTrackerTheme {
        ReportsScreen(
            state = ReportsUiState(
                selectedMonth = 1,
                selectedYear = 2027,
                rows = listOf(
                    SimpleReportRow("Rahul Sharma", "Class 10 (CBSE)", FeeStatus.PAID),
                    SimpleReportRow("Priya Das", "Class 10 (ICSE)", FeeStatus.UNPAID),
                    SimpleReportRow("Aman Roy", "Class 10 (WBBSE)", FeeStatus.PAID)
                ),
                selectedClass = "Class 10",
                totalPaid = 2,
                totalUnpaid = 1,
                isLoading = false
            ),
            onPreviousMonth = {},
            onNextMonth = {},
            onSelectMonthYear = { _, _ -> },
            onSearchQueryChange = {},
            onClassFilterChange = {},
            onFilterChange = {},
            onExportPdfClick = {},
            onExportCsvClick = {},
            onClearMessage = {}
        )
    }
}
