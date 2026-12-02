package com.shrishtiias.studentmanager.domain.model

data class AppNotification(
    val id: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = "GENERAL", // DOUBT, FACULTY_REPLY, ASSESSMENT, MARKS, ATTENDANCE, RECOVERY, CHAT_LOCK
    val sectionId: String = "",
    val sectionName: String = "",
    val recipientId: String = "", // Non-blank for 1-to-1 notifications
    val targetRole: String = "",  // "Student", "Faculty", or "" for all members
    val senderId: String = "",
    val senderName: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val readBy: List<String> = emptyList()
) {
    fun isReadBy(uid: String): Boolean = uid.isNotBlank() && readBy.contains(uid)
}
