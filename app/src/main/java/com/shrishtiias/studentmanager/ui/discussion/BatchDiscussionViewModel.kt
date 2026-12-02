package com.shrishtiias.studentmanager.ui.discussion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shrishtiias.studentmanager.domain.engine.AiDoubtEngine
import com.shrishtiias.studentmanager.domain.model.BatchDiscussionMessage
import com.shrishtiias.studentmanager.domain.model.Section
import com.shrishtiias.studentmanager.domain.repository.AuthRepository
import com.shrishtiias.studentmanager.domain.repository.DiscussionRepository
import com.shrishtiias.studentmanager.domain.repository.StudentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BatchDiscussionViewModel @Inject constructor(
    private val discussionRepository: DiscussionRepository,
    private val studentRepository: StudentRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    val currentUser = authRepository.currentUser
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    val sections: StateFlow<List<Section>> = combine(studentRepository.getSections(), currentUser) { facultySections, user ->
        if (user?.role == "Student") {
            val list = user.enrolledBatches.map {
                Section(
                    id = it.sectionId,
                    name = it.sectionName,
                    startTime = it.startTime,
                    endTime = it.endTime,
                    startDate = it.startDate,
                    endDate = it.endDate,
                    assignedFacultyId = it.facultyId,
                    assignedFacultyName = it.assignedFacultyName,
                    assignedFacultyEmail = it.assignedFacultyEmail
                )
            }.toMutableList()
            if (list.isEmpty() && !user.enrolledSectionId.isNullOrBlank()) {
                list.add(Section(id = user.enrolledSectionId, name = user.enrolledSectionName.ifBlank { "Enrolled Batch" }))
            }
            list
        } else if (user?.isSuperAdmin == true) {
            facultySections // Super Admin has complete master access to all institute batches (including archived audit discussions)
        } else {
            facultySections.filter { !it.isArchived } // Teachers only see their active assigned batches
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _selectedSection = MutableStateFlow<Section?>(null)
    val selectedSection: StateFlow<Section?> = _selectedSection.asStateFlow()

    private val _isInsideBatchRoom = MutableStateFlow(false)
    val isInsideBatchRoom: StateFlow<Boolean> = _isInsideBatchRoom.asStateFlow()

    init {
        viewModelScope.launch {
            combine(sections, currentUser) { sectionList, user ->
                Pair(sectionList, user)
            }.collect { (sectionList, user) ->
                if (sectionList.isEmpty()) {
                    _selectedSection.value = null
                    _isInsideBatchRoom.value = false
                } else if (_selectedSection.value == null || !sectionList.any { it.id == _selectedSection.value?.id }) {
                    if (user?.role == "Student" && !user.enrolledSectionId.isNullOrBlank()) {
                        val matching = sectionList.find { it.id == user.enrolledSectionId }
                        _selectedSection.value = matching ?: sectionList.first()
                    } else {
                        _selectedSection.value = sectionList.first()
                    }
                } else {
                    // Refresh selected section metadata when sections flow updates
                    val updated = sectionList.find { it.id == _selectedSection.value?.id }
                    if (updated != null) _selectedSection.value = updated
                }
            }
        }
    }

    private val _isLoadingMessages = MutableStateFlow(false)
    val isLoadingMessages: StateFlow<Boolean> = _isLoadingMessages.asStateFlow()

    val messages: StateFlow<List<BatchDiscussionMessage>> = _selectedSection
        .flatMapLatest { section ->
            if (section == null) {
                _isLoadingMessages.value = false
                flowOf(emptyList())
            } else {
                _isLoadingMessages.value = true
                flow {
                    emit(emptyList()) // Immediately clear old batch messages to eliminate overlap
                    emitAll(
                        discussionRepository.getMessages(section.id)
                            .onEach { _isLoadingMessages.value = false }
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val isBatchAiEnabled: StateFlow<Boolean> = _selectedSection
        .flatMapLatest { section ->
            if (section == null) flowOf(true)
            else discussionRepository.getBatchAiDoubtSetting(section.id)
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    val isStudentChatEnabled: StateFlow<Boolean> = _selectedSection
        .flatMapLatest { section ->
            if (section == null) flowOf(true)
            else discussionRepository.getBatchStudentChatSetting(section.id)
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    private val _isResolvingAi = MutableStateFlow<String?>(null)
    val isResolvingAi: StateFlow<String?> = _isResolvingAi.asStateFlow()

    private val _aiStatusMessage = MutableStateFlow<String?>(null)
    val aiStatusMessage: StateFlow<String?> = _aiStatusMessage.asStateFlow()

    private val _replyingToMessage = MutableStateFlow<BatchDiscussionMessage?>(null)
    val replyingToMessage: StateFlow<BatchDiscussionMessage?> = _replyingToMessage.asStateFlow()

    fun setReplyingTo(message: BatchDiscussionMessage?) {
        _replyingToMessage.value = message
    }

    fun clearAiStatusMessage() {
        _aiStatusMessage.value = null
    }

    fun selectSection(section: Section) {
        if (_selectedSection.value?.id != section.id) {
            _isLoadingMessages.value = true
        }
        _selectedSection.value = section
        _replyingToMessage.value = null
        _aiStatusMessage.value = null
    }

    fun enterBatchRoom(section: Section) {
        if (_selectedSection.value?.id != section.id) {
            _isLoadingMessages.value = true
        }
        _selectedSection.value = section
        _replyingToMessage.value = null
        _aiStatusMessage.value = null
        _isInsideBatchRoom.value = true
    }

    fun exitBatchRoom() {
        _isInsideBatchRoom.value = false
        _replyingToMessage.value = null
        _aiStatusMessage.value = null
    }

    fun toggleBatchAiDoubtSolver(enabled: Boolean) {
        val currentSec = _selectedSection.value ?: return
        if (currentUser.value?.role != "Faculty") return // Only faculty can manage batch AI mode
        viewModelScope.launch {
            discussionRepository.setBatchAiDoubtSetting(currentSec.id, enabled)
        }
    }

    fun toggleStudentChatEnabled(enabled: Boolean) {
        val currentSec = _selectedSection.value ?: return
        if (currentUser.value?.role != "Faculty") return
        viewModelScope.launch {
            discussionRepository.setBatchStudentChatSetting(currentSec.id, enabled)
        }
    }

    fun sendMessage(
        content: String,
        topic: String = "General",
        isPinned: Boolean = false,
        isDoubt: Boolean = false,
        askFaculty: Boolean = false,
        replyTo: BatchDiscussionMessage? = _replyingToMessage.value,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val currentSec = _selectedSection.value ?: return
        if (content.isBlank()) return

        val user = currentUser.value
        val senderRole = if (user?.role == "Student") "Student" else "Faculty"
        if (senderRole == "Student" && !isStudentChatEnabled.value) {
            onComplete(false)
            return
        }
        val fallbackName = if (senderRole == "Student") "Student" else "Faculty Admin"
        val senderName = user?.name?.ifBlank { fallbackName } ?: fallbackName
        val shouldAiResolve = isDoubt &&
            isBatchAiEnabled.value &&
            AiDoubtEngine.isAcademicDoubt(content, currentSec.name)

        val newMsg = BatchDiscussionMessage(
            sectionId = currentSec.id,
            sectionName = currentSec.name,
            senderId = user?.uid ?: "",
            senderName = senderName,
            senderRole = senderRole,
            content = content.trim(),
            topic = topic.ifBlank { "General" },
            timestamp = System.currentTimeMillis(),
            isPinned = if (senderRole == "Student") false else isPinned,
            isDoubt = isDoubt,
            askFacultyFlag = if (isDoubt && senderRole == "Student") askFaculty else false,
            replyToMessageId = replyTo?.id.orEmpty(),
            replyToContent = replyTo?.content?.take(140).orEmpty(),
            replyToSenderName = replyTo?.senderName.orEmpty()
        )

        viewModelScope.launch {
            val result = discussionRepository.sendMessage(newMsg)
            val docId = result.getOrNull()
            if (result.isSuccess) {
                _replyingToMessage.value = null
            }
            onComplete(result.isSuccess)

            if (result.isSuccess && shouldAiResolve && !docId.isNullOrBlank()) {
                launch {
                    _isResolvingAi.value = docId
                    _aiStatusMessage.value = null
                    val promptText = if (replyTo != null && replyTo.content.isNotBlank()) {
                        "Follow-up question on '${replyTo.content.take(150)}': ${content.trim()}"
                    } else {
                        content.trim()
                    }
                    val aiRes = discussionRepository.resolveDoubtWithAi(
                        messageId = docId,
                        sectionId = currentSec.id,
                        doubtText = promptText,
                        topic = currentSec.name
                    )
                    if (aiRes.isFailure) {
                        _aiStatusMessage.value = "AI response delayed: ${aiRes.exceptionOrNull()?.localizedMessage ?: "Please retry"}"
                    }
                    _isResolvingAi.value = null
                }
            }
        }
    }

    fun resolveDoubtWithAi(message: BatchDiscussionMessage) {
        val currentSec = _selectedSection.value ?: return
        viewModelScope.launch {
            _isResolvingAi.value = message.id
            _aiStatusMessage.value = null
            val promptText = if (message.isFollowUp && message.replyToContent.isNotBlank()) {
                "Follow-up question on '${message.replyToContent.take(150)}': ${message.content}"
            } else {
                message.content
            }
            val aiRes = discussionRepository.resolveDoubtWithAi(
                messageId = message.id,
                sectionId = currentSec.id,
                doubtText = promptText,
                topic = currentSec.name
            )
            if (aiRes.isFailure) {
                _aiStatusMessage.value = "AI response failed: ${aiRes.exceptionOrNull()?.localizedMessage ?: "Check connection"}"
            } else if (aiRes.getOrNull().isNullOrBlank()) {
                _aiStatusMessage.value = "AI only answers educational & curriculum doubts."
            }
            _isResolvingAi.value = null
        }
    }

    fun toggleAskFaculty(message: BatchDiscussionMessage) {
        val currentSec = _selectedSection.value ?: return
        viewModelScope.launch {
            discussionRepository.setAskFacultyFlag(
                messageId = message.id,
                sectionId = currentSec.id,
                flag = !message.askFacultyFlag
            )
        }
    }

    fun annotateDoubt(message: BatchDiscussionMessage, annotation: String) {
        val currentSec = _selectedSection.value ?: return
        if (currentUser.value?.role != "Faculty") return
        val nextAnnotation = if (message.annotation == annotation) "" else annotation
        viewModelScope.launch {
            discussionRepository.annotateDoubt(
                messageId = message.id,
                sectionId = currentSec.id,
                annotation = nextAnnotation
            )
        }
    }

    fun togglePin(message: BatchDiscussionMessage) {
        val currentSec = _selectedSection.value ?: return
        viewModelScope.launch {
            discussionRepository.togglePinMessage(
                messageId = message.id,
                sectionId = currentSec.id,
                isPinned = !message.isPinned
            )
        }
    }

    fun replyToDoubt(message: BatchDiscussionMessage, replyText: String, onComplete: (Boolean) -> Unit = {}) {
        val currentSec = _selectedSection.value ?: return
        if (replyText.isBlank()) return
        val user = currentUser.value
        val facultyName = user?.name?.ifBlank { "Faculty In-Charge" } ?: "Faculty In-Charge"
        viewModelScope.launch {
            val res = discussionRepository.replyToDoubt(
                messageId = message.id,
                sectionId = currentSec.id,
                facultyReply = replyText.trim(),
                facultyAuthor = facultyName
            )
            onComplete(res.isSuccess)
        }
    }

    fun editMessage(message: BatchDiscussionMessage, newContent: String, onComplete: (Boolean) -> Unit = {}) {
        val currentSec = _selectedSection.value ?: return
        val user = currentUser.value ?: return
        val cleanText = newContent.trim()
        if (cleanText.isBlank() || message.senderId != user.uid) {
            onComplete(false)
            return
        }
        viewModelScope.launch {
            val res = discussionRepository.editMessage(message.id, currentSec.id, cleanText)
            onComplete(res.isSuccess)
        }
    }

    fun deleteMessage(message: BatchDiscussionMessage) {
        val currentSec = _selectedSection.value ?: return
        val user = currentUser.value ?: return
        val canDelete = user.role == "Faculty" || message.senderId == user.uid
        if (!canDelete) return
        viewModelScope.launch {
            discussionRepository.deleteMessage(message.id, currentSec.id)
        }
    }
}
