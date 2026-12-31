package com.example.tuitionfeetracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tuitionfeetracker.data.entity.FeeStatus
import com.example.tuitionfeetracker.data.entity.MonthlyFeeWithStudent
import com.example.tuitionfeetracker.data.repository.TuitionRepository
import com.example.tuitionfeetracker.utils.DateUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

data class CalendarDaySummary(
    val date: LocalDate,
    val paidCount: Int,
    val unpaidRevertCount: Int
) {
    val hasUpdates: Boolean get() = paidCount > 0 || unpaidRevertCount > 0
}

data class CalendarUiState(
    val displayMonth: Int,
    val displayYear: Int,
    val selectedDate: LocalDate,
    val daySummaries: Map<LocalDate, CalendarDaySummary> = emptyMap(),
    val selectedDateEntries: List<MonthlyFeeWithStudent> = emptyList(),
    val totalPaidUpdatesInMonth: Int = 0,
    val isLoading: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModel(
    private val repository: TuitionRepository,
    initialDate: LocalDate = DateUtils.today(),
    private val zoneId: ZoneId = ZoneId.systemDefault()
) : ViewModel() {

    private val displayYearMonth = MutableStateFlow(YearMonth.from(initialDate))
    private val selectedDate = MutableStateFlow(initialDate)

    private val monthUpdatesFlow = displayYearMonth.flatMapLatest { ym ->
        val (start, end) = DateUtils.monthRangeMillis(ym.year, ym.monthValue, zoneId)
        repository.observeStatusUpdatesInRange(start, end)
    }

    val uiState: StateFlow<CalendarUiState> = combine(
        displayYearMonth,
        selectedDate,
        monthUpdatesFlow
    ) { ym, activeDate, entries ->
        val groupedByDay = mutableMapOf<LocalDate, MutableList<MonthlyFeeWithStudent>>()
        for (entry in entries) {
            val timestamp = entry.statusChangeTimestamp ?: continue
            val localDate = DateUtils.epochMillisToLocalDate(timestamp, zoneId)
            groupedByDay.getOrPut(localDate) { mutableListOf() }.add(entry)
        }

        val summaries = groupedByDay.mapValues { (date, list) ->
            CalendarDaySummary(
                date = date,
                paidCount = list.count { it.feeStatus == FeeStatus.PAID && it.paidDate != null },
                unpaidRevertCount = list.count { it.feeStatus == FeeStatus.UNPAID }
            )
        }

        val selectedList = groupedByDay[activeDate]
            ?.sortedByDescending { it.statusChangeTimestamp ?: 0L }
            .orEmpty()

        CalendarUiState(
            displayMonth = ym.monthValue,
            displayYear = ym.year,
            selectedDate = activeDate,
            daySummaries = summaries,
            selectedDateEntries = selectedList,
            totalPaidUpdatesInMonth = summaries.values.sumOf { it.paidCount },
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CalendarUiState(
            displayMonth = initialDate.monthValue,
            displayYear = initialDate.year,
            selectedDate = initialDate
        )
    )

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
        val targetYm = YearMonth.from(date)
        if (targetYm != displayYearMonth.value) {
            displayYearMonth.value = targetYm
        }
    }

    fun selectMonthYear(month: Int, year: Int) {
        val nextYm = YearMonth.of(year.coerceIn(2000, 2100), month.coerceIn(1, 12))
        displayYearMonth.value = nextYm
        val clampedDay = selectedDate.value.dayOfMonth.coerceAtMost(nextYm.lengthOfMonth())
        selectedDate.value = nextYm.atDay(clampedDay)
    }

    fun previousMonth() {
        val nextYm = displayYearMonth.value.minusMonths(1)
        if (nextYm.year >= 2000) {
            displayYearMonth.value = nextYm
            val clampedDay = selectedDate.value.dayOfMonth.coerceAtMost(nextYm.lengthOfMonth())
            selectedDate.value = nextYm.atDay(clampedDay)
        }
    }

    fun nextMonth() {
        val nextYm = displayYearMonth.value.plusMonths(1)
        if (nextYm.year <= 2100) {
            displayYearMonth.value = nextYm
            val clampedDay = selectedDate.value.dayOfMonth.coerceAtMost(nextYm.lengthOfMonth())
            selectedDate.value = nextYm.atDay(clampedDay)
        }
    }
}
