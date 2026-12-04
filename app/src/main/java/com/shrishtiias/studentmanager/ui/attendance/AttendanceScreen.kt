package com.shrishtiias.studentmanager.ui.attendance

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.shrishtiias.studentmanager.domain.model.AttendanceStatus
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceScreen(
    sectionId: String,
    onNavigateBack: () -> Unit,
    viewModel: AttendanceViewModel = hiltViewModel()
) {
    val students by viewModel.students.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    val records by viewModel.currentRecords.collectAsState()
    val studentStats by viewModel.studentStats.collectAsState()
    val saveState by viewModel.saveState.collectAsState()
    val isSessionSaved by viewModel.isSessionSaved.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val dateFormat = remember { SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()) }

    var showDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(saveState) {
        when (saveState) {
            is AttendanceSaveState.Success -> {
                snackbarHostState.showSnackbar((saveState as AttendanceSaveState.Success).message)
                viewModel.resetSaveState()
            }
            is AttendanceSaveState.Error -> {
                snackbarHostState.showSnackbar((saveState as AttendanceSaveState.Error).message)
                viewModel.resetSaveState()
            }
            else -> {}
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDate)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { viewModel.setDate(it) }
                    showDatePicker = false
                }) {
                    Text("OK")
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
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Batch Attendance", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = dateFormat.format(Date(selectedDate)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Text("←", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    IconButton(onClick = { showDatePicker = true }) {
                        Text("📅", fontSize = 20.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },

        


        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.saveAttendance() },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                if (saveState is AttendanceSaveState.Saving) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                } else {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("✓ ", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text("Save Attendance", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Date Switcher Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { viewModel.stepDate(-1) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text("◀ Prev Day")
                }

                TextButton(onClick = { viewModel.setDate(System.currentTimeMillis()) }) {
                    Text("Today", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = { viewModel.stepDate(1) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text("Next Day ▶")
                }
            }

            // Attendance Summary Banner
            val presentCount = records.count { it.value == AttendanceStatus.PRESENT }
            val absentCount = records.count { it.value == AttendanceStatus.ABSENT }
            val unmarkedCount = records.count { it.value == AttendanceStatus.UNMARKED }
            val totalMarked = presentCount + absentCount
            val sessionAvgPct = if (totalMarked > 0) ((presentCount.toDouble() / totalMarked) * 100).toInt() else 0

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isSessionSaved) "Recorded for this Date" else "⚠️ Not Recorded Yet",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSessionSaved) Color(0xFF2E7D32) else Color(0xFFE65100)
                        )
                        if (unmarkedCount > 0 && !isSessionSaved) {
                            Text(
                                text = "$unmarkedCount unselected",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MetricBadge(label = "Total", count = students.size, color = MaterialTheme.colorScheme.onSurface)
                        MetricBadge(label = "Present", count = presentCount, color = Color(0xFF16A34A))
                        MetricBadge(label = "Absent", count = absentCount, color = Color(0xFFDC2626))
                        MetricBadge(label = "Session Avg", countString = "$sessionAvgPct%", color = Color(0xFF2563EB))
                    }
                }
            }

            // Quick Actions: Toggle All Present / All Absent / Reset
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = { viewModel.markAll(AttendanceStatus.PRESENT) },
                    label = { Text("✓ All Present", fontWeight = FontWeight.Bold) },
                    colors = AssistChipDefaults.assistChipColors(containerColor = Color(0xFFDCFCE7), labelColor = Color(0xFF16A34A)),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f)
                )
                AssistChip(
                    onClick = { viewModel.markAll(AttendanceStatus.ABSENT) },
                    label = { Text("✕ All Absent", fontWeight = FontWeight.Bold) },
                    colors = AssistChipDefaults.assistChipColors(containerColor = Color(0xFFFEE2E2), labelColor = Color(0xFFDC2626)),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f)
                )
                AssistChip(
                    onClick = { viewModel.resetAll() },
                    label = { Text("↺ Reset", fontWeight = FontWeight.Medium) },
                    colors = AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(50)
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

            // Student Attendance List
            if (students.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No students in this batch.", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f))
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(students, key = { it.id }) { student ->
                        val currentStatus = records[student.id] ?: AttendanceStatus.PRESENT
                        val stat = studentStats[student.id]

                        StudentAttendanceCard(
                            studentName = student.name,
                            studentPhone = student.phone.ifBlank { student.details },
                            currentStatus = currentStatus,
                            overallPercentage = stat?.percentage ?: 100.0,
                            onStatusChanged = { newStatus ->
                                viewModel.setStudentStatus(student.id, newStatus)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StudentAttendanceCard(
    studentName: String,
    studentPhone: String,
    currentStatus: AttendanceStatus,
    overallPercentage: Double,
    onStatusChanged: (AttendanceStatus) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = studentName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (studentPhone.isNotBlank()) {
                        Text(
                            text = studentPhone,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }

                // Overall Attendance % Pill
                val pillColor = when {
                    overallPercentage <= 0.0 -> Color(0xFFECEFF1)
                    overallPercentage >= 75.0 -> Color(0xFFE8F5E9)
                    overallPercentage >= 60.0 -> Color(0xFFFFF3E0)
                    else -> Color(0xFFFFEBEE)
                }
                val textColor = when {
                    overallPercentage <= 0.0 -> Color(0xFF546E7A)
                    overallPercentage >= 75.0 -> Color(0xFF2E7D32)
                    overallPercentage >= 60.0 -> Color(0xFFEF6C00)
                    else -> Color(0xFFC62828)
                }

                Surface(
                    color = pillColor,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (overallPercentage <= 0.0) "New" else "${overallPercentage.toInt()}% Avg",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Two-Way Status Toggle Buttons: Present (Green) / Absent (Red)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatusButton(
                    label = "✓ Present",
                    isSelected = currentStatus == AttendanceStatus.PRESENT,
                    selectedColor = Color(0xFF16A34A),
                    selectedBg = Color(0xFFDCFCE7),
                    modifier = Modifier.weight(1f)
                ) { onStatusChanged(AttendanceStatus.PRESENT) }

                StatusButton(
                    label = "✕ Absent",
                    isSelected = currentStatus == AttendanceStatus.ABSENT,
                    selectedColor = Color(0xFFDC2626),
                    selectedBg = Color(0xFFFEE2E2),
                    modifier = Modifier.weight(1f)
                ) { onStatusChanged(AttendanceStatus.ABSENT) }
            }
        }
    }
}

@Composable
fun StatusButton(
    label: String,
    isSelected: Boolean,
    selectedColor: Color,
    selectedBg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) selectedBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = if (isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, selectedColor) else null
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) selectedColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
fun MetricBadge(label: String, count: Int = 0, countString: String = "", color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = if (countString.isNotBlank()) countString else count.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
    }
}
