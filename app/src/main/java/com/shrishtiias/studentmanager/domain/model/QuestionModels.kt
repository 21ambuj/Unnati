package com.shrishtiias.studentmanager.domain.model

data class GeneratedQuestion(
    val id: String = "",
    val questionText: String = "",
    val options: List<String> = emptyList(),
    val correctAnswerIndex: Int = 0,
    val explanation: String = "",
    val topic: String = "",
    val difficulty: String = "medium", // "easy" | "medium" | "hard"
    val questionType: String = "MCQ"   // "MCQ" | "SHORT_ANSWER"
)

data class QuestionSet(
    val id: String = "",
    val sectionId: String = "",
    val title: String = "",
    val subject: String = "",
    val topic: String = "",
    val difficulty: String = "medium",
    val questions: List<GeneratedQuestion> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val createdBy: String = ""
)
