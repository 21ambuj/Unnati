package com.shrishtiias.studentmanager.ui.questions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import com.shrishtiias.studentmanager.domain.model.GeneratedQuestion
import com.shrishtiias.studentmanager.domain.model.QuestionSet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestionGeneratorScreen(
    sectionId: String,
    onNavigateBack: () -> Unit,
    viewModel: QuestionGeneratorViewModel = hiltViewModel()
) {
    val generatedQuestions by viewModel.generatedQuestions.collectAsState()
    val savedSets by viewModel.existingQuestionSets.collectAsState()
    val actionState by viewModel.actionState.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val context = androidx.compose.ui.platform.LocalContext.current

    var subject by remember { mutableStateOf("Mathematics") }
    var topic by remember { mutableStateOf("") }
    var difficulty by remember { mutableStateOf("medium") }
    var questionType by remember { mutableStateOf("MCQ") }
    var count by remember { mutableStateOf("5") }
    var setTitle by remember { mutableStateOf("") }
    var includeAnswerKeyInPdf by remember { mutableStateOf(true) }

    var selectedTab by remember { mutableStateOf(0) } // 0: Generator, 1: Saved Question Sets

    LaunchedEffect(actionState) {
        when (actionState) {
            is QuestionActionState.Success -> {
                snackbarHostState.showSnackbar((actionState as QuestionActionState.Success).message)
                viewModel.resetActionState()
            }
            is QuestionActionState.Error -> {
                snackbarHostState.showSnackbar((actionState as QuestionActionState.Error).message)
                viewModel.resetActionState()
            }
            else -> {}
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("AI Question Generator", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Text("←", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTab, containerColor = MaterialTheme.colorScheme.surface) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Create Questions", fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Saved Sets (${savedSets.size})", fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal) }
                )
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Generator Form Card
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Quiz & Question Parameters",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(12.dp))

                                OutlinedTextField(
                                    value = subject,
                                    onValueChange = { subject = it },
                                    label = { Text("Subject") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                OutlinedTextField(
                                    value = topic,
                                    onValueChange = { topic = it },
                                    label = { Text("Chapter / Topic") },
                                    placeholder = { Text("e.g. Linear Equations, Thermodynamics") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                // Difficulty Selector
                                Text("Difficulty", style = MaterialTheme.typography.labelMedium)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("easy", "medium", "hard").forEach { d ->
                                        FilterChip(
                                            selected = difficulty == d,
                                            onClick = { difficulty = d },
                                            label = { Text(d.replaceFirstChar { it.uppercase() }) }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                // Question Type Selector
                                Text("Question Type", style = MaterialTheme.typography.labelMedium)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = questionType == "MCQ",
                                        onClick = { questionType = "MCQ" },
                                        label = { Text("Multiple Choice (MCQ)") }
                                    )
                                    FilterChip(
                                        selected = questionType == "SHORT_ANSWER",
                                        onClick = { questionType = "SHORT_ANSWER" },
                                        label = { Text("Short Answer") }
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                OutlinedTextField(
                                    value = count,
                                    onValueChange = { count = it },
                                    label = { Text("Number of Questions (1-15)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                Button(
                                    onClick = {
                                        val c = count.toIntOrNull() ?: 5
                                        viewModel.generateQuestions(subject, topic, difficulty, c, questionType)
                                    },
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    if (actionState is QuestionActionState.Loading) {
                                        CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    } else {
                                        Text("⚡ Generate Questions with AI", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // Preview and Edit Section
                    if (generatedQuestions.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Preview & Teacher Review (${generatedQuestions.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Editable",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        itemsIndexed(generatedQuestions, key = { _, q -> q.id }) { index, question ->
                            EditableQuestionCard(
                                index = index + 1,
                                question = question,
                                onTextChange = { viewModel.updateQuestionText(question.id, it) },
                                onOptionChange = { optIdx, text -> viewModel.updateOption(question.id, optIdx, text) },
                                onSelectCorrectOption = { viewModel.setCorrectOption(question.id, it) },
                                onRemove = { viewModel.removeQuestion(question.id) }
                            )
                        }

                        // Save Question Set Card
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Save to Batch", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = setTitle,
                                        onValueChange = { setTitle = it },
                                        label = { Text("Question Set Title") },
                                        placeholder = { Text("e.g. $subject $topic Practice Quiz") },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = {
                                            viewModel.saveQuestionSet(setTitle, subject, topic, difficulty)
                                            setTitle = ""
                                        },
                                        modifier = Modifier.fillMaxWidth().height(48.dp),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text("✓ Save Question Set", fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Include Answer Key in PDF",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Switch(
                                            checked = includeAnswerKeyInPdf,
                                            onCheckedChange = { includeAnswerKeyInPdf = it }
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        val exportSet = QuestionSet(
                                            title = setTitle.ifBlank { "$subject - $topic Assessment" },
                                            subject = subject,
                                            topic = topic,
                                            difficulty = difficulty,
                                            questions = generatedQuestions
                                        )
                                        FilledTonalButton(
                                            onClick = {
                                                QuestionPaperPdfGenerator.downloadPdf(
                                                    context = context,
                                                    questionSet = exportSet,
                                                    includeAnswerKey = includeAnswerKeyInPdf
                                                )
                                            },
                                            modifier = Modifier.weight(1f).height(48.dp),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text("⬇ Download PDF", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                QuestionPaperPdfGenerator.sharePdf(
                                                    context = context,
                                                    questionSet = exportSet,
                                                    includeAnswerKey = includeAnswerKeyInPdf
                                                )
                                            },
                                            modifier = Modifier.weight(1f).height(48.dp),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text("📤 Share PDF", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Saved Sets List
                if (savedSets.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No saved question sets yet.", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f))
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(savedSets, key = { it.id }) { set ->
                            SavedQuestionSetCard(
                                set = set,
                                onDelete = { viewModel.deleteQuestionSet(set.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EditableQuestionCard(
    index: Int,
    question: GeneratedQuestion,
    onTextChange: (String) -> Unit,
    onOptionChange: (Int, String) -> Unit,
    onSelectCorrectOption: (Int) -> Unit,
    onRemove: () -> Unit
) {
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
                Text(
                    text = "Q$index (${question.questionType})",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleSmall
                )
                IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
                    Text("✕", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            OutlinedTextField(
                value = question.questionText,
                onValueChange = onTextChange,
                label = { Text("Question Text") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 4
            )

            if (question.questionType == "MCQ") {
                Spacer(modifier = Modifier.height(10.dp))
                Text("Options (Tap radio to mark correct answer):", style = MaterialTheme.typography.labelSmall)
                Spacer(modifier = Modifier.height(4.dp))

                question.options.forEachIndexed { optIdx, optText ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = question.correctAnswerIndex == optIdx,
                            onClick = { onSelectCorrectOption(optIdx) }
                        )
                        OutlinedTextField(
                            value = optText,
                            onValueChange = { onOptionChange(optIdx, it) },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                }
            }

            if (question.explanation.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Explanation: ${question.explanation}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
fun SavedQuestionSetCard(
    set: QuestionSet,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(set.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${set.subject} • ${set.topic} • ${set.questions.size} Questions", style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val cardContext = androidx.compose.ui.platform.LocalContext.current
                    IconButton(onClick = { QuestionPaperPdfGenerator.downloadPdf(cardContext, set) }) {
                        Text("⬇", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { QuestionPaperPdfGenerator.sharePdf(cardContext, set) }) {
                        Text("📤", fontSize = 16.sp)
                    }
                    IconButton(onClick = onDelete) {
                        Text("🗑", fontSize = 16.sp)
                    }
                }
            }
        }
    }
}
