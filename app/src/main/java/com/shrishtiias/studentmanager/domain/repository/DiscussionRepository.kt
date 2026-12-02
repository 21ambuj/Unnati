package com.shrishtiias.studentmanager.domain.repository

import com.shrishtiias.studentmanager.domain.model.BatchDiscussionMessage
import kotlinx.coroutines.flow.Flow

interface DiscussionRepository {
    fun getMessages(sectionId: String): Flow<List<BatchDiscussionMessage>>
    suspend fun sendMessage(message: BatchDiscussionMessage): Result<String>
    suspend fun editMessage(messageId: String, sectionId: String, newContent: String): Result<Unit>
    suspend fun togglePinMessage(messageId: String, sectionId: String, isPinned: Boolean): Result<Unit>
    suspend fun deleteMessage(messageId: String, sectionId: String): Result<Unit>
    suspend fun resolveDoubtWithAi(messageId: String, sectionId: String, doubtText: String, topic: String): Result<String>
    suspend fun replyToDoubt(messageId: String, sectionId: String, facultyReply: String, facultyAuthor: String): Result<Unit>
    fun getBatchAiDoubtSetting(sectionId: String): Flow<Boolean>
    suspend fun setBatchAiDoubtSetting(sectionId: String, enabled: Boolean): Result<Unit>
    fun getBatchStudentChatSetting(sectionId: String): Flow<Boolean>
    suspend fun setBatchStudentChatSetting(sectionId: String, enabled: Boolean): Result<Unit>
    suspend fun setAskFacultyFlag(messageId: String, sectionId: String, flag: Boolean): Result<Unit>
    suspend fun annotateDoubt(messageId: String, sectionId: String, annotation: String): Result<Unit>
}
