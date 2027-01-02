package com.example.tuitionfeetracker.ui.students

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PeopleOutline
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tuitionfeetracker.data.entity.StudentEntity
import com.example.tuitionfeetracker.data.entity.StudentStatus
import com.example.tuitionfeetracker.ui.components.ClassFilterDropdown
import com.example.tuitionfeetracker.ui.components.DeleteStudentProtectionDialog
import com.example.tuitionfeetracker.ui.components.EmptyStateView
import com.example.tuitionfeetracker.ui.components.SearchInputField
import com.example.tuitionfeetracker.ui.components.StudentInitialAvatar
import com.example.tuitionfeetracker.ui.components.StudentStatusBadge
import com.example.tuitionfeetracker.ui.theme.TuitionFeeTrackerTheme
import com.example.tuitionfeetracker.ui.theme.TuitionTheme
import com.example.tuitionfeetracker.utils.AcademicOptions
import com.example.tuitionfeetracker.utils.CurrencyUtils
import com.example.tuitionfeetracker.utils.DateUtils
import com.example.tuitionfeetracker.viewmodel.StudentFilter
import com.example.tuitionfeetracker.viewmodel.StudentsUiState
import com.example.tuitionfeetracker.viewmodel.StudentsViewModel

@Composable
fun StudentsRoute(
    viewModel: StudentsViewModel,
    onAddStudentClick: () -> Unit,
    onStudentClick: (Long) -> Unit,
    onEditStudentClick: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    StudentsScreen(
        state = state,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onClassFilterChange = viewModel::onClassFilterChange,
        onFilterChange = viewModel::onFilterChange,
        onToggleSelectStudent = viewModel::toggleStudentSelection,
        onToggleSelectAll = viewModel::toggleSelectAllVisible,
        onClearSelection = viewModel::clearSelection,
        onRequestDeleteSelected = viewModel::requestDeleteSelected,
        onAddStudentClick = onAddStudentClick,
        onStudentClick = onStudentClick,
        onEditStudentClick = onEditStudentClick,
        onToggleStatus = viewModel::toggleStudentStatus,
        onRequestDelete = viewModel::requestDeleteStudent,
        onDismissDelete = viewModel::dismissDeleteDialog,
        onConfirmDelete = viewModel::confirmDeleteStudents,
        onDeactivateInstead = viewModel::deactivateFromDeleteDialog,
        onClearMessage = viewModel::clearMessage
    )
}

@Composable
fun StudentsScreen(
    state: StudentsUiState,
    onSearchQueryChange: (String) -> Unit,
    onClassFilterChange: (String?) -> Unit,
    onFilterChange: (StudentFilter) -> Unit,
    onToggleSelectStudent: (Long) -> Unit,
    onToggleSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onRequestDeleteSelected: () -> Unit,
    onAddStudentClick: () -> Unit,
    onStudentClick: (Long) -> Unit,
    onEditStudentClick: (Long) -> Unit,
    onToggleStatus: (StudentEntity) -> Unit,
    onRequestDelete: (StudentEntity) -> Unit,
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

    state.deleteDialog?.let { dialog ->
        DeleteStudentProtectionDialog(
            studentName = dialog.students.firstOrNull()?.name.orEmpty(),
            studentCount = dialog.students.size,
            feeRecordCount = dialog.feeRecordCount,
            onDismiss = onDismissDelete,
            onConfirmDelete = onConfirmDelete,
            onMarkInactive = onDeactivateInstead
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (!state.isSelectionMode) {
                FloatingActionButton(
                    onClick = onAddStudentClick,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add Student"
                    )
                }
            }
        }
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
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Students",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${state.totalCount} total",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            SearchInputField(
                query = state.searchQuery,
                onQueryChange = onSearchQueryChange,
                placeholder = "Search by name, mobile, or board",
                modifier = Modifier.padding(horizontal = 16.dp)
            )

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
                    val filterCounts = listOf(
                        StudentFilter.ALL to state.totalCount,
                        StudentFilter.ACTIVE to state.activeCount,
                        StudentFilter.INACTIVE to state.inactiveCount
                    )
                    items(filterCounts) { (filter, count) ->
                        val selected = state.selectedFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { onFilterChange(filter) },
                            label = { Text("${filter.label} ($count)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(50)
                        )
                    }
                }
            }

            if (state.students.isNotEmpty() || state.isSelectionMode) {
                Spacer(modifier = Modifier.height(8.dp))
                SelectionActionBar(
                    visibleCount = state.students.size,
                    selectedCount = state.selectedCount,
                    areAllVisibleSelected = state.areAllVisibleSelected,
                    onToggleSelectAll = onToggleSelectAll,
                    onDeleteSelected = onRequestDeleteSelected,
                    onClearSelection = onClearSelection,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (state.students.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val noStudentsAtAll = state.allStudentsCount == 0
                    EmptyStateView(
                        icon = Icons.Rounded.PeopleOutline,
                        title = when {
                            noStudentsAtAll -> "No students added yet"
                            state.selectedClass != null && state.totalCount == 0 ->
                                "No students in ${state.selectedClass}"
                            else -> "No matching students"
                        },
                        subtitle = when {
                            noStudentsAtAll ->
                                "Register your tuition students to track their monthly fee status."
                            state.selectedClass != null && state.totalCount == 0 ->
                                "Add a ${state.selectedClass} student or switch to All Classes."
                            else -> "Try a different name, mobile number, board, or filter."
                        },
                        actionLabel = when {
                            noStudentsAtAll -> "Add First Student"
                            state.selectedClass != null && state.totalCount == 0 -> "Show All Classes"
                            else -> null
                        },
                        onAction = when {
                            noStudentsAtAll -> onAddStudentClick
                            state.selectedClass != null && state.totalCount == 0 -> {
                                { onClassFilterChange(null) }
                            }
                            else -> null
                        }
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.students, key = { it.id }) { student ->
                        val isSelected = student.id in state.selectedStudentIds
                        StudentRowCard(
                            student = student,
                            isSelected = isSelected,
                            onToggleSelect = { onToggleSelectStudent(student.id) },
                            onClick = {
                                if (state.isSelectionMode) {
                                    onToggleSelectStudent(student.id)
                                } else {
                                    onStudentClick(student.id)
                                }
                            },
                            onEdit = { onEditStudentClick(student.id) },
                            onToggleStatus = { onToggleStatus(student) },
                            onDelete = { onRequestDelete(student) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectionActionBar(
    visibleCount: Int,
    selectedCount: Int,
    areAllVisibleSelected: Boolean,
    onToggleSelectAll: () -> Unit,
    onDeleteSelected: () -> Unit,
    onClearSelection: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasSelection = selectedCount > 0
    val containerColor = if (hasSelection) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val borderColor = if (hasSelection) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    } else {
        TuitionTheme.semanticColors.cardBorder
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .clickable(enabled = visibleCount > 0, onClick = onToggleSelectAll)
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = areAllVisibleSelected,
                    onCheckedChange = { onToggleSelectAll() },
                    enabled = visibleCount > 0,
                    colors = CheckboxDefaults.colors(
                        checkedColor = MaterialTheme.colorScheme.primary
                    )
                )
                Text(
                    text = when {
                        hasSelection && areAllVisibleSelected -> "All selected ($selectedCount)"
                        hasSelection -> "$selectedCount selected"
                        else -> "Select All ($visibleCount)"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (hasSelection) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = if (hasSelection) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (hasSelection) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Button(
                        onClick = onDeleteSelected,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Delete ($selectedCount)",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                    IconButton(onClick = onClearSelection) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear selection",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentRowCard(
    student: StudentEntity,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onToggleStatus: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val cardBg = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val cardBorder = if (isSelected) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, TuitionTheme.semanticColors.cardBorder)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = cardBorder,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 2.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onToggleSelect() },
                colors = CheckboxDefaults.colors(
                    checkedColor = MaterialTheme.colorScheme.primary
                )
            )

            StudentInitialAvatar(
                name = student.name,
                isActive = student.status == StudentStatus.ACTIVE,
                modifier = Modifier.size(40.dp)
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = student.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    StudentStatusBadge(status = student.status)
                }

                Text(
                    text = "${AcademicOptions.formatClassAndBoard(student.classGrade, student.board)}  •  ${CurrencyUtils.formatPaise(student.monthlyFeePaise)}/mo",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Phone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "${student.mobileNumber}  •  ${DateUtils.formatDisplayDate(student.joiningDate)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Directly visible Delete button on every student row
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete ${student.name}",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(21.dp)
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "More actions",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("View Details") },
                        leadingIcon = { Icon(Icons.Rounded.PersonOutline, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Edit Student") },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (student.status == StudentStatus.ACTIVE) {
                                    "Mark Inactive"
                                } else {
                                    "Activate Student"
                                }
                            )
                        },
                        leadingIcon = { Icon(Icons.Rounded.PersonOff, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onToggleStatus()
                        }
                    )
                }
            }
        }
    }
}

@Preview(name = "Students (Selection Mode)", showSystemUi = true)
@Composable
private fun StudentsPreview() {
    TuitionFeeTrackerTheme {
        StudentsScreen(
            state = StudentsUiState(
                students = listOf(
                    StudentEntity(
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
                    StudentEntity(
                        id = 2,
                        name = "Priya Das",
                        mobileNumber = "9812345678",
                        classGrade = "Class 10",
                        board = "ICSE",
                        monthlyFeePaise = 200000L,
                        joiningDate = "2026-09-15",
                        status = StudentStatus.INACTIVE,
                        createdAt = 1L,
                        updatedAt = 1L
                    )
                ),
                allStudentsCount = 2,
                totalCount = 2,
                activeCount = 1,
                inactiveCount = 1,
                selectedClass = "Class 10",
                selectedStudentIds = setOf(1L),
                areAllVisibleSelected = false,
                isLoading = false
            ),
            onSearchQueryChange = {},
            onClassFilterChange = {},
            onFilterChange = {},
            onToggleSelectStudent = {},
            onToggleSelectAll = {},
            onClearSelection = {},
            onRequestDeleteSelected = {},
            onAddStudentClick = {},
            onStudentClick = {},
            onEditStudentClick = {},
            onToggleStatus = {},
            onRequestDelete = {},
            onDismissDelete = {},
            onConfirmDelete = {},
            onDeactivateInstead = {},
            onClearMessage = {}
        )
    }
}

@Preview(name = "Students (Normal)", showSystemUi = true)
@Composable
private fun StudentsNormalPreview() {
    TuitionFeeTrackerTheme {
        StudentsScreen(
            state = StudentsUiState(
                students = listOf(
                    StudentEntity(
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
                    StudentEntity(
                        id = 2,
                        name = "Priya Das",
                        mobileNumber = "9812345678",
                        classGrade = "Class 10",
                        board = "ICSE",
                        monthlyFeePaise = 200000L,
                        joiningDate = "2026-09-15",
                        status = StudentStatus.INACTIVE,
                        createdAt = 1L,
                        updatedAt = 1L
                    )
                ),
                allStudentsCount = 2,
                totalCount = 2,
                activeCount = 1,
                inactiveCount = 1,
                isLoading = false
            ),
            onSearchQueryChange = {},
            onClassFilterChange = {},
            onFilterChange = {},
            onToggleSelectStudent = {},
            onToggleSelectAll = {},
            onClearSelection = {},
            onRequestDeleteSelected = {},
            onAddStudentClick = {},
            onStudentClick = {},
            onEditStudentClick = {},
            onToggleStatus = {},
            onRequestDelete = {},
            onDismissDelete = {},
            onConfirmDelete = {},
            onDeactivateInstead = {},
            onClearMessage = {}
        )
    }
}
