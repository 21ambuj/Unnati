package com.shrishtiias.studentmanager.ui.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shrishtiias.studentmanager.domain.model.AppNotification
import com.shrishtiias.studentmanager.domain.model.AppUser
import com.shrishtiias.studentmanager.domain.repository.AuthRepository
import com.shrishtiias.studentmanager.domain.repository.NotificationRepository
import com.shrishtiias.studentmanager.domain.repository.StudentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val notificationRepository: NotificationRepository,
    authRepository: AuthRepository,
    studentRepository: StudentRepository
) : ViewModel() {

    val currentUser: StateFlow<AppUser?> = authRepository.currentUser
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    private val seenLiveIds = mutableSetOf<String>()
    private val _latestLiveNotification = MutableStateFlow<AppNotification?>(null)
    val latestLiveNotification: StateFlow<AppNotification?> = _latestLiveNotification.asStateFlow()

    val notifications: StateFlow<List<AppNotification>> = combine(
        currentUser,
        studentRepository.getSections()
    ) { user, sections ->
        Pair(user, sections)
    }.flatMapLatest { (user, sections) ->
        if (user == null || user.uid.isBlank()) {
            flowOf(emptyList())
        } else {
            val isStudent = user.role.equals("Student", ignoreCase = true)
            val sectionIds = if (isStudent) {
                (user.enrolledBatches.map { it.sectionId } + user.enrolledSectionId)
                    .filter { it.isNotBlank() }
                    .distinct()
            } else {
                sections.map { it.id }.filter { it.isNotBlank() }.distinct()
            }
            val extraRecipientIds = setOfNotNull(user.studentProfileId.takeIf { it.isNotBlank() })
            var initialSnapshotProcessed = false

            notificationRepository.getNotifications(
                userUid = user.uid,
                userRole = user.role,
                sectionIds = sectionIds,
                isSuperAdmin = user.isSuperAdmin,
                extraRecipientIds = extraRecipientIds
            ).onEach { list ->
                if (!initialSnapshotProcessed) {
                    initialSnapshotProcessed = true
                    list.forEach { seenLiveIds.add(it.id) }
                } else {
                    val newestUnread = list.firstOrNull {
                        it.id.isNotBlank() && !seenLiveIds.contains(it.id) && !it.isReadBy(user.uid)
                    }
                    list.forEach { if (it.id.isNotBlank()) seenLiveIds.add(it.id) }
                    if (newestUnread != null) {
                        _latestLiveNotification.value = newestUnread
                    }
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val unreadCount: StateFlow<Int> = combine(notifications, currentUser) { list, user ->
        val uid = user?.uid.orEmpty()
        if (uid.isBlank()) 0 else list.count { !it.isReadBy(uid) }
    }.stateIn(viewModelScope, SharingStarted.Lazily, 0)

    fun markAsRead(notificationId: String) {
        val uid = currentUser.value?.uid ?: return
        viewModelScope.launch {
            notificationRepository.markAsRead(notificationId, uid)
        }
    }

    fun markAllAsRead() {
        val uid = currentUser.value?.uid ?: return
        val unreadIds = notifications.value.filter { !it.isReadBy(uid) }.map { it.id }
        if (unreadIds.isEmpty()) return
        viewModelScope.launch {
            notificationRepository.markAllAsRead(unreadIds, uid)
        }
    }

    fun dismissLiveBanner() {
        _latestLiveNotification.value = null
    }
}
