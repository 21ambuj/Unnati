package com.shrishtiias.studentmanager.ui.assessment

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shrishtiias.studentmanager.domain.model.Assessment
import com.shrishtiias.studentmanager.domain.model.AssessmentResult
import com.shrishtiias.studentmanager.domain.model.AssessmentTopic
import com.shrishtiias.studentmanager.domain.model.Student
import com.shrishtiias.studentmanager.domain.model.TopicScore
import com.shrishtiias.studentmanager.domain.repository.AcademicRepository
import com.shrishtiias.studentmanager.domain.repository.StudentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

sealed interface AssessmentActionState {
    data object Idle : AssessmentActionState
    data object Loading : AssessmentActionState
    data class Success(val message: String) : AssessmentActionState
    data class Error(val message: String) : AssessmentActionState
}

@HiltViewModel
class AssessmentViewModel @Inject constructor(
    private val academicRepository: AcademicRepository,
    private val studentRepository: StudentRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val sectionId: String = savedStateHandle.get<String>("sectionId") ?: ""
    val assessmentId: String = savedStateHandle.get<String>("assessmentId") ?: ""

    val assessments: StateFlow<List<Assessment>> = academicRepository.getAssessments(sectionId)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val currentAssessment: StateFlow<Assessment?> = if (assessmentId.isNotBlank()) {
        academicRepository.getAssessment(assessmentId)
            .stateIn(viewModelScope, SharingStarted.Lazily, null)
    } else {
        MutableStateFlow(null)
    }

    val students: StateFlow<List<Student>> = studentRepository.getStudentsBySection(sectionId)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val existingResults: StateFlow<List<AssessmentResult>> = if (assessmentId.isNotBlank()) {
        academicRepository.getResultsForAssessment(assessmentId)
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    } else {
        MutableStateFlow(emptyList())
    }

    // Map: studentId -> Map(topicId -> String input for easy text field editing)
    private val _marksInputMap = MutableStateFlow<Map<String, Map<String, String>>>(emptyMap())
    val marksInputMap: StateFlow<Map<String, Map<String, String>>> = _marksInputMap.asStateFlow()

    private val _actionState = MutableStateFlow<AssessmentActionState>(AssessmentActionState.Idle)
    val actionState: StateFlow<AssessmentActionState> = _actionState.asStateFlow()

    init {
        // Pre-populate input map when existing results are loaded
        if (assessmentId.isNotBlank()) {
            viewModelScope.launch {
                combine(existingResults, students) { results, studentList ->
                    Pair(results, studentList)
                }.collect { (results, studentList) ->
                    val map = mutableMapOf<String, MutableMap<String, String>>()
                    for (student in studentList) {
                        val studentResult = results.find { it.studentId == student.id }
                        val topicMap = mutableMapOf<String, String>()
                        if (studentResult != null) {
                            for ((topicId, score) in studentResult.topicScores) {
                                topicMap[topicId] = if (score.obtained % 1.0 == 0.0) {
                                    score.obtained.toInt().toString()
                                } else {
                                    score.obtained.toString()
                                }
                            }
                        }
                        map[student.id] = topicMap
                    }
                    _marksInputMap.value = map
                }
            }
        }
    }

    fun updateTopicMarkInput(studentId: String, topicId: String, rawValue: String) {
        _marksInputMap.update { current ->
            val studentMap = current[studentId]?.toMutableMap() ?: mutableMapOf()
            studentMap[topicId] = rawValue
            current.toMutableMap().apply { put(studentId, studentMap) }
        }
    }

    fun createAssessment(
        title: String,
        subject: String,
        topics: List<AssessmentTopic>,
        onSuccess: (String) -> Unit
    ) {
        if (title.isBlank()) {
            _actionState.value = AssessmentActionState.Error("Assessment title cannot be empty")
            return
        }
        if (topics.isEmpty()) {
            _actionState.value = AssessmentActionState.Error("Please add at least one topic")
            return
        }

        val totalMaxMarks = topics.sumOf { it.maxMarks }
        if (totalMaxMarks <= 0) {
            _actionState.value = AssessmentActionState.Error("Total marks must be greater than 0")
            return
        }

        viewModelScope.launch {
            _actionState.value = AssessmentActionState.Loading
            val assessment = Assessment(
                sectionId = sectionId,
                title = title.trim(),
                subject = subject.trim(),
                topics = topics,
                maxMarks = totalMaxMarks,
                assessmentDate = System.currentTimeMillis()
            )

            val result = academicRepository.createAssessment(assessment)
            if (result.isSuccess) {
                val newId = result.getOrThrow()
                _actionState.value = AssessmentActionState.Success("Assessment created successfully!")
                onSuccess(newId)
            } else {
                _actionState.value = AssessmentActionState.Error(result.exceptionOrNull()?.localizedMessage ?: "Failed to create assessment")
            }
        }
    }

    fun deleteAssessment(assessmentId: String) {
        viewModelScope.launch {
            academicRepository.deleteAssessment(assessmentId)
        }
    }

    fun saveMarks(assessment: Assessment) {
        val studentList = students.value
        val inputs = _marksInputMap.value

        val resultsToSave = mutableListOf<AssessmentResult>()

        for (student in studentList) {
            val studentTopicInputs = inputs[student.id] ?: emptyMap()
            val topicScores = mutableMapOf<String, TopicScore>()
            var studentTotal = 0.0

            for (topic in assessment.topics) {
                val rawValue = studentTopicInputs[topic.topicId]?.trim() ?: "0"
                val marks = rawValue.toDoubleOrNull() ?: 0.0

                if (marks < 0.0) {
                    _actionState.value = AssessmentActionState.Error("Marks for ${student.name} in ${topic.name} cannot be negative")
                    return
                }
                if (marks > topic.maxMarks) {
                    _actionState.value = AssessmentActionState.Error("Marks for ${student.name} in ${topic.name} ($marks) cannot exceed maximum (${topic.maxMarks})")
                    return
                }

                topicScores[topic.topicId] = TopicScore(obtained = marks, maximum = topic.maxMarks)
                studentTotal += marks
            }

            // Find existing result ID if present
            val existing = existingResults.value.find { it.studentId == student.id }
            val resultId = existing?.id ?: UUID.randomUUID().toString()

            resultsToSave.add(
                AssessmentResult(
                    id = resultId,
                    assessmentId = assessment.id,
                    studentId = student.id,
                    totalMarks = studentTotal,
                    maximumMarks = assessment.maxMarks,
                    topicScores = topicScores,
                    recordedAt = System.currentTimeMillis()
                )
            )
        }

        viewModelScope.launch {
            _actionState.value = AssessmentActionState.Loading
            val saveResult = academicRepository.saveAssessmentResultsBatch(resultsToSave)
            if (saveResult.isSuccess) {
                _actionState.value = AssessmentActionState.Success("Marks recorded successfully!")
            } else {
                _actionState.value = AssessmentActionState.Error(saveResult.exceptionOrNull()?.localizedMessage ?: "Failed to save marks")
            }
        }
    }

    fun resetActionState() {
        _actionState.value = AssessmentActionState.Idle
    }
}
