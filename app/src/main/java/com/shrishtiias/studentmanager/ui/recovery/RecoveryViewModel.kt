package com.shrishtiias.studentmanager.ui.recovery

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shrishtiias.studentmanager.domain.engine.AcademicIntelligenceEngine
import com.shrishtiias.studentmanager.domain.engine.AcademicRiskLevel
import com.shrishtiias.studentmanager.domain.engine.AiLearningRecoveryEngine
import com.shrishtiias.studentmanager.domain.engine.StudentAcademicProfile
import com.shrishtiias.studentmanager.domain.model.Assessment
import com.shrishtiias.studentmanager.domain.model.AssessmentResult
import com.shrishtiias.studentmanager.domain.model.AttendanceSession
import com.shrishtiias.studentmanager.domain.model.RecoveryPlan
import com.shrishtiias.studentmanager.domain.model.RecoveryTask
import com.shrishtiias.studentmanager.domain.model.Student
import com.shrishtiias.studentmanager.domain.repository.AcademicRepository
import com.shrishtiias.studentmanager.domain.repository.RecoveryRepository
import com.shrishtiias.studentmanager.domain.repository.StudentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

sealed interface RecoveryActionState {
    data object Idle : RecoveryActionState
    data object Loading : RecoveryActionState
    data class Success(val message: String) : RecoveryActionState
    data class Error(val message: String) : RecoveryActionState
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class RecoveryViewModel @Inject constructor(
    private val recoveryRepository: RecoveryRepository,
    private val academicRepository: AcademicRepository,
    private val studentRepository: StudentRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val sectionId: String = savedStateHandle.get<String>("sectionId") ?: ""
    val planId: String = savedStateHandle.get<String>("planId") ?: ""

    val students: StateFlow<List<Student>> = studentRepository.getStudentsBySection(sectionId)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val sessions: StateFlow<List<AttendanceSession>> = academicRepository.getAttendanceSessions(sectionId)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val assessments: StateFlow<List<Assessment>> = academicRepository.getAssessments(sectionId)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // All results across assessments in this section
    val allResults: StateFlow<List<AssessmentResult>> = assessments.flatMapLatest { assessmentList ->
        if (assessmentList.isEmpty()) {
            flowOf(emptyList())
        } else {
            val flows = assessmentList.map { academicRepository.getResultsForAssessment(it.id) }
            combine(flows) { arrays -> arrays.flatMap { it } }
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val plans: StateFlow<List<RecoveryPlan>> = recoveryRepository.getRecoveryPlansForSection(sectionId)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val currentPlan: StateFlow<RecoveryPlan?> = if (planId.isNotBlank()) {
        recoveryRepository.getRecoveryPlan(planId)
            .stateIn(viewModelScope, SharingStarted.Lazily, null)
    } else {
        MutableStateFlow(null)
    }

    // Dynamic Academic Evaluation for each student in the batch
    val studentProfiles: StateFlow<List<StudentAcademicProfile>> = combine(
        students, sessions, assessments, allResults
    ) { studentList, sessionList, assessmentList, resultList ->
        studentList.map { student ->
            AcademicIntelligenceEngine.evaluateStudent(
                student = student,
                sessions = sessionList,
                assessments = assessmentList,
                results = resultList
            )
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val atRiskStudents: StateFlow<List<StudentAcademicProfile>> = studentProfiles.map { profiles ->
        profiles.filter { it.riskLevel == AcademicRiskLevel.NEEDS_ATTENTION || it.riskLevel == AcademicRiskLevel.MODERATE_CONCERN }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _actionState = MutableStateFlow<RecoveryActionState>(RecoveryActionState.Idle)
    val actionState: StateFlow<RecoveryActionState> = _actionState.asStateFlow()

    fun generateRecoveryPlanForStudent(studentId: String, onGenerated: (String) -> Unit) {
        val profile = studentProfiles.value.find { it.studentId == studentId }
        if (profile == null) {
            _actionState.value = RecoveryActionState.Error("Student academic profile not found")
            return
        }

        viewModelScope.launch {
            _actionState.value = RecoveryActionState.Loading
            try {
                val plan = AiLearningRecoveryEngine.generateRecoveryPlan(profile, sectionId)
                val saveResult = recoveryRepository.saveRecoveryPlan(plan)
                if (saveResult.isSuccess) {
                    val newPlanId = saveResult.getOrThrow()
                    _actionState.value = RecoveryActionState.Success("AI Recovery Plan generated for ${profile.studentName}")
                    onGenerated(newPlanId)
                } else {
                    _actionState.value = RecoveryActionState.Error("Failed to save recovery plan")
                }
            } catch (e: Exception) {
                _actionState.value = RecoveryActionState.Error(e.localizedMessage ?: "Generation error")
            }
        }
    }

    fun approvePlan(plan: RecoveryPlan) {
        viewModelScope.launch {
            val updated = plan.copy(
                teacherApproved = true,
                status = "in_progress"
            )
            recoveryRepository.updateRecoveryPlan(updated)
            _actionState.value = RecoveryActionState.Success("Recovery plan approved and active!")
        }
    }

    fun toggleTask(plan: RecoveryPlan, taskId: String) {
        viewModelScope.launch {
            val updatedTasks = plan.tasks.map { task ->
                if (task.id == taskId) task.copy(isCompleted = !task.isCompleted) else task
            }
            val allDone = updatedTasks.all { it.isCompleted }
            val newStatus = if (allDone && plan.teacherApproved) "completed" else plan.status
            val updatedPlan = plan.copy(tasks = updatedTasks, status = newStatus)
            recoveryRepository.updateRecoveryPlan(updatedPlan)
        }
    }

    fun addTask(plan: RecoveryPlan, title: String, description: String, priority: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val newTask = RecoveryTask(
                id = UUID.randomUUID().toString(),
                title = title.trim(),
                description = description.trim(),
                priority = priority,
                isCompleted = false
            )
            val updatedPlan = plan.copy(tasks = plan.tasks + newTask)
            recoveryRepository.updateRecoveryPlan(updatedPlan)
        }
    }

    fun linkFollowUpAssessment(plan: RecoveryPlan, followUpAssessmentId: String) {
        viewModelScope.launch {
            // Find student's result in the follow-up assessment
            val result = allResults.value.find { it.assessmentId == followUpAssessmentId && it.studentId == plan.studentId }
            val postScore = if (result != null && result.maximumMarks > 0) {
                (result.totalMarks / result.maximumMarks) * 100.0
            } else {
                null
            }

            val updatedPlan = plan.copy(
                followUpAssessmentId = followUpAssessmentId,
                postInterventionScore = postScore,
                status = "reassessed"
            )
            recoveryRepository.updateRecoveryPlan(updatedPlan)
            _actionState.value = RecoveryActionState.Success("Follow-up assessment linked! Score updated.")
        }
    }

    fun deletePlan(planId: String) {
        viewModelScope.launch {
            recoveryRepository.deleteRecoveryPlan(planId)
        }
    }

    fun resetActionState() {
        _actionState.value = RecoveryActionState.Idle
    }
}
