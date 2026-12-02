package com.shrishtiias.studentmanager.ui.discussion

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.shrishtiias.studentmanager.domain.engine.AiDoubtEngine
import com.shrishtiias.studentmanager.domain.model.BatchDiscussionMessage
import com.shrishtiias.studentmanager.domain.model.Section
import com.shrishtiias.studentmanager.theme.appSemanticColors
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BatchDiscussionScreen(
    viewModel: BatchDiscussionViewModel = hiltViewModel(),
    onBack: () -> Unit = {},
    onBatchRoomStateChanged: (Boolean) -> Unit = {},
    onNavigateToSection: (String) -> Unit = {}
) {
    val sections by viewModel.sections.collectAsState()
    val selectedSection by viewModel.selectedSection.collectAsState()
    val isInsideBatchRoom by viewModel.isInsideBatchRoom.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val isLoadingMessages by viewModel.isLoadingMessages.collectAsState()
    val isResolvingAi by viewModel.isResolvingAi.collectAsState()
    val aiStatusMessage by viewModel.aiStatusMessage.collectAsState()
    val replyingTo by viewModel.replyingToMessage.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val isBatchAiEnabled by viewModel.isBatchAiEnabled.collectAsState()
    val isStudentChatEnabled by viewModel.isStudentChatEnabled.collectAsState()

    LaunchedEffect(isInsideBatchRoom) {
        onBatchRoomStateChanged(isInsideBatchRoom)
    }

    if (!isInsideBatchRoom) {
        // ============================================================
        // LEVEL 1: BATCH LIST VIEW (Main Header + Footer Remain Visible)
        // ============================================================
        BackHandler { onBack() }

        var batchSearchQuery by remember { mutableStateOf("") }
        val filteredSections = remember(sections, batchSearchQuery) {
            if (batchSearchQuery.isBlank()) sections
            else sections.filter {
                it.name.contains(batchSearchQuery, ignoreCase = true) ||
                    it.assignedFacultyName.contains(batchSearchQuery, ignoreCase = true)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AskD • Doubt Rooms",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Select a batch to ask doubts with AI & Faculty",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "${sections.size} Batch${if (sections.size == 1) "" else "es"}",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                if (sections.size > 3) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = batchSearchQuery,
                        onValueChange = { batchSearchQuery = it },
                        placeholder = { Text("Search batch or teacher...", fontSize = 13.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (sections.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("🏫", fontSize = 44.sp)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "No Batches Available",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (currentUser?.role == "Student")
                                    "Once your teacher allocates you to a batch, its doubt room will appear here automatically."
                                else
                                    "Create or assign a batch on Home to open its AskD doubt channel.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredSections, key = { it.id }) { sec ->
                        AskDBatchCard(
                            section = sec,
                            onClick = { viewModel.enterBatchRoom(sec) }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(12.dp)) }
                }
            }
        }
        return
    }

    // =========================================================================
    // LEVEL 2: FULL-SCREEN WHATSAPP-STYLE DOUBT CHAT (Header & Footer Hidden)
    // =========================================================================
    BackHandler { viewModel.exitBatchRoom() }

    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current

    var inputContent by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var showBatchDropdown by remember { mutableStateOf(false) }

    // Speech-to-Text Launcher for Input Box (Student & Teacher)
    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotBlank()) {
                inputContent = if (inputContent.isBlank()) spoken else "${inputContent.trimEnd()} $spoken"
            }
        }
    }

    // Faculty Answer Dialog State
    var messageToReply by remember { mutableStateOf<BatchDiscussionMessage?>(null) }
    var facultyReplyText by remember { mutableStateOf("") }
    var isSubmittingReply by remember { mutableStateOf(false) }

    // Edit Message Dialog State (for Student own messages & Faculty own messages)
    var messageToEdit by remember { mutableStateOf<BatchDiscussionMessage?>(null) }
    var editMessageText by remember { mutableStateOf("") }
    var isSubmittingEdit by remember { mutableStateOf(false) }

    val shortTimeFormat = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }

    val isFaculty = currentUser?.role == "Faculty"
    val myUid = currentUser?.uid.orEmpty()
    val sem = appSemanticColors()

    val doubtsList = remember(messages, selectedSection?.id) {
        val activeSecId = selectedSection?.id
        messages.filter { it.checkIsDoubt && (activeSecId == null || it.sectionId == activeSecId) }
    }

    // Edit Message Dialog
    if (messageToEdit != null) {
        AlertDialog(
            onDismissRequest = {
                messageToEdit = null
                editMessageText = ""
            },
            title = {
                Text(
                    text = "✏️ Edit Message",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                OutlinedTextField(
                    value = editMessageText,
                    onValueChange = { editMessageText = it },
                    placeholder = { Text("Update your doubt...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 100.dp, max = 200.dp),
                    shape = RoundedCornerShape(12.dp),
                    maxLines = 6
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editMessageText.isNotBlank()) {
                            isSubmittingEdit = true
                            viewModel.editMessage(messageToEdit!!, editMessageText) { success ->
                                isSubmittingEdit = false
                                if (success) {
                                    messageToEdit = null
                                    editMessageText = ""
                                    Toast.makeText(context, "Message updated", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    },
                    enabled = !isSubmittingEdit && editMessageText.isNotBlank()
                ) {
                    if (isSubmittingEdit) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    messageToEdit = null
                    editMessageText = ""
                }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Faculty Answer Dialog
    if (messageToReply != null) {
        AlertDialog(
            onDismissRequest = {
                messageToReply = null
                facultyReplyText = ""
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("👨‍🏫", fontSize = 20.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Faculty Verified Answer",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Doubt by ${messageToReply?.senderName}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = messageToReply?.content.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = facultyReplyText,
                        onValueChange = { facultyReplyText = it },
                        placeholder = { Text("Write a clear explanation (use ```lang for code)...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 220.dp),
                        shape = RoundedCornerShape(12.dp),
                        maxLines = 8
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (facultyReplyText.isNotBlank()) {
                            isSubmittingReply = true
                            viewModel.replyToDoubt(messageToReply!!, facultyReplyText) { success ->
                                isSubmittingReply = false
                                if (success) {
                                    messageToReply = null
                                    facultyReplyText = ""
                                }
                            }
                        }
                    },
                    enabled = !isSubmittingReply && facultyReplyText.isNotBlank()
                ) {
                    if (isSubmittingReply) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Post Answer", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    messageToReply = null
                    facultyReplyText = ""
                }) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Level 2 Top Bar: ← Back + Subject Dropdown + Teacher Student-Lock Toggle + AI Toggle
        Surface(
            tonalElevation = 2.dp,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable { viewModel.exitBatchRoom() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "←",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = sections.size > 1) { showBatchDropdown = true }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = selectedSection?.name ?: "Doubt Room",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (sections.size > 1) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "▾",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            val facName = selectedSection?.assignedFacultyName.orEmpty()
                            if (facName.isNotBlank()) {
                                Text(
                                    text = "👨‍🏫 $facName",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    DropdownMenu(
                        expanded = showBatchDropdown,
                        onDismissRequest = { showBatchDropdown = false }
                    ) {
                        sections.forEach { sec ->
                            val isSelected = sec.id == selectedSection?.id
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (isSelected) "✓  ${sec.name}" else sec.name,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    viewModel.selectSection(sec)
                                    showBatchDropdown = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Faculty Controls: Student Chat Lock Toggle + AI Mode Toggle
                if (isFaculty) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isStudentChatEnabled) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        else sem.dangerContainer,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                val next = !isStudentChatEnabled
                                viewModel.toggleStudentChatEnabled(next)
                                Toast.makeText(
                                    context,
                                    if (next) "Student doubts unlocked" else "Locked: Only teachers can send messages",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                    ) {
                        Text(
                            text = if (isStudentChatEnabled) "💬 Open" else "🔒 Locked",
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isStudentChatEnabled) MaterialTheme.colorScheme.primary else sem.dangerText
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isBatchAiEnabled) sem.successContainer else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { viewModel.toggleBatchAiDoubtSolver(!isBatchAiEnabled) }
                    ) {
                        Text(
                            text = if (isBatchAiEnabled) "⚡ AI: ON" else "👨‍🏫 AI: OFF",
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isBatchAiEnabled) sem.successText else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isBatchAiEnabled) sem.successContainer else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = if (isBatchAiEnabled) "⚡ AI ON" else "👨‍🏫 Faculty",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isBatchAiEnabled) sem.successText else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

        // Banner if Faculty locked student posting
        AnimatedVisibility(
            visible = !isStudentChatEnabled,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Surface(
                color = sem.warningContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isFaculty)
                        "🔒 Student posting paused — Only Faculty can post in this batch."
                    else
                        "🔒 Faculty has paused student posting — Read-only mode.",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = sem.warningText
                )
            }
        }

        // Dismissible AI Status Banner
        AnimatedVisibility(
            visible = !aiStatusMessage.isNullOrBlank(),
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "⚠️ ${aiStatusMessage.orEmpty()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "✕",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier
                            .clickable { viewModel.clearAiStatusMessage() }
                            .padding(start = 10.dp)
                    )
                }
            }
        }

        // Keyed Chat Feed per Batch ID -> ZERO overlap when switching batches in dropdown!
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            key(selectedSection?.id) {
                val listState = rememberLazyListState()

                LaunchedEffect(doubtsList.size, isResolvingAi) {
                    if (doubtsList.isNotEmpty()) {
                        listState.animateScrollToItem(doubtsList.size - 1)
                    }
                }

                if (isLoadingMessages) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Loading ${selectedSection?.name ?: "batch"} doubts...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else if (doubtsList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("🎓", fontSize = 48.sp)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Ask Your First Doubt",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Type or use the 🎙️ mic below to ask a subject question. UNNATI AI answers right away when enabled.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(doubtsList, key = { it.id }) { msg ->
                            val isMine = myUid.isNotBlank() && msg.senderId == myUid
                            DoubtConversationItem(
                                modifier = Modifier.animateItem(),
                                message = msg,
                                isMine = isMine,
                                timeText = shortTimeFormat.format(Date(msg.timestamp)),
                                isResolving = isResolvingAi == msg.id,
                                isBatchAiEnabled = isBatchAiEnabled,
                                isFacultyViewer = isFaculty,
                                canSendReply = isFaculty || isStudentChatEnabled,
                                onCopyText = { text, label ->
                                    clipboardManager.setText(AnnotatedString(text))
                                    Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
                                },
                                onFollowUp = { viewModel.setReplyingTo(it) },
                                onEdit = {
                                    messageToEdit = it
                                    editMessageText = it.content
                                },
                                onDelete = { viewModel.deleteMessage(it) },
                                onAskAi = { viewModel.resolveDoubtWithAi(it) },
                                onReplyFaculty = {
                                    messageToReply = it
                                    facultyReplyText = it.facultyReply
                                },
                                onAnnotate = { target, tag -> viewModel.annotateDoubt(target, tag) }
                            )
                        }
                    }
                }
            }
        }

        // WhatsApp-Style Bottom Composer (Locked for Students when Teacher turns off Student Chat)
        Surface(
            tonalElevation = 4.dp,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            if (!isFaculty && !isStudentChatEnabled) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text("🔒", fontSize = 16.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Doubt posting paused by Faculty — Read-only mode",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    // Quoted Follow-up Preview Banner
                    AnimatedVisibility(
                        visible = replyingTo != null,
                        enter = expandVertically(tween(180)) + fadeIn(tween(180)),
                        exit = shrinkVertically(tween(150)) + fadeOut(tween(150))
                    ) {
                        replyingTo?.let { parent ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "↩️ Follow-up to ${parent.senderName}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = parent.content,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "✕",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .clickable { viewModel.setReplyingTo(null) }
                                            .padding(start = 10.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Auto-expanding input pill with 🎙️ Speech-to-Text Mic + ➤ Send button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(bottom = 2.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (inputContent.isEmpty()) {
                                        Text(
                                            text = if (replyingTo != null) "Ask a follow-up..." else "Ask a doubt in ${selectedSection?.name}...",
                                            fontSize = 15.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = inputContent,
                                        onValueChange = { inputContent = it },
                                        textStyle = TextStyle(
                                            fontSize = 15.5.sp,
                                            lineHeight = 21.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        minLines = 1,
                                        maxLines = 5,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                // Speech-to-Text Mic Button
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            try {
                                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                                    putExtra(
                                                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                                    )
                                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your academic doubt...")
                                                }
                                                speechLauncher.launch(intent)
                                            } catch (e: Exception) {
                                                Toast.makeText(
                                                    context,
                                                    "Voice input not supported on this device",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("🎙️", fontSize = 15.sp)
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        IconButton(
                            onClick = {
                                if (!isSending && inputContent.isNotBlank() && selectedSection != null) {
                                    isSending = true
                                    val messageText = inputContent.trim()
                                    val parentMsg = replyingTo

                                    inputContent = ""

                                    viewModel.sendMessage(
                                        content = messageText,
                                        topic = "Doubt",
                                        isPinned = false,
                                        isDoubt = true,
                                        askFaculty = false,
                                        replyTo = parentMsg
                                    ) { success ->
                                        isSending = false
                                        if (!success) {
                                            inputContent = messageText
                                        }
                                    }
                                }
                            },
                            enabled = !isSending && inputContent.isNotBlank() && selectedSection != null,
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(
                                    if (!isSending && inputContent.isNotBlank() && selectedSection != null) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                        ) {
                            Text(
                                text = "➤",
                                fontSize = 18.sp,
                                color = if (!isSending && inputContent.isNotBlank() && selectedSection != null) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AskDBatchCard(
    section: Section,
    onClick: () -> Unit
) {
    val timing = if (section.startTime.isNotBlank() && section.endTime.isNotBlank()) {
        "${section.startTime} - ${section.endTime}"
    } else ""

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = section.name.take(1).uppercase().ifBlank { "B" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = section.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (section.assignedFacultyName.isNotBlank()) {
                        Text(
                            text = "👨‍🏫 ${section.assignedFacultyName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    if (timing.isNotBlank()) {
                        Text(
                            text = "🕒 $timing",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            ) {
                Text(
                    text = "Open ›",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DoubtConversationItem(
    modifier: Modifier = Modifier,
    message: BatchDiscussionMessage,
    isMine: Boolean,
    timeText: String,
    isResolving: Boolean,
    isBatchAiEnabled: Boolean,
    isFacultyViewer: Boolean,
    canSendReply: Boolean,
    onCopyText: (text: String, label: String) -> Unit,
    onFollowUp: (BatchDiscussionMessage) -> Unit,
    onEdit: (BatchDiscussionMessage) -> Unit,
    onDelete: (BatchDiscussionMessage) -> Unit,
    onAskAi: (BatchDiscussionMessage) -> Unit,
    onReplyFaculty: (BatchDiscussionMessage) -> Unit,
    onAnnotate: (BatchDiscussionMessage, String) -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    var expandedAi by remember { mutableStateOf(true) }
    val isSenderFaculty = message.senderRole == "Faculty"
    val sem = appSemanticColors()

    // Role-based edit/delete permissions:
    // - Only the author can Edit their own message.
    // - Teacher can Delete any Student message + own messages; Student can Delete ONLY their own messages.
    val canEdit = isMine
    val canDelete = isMine || (isFacultyViewer && !isSenderFaculty)
    val showOverflow = canEdit || canDelete || isFacultyViewer

    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = tween(200)),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // 1. Doubt Bubble (Right if mine, Left if others)
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            val bubbleShape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isMine) 16.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 16.dp
            )
            val bubbleColor = when {
                isMine -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
                isSenderFaculty -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.9f)
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.88f)
            }
            val bubbleBorder = when {
                isMine -> BorderStroke(0.6.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                isSenderFaculty -> BorderStroke(0.8.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
                else -> BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            }

            Surface(
                shape = bubbleShape,
                color = bubbleColor,
                tonalElevation = 1.5.dp,
                border = bubbleBorder,
                modifier = Modifier.widthIn(min = 150.dp, max = 320.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    // Highlighted Sender Name Header Strip (clearly separated from body text)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = when {
                                    isMine -> MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                                    isSenderFaculty -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                                    else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)
                                }
                            ) {
                                Text(
                                    text = when {
                                        isMine -> "You"
                                        isSenderFaculty -> "👨‍🏫 ${message.senderName}"
                                        else -> message.senderName
                                    },
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = when {
                                        isSenderFaculty -> MaterialTheme.colorScheme.secondary
                                        else -> MaterialTheme.colorScheme.primary
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (message.annotation.isNotBlank()) {
                                Spacer(modifier = Modifier.width(6.dp))
                                AnnotationPill(annotation = message.annotation)
                            }
                        }

                        if (showOverflow) {
                            Box {
                                Text(
                                    text = "⋮",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .clickable { showMenu = true }
                                        .padding(horizontal = 4.dp)
                                )
                                DropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = { showMenu = false }
                                ) {
                                    if (canEdit) {
                                        DropdownMenuItem(
                                            text = { Text("✏️ Edit Message") },
                                            onClick = {
                                                onEdit(message)
                                                showMenu = false
                                            }
                                        )
                                    }
                                    if (isFacultyViewer) {
                                        if (canEdit) HorizontalDivider()
                                        listOf(
                                            "resolved" to "✅ Mark Resolved",
                                            "important" to "⚠️ Mark Important",
                                            "review" to "📝 Review Later",
                                            "incorrect" to "❌ Needs Correction"
                                        ).forEach { (key, label) ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = if (message.annotation == key) "$label (Active)" else label,
                                                        fontWeight = if (message.annotation == key) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                },
                                                onClick = {
                                                    onAnnotate(message, key)
                                                    showMenu = false
                                                }
                                            )
                                        }
                                    }
                                    if (canDelete) {
                                        HorizontalDivider()
                                        DropdownMenuItem(
                                            text = { Text("🗑️ Delete", color = MaterialTheme.colorScheme.error) },
                                            onClick = {
                                                onDelete(message)
                                                showMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Quoted Parent Snippet
                    if (message.isFollowUp && message.replyToContent.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.55f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                                Text(
                                    text = message.replyToSenderName.ifBlank { "Doubt" },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1
                                )
                                Text(
                                    text = message.replyToContent,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )
                    Spacer(modifier = Modifier.height(7.dp))

                    // Formatted Doubt Text (supports code blocks if user pastes code too)
                    FormattedAcademicContent(
                        content = message.content,
                        baseTextColor = MaterialTheme.colorScheme.onSurface,
                        onCopyCode = { code, lang -> onCopyText(code, "$lang code") }
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (canSendReply) {
                            Text(
                                text = "↩️ Follow-up",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clickable { onFollowUp(message) }
                            )
                        }

                        if (isBatchAiEnabled &&
                            message.aiAnswer.isBlank() &&
                            !isResolving &&
                            AiDoubtEngine.isAcademicDoubt(message.content)
                        ) {
                            Text(
                                text = "⚡ Resolve AI",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clickable { onAskAi(message) }
                            )
                        }

                        if (isFacultyViewer) {
                            Text(
                                text = if (message.facultyReply.isBlank()) "👨‍🏫 Answer" else "✏️ Edit Answer",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = sem.successText,
                                modifier = Modifier.clickable { onReplyFaculty(message) }
                            )
                        }

                        Text(
                            text = if (message.isEdited) "$timeText • edited" else timeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }

        // 2. Live AI Thinking Bubble
        AnimatedVisibility(
            visible = isResolving,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.CenterStart
            ) {
                Surface(
                    shape = RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.widthIn(min = 180.dp, max = 300.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "⚡ UNNATI AI is answering...",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }
                }
            }
        }

        // 3. UNNATI AI Answer Bubble (Rich Format + Copyable Code Cards)
        if (message.aiAnswer.isNotBlank()) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.CenterStart
            ) {
                Surface(
                    shape = RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    tonalElevation = 1.dp,
                    border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.widthIn(min = 190.dp, max = 340.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "⚡ UNNATI AI",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "📋 Copy All",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.clickable { onCopyText(message.aiAnswer, "Answer") }
                                )
                                Text(
                                    text = if (expandedAi) "▲" else "▼",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.clickable { expandedAi = !expandedAi }
                                )
                            }
                        }

                        AnimatedVisibility(visible = expandedAi) {
                            Column {
                                Spacer(modifier = Modifier.height(6.dp))
                                FormattedAcademicContent(
                                    content = message.aiAnswer,
                                    baseTextColor = MaterialTheme.colorScheme.onSurface,
                                    onCopyCode = { code, lang -> onCopyText(code, "$lang code") }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Faculty Verified Answer Bubble (Adaptive contrast in both Light & Dark Mode)
        if (message.facultyReply.isNotBlank()) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.CenterStart
            ) {
                Surface(
                    shape = RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp),
                    color = sem.successContainer,
                    tonalElevation = 1.dp,
                    border = BorderStroke(0.6.dp, sem.successText.copy(alpha = 0.35f)),
                    modifier = Modifier.widthIn(min = 190.dp, max = 340.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "👨‍🏫 ${message.facultyReplyAuthor.ifBlank { "Faculty" }} • Verified",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = sem.successText
                            )
                            Text(
                                text = "📋 Copy",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = sem.successText,
                                modifier = Modifier.clickable { onCopyText(message.facultyReply, "Faculty Answer") }
                            )
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        FormattedAcademicContent(
                            content = message.facultyReply,
                            baseTextColor = if (sem.isDark) Color(0xFFECFDF5) else Color(0xFF14532D),
                            headingColor = sem.successText,
                            onCopyCode = { code, lang -> onCopyText(code, "$lang code") }
                        )
                    }
                }
            }
        }
    }
}

private sealed interface ContentSegment {
    data class Prose(val text: String) : ContentSegment
    data class Code(val language: String, val code: String) : ContentSegment
}

private fun parseAcademicSegments(raw: String): List<ContentSegment> {
    val segments = mutableListOf<ContentSegment>()
    val regex = Regex("""```([a-zA-Z0-9_+-]*)\n?([\s\S]*?)```""")
    var lastIndex = 0

    for (match in regex.findAll(raw)) {
        val before = raw.substring(lastIndex, match.range.first).trim()
        if (before.isNotBlank()) {
            segments.add(ContentSegment.Prose(before))
        }
        val lang = match.groupValues[1].trim().uppercase().ifBlank { "CODE" }
        val code = match.groupValues[2].trimEnd()
        if (code.isNotBlank()) {
            segments.add(ContentSegment.Code(lang, code))
        }
        lastIndex = match.range.last + 1
    }

    val remaining = raw.substring(lastIndex).trim()
    if (remaining.isNotBlank()) {
        segments.add(ContentSegment.Prose(remaining))
    }
    return if (segments.isEmpty()) listOf(ContentSegment.Prose(raw)) else segments
}

@Composable
private fun FormattedAcademicContent(
    content: String,
    baseTextColor: Color,
    headingColor: Color = MaterialTheme.colorScheme.primary,
    onCopyCode: (code: String, language: String) -> Unit
) {
    val segments = remember(content) { parseAcademicSegments(content) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        segments.forEach { segment ->
            when (segment) {
                is ContentSegment.Prose -> {
                    val lines = segment.text.lines()
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        lines.forEach { line ->
                            val trimmed = line.trim()
                            val isHeading = trimmed.endsWith(":") &&
                                trimmed.length <= 42 &&
                                trimmed == trimmed.uppercase() &&
                                trimmed.any { it.isLetter() }
                            if (isHeading) {
                                Text(
                                    text = trimmed,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.4.sp,
                                    color = headingColor,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            } else if (trimmed.isNotEmpty()) {
                                Text(
                                    text = line,
                                    fontSize = 14.5.sp,
                                    lineHeight = 21.sp,
                                    color = baseTextColor
                                )
                            }
                        }
                    }
                }
                is ContentSegment.Code -> {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF0F172A),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            // Dark IDE Header with Language Badge & Copy Code button
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF1E293B))
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = segment.language,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = Color(0xFF94A3B8)
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFF334155),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onCopyCode(segment.code, segment.language) }
                                ) {
                                    Text(
                                        text = "📋 Copy Code",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFFE2E8F0)
                                    )
                                }
                            }

                            // Scrollable Monospace Code Body
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = segment.code,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp,
                                    color = Color(0xFFE2E8F0)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnnotationPill(annotation: String) {
    val sem = appSemanticColors()
    val (bg, fg, label) = when (annotation) {
        "resolved" -> Triple(sem.successContainer, sem.successText, "✅ Resolved")
        "important" -> Triple(sem.warningContainer, sem.warningText, "⚠️ Important")
        "review" -> Triple(sem.infoContainer, sem.infoText, "📝 Review")
        "incorrect" -> Triple(sem.dangerContainer, sem.dangerText, "❌ Correction")
        else -> return
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg
        )
    }
}
