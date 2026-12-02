package com.shrishtiias.studentmanager.domain.model

enum class AttendanceStatus(val value: String, val label: String) {
    UNMARKED("unmarked", "Not Marked"),
    PRESENT("present", "Present"),
    ABSENT("absent", "Absent"),
    LATE("late", "Late"),
    EXCUSED("excused", "Excused");

    companion object {
        fun fromValue(value: String): AttendanceStatus =
            entries.find { it.value.equals(value, ignoreCase = true) } ?: UNMARKED
    }
}

data class AttendanceSession(
    val id: String = "",
    val sectionId: String = "",
    val date: Long = System.currentTimeMillis(),
    val createdBy: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val status: String = "completed",
    // Map of studentId -> "present" | "absent" | "late" | "excused"
    val records: Map<String, String> = emptyMap()
)

data class AssessmentTopic(
    val topicId: String = "",
    val name: String = "",
    val maxMarks: Double = 0.0
)

data class Assessment(
    val id: String = "",
    val sectionId: String = "",
    val title: String = "",
    val subject: String = "",
    val topics: List<AssessmentTopic> = emptyList(),
    val maxMarks: Double = 0.0,
    val assessmentDate: Long = System.currentTimeMillis(),
    val createdBy: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class TopicScore(
    val obtained: Double = 0.0,
    val maximum: Double = 0.0
)

data class AssessmentResult(
    val id: String = "",
    val assessmentId: String = "",
    val studentId: String = "",
    val totalMarks: Double = 0.0,
    val maximumMarks: Double = 0.0,
    // Map of topicId -> TopicScore
    val topicScores: Map<String, TopicScore> = emptyMap(),
    val recordedAt: Long = System.currentTimeMillis()
)
