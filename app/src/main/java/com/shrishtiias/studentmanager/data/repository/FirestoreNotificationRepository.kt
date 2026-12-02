package com.shrishtiias.studentmanager.data.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.shrishtiias.studentmanager.domain.model.AppNotification
import com.shrishtiias.studentmanager.domain.repository.NotificationRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class FirestoreNotificationRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) : NotificationRepository {

    private val notificationsCol get() = firestore.collection("notifications")

    override fun getNotifications(
        userUid: String,
        userRole: String,
        sectionIds: List<String>,
        isSuperAdmin: Boolean,
        extraRecipientIds: Set<String>
    ): Flow<List<AppNotification>> = callbackFlow {
        if (userUid.isBlank()) {
            trySend(emptyList())
            awaitClose {}
            return@callbackFlow
        }

        val listener = notificationsCol
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(60)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("NotifRepo", "Error listening to notifications", error)
                    return@addSnapshotListener
                }
                val secSet = sectionIds.filter { it.isNotBlank() }.toSet()
                val recipientTargets = (extraRecipientIds + userUid).filter { it.isNotBlank() }.toSet()
                val items = snapshot?.documents?.mapNotNull { doc ->
                    val n = doc.toObject(AppNotification::class.java) ?: return@mapNotNull null
                    n.copy(id = doc.id)
                }?.filter { n ->
                    if (n.senderId == userUid) return@filter false
                    if (n.recipientId.isNotBlank()) {
                        return@filter recipientTargets.contains(n.recipientId)
                    }
                    val roleMatches = n.targetRole.isBlank() ||
                        n.targetRole.equals(userRole, ignoreCase = true) ||
                        (isSuperAdmin && n.targetRole.equals("Faculty", ignoreCase = true))
                    val sectionMatches = n.sectionId.isBlank() ||
                        isSuperAdmin ||
                        secSet.contains(n.sectionId)
                    roleMatches && sectionMatches
                } ?: emptyList()

                trySend(items)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun sendNotification(notification: AppNotification) {
        try {
            val docRef = notificationsCol.document()
            val payload = notification.copy(
                id = docRef.id,
                timestamp = System.currentTimeMillis()
            )
            docRef.set(payload).await()
        } catch (e: Exception) {
            android.util.Log.w("NotifRepo", "Failed to send notification: ${e.message}")
        }
    }

    override suspend fun markAsRead(notificationId: String, userUid: String) {
        if (notificationId.isBlank() || userUid.isBlank()) return
        try {
            notificationsCol.document(notificationId)
                .update("readBy", FieldValue.arrayUnion(userUid))
                .await()
        } catch (_: Exception) {}
    }

    override suspend fun markAllAsRead(notificationIds: List<String>, userUid: String) {
        if (notificationIds.isEmpty() || userUid.isBlank()) return
        try {
            val batch = firestore.batch()
            notificationIds.take(40).forEach { id ->
                batch.update(notificationsCol.document(id), "readBy", FieldValue.arrayUnion(userUid))
            }
            batch.commit().await()
        } catch (_: Exception) {}
    }
}
