package com.shrishtiias.studentmanager.ui.student

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.shrishtiias.studentmanager.util.CsvParseResult
import com.shrishtiias.studentmanager.util.StudentCsvParser

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentScreen(
    sectionId: String,
    onNavigateBack: () -> Unit,
    onNavigateToStudentDetails: (String) -> Unit,
    onNavigateToAttendance: (String) -> Unit = {},
    onNavigateToAssessments: (String) -> Unit = {},
    onNavigateToRecovery: (String) -> Unit = {},
    viewModel: StudentViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val students by viewModel.students.collectAsState()
    val currentFilter by viewModel.currentFilter.collectAsState()
    var showAddOptionDialog by remember { mutableStateOf(false) }
    var showManualAddDialog by remember { mutableStateOf(false) }
    var showCsvImportDialog by remember { mutableStateOf(false) }
    var csvParseResult by remember { mutableStateOf<CsvParseResult?>(null) }
    var isImporting by remember { mutableStateOf(false) }
    var studentToDelete by remember { mutableStateOf<com.shrishtiias.studentmanager.domain.model.Student?>(null) }

    val csvPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                if (inputStream != null) {
                    val result = StudentCsvParser.parse(inputStream, sectionId)
                    if (result.students.isEmpty()) {
                        Toast.makeText(
                            context,
                            "No valid student records found. Please check your CSV format.",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        csvParseResult = result
                        showCsvImportDialog = false
                    }
                } else {
                    Toast.makeText(context, "Could not open selected file.", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to read CSV: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    if (studentToDelete != null) {
        AlertDialog(
            onDismissRequest = { studentToDelete = null },
            title = { Text("Remove from Batch") },
            text = { Text("Are you sure you want to remove ${studentToDelete?.name} from this batch? Their access to batch discussions, attendance, and tests will be revoked immediately.") },
            confirmButton = {
                TextButton(onClick = {
                    val name = studentToDelete?.name ?: "Student"
                    studentToDelete?.let { viewModel.deleteStudent(it.id) }
                    android.widget.Toast.makeText(context, "$name removed from batch & cloud roster revoked", android.widget.Toast.LENGTH_SHORT).show()
                    studentToDelete = null
                }) {
                    Text("Remove Student", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { studentToDelete = null }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                shadowElevation = 1.dp
            ) {
                TopAppBar(
                    title = { Text("Batch Students", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Text("←", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                        navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddOptionDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("+", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
        }
    ) { padding ->
        Column(modifier = Modifier
            .padding(padding)
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)) {

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { onNavigateToAttendance(sectionId) },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("📅 Attendance", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = { onNavigateToAssessments(sectionId) },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("📝 Tests & Marks", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                }
            }
            
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = currentFilter == StudentViewModel.StudentFilter.ALL,
                    onClick = { viewModel.setFilter(StudentViewModel.StudentFilter.ALL) },
                    label = { Text("All") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
                FilterChip(
                    selected = currentFilter == StudentViewModel.StudentFilter.UNPAID,
                    onClick = { viewModel.setFilter(StudentViewModel.StudentFilter.UNPAID) },
                    label = { Text("Unpaid") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                )
                FilterChip(
                    selected = currentFilter == StudentViewModel.StudentFilter.PAID,
                    onClick = { viewModel.setFilter(StudentViewModel.StudentFilter.PAID) },
                    label = { Text("Paid") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                )
            }
            
            if (students.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No students in this batch.", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f))
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp)) {
                    items(students, key = { it.id }) { student ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable { onNavigateToStudentDetails(student.id) },
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            var expanded by remember { mutableStateOf(false) }
                            var showPaymentDialog by remember { mutableStateOf(false) }
                            
                            val effectivePaid = viewModel.getEffectiveAmountPaid(student)
                            val dueAmount = student.monthlyFeeAmount - effectivePaid
                            
                            val isPaid = Math.abs(dueAmount) < 0.01
                            val isExtra = dueAmount <= -0.01
                            val isDue = dueAmount >= 0.01

                            Row(
                                modifier = Modifier.padding(14.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = student.name.take(1).uppercase(),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column {
                                        Text(
                                            text = student.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (student.email.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "✉ ${student.email}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Fee: ₹${student.monthlyFeeAmount.toInt()}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = when {
                                            isExtra -> MaterialTheme.colorScheme.tertiaryContainer
                                            isPaid -> MaterialTheme.colorScheme.secondaryContainer
                                            else -> MaterialTheme.colorScheme.errorContainer
                                        }
                                    ) {
                                        Text(
                                            text = when {
                                                isExtra -> "EXTRA: ₹${(-dueAmount).toInt()}"
                                                isPaid -> "PAID"
                                                else -> "DUE: ₹${dueAmount.toInt()}"
                                            },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = when {
                                                isExtra -> MaterialTheme.colorScheme.onTertiaryContainer
                                                isPaid -> MaterialTheme.colorScheme.onSecondaryContainer
                                                else -> MaterialTheme.colorScheme.onErrorContainer
                                            }
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Box {
                                        IconButton(onClick = { expanded = true }) {
                                            Text("⋮", style = MaterialTheme.typography.titleLarge)
                                        }
                                        DropdownMenu(
                                            expanded = expanded,
                                            onDismissRequest = { expanded = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Add Payment") },
                                                onClick = {
                                                    expanded = false
                                                    showPaymentDialog = true
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("🚫 Remove from Batch", color = MaterialTheme.colorScheme.error) },
                                                onClick = {
                                                    expanded = false
                                                    studentToDelete = student
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            if (showPaymentDialog) {
                                AddPaymentDialog(
                                    student = student,
                                    effectivePaid = effectivePaid,
                                    onDismiss = { showPaymentDialog = false },
                                    onSave = { amount ->
                                        viewModel.addPayment(student, amount)
                                        showPaymentDialog = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddOptionDialog) {
        AddStudentOptionDialog(
            onDismiss = { showAddOptionDialog = false },
            onSelectCsv = {
                showAddOptionDialog = false
                showCsvImportDialog = true
            },
            onSelectManual = {
                showAddOptionDialog = false
                showManualAddDialog = true
            }
        )
    }

    if (showCsvImportDialog) {
        CsvImportFormatDialog(
            onDismiss = { showCsvImportDialog = false },
            onSelectFile = {
                csvPickerLauncher.launch("*/*")
            },
            onCopySample = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                val clip = ClipData.newPlainText("Sample CSV", StudentCsvParser.SAMPLE_CSV_CONTENT)
                clipboard?.setPrimaryClip(clip)
                Toast.makeText(context, "Sample CSV format copied to clipboard!", Toast.LENGTH_SHORT).show()
            },
            onShareSample = {
                val uri = StudentCsvParser.getSampleCsvUri(context)
                if (uri != null) {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/csv"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, "Student Import Sample CSV Template")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share Sample CSV Template"))
                } else {
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, StudentCsvParser.SAMPLE_CSV_CONTENT)
                        putExtra(Intent.EXTRA_SUBJECT, "Student Import Sample CSV Template")
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Share Sample CSV Template"))
                }
            }
        )
    }

    if (csvParseResult != null) {
        CsvPreviewDialog(
            result = csvParseResult!!,
            isImporting = isImporting,
            onDismiss = { csvParseResult = null },
            onConfirmImport = {
                isImporting = true
                viewModel.importStudents(csvParseResult!!.students) { importResult ->
                    isImporting = false
                    importResult.onSuccess { count ->
                        Toast.makeText(context, "Successfully imported $count student(s)!", Toast.LENGTH_SHORT).show()
                        csvParseResult = null
                    }.onFailure { err ->
                        Toast.makeText(context, "Import failed: ${err.localizedMessage}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        )
    }

    if (showManualAddDialog) {
        AddStudentDialog(
            onDismiss = { showManualAddDialog = false },
            onSave = { name, email, details, joiningDate, fee, isPaid ->
                viewModel.addStudent(name, email, details, joiningDate, fee, isPaid) { result ->
                    result.onSuccess {
                        android.widget.Toast.makeText(context, "Student added & cloud roster updated!", android.widget.Toast.LENGTH_SHORT).show()
                    }.onFailure { err ->
                        android.widget.Toast.makeText(context, "Error saving: ${err.localizedMessage}", android.widget.Toast.LENGTH_LONG).show()
                    }
                }
                showManualAddDialog = false
            }
        )
    }
}

@Composable
fun AddPaymentDialog(
    student: com.shrishtiias.studentmanager.domain.model.Student,
    effectivePaid: Double,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    var customAmount by remember { mutableStateOf("") }
    val remainingDue = (student.monthlyFeeAmount - effectivePaid).coerceAtLeast(0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Payment for ${student.name}") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("Monthly Fee: ₹${student.monthlyFeeAmount}")
                if (remainingDue > 0) {
                    Text("Remaining Due: ₹$remainingDue", color = androidx.compose.ui.graphics.Color(0xFFFF9800), fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(16.dp))
                
                Button(
                    onClick = { onSave(remainingDue.takeIf { it > 0 } ?: student.monthlyFeeAmount) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Pay Full Amount (₹${remainingDue.takeIf { it > 0 } ?: student.monthlyFeeAmount})")
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                Text("OR", modifier = Modifier.align(Alignment.CenterHorizontally), fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(16.dp))
                
                OutlinedTextField(
                    value = customAmount,
                    onValueChange = { customAmount = it },
                    label = { Text("Custom Amount (₹)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                customAmount.toDoubleOrNull()?.let { amount ->
                    if (amount > 0) {
                        onSave(amount)
                    }
                }
            }) {
                Text("Save Custom Amount")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddStudentDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, Long, Double, Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var fee by remember { mutableStateOf("") }
    var isPaid by remember { mutableStateOf(false) }
    var showConfirmDialog by remember { mutableStateOf(false) }
    
    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()
    var joiningDateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var joiningDateFormatted by remember { mutableStateOf(java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault()).format(java.util.Date(joiningDateMillis))) }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text("Confirm Details") },
            text = { Text("Are you sure this information is correct?") },
            confirmButton = {
                TextButton(onClick = {
                    showConfirmDialog = false
                    onSave(name, email, details, joiningDateMillis, fee.toDoubleOrNull() ?: 0.0, isPaid)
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

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        joiningDateMillis = millis
                        val formatter = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault())
                        joiningDateFormatted = formatter.format(java.util.Date(millis))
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add New Student") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Student Name *") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Student Email (for instant auto-login)") },
                    placeholder = { Text("student@example.com") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(8.dp))
                
                OutlinedTextField(
                    value = joiningDateFormatted,
                    onValueChange = { },
                    readOnly = true,
                    label = { Text("Joining Date") },
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker = true }) {
                            Text("📅")
                        }
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = fee,
                        onValueChange = { fee = it },
                        label = { Text("Monthly Fee (₹) *") },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Paid?")
                        Checkbox(
                            checked = isPaid,
                            onCheckedChange = { isPaid = it }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text("Description (Optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isNotBlank() && fee.isNotBlank()) {
                    showConfirmDialog = true
                }
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun AddStudentOptionDialog(
    onDismiss: () -> Unit,
    onSelectCsv: () -> Unit,
    onSelectManual: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Add Students",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Choose how you want to add students to this batch:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Option 1: CSV Upload
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectCsv() },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("📄", fontSize = 20.sp)
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Upload CSV File",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "FAST",
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Bulk import multiple students from an Excel / CSV spreadsheet",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Option 2: Manual Entry
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectManual() },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("✏️", fontSize = 20.sp)
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Manual Entry",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Add a single student by entering details one-by-one",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun CsvImportFormatDialog(
    onDismiss: () -> Unit,
    onSelectFile: () -> Unit,
    onCopySample: () -> Unit,
    onShareSample: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("📄 Import Students via CSV", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Upload a CSV file containing your student list. Only .csv files formatted as per the structure below are supported:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Required Columns Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "REQUIRED COLUMNS (COMMA-SEPARATED):",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.background,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Name, Phone, MonthlyFee, Details, Address",
                                modifier = Modifier.padding(8.dp),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "EXAMPLE ROW:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.background,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Aarav Sharma, 9876543210, 1500, Roll: 101, New Delhi",
                                modifier = Modifier.padding(8.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                            )
                        }
                    }
                }

                Text(
                    text = "• Name is required. Phone, Fee, Details, and Address are optional.\n• If a header row is present, it will be skipped automatically.\n• Empty rows are safely ignored.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Quick helpers: Copy & Share Template
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onCopySample,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("📋 Copy Format", style = MaterialTheme.typography.labelMedium)
                    }

                    OutlinedButton(
                        onClick = onShareSample,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("📤 Template", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSelectFile,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("📁 Choose CSV File", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun CsvPreviewDialog(
    result: CsvParseResult,
    isImporting: Boolean,
    onDismiss: () -> Unit,
    onConfirmImport: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isImporting) onDismiss() },
        title = {
            Text(
                text = "Confirm CSV Import",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "✓ Found ${result.students.size} student(s) ready to import.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        if (result.skippedRows > 0) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "⚠️ ${result.skippedRows} empty or invalid row(s) skipped.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                }

                Text(
                    text = "Preview of students to be added:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )

                // Scrollable preview list
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(result.students) { student ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = student.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val subtitle = buildString {
                                        if (student.phone.isNotBlank()) append("📞 ${student.phone}")
                                        if (student.details.isNotBlank()) {
                                            if (isNotEmpty()) append(" • ")
                                            append(student.details)
                                        }
                                    }
                                    if (subtitle.isNotBlank()) {
                                        Text(
                                            text = subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (student.monthlyFeeAmount > 0) {
                                    Text(
                                        text = "₹${student.monthlyFeeAmount.toInt()}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                if (isImporting) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Importing students into batch...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmImport,
                enabled = !isImporting && result.students.isNotEmpty(),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = if (isImporting) "Importing..." else "Import All (${result.students.size})",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            if (!isImporting) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}

