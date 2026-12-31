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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PeopleOutline
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Phone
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
import com.example.tuitionfeetracker.ui.components.AppCard
import com.example.tuitionfeetracker.ui.components.ClassFilterDropdown
import com.example.tuitionfeetracker.ui.components.DeleteStudentProtectionDialog
import com.example.tuitionfeetracker.ui.components.EmptyStateView
import com.example.tuitionfeetracker.ui.components.SearchInputField
import com.example.tuitionfeetracker.ui.components.StudentInitialAvatar
import com.example.tuitionfeetracker.ui.components.StudentStatusBadge
import com.example.tuitionfeetracker.ui.theme.TuitionFeeTrackerTheme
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
        onAddStudentClick = onAddStudentClick,
        onStudentClick = onStudentClick,
        onEditStudentClick = onEditStudentClick,
        onToggleStatus = viewModel::toggleStudentStatus,
        onRequestDelete = viewModel::requestDeleteStudent,
        onDismissDelete = viewModel::dismissDeleteDialog,
        onConfirmDelete = viewModel::confirmDeleteStudent,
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
            studentName = dialog.student.name,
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
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.students, key = { it.id }) { student ->
                        StudentRowCard(
                            student = student,
                            onClick = { onStudentClick(student.id) },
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
private fun StudentRowCard(
    student: StudentEntity,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onToggleStatus: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    AppCard(
        onClick = onClick,
        contentPadding = PaddingValues(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StudentInitialAvatar(
                name = student.name,
                isActive = student.status == StudentStatus.ACTIVE
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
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
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "${student.mobileNumber}  •  Joined ${DateUtils.formatDisplayDate(student.joiningDate)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "More actions",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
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
                    DropdownMenuItem(
                        text = {
                            Text(
                                "Delete",
                                color = MaterialTheme.colorScheme.error
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@Preview(name = "Students List", showSystemUi = true)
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
                isLoading = false
            ),
            onSearchQueryChange = {},
            onClassFilterChange = {},
            onFilterChange = {},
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
