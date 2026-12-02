package com.shrishtiias.studentmanager.domain.model

data class RecoveryTask(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val priority: String = "medium", // "high" | "medium" | "low"
    val isCompleted: Boolean = false
)

data class RecoveryPlan(
    val id: String = "",
    val studentId: String = "",
    val sectionId: String = "",
    val studentName: String = "",
    val identifiedGaps: List<String> = emptyList(),
    val evidence: List<String> = emptyList(),
    val summary: String = "",
    val tasks: List<RecoveryTask> = emptyList(),
    val teacherApproved: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val targetDate: Long = System.currentTimeMillis() + (7L * 24 * 60 * 60 * 1000), // 7 days default
    val status: String = "pending", // "pending" | "in_progress" | "completed" | "reassessed"
    val preInterventionScore: Double = 0.0,
    val postInterventionScore: Double? = null,
    val followUpAssessmentId: String? = null
)
