package com.shrishtiias.studentmanager.domain.model

import com.google.firebase.firestore.PropertyName

data class BatchDiscussionMessage(
    val id: String = "",
    val sectionId: String = "",
    val sectionName: String = "",
    val senderId: String = "",
    val senderName: String = "Faculty",
    val senderRole: String = "Faculty", // "Faculty" or "Student"
    val content: String = "",
    val topic: String = "General",
    val timestamp: Long = System.currentTimeMillis(),
    @get:PropertyName("isPinned")
    val isPinned: Boolean = false,
    @get:PropertyName("isDoubt")
    val isDoubt: Boolean = false,
    val aiAnswer: String = "",
    val facultyReply: String = "",
    val facultyReplyAuthor: String = "",
    val facultyReplyTime: Long = 0L,
    // P9: Follow-up threads, Ask Faculty, Annotations
    @get:PropertyName("askFacultyFlag")
    val askFacultyFlag: Boolean = false,
    val annotation: String = "", // "", "resolved", "important", "review", "incorrect"
    val replyToMessageId: String = "",
    val replyToContent: String = "",
    val replyToSenderName: String = "",
    @get:PropertyName("isEdited")
    val isEdited: Boolean = false
) {
    val checkIsDoubt: Boolean
        get() = isDoubt || topic.equals("Doubt", ignoreCase = true)

    val checkIsPinned: Boolean
        get() = isPinned

    val isFollowUp: Boolean
        get() = replyToMessageId.isNotBlank()
}
