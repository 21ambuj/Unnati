package com.shrishtiias.studentmanager.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.shrishtiias.studentmanager.domain.model.AppNotification
import com.shrishtiias.studentmanager.domain.model.RecoveryPlan
import com.shrishtiias.studentmanager.domain.repository.NotificationRepository
import com.shrishtiias.studentmanager.domain.repository.RecoveryRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class FirestoreRecoveryRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val notificationRepository: NotificationRepository
) : RecoveryRepository {

    private val userId: String
        get() = auth.currentUser?.uid ?: throw IllegalStateException("User must be logged in")

    private val userDocRef get() = firestore.collection("users").document(userId)

    private fun getTargetDocRef(facultyId: String = "") =
        if (facultyId.isNotBlank()) firestore.collection("users").document(facultyId) else userDocRef

    override fun getRecoveryPlansForSection(sectionId: String, facultyId: String): Flow<List<RecoveryPlan>> = callbackFlow {
        val listener = getTargetDocRef(facultyId).collection("recovery_plans")
            .whereEqualTo("sectionId", sectionId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("RecoveryRepo", "Error listening to recovery plans for section", error)
                    return@addSnapshotListener
                }
                val plans = snapshot?.documents?.mapNotNull { it.toObject(RecoveryPlan::class.java) }
                    ?.sortedByDescending { it.createdAt } ?: emptyList()
                trySend(plans)
            }
        awaitClose { listener.remove() }
    }

    override fun getRecoveryPlansForStudent(studentId: String): Flow<List<RecoveryPlan>> = callbackFlow {
        val listener = userDocRef.collection("recovery_plans")
            .whereEqualTo("studentId", studentId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("RecoveryRepo", "Error listening to recovery plans for student", error)
                    return@addSnapshotListener
                }
                val plans = snapshot?.documents?.mapNotNull { it.toObject(RecoveryPlan::class.java) }
                    ?.sortedByDescending { it.createdAt } ?: emptyList()
                trySend(plans)
            }
        awaitClose { listener.remove() }
    }

    override fun getRecoveryPlan(planId: String): Flow<RecoveryPlan?> = callbackFlow {
        val listener = userDocRef.collection("recovery_plans").document(planId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("RecoveryRepo", "Error listening to recovery plan", error)
                    return@addSnapshotListener
                }
                val plan = snapshot?.toObject(RecoveryPlan::class.java)
                trySend(plan)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun saveRecoveryPlan(plan: RecoveryPlan): Result<String> {
        return try {
            val docRef = if (plan.id.isBlank()) {
                userDocRef.collection("recovery_plans").document()
            } else {
                userDocRef.collection("recovery_plans").document(plan.id)
            }
            val toSave = plan.copy(id = docRef.id)
            docRef.set(toSave).await()
            notificationRepository.sendNotification(
                AppNotification(
                    title = "New AI Recovery Roadmap",
                    message = "Personalized study tasks ready for ${plan.studentName}.",
                    type = "RECOVERY",
                    sectionId = plan.sectionId,
                    targetRole = "Student",
                    senderId = userId
                )
            )
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateRecoveryPlan(plan: RecoveryPlan): Result<Unit> {
        return try {
            userDocRef.collection("recovery_plans").document(plan.id).set(plan).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteRecoveryPlan(planId: String): Result<Unit> {
        return try {
            userDocRef.collection("recovery_plans").document(planId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
