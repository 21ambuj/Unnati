package com.shrishtiias.studentmanager.ui.recovery

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.shrishtiias.studentmanager.domain.engine.AcademicRiskLevel
import com.shrishtiias.studentmanager.domain.engine.StudentAcademicProfile
import com.shrishtiias.studentmanager.domain.model.RecoveryPlan

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecoveryPlanListScreen(
    sectionId: String,
    onNavigateBack: () -> Unit,
    onNavigateToPlanDetail: (planId: String) -> Unit,
    viewModel: RecoveryViewModel = hiltViewModel()
) {
    val atRiskStudents by viewModel.atRiskStudents.collectAsState()
    val allProfiles by viewModel.studentProfiles.collectAsState()
    val plans by viewModel.plans.collectAsState()
    val actionState by viewModel.actionState.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableStateOf(0) } // 0: At-Risk Students, 1: Recovery Plans

    LaunchedEffect(actionState) {
        when (actionState) {
            is RecoveryActionState.Success -> {
                snackbarHostState.showSnackbar((actionState as RecoveryActionState.Success).message)
                viewModel.resetActionState()
            }
            is RecoveryActionState.Error -> {
                snackbarHostState.showSnackbar((actionState as RecoveryActionState.Error).message)
                viewModel.resetActionState()
            }
            else -> {}
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("AI Learning Recovery", fontWeight = FontWeight.Bold) },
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
            // Tab Selector
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            text = "Students (${atRiskStudents.size} At-Risk)",
                            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            text = "Active Plans (${plans.size})",
                            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                )
            }

            if (selectedTab == 0) {
                // Students List
                if (allProfiles.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No students enrolled in this batch.", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f))
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(allProfiles, key = { it.studentId }) { profile ->
                            val existingPlan = plans.find { it.studentId == profile.studentId }

                            AtRiskStudentCard(
                                profile = profile,
                                existingPlan = existingPlan,
                                onGeneratePlan = {
                                    viewModel.generateRecoveryPlanForStudent(profile.studentId) { planId ->
                                        onNavigateToPlanDetail(planId)
                                    }
                                },
                                onViewPlan = {
                                    existingPlan?.let { onNavigateToPlanDetail(it.id) }
                                }
                            )
                        }
                    }
                }
            } else {
                // Plans List
                if (plans.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("No recovery plans generated yet.", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f))
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(onClick = { selectedTab = 0 }) {
                                Text("View At-Risk Students")
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(plans, key = { it.id }) { plan ->
                            RecoveryPlanSummaryCard(
                                plan = plan,
                                onClick = { onNavigateToPlanDetail(plan.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AtRiskStudentCard(
    profile: StudentAcademicProfile,
    existingPlan: RecoveryPlan?,
    onGeneratePlan: () -> Unit,
    onViewPlan: () -> Unit
) {
    val riskColor = when (profile.riskLevel) {
        AcademicRiskLevel.NEEDS_ATTENTION -> Color(0xFFC62828)
        AcademicRiskLevel.MODERATE_CONCERN -> Color(0xFFE65100)
        AcademicRiskLevel.PERFORMING_WELL -> Color(0xFF2E7D32)
        AcademicRiskLevel.INSUFFICIENT_DATA -> Color(0xFF546E7A)
    }

    val riskBg = when (profile.riskLevel) {
        AcademicRiskLevel.NEEDS_ATTENTION -> Color(0xFFFFEBEE)
        AcademicRiskLevel.MODERATE_CONCERN -> Color(0xFFFFF3E0)
        AcademicRiskLevel.PERFORMING_WELL -> Color(0xFFE8F5E9)
        AcademicRiskLevel.INSUFFICIENT_DATA -> Color(0xFFECEFF1)
    }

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
                Text(
                    text = profile.studentName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Surface(
                    color = riskBg,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = profile.riskLevel.label,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = riskColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Quick Stats Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Attendance: ${profile.attendancePercentage.toInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (profile.attendancePercentage < 75) Color(0xFFC62828) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                Text(
                    text = "Latest Score: ${profile.latestScorePercentage?.toInt()?.let { "$it%" } ?: "N/A"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                Text(
                    text = "Trend: ${profile.performanceTrend.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
            }

            if (profile.weakTopics.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Gaps:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    profile.weakTopics.forEach { topic ->
                        Surface(
                            color = Color(0xFFFFEBEE),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = topic,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFC62828)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(8.dp))

            // Action
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                if (existingPlan != null) {
                    OutlinedButton(
                        onClick = onViewPlan,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("View Plan (${existingPlan.status.replace("_", " ").replaceFirstChar { it.uppercase() }})")
                    }
                } else {
                    Button(
                        onClick = onGeneratePlan,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("⚡ Generate AI Recovery Plan")
                    }
                }
            }
        }
    }
}

@Composable
fun RecoveryPlanSummaryCard(
    plan: RecoveryPlan,
    onClick: () -> Unit
) {
    val completedCount = plan.tasks.count { it.isCompleted }
    val totalCount = plan.tasks.size
    val progress = if (totalCount > 0) completedCount.toFloat() / totalCount else 0f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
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
                    Text(
                        text = plan.studentName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${plan.identifiedGaps.size} identified topic gap(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }

                val (badgeBg, badgeColor, statusLabel) = when (plan.status) {
                    "reassessed" -> Triple(Color(0xFFE8F5E9), Color(0xFF2E7D32), "Reassessed")
                    "completed" -> Triple(Color(0xFFE8F5E9), Color(0xFF2E7D32), "Completed")
                    "in_progress" -> Triple(Color(0xFFE3F2FD), Color(0xFF1565C0), "In Progress")
                    else -> Triple(Color(0xFFFFF3E0), Color(0xFFE65100), "Pending Review")
                }

                Surface(color = badgeBg, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = statusLabel,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Before vs After pill if reassessed
            if (plan.postInterventionScore != null) {
                val pre = plan.preInterventionScore.toInt()
                val post = plan.postInterventionScore.toInt()
                val delta = post - pre

                Surface(
                    color = if (delta >= 0) Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Pre-Intervention: $pre% → Post: $post%",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "${if (delta >= 0) "+$delta" else "$delta"}% Delta",
                            fontWeight = FontWeight.Bold,
                            color = if (delta >= 0) Color(0xFF2E7D32) else Color(0xFFC62828),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Tasks Progress
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Study Tasks: $completedCount of $totalCount done",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}
