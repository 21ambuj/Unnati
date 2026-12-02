package com.shrishtiias.studentmanager.domain.repository

import com.shrishtiias.studentmanager.domain.model.AppNotification
import kotlinx.coroutines.flow.Flow

interface NotificationRepository {
    fun getNotifications(
        userUid: String,
        userRole: String,
        sectionIds: List<String>,
        isSuperAdmin: Boolean = false,
        extraRecipientIds: Set<String> = emptySet()
    ): Flow<List<AppNotification>>

    suspend fun sendNotification(notification: AppNotification)
    suspend fun markAsRead(notificationId: String, userUid: String)
    suspend fun markAllAsRead(notificationIds: List<String>, userUid: String)
}
