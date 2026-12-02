package com.shrishtiias.studentmanager.ui.section

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shrishtiias.studentmanager.domain.model.Section
import com.shrishtiias.studentmanager.domain.repository.StudentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlinx.coroutines.flow.firstOrNull

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.shrishtiias.studentmanager.domain.repository.AuthRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class SectionViewModel @Inject constructor(
    private val repository: StudentRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    val currentUser = authRepository.currentUser
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    fun addSection(
        name: String,
        details: String,
        startTime: String,
        endTime: String,
        startDate: String,
        endDate: String,
        assignedFacultyEmail: String = "",
        assignedFacultyName: String = ""
    ) {
        viewModelScope.launch {
            val user = currentUser.value ?: authRepository.currentUser.firstOrNull()
            val fallbackEmail = user?.email.orEmpty().ifBlank { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.email.orEmpty() }
            val fallbackName = user?.name?.ifBlank { "Faculty Admin" } ?: "Faculty Admin"
            val finalEmail = assignedFacultyEmail.trim().ifBlank { fallbackEmail }
            val finalName = assignedFacultyName.trim().ifBlank { fallbackName }
            val creatorUid = user?.uid.orEmpty().ifBlank { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid.orEmpty() }

            repository.addSection(
                Section(
                    name = name,
                    details = details,
                    startTime = startTime,
                    endTime = endTime,
                    startDate = startDate,
                    endDate = endDate,
                    assignedFacultyEmail = finalEmail,
                    assignedFacultyName = finalName,
                    createdByAdminId = creatorUid
                )
            )
        }
    }

    fun updateSection(
        sectionId: String,
        name: String,
        details: String,
        startTime: String,
        endTime: String,
        startDate: String,
        endDate: String,
        createdAt: Long,
        assignedFacultyEmail: String = "",
        assignedFacultyName: String = ""
    ) {
        viewModelScope.launch {
            val user = currentUser.value ?: authRepository.currentUser.firstOrNull()
            val fallbackEmail = user?.email.orEmpty().ifBlank { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.email.orEmpty() }
            val fallbackName = user?.name?.ifBlank { "Faculty Admin" } ?: "Faculty Admin"
            val finalEmail = assignedFacultyEmail.trim().ifBlank { fallbackEmail }
            val finalName = assignedFacultyName.trim().ifBlank { fallbackName }
            val creatorUid = user?.uid.orEmpty().ifBlank { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid.orEmpty() }

            repository.updateSection(
                Section(
                    id = sectionId,
                    name = name,
                    details = details,
                    startTime = startTime,
                    endTime = endTime,
                    startDate = startDate,
                    endDate = endDate,
                    createdAt = createdAt,
                    assignedFacultyEmail = finalEmail,
                    assignedFacultyName = finalName,
                    createdByAdminId = creatorUid
                )
            )
        }
    }

    suspend fun getSectionOnce(sectionId: String): Section? {
        return repository.getSection(sectionId).firstOrNull()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SectionScreen(
    sectionId: String? = null,
    onNavigateBack: () -> Unit,
    viewModel: SectionViewModel = hiltViewModel()
) {
    var newSectionName by remember { mutableStateOf("") }
    var newSectionDetails by remember { mutableStateOf("") }
    var newSectionStartTime by remember { mutableStateOf("") }
    var newSectionEndTime by remember { mutableStateOf("") }
    var newSectionStartDate by remember { mutableStateOf("") }
    var newSectionEndDate by remember { mutableStateOf("") }
    var assignedTeacherName by remember { mutableStateOf("") }
    var assignedTeacherEmail by remember { mutableStateOf("") }
    var existingCreatedAt by remember { mutableStateOf<Long?>(null) }
    var showConfirmDialog by remember { mutableStateOf(false) }

    LaunchedEffect(sectionId) {
        if (sectionId != null) {
            val section = viewModel.getSectionOnce(sectionId)
            if (section != null) {
                newSectionName = section.name
                newSectionDetails = section.details
                newSectionStartTime = section.startTime
                newSectionEndTime = section.endTime
                newSectionStartDate = section.startDate
                newSectionEndDate = section.endDate
                assignedTeacherName = section.assignedFacultyName
                assignedTeacherEmail = section.assignedFacultyEmail
                existingCreatedAt = section.createdAt
            }
        }
    }

    val isEditing = sectionId != null

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text("Confirm Information") },
            text = { Text("Are you sure this batch information is correct?") },
            confirmButton = {
                TextButton(onClick = {
                    showConfirmDialog = false
                    if (isEditing) {
                        viewModel.updateSection(
                            sectionId = sectionId!!,
                            name = newSectionName,
                            details = newSectionDetails,
                            startTime = newSectionStartTime,
                            endTime = newSectionEndTime,
                            startDate = newSectionStartDate,
                            endDate = newSectionEndDate,
                            createdAt = existingCreatedAt ?: System.currentTimeMillis(),
                            assignedFacultyEmail = assignedTeacherEmail,
                            assignedFacultyName = assignedTeacherName
                        )
                    } else {
                        viewModel.addSection(
                            name = newSectionName,
                            details = newSectionDetails,
                            startTime = newSectionStartTime,
                            endTime = newSectionEndTime,
                            startDate = newSectionStartDate,
                            endDate = newSectionEndDate,
                            assignedFacultyEmail = assignedTeacherEmail,
                            assignedFacultyName = assignedTeacherName
                        )
                    }
                    onNavigateBack()
                }) {
                    Text("Yes, Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                modifier = Modifier.shadow(elevation = 4.dp),
                title = { Text(if (isEditing) "Edit Batch" else "Add Batch") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Text("←", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text("Batch Details", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))
            
            OutlinedTextField(
                value = newSectionName,
                onValueChange = { newSectionName = it },
                label = { Text("Batch Name *") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Assigned Teacher Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("👨‍🏫", fontSize = 16.sp)
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Assign Faculty / Teacher", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Text("This teacher manages this batch on their dashboard", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = assignedTeacherName,
                        onValueChange = { assignedTeacherName = it },
                        label = { Text("Teacher Name (e.g. Prof. Sharma)") },
                        placeholder = { Text("Leave blank to assign to yourself") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = assignedTeacherEmail,
                        onValueChange = { assignedTeacherEmail = it },
                        label = { Text("Teacher Login Email (e.g. sharma@college.edu)") },
                        placeholder = { Text("Teacher will log in with this email") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            
            var timePickerTarget by remember { mutableStateOf("") } // "start" or "end"
            var showTimePicker by remember { mutableStateOf(false) }
            
            var datePickerTarget by remember { mutableStateOf("") } // "start" or "end"
            var showDatePicker by remember { mutableStateOf(false) }
            
            val datePickerState = rememberDatePickerState()
            val timePickerState = rememberTimePickerState()

            if (showDatePicker) {
                DatePickerDialog(
                    onDismissRequest = { showDatePicker = false },
                    confirmButton = {
                        TextButton(onClick = {
                            datePickerState.selectedDateMillis?.let { millis ->
                                val formatter = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault())
                                val formatted = formatter.format(java.util.Date(millis))
                                if (datePickerTarget == "start") newSectionStartDate = formatted else newSectionEndDate = formatted
                            }
                            showDatePicker = false
                        }) { Text("OK") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
                    }
                ) {
                    DatePicker(state = datePickerState)
                }
            }

            if (showTimePicker) {
                AlertDialog(
                    onDismissRequest = { showTimePicker = false },
                    title = { Text(if (timePickerTarget == "start") "Select Start Time" else "Select End Time") },
                    text = {
                        TimePicker(state = timePickerState)
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            val isPm = timePickerState.hour >= 12
                            val hour12 = if (timePickerState.hour % 12 == 0) 12 else timePickerState.hour % 12
                            val amPm = if (isPm) "PM" else "AM"
                            val formatted = String.format("%02d:%02d %s", hour12, timePickerState.minute, amPm)
                            if (timePickerTarget == "start") newSectionStartTime = formatted else newSectionEndTime = formatted
                            showTimePicker = false
                        }) { Text("OK") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
                    }
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = newSectionStartTime,
                    onValueChange = { },
                    readOnly = true,
                    label = { Text("Start Time *") },
                    modifier = Modifier.weight(1f),
                    trailingIcon = {
                        IconButton(onClick = { timePickerTarget = "start"; showTimePicker = true }) { Text("🕒") }
                    }
                )
                OutlinedTextField(
                    value = newSectionEndTime,
                    onValueChange = { },
                    readOnly = true,
                    label = { Text("End Time *") },
                    modifier = Modifier.weight(1f),
                    trailingIcon = {
                        IconButton(onClick = { timePickerTarget = "end"; showTimePicker = true }) { Text("🕒") }
                    }
                )
            }
            Spacer(modifier = Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = newSectionStartDate,
                    onValueChange = { },
                    readOnly = true,
                    label = { Text("Start Date") },
                    modifier = Modifier.weight(1f),
                    trailingIcon = {
                        IconButton(onClick = { datePickerTarget = "start"; showDatePicker = true }) { Text("📅") }
                    }
                )
                OutlinedTextField(
                    value = newSectionEndDate,
                    onValueChange = { },
                    readOnly = true,
                    label = { Text("End Date") },
                    modifier = Modifier.weight(1f),
                    trailingIcon = {
                        IconButton(onClick = { datePickerTarget = "end"; showDatePicker = true }) { Text("📅") }
                    }
                )
            }
            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = newSectionDetails,
                onValueChange = { newSectionDetails = it },
                label = { Text("Details / Notes (Optional)") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
            
            Spacer(modifier = Modifier.height(32.dp))
            
            Button(
                onClick = {
                    if (newSectionName.isNotBlank() && newSectionStartTime.isNotBlank() && newSectionEndTime.isNotBlank()) {
                        showConfirmDialog = true
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Save Batch")
            }
        }
    }
}
