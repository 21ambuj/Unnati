package com.shrishtiias.studentmanager.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.shrishtiias.studentmanager.domain.engine.AiDoubtEngine
import com.shrishtiias.studentmanager.domain.model.AppNotification
import com.shrishtiias.studentmanager.domain.model.BatchDiscussionMessage
import com.shrishtiias.studentmanager.domain.repository.DiscussionRepository
import com.shrishtiias.studentmanager.domain.repository.NotificationRepository
import com.shrishtiias.studentmanager.domain.repository.SettingsRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class FirestoreDiscussionRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val settingsRepository: SettingsRepository,
    private val notificationRepository: NotificationRepository
) : DiscussionRepository {

    private val userId: String
        get() = auth.currentUser?.uid ?: throw IllegalStateException("User must be logged in")

    private val discussionsCol get() = firestore.collection("discussions")

    override fun getMessages(sectionId: String): Flow<List<BatchDiscussionMessage>> = callbackFlow {
        val listener = discussionsCol
            .whereEqualTo("sectionId", sectionId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("DiscussionRepo", "Error listening to discussions", error)
                    return@addSnapshotListener
                }
                val messages = snapshot?.documents?.mapNotNull { doc ->
                    val msg = doc.toObject(BatchDiscussionMessage::class.java)
                    val docIsDoubt = doc.getBoolean("isDoubt") ?: doc.getBoolean("doubt") ?: false
                    val docIsPinned = doc.getBoolean("isPinned") ?: doc.getBoolean("pinned") ?: false
                    val docTopic = doc.getString("topic") ?: ""
                    val finalIsDoubt = docIsDoubt || docTopic.equals("Doubt", ignoreCase = true)
                    val fReply = doc.getString("facultyReply") ?: msg?.facultyReply.orEmpty()
                    val fAuthor = doc.getString("facultyReplyAuthor") ?: msg?.facultyReplyAuthor.orEmpty()
                    val fTime = doc.getLong("facultyReplyTime") ?: msg?.facultyReplyTime ?: 0L
                    val docIsEdited = doc.getBoolean("isEdited") ?: doc.getBoolean("edited") ?: (msg?.isEdited == true)
                    msg?.copy(
                        id = doc.id,
                        isDoubt = finalIsDoubt,
                        isPinned = docIsPinned,
                        isEdited = docIsEdited,
                        facultyReply = fReply,
                        facultyReplyAuthor = fAuthor,
                        facultyReplyTime = fTime
                    )
                }?.distinctBy { it.id }?.sortedBy { it.timestamp } ?: emptyList()
                trySend(messages)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun sendMessage(message: BatchDiscussionMessage): Result<String> {
        return try {
            val docRef = discussionsCol.document()
            val isDoubtVal = message.checkIsDoubt
            val isPinnedVal = message.checkIsPinned
            val newMsg = message.copy(
                id = docRef.id,
                isDoubt = isDoubtVal,
                isPinned = isPinnedVal
            )
            docRef.set(newMsg).await()
            docRef.update(
                mapOf(
                    "isDoubt" to isDoubtVal,
                    "doubt" to isDoubtVal,
                    "isPinned" to isPinnedVal,
                    "pinned" to isPinnedVal
                )
            ).await()

            if (message.senderRole == "Student" && AiDoubtEngine.isAcademicDoubt(message.content, message.sectionName)) {
                notificationRepository.sendNotification(
                    AppNotification(
                        title = "New Doubt in ${message.sectionName.ifBlank { "Batch" }}",
                        message = "${message.senderName}: ${message.content.take(90)}",
                        type = "DOUBT",
                        sectionId = message.sectionId,
                        sectionName = message.sectionName,
                        targetRole = "Faculty",
                        senderId = message.senderId,
                        senderName = message.senderName
                    )
                )
            }
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
   
    override suspend fun editMessage(messageId: String, sectionId: String, newContent: String): Result<Unit> {
        return try {
            discussionsCol.document(messageId)
                .update(
                    mapOf(
                        "content" to newContent.trim(),
                        "isEdited" to true
                    )
                ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun togglePinMessage(messageId: String, sectionId: String, isPinned: Boolean): Result<Unit> {
        return try {
            discussionsCol.document(messageId)
                .update(
                    mapOf(
                        "pinned" to isPinned,
                        "isPinned" to isPinned
                    )
                ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteMessage(messageId: String, sectionId: String): Result<Unit> {
        return try {
            discussionsCol.document(messageId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun resolveDoubtWithAi(messageId: String, sectionId: String, doubtText: String, topic: String): Result<String> {
        return try {
            var apiKey = settingsRepository.geminiApiKey.value
            if (apiKey.isBlank()) {
                try {
                    val configSnap = firestore.collection("app_config").document("ai").get().await()
                    val remoteKey = configSnap.getString("geminiApiKey").orEmpty()
                    if (remoteKey.isNotBlank()) {
                        apiKey = remoteKey
                        settingsRepository.setGeminiApiKey(remoteKey)
                    }
                } catch (_: Exception) {}
            }
            val aiExplanation = AiDoubtEngine.explainDoubt(doubtText, topic, apiKey)
            if (aiExplanation.isNotBlank()) {
                discussionsCol.document(messageId)
                    .update(
                        mapOf(
                            "aiAnswer" to aiExplanation,
                            "doubt" to true,
                            "isDoubt" to true
                        )
                    ).await()
            }
            Result.success(aiExplanation)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun replyToDoubt(
        messageId: String,
        sectionId: String,
        facultyReply: String,
        facultyAuthor: String
    ): Result<Unit> {
        return try {
            discussionsCol.document(messageId)
                .update(
                    mapOf(
                        "facultyReply" to facultyReply,
                        "facultyReplyAuthor" to facultyAuthor,
                        "facultyReplyTime" to System.currentTimeMillis()
                    )
                ).await()

            try {
                val msgSnap = discussionsCol.document(messageId).get().await()
                val recipientUid = msgSnap.getString("senderId").orEmpty()
                val secName = msgSnap.getString("sectionName").orEmpty()
                notificationRepository.sendNotification(
                    AppNotification(
                        title = "Faculty Verified Answer",
                        message = "$facultyAuthor answered your doubt in ${secName.ifBlank { "your batch" }}: ${facultyReply.take(80)}",
                        type = "FACULTY_REPLY",
                        sectionId = sectionId,
                        sectionName = secName,
                        recipientId = recipientUid,
                        targetRole = "Student",
                        senderId = auth.currentUser?.uid.orEmpty(),
                        senderName = facultyAuthor
                    )
                )
            } catch (_: Exception) {}

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun getBatchAiDoubtSetting(sectionId: String): Flow<Boolean> = callbackFlow {
        val listener = firestore.collection("batch_ai_settings").document(sectionId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("DiscussionRepo", "Error listening to batch AI settings", error)
                    return@addSnapshotListener
                }
                // Default to true if not explicitly disabled by teacher
                val isEnabled = snapshot?.getBoolean("enabled") ?: true
                trySend(isEnabled)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun setBatchAiDoubtSetting(sectionId: String, enabled: Boolean): Result<Unit> {
        return try {
            firestore.collection("batch_ai_settings").document(sectionId)
                .set(
                    mapOf(
                        "sectionId" to sectionId,
                        "enabled" to enabled,
                        "updatedBy" to (auth.currentUser?.uid ?: ""),
                        "updatedAt" to System.currentTimeMillis()
                    ),
                    com.google.firebase.firestore.SetOptions.merge()
                ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun getBatchStudentChatSetting(sectionId: String): Flow<Boolean> = callbackFlow {
        val listener = firestore.collection("batch_ai_settings").document(sectionId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("DiscussionRepo", "Error listening to student chat lock", error)
                    return@addSnapshotListener
                }
                val isEnabled = snapshot?.getBoolean("studentChatEnabled") ?: true
                trySend(isEnabled)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun setBatchStudentChatSetting(sectionId: String, enabled: Boolean): Result<Unit> {
        return try {
            firestore.collection("batch_ai_settings").document(sectionId)
                .set(
                    mapOf(
                        "sectionId" to sectionId,
                        "studentChatEnabled" to enabled,
                        "updatedBy" to (auth.currentUser?.uid ?: ""),
                        "updatedAt" to System.currentTimeMillis()
                    ),
                    com.google.firebase.firestore.SetOptions.merge()
                ).await()

            notificationRepository.sendNotification(
                AppNotification(
                    title = if (enabled) "AskD Doubt Chat Unlocked" else "AskD Chat Paused by Faculty",
                    message = if (enabled) "You can now post new doubts in AskD." else "Teacher enabled read-only mode in AskD.",
                    type = "CHAT_LOCK",
                    sectionId = sectionId,
                    targetRole = "Student",
                    senderId = auth.currentUser?.uid.orEmpty()
                )
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun setAskFacultyFlag(messageId: String, sectionId: String, flag: Boolean): Result<Unit> {
        return try {
            discussionsCol.document(messageId)
                .update(mapOf("askFacultyFlag" to flag)).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun annotateDoubt(messageId: String, sectionId: String, annotation: String): Result<Unit> {
        return try {
            discussionsCol.document(messageId)
                .update(mapOf("annotation" to annotation)).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
