package com.example.tuitionfeetracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tuitionfeetracker.data.entity.FeeStatus
import com.example.tuitionfeetracker.data.repository.TuitionRepository
import com.example.tuitionfeetracker.utils.AcademicOptions
import com.example.tuitionfeetracker.utils.CsvReportExporter
import com.example.tuitionfeetracker.utils.DateUtils
import com.example.tuitionfeetracker.utils.PdfReportExporter
import com.example.tuitionfeetracker.utils.SimpleReportRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.time.YearMonth

enum class ReportFilter(val label: String) {
    ALL("All"),
    PAID("Paid"),
    UNPAID("Unpaid")
}

data class ReportsUiState(
    val selectedMonth: Int,
    val selectedYear: Int,
    val searchQuery: String = "",
    val selectedClass: String? = null,
    val selectedFilter: ReportFilter = ReportFilter.ALL,
    val rows: List<SimpleReportRow> = emptyList(),
    val totalPaid: Int = 0,
    val totalUnpaid: Int = 0,
    val isExporting: Boolean = false,
    val userMessage: String? = null,
    val isLoading: Boolean = true
)

private data class ReportControlsState(
    val query: String,
    val selectedClass: String?,
    val filter: ReportFilter,
    val isExporting: Boolean,
    val userMessage: String?
)

@OptIn(ExperimentalCoroutinesApi::class)
class ReportsViewModel(
    private val repository: TuitionRepository,
    initialYearMonth: YearMonth = DateUtils.currentYearMonth()
) : ViewModel() {

    private val selectedYearMonth = MutableStateFlow(initialYearMonth)
    private val searchQuery = MutableStateFlow("")
    private val selectedClass = MutableStateFlow<String?>(null)
    private val selectedFilter = MutableStateFlow(ReportFilter.ALL)
    private val isExporting = MutableStateFlow(false)
    private val userMessage = MutableStateFlow<String?>(null)

    init {
        ensureFeesForMonth(initialYearMonth)
    }

    private val monthFeesFlow = selectedYearMonth.flatMapLatest { ym ->
        repository.observeFeesForMonth(ym.year, ym.monthValue)
    }

    private val controlsFlow = combine(
        searchQuery,
        selectedClass,
        selectedFilter,
        isExporting,
        userMessage
    ) { query, classFilter, filter, exporting, message ->
        ReportControlsState(query, classFilter, filter, exporting, message)
    }

    val uiState: StateFlow<ReportsUiState> = combine(
        selectedYearMonth,
        monthFeesFlow,
        controlsFlow
    ) { ym, monthFees, controls ->
        // Filter by selected class across ALL boards.
        val classScoped = if (controls.selectedClass == null) {
            monthFees
        } else {
            monthFees.filter { it.classGrade.equals(controls.selectedClass, ignoreCase = true) }
        }
        val totalPaid = classScoped.count { it.feeStatus == FeeStatus.PAID }
        val totalUnpaid = classScoped.count { it.feeStatus == FeeStatus.UNPAID }
        val trimmedQuery = controls.query.trim()

        val rows = classScoped
            .filter { item ->
                val matchesFilter = when (controls.filter) {
                    ReportFilter.ALL -> true
                    ReportFilter.PAID -> item.feeStatus == FeeStatus.PAID
                    ReportFilter.UNPAID -> item.feeStatus == FeeStatus.UNPAID
                }
                val matchesSearch = trimmedQuery.isEmpty() ||
                    item.studentName.contains(trimmedQuery, ignoreCase = true) ||
                    item.board.contains(trimmedQuery, ignoreCase = true)
                matchesFilter && matchesSearch
            }
            .map { item ->
                SimpleReportRow(
                    studentName = item.studentName,
                    classGrade = AcademicOptions.formatClassWithBoardParens(item.classGrade, item.board),
                    feeStatus = item.feeStatus
                )
            }

        ReportsUiState(
            selectedMonth = ym.monthValue,
            selectedYear = ym.year,
            searchQuery = controls.query,
            selectedClass = controls.selectedClass,
            selectedFilter = controls.filter,
            rows = rows,
            totalPaid = totalPaid,
            totalUnpaid = totalUnpaid,
            isExporting = controls.isExporting,
            userMessage = controls.userMessage,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReportsUiState(
            selectedMonth = initialYearMonth.monthValue,
            selectedYear = initialYearMonth.year
        )
    )

    fun selectMonthYear(month: Int, year: Int) {
        val next = YearMonth.of(year.coerceIn(2000, 2100), month.coerceIn(1, 12))
        selectedYearMonth.value = next
        ensureFeesForMonth(next)
    }

    fun previousMonth() {
        val next = selectedYearMonth.value.minusMonths(1)
        if (next.year >= 2000) {
            selectedYearMonth.value = next
            ensureFeesForMonth(next)
        }
    }

    fun nextMonth() {
        val next = selectedYearMonth.value.plusMonths(1)
        if (next.year <= 2100) {
            selectedYearMonth.value = next
            ensureFeesForMonth(next)
        }
    }

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onClassFilterChange(classGrade: String?) {
        selectedClass.value = classGrade
    }

    fun onFilterChange(filter: ReportFilter) {
        selectedFilter.value = filter
    }

    fun suggestedFileName(extension: String): String {
        val state = uiState.value
        val monthLabel = DateUtils.shortMonthName(state.selectedMonth)
        val classPart = state.selectedClass?.replace("\\s+".toRegex(), "")?.let { "${it}_" }.orEmpty()
        return "PHYSY_Report_${classPart}${monthLabel}_${state.selectedYear}.$extension"
    }

    fun exportCsv(outputStreamProvider: () -> OutputStream?) {
        val snapshot = uiState.value
        isExporting.value = true
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val stream = outputStreamProvider()
                        ?: error("Unable to open destination file for CSV export.")
                    CsvReportExporter.writeToStream(
                        outputStream = stream,
                        month = snapshot.selectedMonth,
                        year = snapshot.selectedYear,
                        rows = snapshot.rows,
                        paidCount = snapshot.totalPaid,
                        unpaidCount = snapshot.totalUnpaid
                    )
                }
            }
            isExporting.value = false
            userMessage.value = result.fold(
                onSuccess = { "CSV report exported successfully." },
                onFailure = { "CSV export failed: ${it.message ?: "Unknown error"}" }
            )
        }
    }

    fun exportPdf(outputStreamProvider: () -> OutputStream?) {
        val snapshot = uiState.value
        val statusLabel = when (snapshot.selectedFilter) {
            ReportFilter.ALL -> "All Students"
            ReportFilter.PAID -> "Paid Only"
            ReportFilter.UNPAID -> "Unpaid Only"
        }
        val filterLabel = snapshot.selectedClass?.let { "$it • $statusLabel" } ?: statusLabel
        isExporting.value = true
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val stream = outputStreamProvider()
                        ?: error("Unable to open destination file for PDF export.")
                    PdfReportExporter.writeToStream(
                        outputStream = stream,
                        month = snapshot.selectedMonth,
                        year = snapshot.selectedYear,
                        rows = snapshot.rows,
                        paidCount = snapshot.totalPaid,
                        unpaidCount = snapshot.totalUnpaid,
                        filterLabel = filterLabel
                    )
                }
            }
            isExporting.value = false
            userMessage.value = result.fold(
                onSuccess = { "PDF report exported successfully." },
                onFailure = { "PDF export failed: ${it.message ?: "Unknown error"}" }
            )
        }
    }

    fun showMessage(message: String) {
        userMessage.value = message
    }

    fun clearMessage() {
        userMessage.value = null
    }

    private fun ensureFeesForMonth(ym: YearMonth) {
        viewModelScope.launch {
            repository.generateMonthlyFees(ym.monthValue, ym.year)
        }
    }
}
