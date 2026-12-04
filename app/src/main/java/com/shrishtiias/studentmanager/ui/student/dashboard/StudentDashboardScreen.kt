package com.shrishtiias.studentmanager.ui.student.dashboard

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.shrishtiias.studentmanager.domain.model.Section
import com.shrishtiias.studentmanager.theme.appSemanticColors
import com.shrishtiias.studentmanager.ui.discussion.BatchDiscussionScreen
import com.shrishtiias.studentmanager.ui.notifications.LiveNotificationBanner
import com.shrishtiias.studentmanager.ui.notifications.NotificationBellButton
import com.shrishtiias.studentmanager.ui.notifications.NotificationHelper
import com.shrishtiias.studentmanager.ui.notifications.NotificationsSheet
import com.shrishtiias.studentmanager.ui.notifications.NotificationsViewModel
import com.shrishtiias.studentmanager.ui.section.TeacherDetailDialog
import com.shrishtiias.studentmanager.ui.settings.DeleteAccountConfirmDialog
import com.shrishtiias.studentmanager.ui.settings.SettingsComplianceSection
import com.shrishtiias.studentmanager.ui.settings.SettingsViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentDashboardScreen(
    onLogout: () -> Unit,
    viewModel: StudentDashboardViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel(),
    notificationsViewModel: NotificationsViewModel = hiltViewModel()
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val myStudentProfile by viewModel.myStudentProfile.collectAsState()
    val attendanceSessions by viewModel.attendanceSessions.collectAsState()
    val assessments by viewModel.assessments.collectAsState()
    val assessmentResults by viewModel.assessmentResults.collectAsState()
    val recoveryPlans by viewModel.recoveryPlans.collectAsState()
    val currentSection by viewModel.currentSection.collectAsState()
    val isDarkMode by settingsViewModel.isDarkMode.collectAsState()
    val notifications by notificationsViewModel.notifications.collectAsState()
    val unreadNotificationCount by notificationsViewModel.unreadCount.collectAsState()
    val latestLiveNotification by notificationsViewModel.latestLiveNotification.collectAsState()

    var selectedTab by remember { mutableStateOf(0) }
    var isAskDBatchRoomOpen by remember { mutableStateOf(false) }

    LaunchedEffect(selectedTab) {
        if (selectedTab != 1) {
            isAskDBatchRoomOpen = false
        }
    }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showTeacherInfoDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(latestLiveNotification?.id) {
        latestLiveNotification?.let { notif ->
            NotificationHelper.showSystemNotification(context, notif)
        }
    }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val sem = appSemanticColors()

    val activeBatch = currentUser?.enrolledBatches?.find { it.sectionId == currentUser?.enrolledSectionId }
    val batchStartTime = currentSection?.startTime?.ifBlank { activeBatch?.startTime.orEmpty() }.orEmpty()
    val batchEndTime = currentSection?.endTime?.ifBlank { activeBatch?.endTime.orEmpty() }.orEmpty()
    val batchStartDate = currentSection?.startDate?.ifBlank { activeBatch?.startDate.orEmpty() }.orEmpty()
    val batchEndDate = currentSection?.endDate?.ifBlank { activeBatch?.endDate.orEmpty() }.orEmpty()
    val batchTiming = if (batchStartTime.isNotBlank() && batchEndTime.isNotBlank()) "$batchStartTime - $batchEndTime" else ""
    val batchDates = if (batchStartDate.isNotBlank() && batchEndDate.isNotBlank()) "$batchStartDate to $batchEndDate"
                     else if (batchStartDate.isNotBlank()) "Starts $batchStartDate"
                     else ""

    if (showTeacherInfoDialog) {
        val sec = currentSection ?: Section(
            id = activeBatch?.sectionId ?: currentUser?.enrolledSectionId.orEmpty(),
            name = activeBatch?.sectionName ?: currentUser?.enrolledSectionName.orEmpty(),
            startTime = batchStartTime,
            endTime = batchEndTime,
            startDate = batchStartDate,
            endDate = batchEndDate,
            assignedFacultyName = activeBatch?.assignedFacultyName.orEmpty(),
            assignedFacultyEmail = activeBatch?.assignedFacultyEmail.orEmpty(),
            assignedFacultyId = activeBatch?.facultyId.orEmpty()
        )
        TeacherDetailDialog(
            section = sec,
            studentCount = 1,
            onDismiss = { showTeacherInfoDialog = false }
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Confirm Logout", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to log out of your student account?") },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutDialog = false
                    viewModel.logout()
                    Toast.makeText(context, "Logged out successfully", Toast.LENGTH_SHORT).show()
                    onLogout()
                }) {
                    Text("Yes, Logout", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDeleteAccountDialog) {
        DeleteAccountConfirmDialog(
            settingsViewModel = settingsViewModel,
            onDismiss = { showDeleteAccountDialog = false },
            onDeleted = {
                showDeleteAccountDialog = false
                onLogout()
            }
        )
    }

    if (showSettingsDialog) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showSettingsDialog = false },
            properties = androidx.compose.ui.window.DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnBackPress = true
            )
        ) {
            com.shrishtiias.studentmanager.theme.DialogStatusBarThemeEffect(isDarkMode = isDarkMode)

            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("⚙️", fontSize = 18.sp)
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        "Student Settings & Account",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        "Preferences & personal profile",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = { showSettingsDialog = false }) {
                                Text("←", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface,
                            navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }
            ) { dialogPadding ->
                Column(
                    modifier = Modifier
                        .padding(dialogPadding)
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Profile Card with Name, Email, and User ID
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = (currentUser?.name?.take(1)?.ifBlank { "S" } ?: "S").uppercase(),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 22.sp
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(14.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = currentUser?.name?.ifBlank { "Student" } ?: "Student",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    val userEmail = currentUser?.email?.ifBlank { "No email registered" } ?: "No email registered"
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("✉ ", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                                        Text(
                                            text = userEmail,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "🎓 Verified Student Account",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                            ) {
                                val batchName = currentUser?.enrolledSectionName
                                val timingLabel = if (batchTiming.isNotBlank()) " • 🕒 $batchTiming" else ""
                                Text(
                                    text = if (!batchName.isNullOrBlank()) "🎓 Enrolled: $batchName$timingLabel" else "⏳ Awaiting Batch Allocation",
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // Dark Mode Toggle Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isDarkMode) MaterialTheme.colorScheme.surfaceVariant else sem.warningContainer,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(if (isDarkMode) "🌙" else "☀️", fontSize = 18.sp)
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text("Dark Theme", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                    Text(if (isDarkMode) "Enabled" else "Disabled", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Switch(
                                checked = isDarkMode,
                                onCheckedChange = { settingsViewModel.toggleDarkMode(it) }
                            )
                        }
                    }

                    // Biometric Lock Card
                    val isBiometricEnabled by settingsViewModel.isBiometricEnabled.collectAsState()
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = sem.successContainer,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("🛡️", fontSize = 18.sp)
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text("App Lock (Biometrics)", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                    Text("Fingerprint / PIN protection", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Switch(
                                checked = isBiometricEnabled,
                                onCheckedChange = { settingsViewModel.toggleBiometric(it) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Modern Professional Logout Card
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                showSettingsDialog = false
                                showLogoutDialog = true
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.15f),
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("🚪", fontSize = 20.sp)
                                    }
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column {
                                    Text(
                                        text = "Sign Out Account",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Securely disconnect session from this device",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(start = 8.dp)
                            ) {
                                Text(
                                    text = "Logout",
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onError
                                )
                            }
                        }
                    }

                    SettingsComplianceSection(
                        onRequestDeleteAccount = {
                            showSettingsDialog = false
                            showDeleteAccountDialog = true
                        }
                    )
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        topBar = {
            if (!(selectedTab == 1 && isAskDBatchRoomOpen)) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("🎓", fontSize = 20.sp)
                                    }
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column {
                                    Text(
                                        text = "UNNATI",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Black,
                                            letterSpacing = 2.sp
                                        ),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "STUDENT ACADEMIC PORTAL",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                NotificationBellButton(
                                    unreadCount = unreadNotificationCount,
                                    onClick = { showNotificationsSheet = true },
                                    buttonSizeDp = 36
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    IconButton(onClick = { showSettingsDialog = true }) {
                                        Text("⚙️", fontSize = 16.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (!(selectedTab == 1 && isAskDBatchRoomOpen)) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp
                ) {
                NavigationBarItem(
                    icon = { Text("🎓") },
                    label = { Text("My Academics") },
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
                NavigationBarItem(
                    icon = { Text("💬") },
                    label = { Text("AskD") },
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
                NavigationBarItem(
                    icon = { Text("🏛") },
                    label = { Text("Batch Info") },
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
            }
            }
        }
    ) { padding ->
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                (slideInHorizontally { width -> width / 4 } + fadeIn(tween(200)))
                    .togetherWith(slideOutHorizontally { width -> -width / 4 } + fadeOut(tween(150)))
            },
            label = "StudentTabAnimation"
        ) { currentTab ->
            when (currentTab) {
                0 -> {
                    // MY ACADEMICS TAB
                    LazyColumn(
                        modifier = Modifier
                            .padding(padding)
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(vertical = 14.dp)
                    ) {
                        // Student Greeting Banner (Clean, Spacious Industry Layout)
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = (currentUser?.name?.take(1) ?: "S").uppercase(),
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 20.sp
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(12.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Hello, ${currentUser?.name?.ifBlank { "Student" } ?: "Student"}!",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                            )
                                            val batchName = currentUser?.enrolledSectionName
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = if (!batchName.isNullOrBlank()) "🎓 $batchName" else "⏳ Awaiting Batch Allocation",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        FilledTonalButton(
                                            onClick = {
                                                viewModel.syncBatch { _, msg ->
                                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            shape = RoundedCornerShape(50),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text("🔄 Sync", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    val teacherName = currentSection?.assignedFacultyName?.ifBlank { activeBatch?.assignedFacultyName.orEmpty() }.orEmpty()
                                    if (batchTiming.isNotBlank() || teacherName.isNotBlank() || batchDates.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        @OptIn(ExperimentalLayoutApi::class)
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (batchTiming.isNotBlank()) {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = MaterialTheme.colorScheme.surface,
                                                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                                                ) {
                                                    Text(
                                                        text = "🕒 $batchTiming",
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                            if (teacherName.isNotBlank()) {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = MaterialTheme.colorScheme.surface,
                                                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                                                    modifier = Modifier.clickable { showTeacherInfoDialog = true }
                                                ) {
                                                    Text(
                                                        text = "👨‍🏫 $teacherName  ⓘ",
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                            if (batchDates.isNotBlank()) {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = MaterialTheme.colorScheme.surface,
                                                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                                ) {
                                                    Text(
                                                        text = "📅 $batchDates",
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Medium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Multiple Enrolled Batches Switcher Row
                        val enrolledBatches = currentUser?.enrolledBatches.orEmpty()
                        if (enrolledBatches.size > 1) {
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("Switch Active Batch", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text("${enrolledBatches.size} Enrolled", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(enrolledBatches, key = { it.sectionId }) { batch ->
                                                val isActive = batch.sectionId == currentUser?.enrolledSectionId
                                                FilterChip(
                                                    selected = isActive,
                                                    onClick = { if (!isActive) viewModel.switchBatch(batch.sectionId) },
                                                    label = { Text(batch.sectionName, fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal) },
                                                    leadingIcon = if (isActive) {
                                                        { Text("✓", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp) }
                                                    } else null,
                                                    shape = RoundedCornerShape(50)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (currentUser?.enrolledSectionId.isNullOrBlank()) {
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f)),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f))
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("⏳", fontSize = 22.sp)
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text("Awaiting Batch Allocation", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    text = "Your account is linked to ${currentUser?.email?.ifBlank { "your email" } ?: "your email"}. As soon as your teacher adds your email to the batch roster, your courses and discussions will appear here automatically.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                            OutlinedButton(
                                                onClick = {
                                                    viewModel.syncBatch { success, msg ->
                                                        android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                                                    }
                                                },
                                                shape = RoundedCornerShape(50)
                                            ) {
                                                Text("🔄 Check Allocation Status", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Attendance Summary Card (Real records calculation)
                        val myStudentId = currentUser?.studentProfileId.orEmpty()
                        val studentSessions = if (myStudentId.isNotBlank()) {
                            attendanceSessions.filter { it.records.containsKey(myStudentId) }
                        } else {
                            attendanceSessions
                        }
                        val totalSessionsCount = studentSessions.size
                        val presentSessionsCount = if (myStudentId.isNotBlank()) {
                            studentSessions.count { it.records[myStudentId]?.equals("present", ignoreCase = true) == true }
                        } else {
                            0
                        }
                        val absentSessionsCount = if (myStudentId.isNotBlank()) {
                            studentSessions.count { it.records[myStudentId]?.equals("absent", ignoreCase = true) == true }
                        } else {
                            0
                        }
                        val totalEvaluated = presentSessionsCount + absentSessionsCount
                        val attendancePct = if (totalEvaluated > 0) ((presentSessionsCount.toDouble() / totalEvaluated) * 100).toInt() else 0

                        item {
                            val attColor = when {
                                attendancePct >= 75 -> sem.successText
                                attendancePct >= 60 -> sem.warningText
                                else -> sem.dangerText
                            }
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("📊", fontSize = 18.sp)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("My Attendance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (totalSessionsCount > 0) attColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Text(
                                                text = if (totalSessionsCount > 0) "$attendancePct% Attendance" else "No Sessions Yet",
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (totalSessionsCount > 0) attColor else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    if (totalSessionsCount > 0) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        LinearProgressIndicator(
                                            progress = { (attendancePct / 100f).coerceIn(0f, 1f) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(50)),
                                            color = attColor,
                                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        StudentMetricTile(
                                            modifier = Modifier.weight(1f),
                                            label = "Sessions",
                                            count = totalSessionsCount,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        StudentMetricTile(
                                            modifier = Modifier.weight(1f),
                                            label = "Present",
                                            count = presentSessionsCount,
                                            color = sem.successText
                                        )
                                        StudentMetricTile(
                                            modifier = Modifier.weight(1f),
                                            label = "Absent",
                                            count = absentSessionsCount,
                                            color = sem.dangerText
                                        )
                                    }
                                }
                            }
                        }

                        // Fee Status Card (shows current month Paid / Due / Extra)
                        if (myStudentProfile != null && myStudentProfile!!.monthlyFeeAmount > 0) {
                            val effectivePaid = viewModel.getEffectiveAmountPaid(myStudentProfile!!)
                            val dueAmount = myStudentProfile!!.monthlyFeeAmount - effectivePaid
                            val isFeePaid = Math.abs(dueAmount) < 0.01
                            val isFeeExtra = dueAmount <= -0.01

                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("💳", fontSize = 18.sp)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("Monthly Fee Status", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = when {
                                                    isFeeExtra -> MaterialTheme.colorScheme.tertiaryContainer
                                                    isFeePaid -> MaterialTheme.colorScheme.secondaryContainer
                                                    else -> MaterialTheme.colorScheme.errorContainer
                                                }
                                            ) {
                                                Text(
                                                    text = when {
                                                        isFeeExtra -> "● EXTRA: ₹${(-dueAmount).toInt()}"
                                                        isFeePaid -> "● PAID"
                                                        else -> "● DUE: ₹${dueAmount.toInt()}"
                                                    },
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = when {
                                                        isFeeExtra -> MaterialTheme.colorScheme.onTertiaryContainer
                                                        isFeePaid -> MaterialTheme.colorScheme.onSecondaryContainer
                                                        else -> MaterialTheme.colorScheme.onErrorContainer
                                                    }
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Monthly Fee: ₹${myStudentProfile!!.monthlyFeeAmount.toInt()}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = if (isFeePaid) "✓ No pending dues" else if (isFeeExtra) "★ Advance payment" else "⚠ Pending payment",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isFeePaid || isFeeExtra) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // My Assessments Section
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Recent Topic Assessments", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                if (assessments.isNotEmpty()) {
                                    val gradedCount = assessments.count { a -> assessmentResults.any { it.assessmentId == a.id } }
                                    Text(
                                        text = "$gradedCount/${assessments.size} Graded",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        if (assessments.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                                ) {
                                    Box(modifier = Modifier.padding(20.dp), contentAlignment = Alignment.Center) {
                                        Text("No assessments scheduled yet for this batch.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        } else {
                            items(assessments, key = { it.id }) { assessment ->
                                val myResult = assessmentResults.find { it.assessmentId == assessment.id }
                                val isMarksUploaded = (myResult != null)

                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        if (isMarksUploaded) sem.successText.copy(alpha = 0.4f)
                                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                    )
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = assessment.title,
                                                    fontWeight = FontWeight.Bold,
                                                    style = MaterialTheme.typography.bodyLarge
                                                )
                                                Text(
                                                    text = assessment.subject,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }

                                            Spacer(modifier = Modifier.width(8.dp))

                                            // Status Badge: Uploaded vs Not Uploaded
                                            if (isMarksUploaded && myResult != null) {
                                                val pct = if (assessment.maxMarks > 0) ((myResult.totalMarks / assessment.maxMarks) * 100).toInt() else 0
                                                val badgeBg = if (pct >= 60) sem.successContainer else sem.dangerContainer
                                                val badgeColor = if (pct >= 60) sem.successText else sem.dangerText

                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = badgeBg
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = "✓ ${myResult.totalMarks.toInt()}/${assessment.maxMarks.toInt()} ($pct%)",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = badgeColor
                                                        )
                                                    }
                                                }
                                            } else {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = sem.warningContainer
                                                ) {
                                                    Text(
                                                        text = "⏳ Not Uploaded",
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = sem.warningText
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))
                                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                        Spacer(modifier = Modifier.height(8.dp))

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Conducted: ${dateFormat.format(Date(assessment.assessmentDate))}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "Max: ${assessment.maxMarks.toInt()} Marks",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        // Detailed Topic Breakdown (if marks uploaded and topics exist)
                                        if (isMarksUploaded && myResult != null && myResult.topicScores.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(modifier = Modifier.padding(8.dp)) {
                                                    Text(
                                                        text = "Topic-wise Performance:",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    myResult.topicScores.forEach { (topicId, score) ->
                                                        val topicName = assessment.topics.find { it.topicId == topicId }?.name ?: topicId
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                                            horizontalArrangement = Arrangement.SpaceBetween
                                                        ) {
                                                            Text(
                                                                text = "• $topicName",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                fontSize = 11.sp,
                                                                color = MaterialTheme.colorScheme.onSurface
                                                            )
                                                            Text(
                                                                text = "${score.obtained.toInt()}/${score.maximum.toInt()}",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = MaterialTheme.colorScheme.primary
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        } else if (!isMarksUploaded) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "Faculty has not uploaded your marks yet for this assessment.",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontSize = 12.sp,
                                                color = sem.warningText
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Active AI Recovery Plan Card (if available)
                        if (recoveryPlans.isNotEmpty()) {
                            item {
                                Text("🎯 My AI Recovery Roadmap", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            items(recoveryPlans.take(1), key = { it.id }) { plan ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("⚡", fontSize = 16.sp)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(plan.studentName.ifBlank { "Academic Recovery" }, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = MaterialTheme.colorScheme.tertiary
                                            ) {
                                                Text(
                                                    text = plan.status.uppercase(),
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onTertiary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = plan.summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )

                                        if (plan.tasks.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Text(
                                                text = "Action Tasks (${plan.tasks.size}):",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            plan.tasks.take(3).forEach { task ->
                                                Text(
                                                    text = "• ${task.title}: ${task.description}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    // ASKD TAB (Level 1 Batch List uses Scaffold padding; Level 2 Batch Doubt Room is Fullscreen)
                    Box(
                        modifier = if (isAskDBatchRoomOpen) Modifier.fillMaxSize()
                        else Modifier.padding(padding).fillMaxSize()
                    ) {
                        BatchDiscussionScreen(
                            onBack = { selectedTab = 0 },
                            onBatchRoomStateChanged = { isOpen -> isAskDBatchRoomOpen = isOpen }
                        )
                    }
                }
                else -> {
                    // BATCH INFO TAB (Clean, Non-Duplicated Schedule & Faculty Directory)
                    val isEnrolled = !currentUser?.enrolledSectionId.isNullOrBlank()
                    val currentBatch = currentUser?.enrolledBatches?.find { it.sectionId == currentUser?.enrolledSectionId }
                    val facName = currentSection?.assignedFacultyName?.ifBlank { currentBatch?.assignedFacultyName.orEmpty() }.orEmpty()
                    val facEmail = currentSection?.assignedFacultyEmail?.ifBlank { currentBatch?.assignedFacultyEmail.orEmpty() }.orEmpty()

                    LazyColumn(
                        modifier = Modifier
                            .padding(padding)
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        contentPadding = PaddingValues(vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Active Batch & Schedule Card
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            ) {
                                Column(modifier = Modifier.padding(18.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.size(46.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text("🏛", fontSize = 22.sp)
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = currentUser?.enrolledSectionName?.ifBlank { "No Active Batch" } ?: "No Active Batch",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = if (isEnrolled) "● Verified Email Allocation" else "○ Pending Allocation",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isEnrolled) sem.successText else sem.warningText
                                            )
                                        }
                                        FilledTonalButton(
                                            onClick = {
                                                viewModel.syncBatch { _, msg ->
                                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            shape = RoundedCornerShape(50),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text("🔄 Sync", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    // 2-Column Schedule Tiles (Timing & Term Dates)
                                    if (batchTiming.isNotBlank() || batchDates.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Surface(
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                            ) {
                                                Column(modifier = Modifier.padding(12.dp)) {
                                                    Text(
                                                        text = "🕒 Lecture Timing",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = batchTiming.ifBlank { "Not Scheduled" },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                            Surface(
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                            ) {
                                                Column(modifier = Modifier.padding(12.dp)) {
                                                    Text(
                                                        text = "📅 Term Dates",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = batchDates.ifBlank { "Ongoing Term" },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Interactive Faculty In-Charge Card Strip
                                    if (facName.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(14.dp))
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { showTeacherInfoDialog = true }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text("👨‍🏫", fontSize = 20.sp)
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Column {
                                                        Text(
                                                            text = facName,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                        if (facEmail.isNotBlank()) {
                                                            Text(
                                                                text = facEmail,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = "View Profile ›",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))
                                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    StudentInfoRow(
                                        label = "Registered Email",
                                        value = currentUser?.email.orEmpty()
                                    )
                                }
                            }
                        }

                        // Enrolled Batches Switcher List
                        val myBatches = currentUser?.enrolledBatches.orEmpty()
                        if (myBatches.isNotEmpty()) {
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text(
                                            text = "My Enrolled Batches (${myBatches.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        myBatches.forEachIndexed { index, b ->
                                            val isCurrentActive = b.sectionId == currentUser?.enrolledSectionId
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = b.sectionName,
                                                        fontWeight = FontWeight.Bold,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    if (b.startTime.isNotBlank() && b.endTime.isNotBlank()) {
                                                        Spacer(modifier = Modifier.height(2.dp))
                                                        Text(
                                                            text = "🕒 ${b.startTime} - ${b.endTime}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    }
                                                    if (b.assignedFacultyName.isNotBlank()) {
                                                        Spacer(modifier = Modifier.height(2.dp))
                                                        Text(
                                                            text = "👨‍🏫 ${b.assignedFacultyName}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                if (isCurrentActive) {
                                                    Surface(
                                                        shape = RoundedCornerShape(50),
                                                        color = sem.successContainer
                                                    ) {
                                                        Text(
                                                            text = "● Active",
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = sem.successText
                                                        )
                                                    }
                                                } else {
                                                    OutlinedButton(
                                                        onClick = { viewModel.switchBatch(b.sectionId) },
                                                        shape = RoundedCornerShape(50),
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                                    ) {
                                                        Text("Switch", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                                    }
                                                }
                                            }
                                            if (index < myBatches.lastIndex) {
                                                HorizontalDivider(
                                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                                    thickness = 0.5.dp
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

    val handleStudentNotificationTap: (com.shrishtiias.studentmanager.domain.model.AppNotification) -> Unit = { notif ->
        notificationsViewModel.markAsRead(notif.id)
        notificationsViewModel.dismissLiveBanner()
        showNotificationsSheet = false
        when (notif.type.uppercase(Locale.getDefault())) {
            "DOUBT", "FACULTY_REPLY", "CHAT_LOCK" -> selectedTab = 1
            else -> selectedTab = 0
        }
    }

    LiveNotificationBanner(
        notification = latestLiveNotification,
        onTap = handleStudentNotificationTap,
        onDismiss = { notificationsViewModel.dismissLiveBanner() },
        modifier = Modifier.align(Alignment.TopCenter)
    )

    if (showNotificationsSheet) {
        NotificationsSheet(
            notifications = notifications,
            currentUserUid = currentUser?.uid.orEmpty(),
            onMarkRead = { notificationsViewModel.markAsRead(it) },
            onMarkAllRead = { notificationsViewModel.markAllAsRead() },
            onNotificationClick = handleStudentNotificationTap,
            onDismiss = { showNotificationsSheet = false }
        )
    }
    }
}

@Composable
fun StudentMetricTile(
    modifier: Modifier = Modifier,
    label: String,
    count: Int,
    color: Color
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.08f),
        border = BorderStroke(0.5.dp, color.copy(alpha = 0.2f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = color
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun StudentInfoRow(
    label: String,
    value: String,
    isBold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}
