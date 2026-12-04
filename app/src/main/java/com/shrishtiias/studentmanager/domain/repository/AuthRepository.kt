package com.shrishtiias.studentmanager.domain.repository

import com.shrishtiias.studentmanager.domain.model.AppUser
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val currentUser: Flow<AppUser?>
    suspend fun login(email: String, password: String, selectedRole: String = ""): Result<Unit>
    suspend fun signUp(email: String, password: String, name: String, role: String = "Faculty"): Result<Unit>
    suspend fun googleSignIn(idToken: String, preferredRole: String = ""): Result<Unit>
    suspend fun syncBatchAllocationByEmail(): Result<Pair<String, String>>
    suspend fun switchActiveBatch(sectionId: String): Result<Unit>
    suspend fun updateUserRole(role: String): Result<Unit>
    suspend fun deleteAccount(): Result<Unit>
    fun logout()
}
