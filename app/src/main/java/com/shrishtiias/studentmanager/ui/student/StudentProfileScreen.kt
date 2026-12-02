package com.shrishtiias.studentmanager.ui.student

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll


import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentProfileScreen(
    studentId: String,
    onNavigateBack: () -> Unit,
    viewModel: StudentProfileViewModel = hiltViewModel()
) {
    val student by viewModel.student.collectAsState()
    val feePayments by viewModel.feePayments.collectAsState()
    var showConfirmPaidDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var paymentToDelete by remember { mutableStateOf<com.shrishtiias.studentmanager.domain.model.FeePayment?>(null) }
    var monthToDelete by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    if (showConfirmPaidDialog && student != null) {
        var customAmount by remember { mutableStateOf("") }
        val effectivePaid = viewModel.getEffectiveAmountPaid(student!!)
        val remainingDue = (student!!.monthlyFeeAmount - effectivePaid).coerceAtLeast(0.0)
        
        AlertDialog(
            onDismissRequest = { showConfirmPaidDialog = false },
            title = { Text("Add Payment for ${student!!.name}") },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text("Monthly Fee: ₹${student!!.monthlyFeeAmount}")
                    if (remainingDue > 0) {
                        Text("Remaining Due: ₹$remainingDue", color = androidx.compose.ui.graphics.Color(0xFFFF9800), fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Button(
                        onClick = { 
                            showConfirmPaidDialog = false
                            viewModel.addPayment(remainingDue.takeIf { it > 0 } ?: student!!.monthlyFeeAmount) 
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Pay Full Amount (₹${remainingDue.takeIf { it > 0 } ?: student!!.monthlyFeeAmount})")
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
                            showConfirmPaidDialog = false
                            viewModel.addPayment(amount)
                        }
                    }
                }) {
                    Text("Save Custom Amount")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmPaidDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (paymentToDelete != null) {
        AlertDialog(
            onDismissRequest = { paymentToDelete = null },
            title = { Text("Mark as Unpaid") },
            text = { Text("Are you sure you want to reverse this payment of ₹${paymentToDelete!!.amountPaid}? This will modify the student's dues.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteSpecificPayment(paymentToDelete!!.id, paymentToDelete!!.amountPaid)
                    paymentToDelete = null
                }) {
                    Text("Yes, Reverse Payment")
                }
            },
            dismissButton = {
                TextButton(onClick = { paymentToDelete = null }) { Text("Cancel") }
            }
        )
    }

    if (monthToDelete != null) {
        val monthNames = arrayOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
        val monthName = if (monthToDelete!!.first in 1..12) monthNames[monthToDelete!!.first - 1] else monthToDelete!!.first.toString()
        AlertDialog(
            onDismissRequest = { monthToDelete = null },
            title = { Text("Delete Logs for $monthName ${monthToDelete!!.second}") },
            text = { Text("Are you sure you want to delete all historical logs for this month? This will only clear space and will NOT modify the student's current dues.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteMonthHistoryLogs(monthToDelete!!.first, monthToDelete!!.second)
                    monthToDelete = null
                }) {
                    Text("Yes, Delete Logs")
                }
            },
            dismissButton = {
                TextButton(onClick = { monthToDelete = null }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                modifier = Modifier.shadow(elevation = 4.dp),
                title = { Text("Student Profile", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Text("←", style = MaterialTheme.typography.titleLarge)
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
        if (student == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(24.dp).fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(student!!.name, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        IconButton(onClick = { showEditDialog = true }) {
                            Text("✏️", style = MaterialTheme.typography.titleLarge)
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    ProfileItem("Description / Details", student!!.details.ifBlank { "N/A" })
                    ProfileItem("Monthly Fee", "₹${student!!.monthlyFeeAmount}")
                    
                    val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                    ProfileItem("Entry Date", sdf.format(Date(student!!.entryDate)))
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Current Month Fee Status", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    val effectivePaid = viewModel.getEffectiveAmountPaid(student!!)
                    val dueAmount = student!!.monthlyFeeAmount - effectivePaid
                    
                    val isPaid = Math.abs(dueAmount) < 0.01
                    val isExtra = dueAmount <= -0.01
                    val isDue = dueAmount >= 0.01

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = when {
                            isExtra -> MaterialTheme.colorScheme.tertiaryContainer
                            isPaid -> MaterialTheme.colorScheme.secondaryContainer
                            else -> MaterialTheme.colorScheme.errorContainer
                        },
                        modifier = Modifier.defaultMinSize(minWidth = 120.dp, minHeight = 40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = when {
                                    isExtra -> "EXTRA: ₹${(-dueAmount).toInt()}"
                                    isPaid -> "PAID"
                                    else -> "DUE: ₹${dueAmount.toInt()}"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                color = when {
                                    isExtra -> MaterialTheme.colorScheme.onTertiaryContainer
                                    isPaid -> MaterialTheme.colorScheme.onSecondaryContainer
                                    else -> MaterialTheme.colorScheme.onErrorContainer
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = { showConfirmPaidDialog = true }, // We'll reuse this state variable for the payment dialog
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text("Add Payment", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (feePayments.isNotEmpty()) {
                Text("Payment History", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(8.dp))
                
                val monthNames = arrayOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
                val groupedPayments = feePayments
                    .sortedByDescending { it.paymentDate }
                    .groupBy { Pair(it.forMonth, it.forYear) }
                    .toList()
                    .sortedWith(compareByDescending<Pair<Pair<Int, Int>, List<com.shrishtiias.studentmanager.domain.model.FeePayment>>> { it.first.second }.thenByDescending { it.first.first })

                groupedPayments.forEach { (monthYear, payments) ->
                    val (month, year) = monthYear
                    val monthName = if (month in 1..12) monthNames[month - 1] else month.toString()
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    val currentCalendar = Calendar.getInstance()
                    val groupCalendar = Calendar.getInstance().apply {
                        set(Calendar.YEAR, year)
                        set(Calendar.MONTH, month - 1)
                        set(Calendar.DAY_OF_MONTH, 1)
                    }
                    val monthsElapsed = (currentCalendar.get(Calendar.YEAR) - groupCalendar.get(Calendar.YEAR)) * 12 + 
                        (currentCalendar.get(Calendar.MONTH) - groupCalendar.get(Calendar.MONTH))
                    val isGroupOld = monthsElapsed > 3

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("$monthName $year", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        
                        if (isGroupOld) {
                            TextButton(onClick = { monthToDelete = monthYear }) {
                                Text("Delete History", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    payments.forEach { payment ->
                        val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
                        val paymentDateString = sdf.format(Date(payment.paymentDate))
                        Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(paymentDateString, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("₹${payment.amountPaid}", color = androidx.compose.ui.graphics.Color(0xFF4CAF50), fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    
                                    val calendar = Calendar.getInstance()
                                    calendar.add(Calendar.MONTH, -3)
                                    val isDeletable = payment.paymentDate > calendar.timeInMillis
                                    
                                    if (isDeletable) {
                                        var expanded by remember { mutableStateOf(false) }
                                        Box {
                                            IconButton(onClick = { expanded = true }) {
                                                Text("⋮", style = MaterialTheme.typography.titleLarge)
                                            }
                                            DropdownMenu(
                                                expanded = expanded,
                                                onDismissRequest = { expanded = false }
                                            ) {
                                                DropdownMenuItem(
                                                    text = { Text("Mark as Unpaid") },
                                                    onClick = {
                                                        expanded = false
                                                        paymentToDelete = payment
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    
    if (showEditDialog && student != null) {
        EditStudentDialog(
            student = student!!,
            onDismiss = { showEditDialog = false },
            onSave = { name, details, joiningDate, fee ->
                viewModel.updateStudentDetails(name, details, joiningDate, fee)
                showEditDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditStudentDialog(
    student: com.shrishtiias.studentmanager.domain.model.Student,
    onDismiss: () -> Unit,
    onSave: (String, String, Long, Double) -> Unit
) {
    var name by remember { mutableStateOf(student.name) }
    var details by remember { mutableStateOf(student.details) }
    var fee by remember { mutableStateOf(student.monthlyFeeAmount.toString()) }
    
    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = student.entryDate)
    var joiningDateMillis by remember { mutableStateOf(student.entryDate) }
    var joiningDateFormatted by remember { mutableStateOf(java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault()).format(java.util.Date(joiningDateMillis))) }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        joiningDateMillis = millis
                        joiningDateFormatted = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault()).format(java.util.Date(millis))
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
        title = { Text("Edit Student Details") },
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
                
                OutlinedTextField(
                    value = fee,
                    onValueChange = { fee = it },
                    label = { Text("Monthly Fee (₹) *") },
                    modifier = Modifier.fillMaxWidth()
                )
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
                    onSave(name, details, joiningDateMillis, fee.toDoubleOrNull() ?: 0.0)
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
fun ProfileItem(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

