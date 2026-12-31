package com.example.tuitionfeetracker.ui.students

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tuitionfeetracker.data.entity.StudentStatus
import com.example.tuitionfeetracker.ui.components.AppCard
import com.example.tuitionfeetracker.ui.theme.TuitionFeeTrackerTheme
import com.example.tuitionfeetracker.utils.AcademicOptions
import com.example.tuitionfeetracker.utils.DateUtils
import com.example.tuitionfeetracker.viewmodel.StudentFormUiState
import com.example.tuitionfeetracker.viewmodel.StudentFormViewModel

@Composable
fun StudentFormRoute(
    viewModel: StudentFormViewModel,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.saveSuccess) {
        if (state.saveSuccess) {
            onNavigateBack()
        }
    }

    StudentFormScreen(
        state = state,
        onNavigateBack = onNavigateBack,
        onNameChange = viewModel::onNameChange,
        onMobileChange = viewModel::onMobileChange,
        onClassGradeChange = viewModel::onClassGradeChange,
        onBoardChange = viewModel::onBoardChange,
        onCustomBoardChange = viewModel::onCustomBoardChange,
        onMonthlyFeeChange = viewModel::onMonthlyFeeChange,
        onJoiningDateChange = viewModel::onJoiningDateChange,
        onStatusChange = viewModel::onStatusChange,
        onSaveClick = viewModel::saveStudent
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentFormScreen(
    state: StudentFormUiState,
    onNavigateBack: () -> Unit,
    onNameChange: (String) -> Unit,
    onMobileChange: (String) -> Unit,
    onClassGradeChange: (String) -> Unit,
    onBoardChange: (String) -> Unit,
    onCustomBoardChange: (String) -> Unit,
    onMonthlyFeeChange: (String) -> Unit,
    onJoiningDateChange: (String) -> Unit,
    onStatusChange: (StudentStatus) -> Unit,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var classMenuExpanded by remember { mutableStateOf(false) }
    var boardMenuExpanded by remember { mutableStateOf(false) }

    if (showDatePicker) {
        val initialMillis = remember(state.joiningDateIso) {
            DateUtils.parseIsoDate(state.joiningDateIso)
                ?.let(DateUtils::localDateToEpochMillisUtc)
                ?: DateUtils.localDateToEpochMillisUtc(DateUtils.today())
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val pickedDate = DateUtils.epochMillisUtcToLocalDate(millis)
                            onJoiningDateChange(DateUtils.toIsoDate(pickedDate))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(if (state.isEditMode) "Edit Student" else "Add Student")
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        if (state.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                state.generalError?.let { error ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                // Order: Name, Mobile Number, Class (8-12), Board, Monthly Tuition Fee, Joining Date, Status.
                AppCard(contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        // 1. Student Name
                        OutlinedTextField(
                            value = state.name,
                            onValueChange = onNameChange,
                            label = { Text("Student Name") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Person, contentDescription = null)
                            },
                            isError = state.nameError != null,
                            supportingText = state.nameError?.let { err -> { Text(err) } },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // 2. Mobile Number
                        OutlinedTextField(
                            value = state.mobileNumber,
                            onValueChange = onMobileChange,
                            label = { Text("Mobile Number") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Phone, contentDescription = null)
                            },
                            isError = state.mobileError != null,
                            supportingText = state.mobileError?.let { err -> { Text(err) } },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // 3. Class Dropdown (Class 8 to Class 12)
                        ExposedDropdownMenuBox(
                            expanded = classMenuExpanded,
                            onExpandedChange = { classMenuExpanded = it },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = state.classGrade,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Class") },
                                placeholder = { Text("Select Class (8–12)") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.School, contentDescription = null)
                                },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = classMenuExpanded)
                                },
                                isError = state.classGradeError != null,
                                supportingText = state.classGradeError?.let { err -> { Text(err) } },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = classMenuExpanded,
                                onDismissRequest = { classMenuExpanded = false }
                            ) {
                                AcademicOptions.CLASS_OPTIONS.forEach { classOption ->
                                    DropdownMenuItem(
                                        text = { Text(classOption) },
                                        trailingIcon = if (state.classGrade == classOption) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                        onClick = {
                                            onClassGradeChange(classOption)
                                            classMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // 4. Board Dropdown (with inline custom input when "Other" is selected)
                        ExposedDropdownMenuBox(
                            expanded = boardMenuExpanded,
                            onExpandedChange = { boardMenuExpanded = it },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = state.board,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Board") },
                                placeholder = { Text("Select Board") },
                                leadingIcon = {
                                    Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null)
                                },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = boardMenuExpanded)
                                },
                                isError = state.boardError != null && state.board != AcademicOptions.OTHER_BOARD,
                                supportingText = if (state.board != AcademicOptions.OTHER_BOARD) {
                                    state.boardError?.let { err -> { Text(err) } }
                                } else {
                                    null
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = boardMenuExpanded,
                                onDismissRequest = { boardMenuExpanded = false }
                            ) {
                                AcademicOptions.BOARD_OPTIONS.forEach { boardOption ->
                                    DropdownMenuItem(
                                        text = { Text(boardOption) },
                                        trailingIcon = if (state.board == boardOption) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                        onClick = {
                                            onBoardChange(boardOption)
                                            boardMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        if (state.board == AcademicOptions.OTHER_BOARD) {
                            OutlinedTextField(
                                value = state.customBoardInput,
                                onValueChange = onCustomBoardChange,
                                label = { Text("Specify Board Name") },
                                placeholder = { Text("e.g., Maharashtra Board") },
                                isError = state.boardError != null,
                                supportingText = state.boardError?.let { err -> { Text(err) } },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // 5. Monthly Tuition Fee
                        OutlinedTextField(
                            value = state.monthlyFeeInput,
                            onValueChange = onMonthlyFeeChange,
                            label = { Text("Monthly Tuition Fee (₹)") },
                            placeholder = { Text("e.g., 1500") },
                            leadingIcon = {
                                Icon(Icons.Rounded.CurrencyRupee, contentDescription = null)
                            },
                            isError = state.monthlyFeeError != null,
                            supportingText = state.monthlyFeeError?.let { err -> { Text(err) } },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // 6. Joining Date
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = DateUtils.formatDisplayDate(state.joiningDateIso),
                                onValueChange = {},
                                label = { Text("Joining Date") },
                                readOnly = true,
                                leadingIcon = {
                                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                                },
                                isError = state.joiningDateError != null,
                                supportingText = state.joiningDateError?.let { err -> { Text(err) } },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clickable { showDatePicker = true }
                            )
                        }

                        // 7. Status: Active / Inactive
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Status",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StudentStatus.entries.forEach { statusOption ->
                                    val selected = state.status == statusOption
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        onClick = { onStatusChange(statusOption) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 12.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier
                                                        .padding(end = 6.dp)
                                                        .size(16.dp)
                                                )
                                            }
                                            Text(
                                                text = statusOption.displayName,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = onSaveClick,
                    enabled = !state.isSaving,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (state.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(if (state.isEditMode) "Save Changes" else "Register Student")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Preview(name = "Add Student Form", showSystemUi = true)
@Composable
private fun StudentFormPreview() {
    TuitionFeeTrackerTheme {
        StudentFormScreen(
            state = StudentFormUiState(
                name = "Rahul Sharma",
                mobileNumber = "9876543210",
                classGrade = "Class 10",
                board = "CBSE",
                monthlyFeeInput = "1500",
                joiningDateIso = "2026-12-01",
                status = StudentStatus.ACTIVE
            ),
            onNavigateBack = {},
            onNameChange = {},
            onMobileChange = {},
            onClassGradeChange = {},
            onBoardChange = {},
            onCustomBoardChange = {},
            onMonthlyFeeChange = {},
            onJoiningDateChange = {},
            onStatusChange = {},
            onSaveClick = {}
        )
    }
}
