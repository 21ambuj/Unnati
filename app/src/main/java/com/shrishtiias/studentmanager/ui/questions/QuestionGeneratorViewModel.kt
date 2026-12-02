package com.shrishtiias.studentmanager.ui.questions

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shrishtiias.studentmanager.domain.engine.AiQuestionEngine
import com.shrishtiias.studentmanager.domain.model.GeneratedQuestion
import com.shrishtiias.studentmanager.domain.model.QuestionSet
import com.shrishtiias.studentmanager.domain.repository.QuestionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface QuestionActionState {
    data object Idle : QuestionActionState
    data object Loading : QuestionActionState
    data class Success(val message: String) : QuestionActionState
    data class Error(val message: String) : QuestionActionState
}

@HiltViewModel
class QuestionGeneratorViewModel @Inject constructor(
    private val questionRepository: QuestionRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val sectionId: String = savedStateHandle.get<String>("sectionId") ?: ""

    val existingQuestionSets: StateFlow<List<QuestionSet>> = questionRepository.getQuestionSetsForSection(sectionId)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _generatedQuestions = MutableStateFlow<List<GeneratedQuestion>>(emptyMap<String, String>().let { emptyList() })
    val generatedQuestions: StateFlow<List<GeneratedQuestion>> = _generatedQuestions.asStateFlow()

    private val _actionState = MutableStateFlow<QuestionActionState>(QuestionActionState.Idle)
    val actionState: StateFlow<QuestionActionState> = _actionState.asStateFlow()

    fun generateQuestions(
        subject: String,
        topic: String,
        difficulty: String,
        count: Int,
        questionType: String
    ) {
        if (subject.isBlank() || topic.isBlank()) {
            _actionState.value = QuestionActionState.Error("Please enter both Subject and Topic")
            return
        }

        viewModelScope.launch {
            _actionState.value = QuestionActionState.Loading
            try {
                val questions = AiQuestionEngine.generateQuestions(
                    subject = subject.trim(),
                    topic = topic.trim(),
                    difficulty = difficulty,
                    count = count,
                    questionType = questionType
                )
                _generatedQuestions.value = questions
                _actionState.value = QuestionActionState.Success("Generated ${questions.size} questions! You can review and edit them below.")
            } catch (e: Exception) {
                _actionState.value = QuestionActionState.Error(e.localizedMessage ?: "Generation failed")
            }
        }
    }

    fun updateQuestionText(id: String, newText: String) {
        _generatedQuestions.update { list ->
            list.map { if (it.id == id) it.copy(questionText = newText) else it }
        }
    }

    fun updateOption(questionId: String, optionIndex: Int, newOptionText: String) {
        _generatedQuestions.update { list ->
            list.map { q ->
                if (q.id == questionId) {
                    val newOpts = q.options.toMutableList()
                    if (optionIndex in newOpts.indices) {
                        newOpts[optionIndex] = newOptionText
                    }
                    q.copy(options = newOpts)
                } else q
            }
        }
    }

    fun setCorrectOption(questionId: String, optionIndex: Int) {
        _generatedQuestions.update { list ->
            list.map { if (it.id == questionId) it.copy(correctAnswerIndex = optionIndex) else it }
        }
    }

    fun removeQuestion(id: String) {
        _generatedQuestions.update { it.filter { q -> q.id != id } }
    }

    fun saveQuestionSet(title: String, subject: String, topic: String, difficulty: String) {
        val currentQuestions = _generatedQuestions.value
        if (currentQuestions.isEmpty()) {
            _actionState.value = QuestionActionState.Error("No questions to save")
            return
        }

        viewModelScope.launch {
            _actionState.value = QuestionActionState.Loading
            val questionSet = QuestionSet(
                sectionId = sectionId,
                title = title.ifBlank { "$subject - $topic Quiz" },
                subject = subject,
                topic = topic,
                difficulty = difficulty,
                questions = currentQuestions,
                createdAt = System.currentTimeMillis()
            )

            val result = questionRepository.saveQuestionSet(questionSet)
            if (result.isSuccess) {
                _actionState.value = QuestionActionState.Success("Question Set saved successfully!")
                _generatedQuestions.value = emptyList()
            } else {
                _actionState.value = QuestionActionState.Error("Failed to save question set")
            }
        }
    }

    fun deleteQuestionSet(questionSetId: String) {
        viewModelScope.launch {
            questionRepository.deleteQuestionSet(questionSetId)
        }
    }

    fun resetActionState() {
        _actionState.value = QuestionActionState.Idle
    }
}
