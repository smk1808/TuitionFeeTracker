package com.example.tuitionfeetracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tuitionfeetracker.data.entity.FeeStatus
import com.example.tuitionfeetracker.data.entity.MonthlyFeeWithStudent
import com.example.tuitionfeetracker.data.entity.StudentStatus
import com.example.tuitionfeetracker.data.repository.TuitionRepository
import com.example.tuitionfeetracker.utils.DateUtils
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth
import kotlin.math.roundToInt

data class DashboardUiState(
    val currentMonth: Int,
    val currentYear: Int,
    val currentMonthYearLabel: String,
    val totalActiveStudents: Int = 0,
    val totalInactiveStudents: Int = 0,
    val totalStudents: Int = 0,
    val expectedCollectionPaise: Long = 0L,
    val paidCount: Int = 0,
    val unpaidCount: Int = 0,
    val completionPercent: Int = 0,
    val completionFraction: Float = 0f,
    val recentUpdates: List<MonthlyFeeWithStudent> = emptyList(),
    val isLoading: Boolean = true
)

class DashboardViewModel(
    private val repository: TuitionRepository,
    currentYearMonth: YearMonth = DateUtils.currentYearMonth()
) : ViewModel() {

    private val currentMonth = currentYearMonth.monthValue
    private val currentYear = currentYearMonth.year

    init {
        refreshCurrentMonthFees()
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.observeAllStudents(),
        repository.observeFeesForMonth(currentYear, currentMonth),
        repository.observeRecentStatusUpdates(limit = 6)
    ) { students, monthFees, recentUpdates ->
        val activeCount = students.count { it.status == StudentStatus.ACTIVE }
        val inactiveCount = students.count { it.status == StudentStatus.INACTIVE }
        val activeFees = monthFees.filter { it.studentStatus == StudentStatus.ACTIVE }
        val expectedPaise = activeFees.sumOf { it.expectedFeePaise }
        val paid = activeFees.count { it.feeStatus == FeeStatus.PAID }
        val unpaid = activeFees.count { it.feeStatus == FeeStatus.UNPAID }
        val totalEligible = paid + unpaid
        val fraction = if (totalEligible > 0) paid.toFloat() / totalEligible.toFloat() else 0f
        val percent = (fraction * 100f).roundToInt()

        DashboardUiState(
            currentMonth = currentMonth,
            currentYear = currentYear,
            currentMonthYearLabel = DateUtils.formatMonthYear(currentMonth, currentYear),
            totalActiveStudents = activeCount,
            totalInactiveStudents = inactiveCount,
            totalStudents = students.size,
            expectedCollectionPaise = expectedPaise,
            paidCount = paid,
            unpaidCount = unpaid,
            completionPercent = percent,
            completionFraction = fraction,
            recentUpdates = recentUpdates,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(
            currentMonth = currentMonth,
            currentYear = currentYear,
            currentMonthYearLabel = DateUtils.formatMonthYear(currentMonth, currentYear)
        )
    )

    fun refreshCurrentMonthFees() {
        viewModelScope.launch {
            repository.generateMonthlyFees(currentMonth, currentYear)
        }
    }
}
