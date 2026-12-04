package com.shrishtiias.studentmanager.ui.dashboard

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.shrishtiias.studentmanager.domain.model.Section
import com.shrishtiias.studentmanager.domain.model.Student
import androidx.compose.ui.text.style.TextAlign
import java.util.*

import androidx.compose.foundation.Image
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource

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
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onLogout: () -> Unit,
    onNavigateToManageSections: () -> Unit,
    onEditSection: (String) -> Unit,
    onNavigateToSectionDetails: (String) -> Unit,
    onNavigateToRecovery: (String) -> Unit = {},
    onNavigateToQuestionGenerator: (String) -> Unit = {},
    onSwitchToStudentView: () -> Unit = {},
    viewModel: DashboardViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel(),
    notificationsViewModel: NotificationsViewModel = hiltViewModel()
) {
    val user by viewModel.currentUser.collectAsState()
    val sections by viewModel.sections.collectAsState()
    val totalStudents by viewModel.totalStudents.collectAsState()
    val totalIncome by viewModel.totalIncome.collectAsState()
    val currentMonthIncome by viewModel.currentMonthIncome.collectAsState()
    val monthlyData by viewModel.monthlyIncomeData.collectAsState()
    val yearlyData by viewModel.yearlyIncomeData.collectAsState()
    val isDarkMode by settingsViewModel.isDarkMode.collectAsState()
    val allStudents by viewModel.allStudents.collectAsState()
    val totalAssessments by viewModel.totalAssessments.collectAsState()
    val totalRecoveryPlans by viewModel.totalRecoveryPlans.collectAsState()
    val notifications by notificationsViewModel.notifications.collectAsState()
    val unreadNotificationCount by notificationsViewModel.unreadCount.collectAsState()
    val latestLiveNotification by notificationsViewModel.latestLiveNotification.collectAsState()

    var showLogoutDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var sectionToDelete by remember { mutableStateOf<Section?>(null) }
    var archivedSectionForTeacherDialog by remember { mutableStateOf<Section?>(null) }
    var selectedGraphTab by remember { mutableStateOf(0) } // 0 = Monthly, 1 = Yearly
    var selectedBottomTab by remember { mutableStateOf(0) } // 0 = Home, 1 = AI Hub, 2 = AskD, 3 = Stats
    var isAskDBatchRoomOpen by remember { mutableStateOf(false) }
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

    LaunchedEffect(selectedBottomTab) {
        if (selectedBottomTab != 2) {
            isAskDBatchRoomOpen = false
        }
    }

    if (archivedSectionForTeacherDialog != null) {
        val count = allStudents.count { it.sectionId == archivedSectionForTeacherDialog?.id }
        TeacherDetailDialog(
            section = archivedSectionForTeacherDialog!!,
            studentCount = count,
            onDismiss = { archivedSectionForTeacherDialog = null }
        )
    }

    if (sectionToDelete != null) {
        AlertDialog(
            onDismissRequest = { sectionToDelete = null },
            title = { Text("Delete / Archive Batch", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to delete ${sectionToDelete?.name}? It will be removed from teacher and student dashboards, while all records, students, and chat discussions remain securely preserved in Super Admin.") },
            confirmButton = {
                TextButton(onClick = {
                    sectionToDelete?.let { viewModel.deleteSection(it.id) }
                    sectionToDelete = null
                }) {
                    Text("Delete Batch", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { sectionToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Confirm Logout") },
            text = { Text("Are you sure you want to logout?") },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutDialog = false
                    viewModel.logout()
                    android.widget.Toast.makeText(context, "Logout successful", android.widget.Toast.LENGTH_SHORT).show()
                    onLogout()
                }) {
                    Text("Yes, Logout", color = MaterialTheme.colorScheme.error)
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
        val geminiApiKey by settingsViewModel.geminiApiKey.collectAsState()
        var apiKeyInput by remember(geminiApiKey) { mutableStateOf(geminiApiKey) }
        var isTestingKey by remember { mutableStateOf(false) }
        var testResultMsg by remember { mutableStateOf<String?>(null) }
        var isTestSuccess by remember { mutableStateOf(false) }
        val coroutineScope = rememberCoroutineScope()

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
                                        "Settings & Account",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        "System preferences & profile",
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
                                            text = (user?.name?.take(1)?.ifBlank { "A" } ?: "A").uppercase(),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 22.sp
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(14.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = user?.name?.ifBlank { "Administrator" } ?: "Administrator",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    val userEmail = user?.email?.ifBlank { "No email registered" } ?: "No email registered"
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
                                    val displayAdminId = user?.adminId?.takeIf { it.isNotBlank() } ?: "Generating..."
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "🆔 User ID: $displayAdminId",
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
                                val roleTitle = if (user?.isSuperAdmin == true) "👑 Institute Super Administrator" else "👨‍🏫 Faculty In-Charge"
                                Text(
                                    text = roleTitle,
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
                                    color = if (isDarkMode) Color(0xFF1E293B) else Color(0xFFFEF3C7),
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
                                    color = Color(0xFFDCFCE7),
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

                    // Gemini AI Engine Key Card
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
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text("🤖", fontSize = 18.sp)
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text("UNNATI AI Intelligence Key", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                        Text("Powers Batch Academic Doubt Solver", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                if (geminiApiKey.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color(0xFFDCFCE7)
                                    ) {
                                        Text(
                                            "● Synced",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF16A34A)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            OutlinedTextField(
                                value = apiKeyInput,
                                onValueChange = {
                                    apiKeyInput = it
                                    testResultMsg = null
                                },
                                placeholder = { Text("Paste Google AI / Gemini API Key...", fontSize = 13.sp) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true
                            )

                            if (testResultMsg != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = testResultMsg.orEmpty(),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isTestSuccess) Color(0xFF16A34A) else MaterialTheme.colorScheme.error
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (apiKeyInput.isNotBlank()) {
                                            isTestingKey = true
                                            testResultMsg = null
                                            coroutineScope.launch {
                                                val res = settingsViewModel.testGeminiApiKey(apiKeyInput)
                                                isTestingKey = false
                                                res.onSuccess {
                                                    isTestSuccess = true
                                                    testResultMsg = "✅ $it"
                                                }.onFailure {
                                                    isTestSuccess = false
                                                    testResultMsg = "❌ ${it.localizedMessage ?: "Connection failed"}"
                                                }
                                            }
                                        }
                                    },
                                    enabled = !isTestingKey && apiKeyInput.isNotBlank(),
                                    modifier = Modifier.weight(1f).height(44.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    if (isTestingKey) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Text("Test Key", fontSize = 13.sp)
                                    }
                                }

                                Button(
                                    onClick = {
                                        settingsViewModel.saveGeminiApiKey(apiKeyInput)
                                        Toast.makeText(context, "UNNATI AI Engine Key saved and synced!", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.weight(1f).height(44.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Save Key", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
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
            if (!(selectedBottomTab == 2 && isAskDBatchRoomOpen)) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    shadowElevation = 1.dp
                ) {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    shadowElevation = 1.dp,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = com.shrishtiias.studentmanager.R.drawable.app_logo),
                                        contentDescription = "Logo",
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "UNNATI",
                                        fontWeight = FontWeight.ExtraBold,
                                        style = MaterialTheme.typography.titleLarge,
                                        letterSpacing = 2.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "ACADEMIC INTELLIGENCE",
                                        style = MaterialTheme.typography.labelSmall,
                                        letterSpacing = 1.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        },
                        actions = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                NotificationBellButton(
                                    unreadCount = unreadNotificationCount,
                                    onClick = { showNotificationsSheet = true }
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    IconButton(onClick = { showSettingsDialog = true }) {
                                        Text("⚙️", fontSize = 18.sp)
                                    }
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.primary,
                            actionIconContentColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
        },
        bottomBar = {
            if (!(selectedBottomTab == 2 && isAskDBatchRoomOpen)) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tonalElevation = 4.dp
                ) {
                NavigationBarItem(
                    icon = { Text("🏠") },
                    label = { Text("Home") },
                    selected = selectedBottomTab == 0,
                    onClick = { selectedBottomTab = 0 },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
                NavigationBarItem(
                    icon = { Text("⚡") },
                    label = { Text("AI Hub") },
                    selected = selectedBottomTab == 1,
                    onClick = { selectedBottomTab = 1 },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
                NavigationBarItem(
                    icon = { Text("💬") },
                    label = { Text("AskD") },
                    selected = selectedBottomTab == 2,
                    onClick = { selectedBottomTab = 2 },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
                NavigationBarItem(
                    icon = { Text("📊") },
                    label = { Text("Stats") },
                    selected = selectedBottomTab == 3,
                    onClick = { selectedBottomTab = 3 },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
            }
            }
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = selectedBottomTab == 0,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut()
            ) {
                ExtendedFloatingActionButton(
                    text = { Text("Add Batch", fontWeight = FontWeight.Bold) },
                    icon = { Text("+", fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                    onClick = onNavigateToManageSections,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(16.dp)
                )
            }
        },
    ) { padding ->
        AnimatedContent(
            targetState = selectedBottomTab,
            transitionSpec = {
                if (targetState > initialState) {
                    (slideInHorizontally { width -> width / 4 } + fadeIn(tween(250))).togetherWith(
                        slideOutHorizontally { width -> -width / 4 } + fadeOut(tween(200))
                    )
                } else {
                    (slideInHorizontally { width -> -width / 4 } + fadeIn(tween(250))).togetherWith(
                        slideOutHorizontally { width -> width / 4 } + fadeOut(tween(200))
                    )
                }.using(SizeTransform(clip = false))
            },
            label = "TabContentAnimation"
        ) { currentTab ->
            when (currentTab) {
                0 -> {
                    // HOME TAB
                    val isSuperAdmin = user?.isSuperAdmin == true
                    val activeSections = remember(sections) { sections.filter { !it.isArchived } }
                    val archivedSections = remember(sections) { sections.filter { it.isArchived } }

                    LazyColumn(
                        modifier = Modifier
                            .padding(padding)
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        contentPadding = PaddingValues(top = 16.dp, bottom = 80.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            CoachingOverviewCard(
                                batchesCount = activeSections.size,
                                studentsCount = totalStudents,
                                testsCount = totalAssessments
                            )
                        }

                        if (activeSections.isEmpty()) {
                            item {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 32.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .padding(32.dp)
                                            .fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text("🏫", fontSize = 48.sp)
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(
                                            "No Active Batches!",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            "Create your first batch to start adding students, taking attendance, and running tests.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Button(
                                            onClick = onNavigateToManageSections,
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("Create Batch", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        } else {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isSuperAdmin) "Institute Batches" else "Your Assigned Batches",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "${activeSections.size} active",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            items(activeSections, key = { it.id }) { section ->
                                val studentCount = allStudents.count { it.sectionId == section.id }
                                SectionCard(
                                    section = section,
                                    studentCount = studentCount,
                                    onEdit = { onEditSection(section.id) },
                                    onDelete = { sectionToDelete = section },
                                    onClick = { onNavigateToSectionDetails(section.id) }
                                )
                            }
                        }

                        // Super Admin Preserved Archive Card (for deleted batches and preserved audit records)
                        if (isSuperAdmin && archivedSections.isNotEmpty()) {
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("🏛️", fontSize = 20.sp)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Column {
                                                    Text(
                                                        text = "Super Admin Archive (${archivedSections.size})",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = "Removed from teacher & student views; preserved in master records",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(12.dp))

                                        archivedSections.forEach { sec ->
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(sec.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                                        val teacherName = sec.assignedFacultyName.ifBlank { sec.assignedFacultyEmail }
                                                        if (teacherName.isNotBlank()) {
                                                            Text(
                                                                text = "👨‍🏫 Teacher: $teacherName ⓘ",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.primary,
                                                                fontWeight = FontWeight.Bold,
                                                                modifier = Modifier.clickable { archivedSectionForTeacherDialog = sec }
                                                            )
                                                        }
                                                        Text("Batch ID: ${sec.id}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    }

                                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        OutlinedButton(
                                                            onClick = { onNavigateToSectionDetails(sec.id) },
                                                            shape = RoundedCornerShape(50),
                                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                                        ) {
                                                            Text("Audit Data", fontSize = 11.sp)
                                                        }
                                                        FilledTonalButton(
                                                            onClick = { viewModel.restoreSection(sec.id) },
                                                            shape = RoundedCornerShape(50),
                                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                                        ) {
                                                            Text("↺ Restore", fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
                1 -> {
                    // AI HUB TAB
                    AiHubContent(
                        padding = padding,
                        sections = sections,
                        allStudents = allStudents,
                        totalAssessments = totalAssessments,
                        totalRecoveryPlans = totalRecoveryPlans,
                        onNavigateToRecovery = onNavigateToRecovery,
                        onNavigateToQuestionGenerator = onNavigateToQuestionGenerator,
                        onNavigateToManageSections = onNavigateToManageSections
                    )
                }
                2 -> {
                    // ASKD TAB (Level 1 Batch List uses Scaffold padding; Level 2 Batch Doubt Room is Fullscreen)
                    Box(
                        modifier = if (isAskDBatchRoomOpen) Modifier.fillMaxSize()
                        else Modifier.padding(padding).fillMaxSize()
                    ) {
                        BatchDiscussionScreen(
                            onBack = { selectedBottomTab = 0 },
                            onBatchRoomStateChanged = { isOpen -> isAskDBatchRoomOpen = isOpen }
                        )
                    }
                }
                else -> {
                    // STATS TAB
                    val isSuper = user?.isSuperAdmin == true
                    Column(
                        modifier = Modifier
                            .padding(padding)
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                    ) {
                        Text(
                            text = if (isSuper) "Financial Analytics" else "Batch Academic Analytics",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        if (isSuper) {
                            // Super Admin Financial Stats
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                StatCard(title = "Total Students", value = "$totalStudents", modifier = Modifier.weight(1f))
                                StatCard(title = "This Month", value = "₹${currentMonthIncome.toInt()}", modifier = Modifier.weight(1f))
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            // Stats Row 2
                            Row(modifier = Modifier.fillMaxWidth()) {
                                StatCard(title = "Total Income (All Time)", value = "₹${totalIncome.toInt()}", modifier = Modifier.fillMaxWidth())
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            // Analytics Card
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Fee Collection Trend", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(14.dp))

                                    PrimaryTabRow(selectedTabIndex = selectedGraphTab) {
                                        Tab(selected = selectedGraphTab == 0, onClick = { selectedGraphTab = 0 }, text = { Text("Monthly") })
                                        Tab(selected = selectedGraphTab == 1, onClick = { selectedGraphTab = 1 }, text = { Text("Yearly") })
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))

                                    val data = if (selectedGraphTab == 0) monthlyData else yearlyData
                                    val labels = if (selectedGraphTab == 0) {
                                        listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
                                    } else {
                                        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
                                        (currentYear - 4..currentYear).map { it.toString() }
                                    }

                                    BarChart(data = data, labels = labels, modifier = Modifier.fillMaxWidth().height(200.dp))
                                }
                            }
                        } else {
                            // Faculty / Assigned Teacher Academic Stats
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                StatCard(title = "Assigned Batches", value = "${sections.size}", modifier = Modifier.weight(1f))
                                StatCard(title = "Enrolled Students", value = "$totalStudents", modifier = Modifier.weight(1f))
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                StatCard(title = "Assessments Graded", value = "$totalAssessments", modifier = Modifier.weight(1f))
                                StatCard(title = "Recovery Roadmaps", value = "$totalRecoveryPlans", modifier = Modifier.weight(1f))
                            }
                            Spacer(modifier = Modifier.height(20.dp))

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                            ) {
                                Column(modifier = Modifier.padding(18.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("🛡️", fontSize = 22.sp)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text("Faculty Academic Dashboard", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                "Institute fee collections and revenue figures are restricted to Super Administrators. You have full control over attendance, test scoring, student progress, AI roadmaps, and doubt sessions for your assigned batches.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(64.dp))
                    }
                }
            }
        }
    }

    val handleNotificationTap: (com.shrishtiias.studentmanager.domain.model.AppNotification) -> Unit = { notif ->
        notificationsViewModel.markAsRead(notif.id)
        notificationsViewModel.dismissLiveBanner()
        showNotificationsSheet = false
        when (notif.type.uppercase(Locale.getDefault())) {
            "DOUBT", "FACULTY_REPLY", "CHAT_LOCK" -> selectedBottomTab = 2
            "RECOVERY" -> {
                if (notif.sectionId.isNotBlank()) onNavigateToRecovery(notif.sectionId)
                else selectedBottomTab = 1
            }
            "ATTENDANCE", "ASSESSMENT", "MARKS" -> {
                if (notif.sectionId.isNotBlank()) onNavigateToSectionDetails(notif.sectionId)
                else selectedBottomTab = 0
            }
            else -> selectedBottomTab = 0
        }
    }

    LiveNotificationBanner(
        notification = latestLiveNotification,
        onTap = handleNotificationTap,
        onDismiss = { notificationsViewModel.dismissLiveBanner() },
        modifier = Modifier.align(Alignment.TopCenter)
    )

    if (showNotificationsSheet) {
        NotificationsSheet(
            notifications = notifications,
            currentUserUid = user?.uid.orEmpty(),
            onMarkRead = { notificationsViewModel.markAsRead(it) },
            onMarkAllRead = { notificationsViewModel.markAllAsRead() },
            onNotificationClick = handleNotificationTap,
            onDismiss = { showNotificationsSheet = false }
        )
    }
    }
}

@Composable
fun SectionCard(
    section: Section,
    studentCount: Int,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onClick: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var showTeacherDialog by remember { mutableStateOf(false) }

    if (showTeacherDialog) {
        TeacherDetailDialog(
            section = section,
            studentCount = studentCount,
            onDismiss = { showTeacherDialog = false }
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = section.name.take(1).uppercase(),
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = section.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                            ) {
                                Text(
                                    text = "$studentCount Students",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            val teacherDisplay = section.assignedFacultyName.ifBlank { section.assignedFacultyEmail }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (teacherDisplay.isNotBlank()) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                                       else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .clickable { showTeacherDialog = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (teacherDisplay.isNotBlank()) "👨‍🏫 $teacherDisplay" else "👨‍🏫 Faculty Info",
                                        modifier = Modifier
                                            .weight(1f, fill = false)
                                            .padding(end = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (teacherDisplay.isNotBlank()) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                    Text("ⓘ", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        IconButton(onClick = { expanded = true }) {
                            Text("⋮", style = MaterialTheme.typography.titleLarge)
                        }
                        DropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("👨‍🏫 Teacher & Allocation") },
                                onClick = {
                                    expanded = false
                                    showTeacherDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Edit Batch") },
                                onClick = {
                                    expanded = false
                                    onEdit()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Delete Batch", color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    expanded = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }

            if (section.startTime.isNotBlank() && section.endTime.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                val dateString = if (section.startDate.isNotBlank() && section.endDate.isNotBlank()) " • ${section.startDate} to ${section.endDate}"
                                 else if (section.startDate.isNotBlank()) " • ${section.startDate}"
                                 else ""
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "🕒 ${section.startTime} - ${section.endTime}$dateString",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (section.details.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = section.details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
fun StatCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun BarChart(data: List<Float>, labels: List<String>, modifier: Modifier = Modifier) {
    val maxData = data.maxOrNull() ?: 1f
    val safeMax = if (maxData > 0f) maxData else 1f
    val barColor = MaterialTheme.colorScheme.primary

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        data.forEachIndexed { index, value ->
            val heightFraction = (value / safeMax).coerceIn(0f, 1f)
            val label = labels.getOrElse(index) { "" }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                if (value > 0) {
                    Text(
                        text = "₹${value.toInt()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .fillMaxHeight(heightFraction.coerceAtLeast(0.04f))
                        .background(
                            color = if (value > 0) barColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
                        )
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun CoachingOverviewCard(
    batchesCount: Int,
    studentsCount: Int,
    testsCount: Int = 0
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Institute Overview",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OverviewMetricBox(
                    icon = "🏫",
                    count = batchesCount.toString(),
                    label = "Batches",
                    modifier = Modifier.weight(1f)
                )
                OverviewMetricBox(
                    icon = "👥",
                    count = studentsCount.toString(),
                    label = "Students",
                    modifier = Modifier.weight(1f)
                )
                OverviewMetricBox(
                    icon = "📝",
                    count = testsCount.toString(),
                    label = "Total Tests",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun OverviewMetricBox(
    icon: String,
    count: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = icon, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = count,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
fun AiHubContent(
    padding: PaddingValues,
    sections: List<Section>,
    allStudents: List<Student>,
    totalAssessments: Int,
    totalRecoveryPlans: Int,
    onNavigateToRecovery: (String) -> Unit,
    onNavigateToQuestionGenerator: (String) -> Unit,
    onNavigateToManageSections: () -> Unit
) {
    var selectedBatchIndex by remember { mutableStateOf(0) }
    var dropdownExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .padding(padding)
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            // Clean Header
            Column {
                Text(
                    text = "⚡ AI Academic Hub",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Select a batch to diagnose learning gaps or generate test papers.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (sections.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(32.dp)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("⚡", fontSize = 48.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "No Batches Available",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Create your first batch on the Home tab to activate AI learning recovery and test paper generation.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onNavigateToManageSections,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Create Batch", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            val safeIndex = selectedBatchIndex.coerceIn(0, sections.size - 1)
            val currentBatch = sections[safeIndex]
            val batchStudentCount = allStudents.count { it.sectionId == currentBatch.id }

            // 1. Unified Batch Selector Card (Select Once)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ACTIVE BATCH",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = currentBatch.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$batchStudentCount enrolled students",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Box {
                            OutlinedButton(
                                onClick = { dropdownExpanded = true },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Change Batch ▼")
                            }

                            DropdownMenu(
                                expanded = dropdownExpanded,
                                onDismissRequest = { dropdownExpanded = false }
                            ) {
                                sections.forEachIndexed { index, section ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = section.name,
                                                fontWeight = if (index == safeIndex) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            selectedBatchIndex = index
                                            dropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Feature 1: AI Learning Recovery Engine
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("🎯", fontSize = 20.sp)
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Learning Recovery Engine",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Targeted Remedial Action Plans",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Detects attendance drop-offs and test weaknesses for students in ${currentBatch.name}, generating personalized weekly learning roadmaps.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { onNavigateToRecovery(currentBatch.id) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Open Recovery Engine →", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 3. Feature 2: AI Test Paper & Quiz Generator
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("📝", fontSize = 20.sp)
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Test Paper & Quiz Generator",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Printable A4 PDF with Answer Keys",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Generate syllabus-aligned test papers and quizzes with MCQs, short answers, teacher marking guides, and instant 1-click printable PDF download.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        FilledTonalButton(
                            onClick = { onNavigateToQuestionGenerator(currentBatch.id) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Create Test Paper (PDF) →", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}


