package com.shrishtiias.studentmanager.ui.assessment

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.shrishtiias.studentmanager.domain.model.Assessment
import com.shrishtiias.studentmanager.domain.model.AssessmentTopic
import com.shrishtiias.studentmanager.domain.model.Student

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarksEntryScreen(
    assessmentId: String,
    sectionId: String,
    onNavigateBack: () -> Unit,
    viewModel: AssessmentViewModel = hiltViewModel()
) {
    val assessment by viewModel.currentAssessment.collectAsState()
    val students by viewModel.students.collectAsState()
    val marksInputs by viewModel.marksInputMap.collectAsState()
    val actionState by viewModel.actionState.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(actionState) {
        when (actionState) {
            is AssessmentActionState.Success -> {
                snackbarHostState.showSnackbar((actionState as AssessmentActionState.Success).message)
                viewModel.resetActionState()
            }
            is AssessmentActionState.Error -> {
                snackbarHostState.showSnackbar((actionState as AssessmentActionState.Error).message)
                viewModel.resetActionState()
            }
            else -> {}
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(assessment?.title ?: "Enter Marks", fontWeight = FontWeight.Bold)
                        if (assessment != null) {
                            Text(
                                text = "${assessment?.subject} • Max: ${assessment?.maxMarks?.toInt()} Marks",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Text("←", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            if (assessment != null && students.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { assessment?.let { viewModel.saveMarks(it) } },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    if (actionState is AssessmentActionState.Loading) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("✓ ", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("Save Marks", fontWeight = FontWeight.Bold)
                        }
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
            val currentAssessment = assessment
            if (currentAssessment == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (students.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No students enrolled in this batch.", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f))
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(students, key = { it.id }) { student ->
                        val studentInputs = marksInputs[student.id] ?: emptyMap()

                        StudentMarksRowCard(
                            student = student,
                            topics = currentAssessment.topics,
                            topicInputs = studentInputs,
                            onMarkChanged = { topicId, value ->
                                viewModel.updateTopicMarkInput(student.id, topicId, value)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StudentMarksRowCard(
    student: Student,
    topics: List<AssessmentTopic>,
    topicInputs: Map<String, String>,
    onMarkChanged: (topicId: String, value: String) -> Unit
) {
    // Calculate student total from valid inputs
    val runningTotal = topics.sumOf { topic ->
        val raw = topicInputs[topic.topicId]?.trim() ?: "0"
        raw.toDoubleOrNull() ?: 0.0
    }
    val maxPossible = topics.sumOf { it.maxMarks }
    val percentage = if (maxPossible > 0) (runningTotal / maxPossible) * 100 else 0.0

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = student.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (student.details.isNotBlank()) {
                        Text(
                            text = student.details,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }

                // Total marks & % badge
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${runningTotal.toInt()} / ${maxPossible.toInt()}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${percentage.toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (percentage >= 50) Color(0xFF2E7D32) else Color(0xFFC62828)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(8.dp))

            // Topic-wise input rows
            topics.forEach { topic ->
                val currentText = topicInputs[topic.topicId] ?: ""
                val currentDouble = currentText.toDoubleOrNull()
                val isInvalid = currentDouble != null && (currentDouble < 0 || currentDouble > topic.maxMarks)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = topic.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Max: ${topic.maxMarks.toInt()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }

                    OutlinedTextField(
                        value = currentText,
                        onValueChange = { onMarkChanged(topic.topicId, it) },
                        modifier = Modifier.width(90.dp),
                        singleLine = true,
                        placeholder = { Text("0") },
                        isError = isInvalid,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                }
            }
        }
    }
}
