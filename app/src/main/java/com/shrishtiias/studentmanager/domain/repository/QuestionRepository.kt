package com.shrishtiias.studentmanager.domain.repository

import com.shrishtiias.studentmanager.domain.model.QuestionSet
import kotlinx.coroutines.flow.Flow

interface QuestionRepository {
    fun getQuestionSetsForSection(sectionId: String): Flow<List<QuestionSet>>
    fun getQuestionSet(questionSetId: String): Flow<QuestionSet?>
    suspend fun saveQuestionSet(questionSet: QuestionSet): Result<String>
    suspend fun deleteQuestionSet(questionSetId: String): Result<Unit>
}
