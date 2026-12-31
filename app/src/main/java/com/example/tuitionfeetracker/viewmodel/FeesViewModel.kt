package com.example.tuitionfeetracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tuitionfeetracker.data.entity.FeeStatus
import com.example.tuitionfeetracker.data.entity.MonthlyFeeWithStudent
import com.example.tuitionfeetracker.data.entity.StudentStatus
import com.example.tuitionfeetracker.data.repository.TuitionRepository
import com.example.tuitionfeetracker.utils.DateUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth

enum class FeeListFilter(val label: String) {
    ALL("All"),
    PAID("Paid"),
    UNPAID("Unpaid"),
    ACTIVE("Active"),
    INACTIVE("Inactive")
}

data class FeesUiState(
    val selectedMonth: Int,
    val selectedYear: Int,
    val searchQuery: String = "",
    val selectedClass: String? = null,
    val selectedFilter: FeeListFilter = FeeListFilter.ALL,
    val items: List<MonthlyFeeWithStudent> = emptyList(),
    val allMonthCount: Int = 0,
    val totalCount: Int = 0,
    val paidCount: Int = 0,
    val unpaidCount: Int = 0,
    val lastUpdatedFeeId: Long? = null,
    val lastPreviousStatus: FeeStatus? = null,
    val userMessage: String? = null,
    val isLoading: Boolean = true
)

private data class FeesMetaState(
    val query: String,
    val selectedClass: String?,
    val filter: FeeListFilter,
    val message: String?,
    val lastUpdatedFeeId: Long?,
    val lastPreviousStatus: FeeStatus?
)

@OptIn(ExperimentalCoroutinesApi::class)
class FeesViewModel(
    private val repository: TuitionRepository,
    initialYearMonth: YearMonth = DateUtils.currentYearMonth()
) : ViewModel() {

    private val selectedYearMonth = MutableStateFlow(initialYearMonth)
    private val searchQuery = MutableStateFlow("")
    private val selectedClass = MutableStateFlow<String?>(null)
    private val selectedFilter = MutableStateFlow(FeeListFilter.ALL)
    private val userMessage = MutableStateFlow<String?>(null)
    private val lastUndoTarget = MutableStateFlow<Pair<Long, FeeStatus>?>(null)

    init {
        ensureFeesForMonth(initialYearMonth)
    }

    private val monthFeesFlow = selectedYearMonth.flatMapLatest { ym ->
        repository.observeFeesForMonth(ym.year, ym.monthValue)
    }

    private val metaStateFlow = combine(
        searchQuery,
        selectedClass,
        selectedFilter,
        userMessage,
        lastUndoTarget
    ) { query, classFilter, filter, message, undoTarget ->
        FeesMetaState(
            query = query,
            selectedClass = classFilter,
            filter = filter,
            message = message,
            lastUpdatedFeeId = undoTarget?.first,
            lastPreviousStatus = undoTarget?.second
        )
    }

    val uiState: StateFlow<FeesUiState> = combine(
        selectedYearMonth,
        monthFeesFlow,
        metaStateFlow
    ) { ym, allMonthFees, meta ->
        // Filter by selected class across ALL boards.
        val classScoped = if (meta.selectedClass == null) {
            allMonthFees
        } else {
            allMonthFees.filter { it.classGrade.equals(meta.selectedClass, ignoreCase = true) }
        }

        val trimmedQuery = meta.query.trim()
        val filtered = classScoped.filter { item ->
            val matchesFilter = when (meta.filter) {
                FeeListFilter.ALL -> true
                FeeListFilter.PAID -> item.feeStatus == FeeStatus.PAID
                FeeListFilter.UNPAID -> item.feeStatus == FeeStatus.UNPAID
                FeeListFilter.ACTIVE -> item.studentStatus == StudentStatus.ACTIVE
                FeeListFilter.INACTIVE -> item.studentStatus == StudentStatus.INACTIVE
            }
            val matchesQuery = if (trimmedQuery.isEmpty()) {
                true
            } else {
                item.studentName.contains(trimmedQuery, ignoreCase = true) ||
                    item.classGrade.contains(trimmedQuery, ignoreCase = true) ||
                    item.board.contains(trimmedQuery, ignoreCase = true) ||
                    item.mobileNumber.contains(trimmedQuery, ignoreCase = true)
            }
            matchesFilter && matchesQuery
        }

        FeesUiState(
            selectedMonth = ym.monthValue,
            selectedYear = ym.year,
            searchQuery = meta.query,
            selectedClass = meta.selectedClass,
            selectedFilter = meta.filter,
            items = filtered,
            allMonthCount = allMonthFees.size,
            totalCount = classScoped.size,
            paidCount = classScoped.count { it.feeStatus == FeeStatus.PAID },
            unpaidCount = classScoped.count { it.feeStatus == FeeStatus.UNPAID },
            lastUpdatedFeeId = meta.lastUpdatedFeeId,
            lastPreviousStatus = meta.lastPreviousStatus,
            userMessage = meta.message,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FeesUiState(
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

    fun onFilterChange(filter: FeeListFilter) {
        selectedFilter.value = filter
    }

    fun toggleFeeStatus(item: MonthlyFeeWithStudent) {
        val previous = item.feeStatus
        val target = if (previous == FeeStatus.PAID) FeeStatus.UNPAID else FeeStatus.PAID
        viewModelScope.launch {
            repository.updateFeeStatus(item.feeId, target)
            lastUndoTarget.value = item.feeId to previous
            userMessage.value = "${item.studentName} marked as ${target.displayName}."
        }
    }

    fun undoLastStatusChange() {
        val target = lastUndoTarget.value ?: return
        viewModelScope.launch {
            repository.updateFeeStatus(target.first, target.second)
            lastUndoTarget.value = null
            userMessage.value = "Status reverted to ${target.second.displayName}."
        }
    }

    fun refreshGeneration() {
        val ym = selectedYearMonth.value
        viewModelScope.launch {
            val created = repository.generateMonthlyFees(ym.monthValue, ym.year)
            userMessage.value = if (created > 0) {
                "Generated $created new fee record(s) for ${DateUtils.formatMonthYear(ym.monthValue, ym.year)}."
            } else {
                "All eligible active students already have fee records."
            }
        }
    }

    fun clearMessage() {
        userMessage.value = null
        lastUndoTarget.value = null
    }

    private fun ensureFeesForMonth(ym: YearMonth) {
        viewModelScope.launch {
            repository.generateMonthlyFees(ym.monthValue, ym.year)
        }
    }
}
