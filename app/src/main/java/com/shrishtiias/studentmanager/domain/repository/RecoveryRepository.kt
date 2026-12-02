package com.shrishtiias.studentmanager.domain.repository

import com.shrishtiias.studentmanager.domain.model.RecoveryPlan
import kotlinx.coroutines.flow.Flow

interface RecoveryRepository {
    fun getRecoveryPlansForSection(sectionId: String, facultyId: String = ""): Flow<List<RecoveryPlan>>
    fun getRecoveryPlansForStudent(studentId: String): Flow<List<RecoveryPlan>>
    fun getRecoveryPlan(planId: String): Flow<RecoveryPlan?>
    suspend fun saveRecoveryPlan(plan: RecoveryPlan): Result<String>
    suspend fun updateRecoveryPlan(plan: RecoveryPlan): Result<Unit>
    suspend fun deleteRecoveryPlan(planId: String): Result<Unit>
}
