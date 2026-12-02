package com.shrishtiias.studentmanager.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.shrishtiias.studentmanager.domain.model.QuestionSet
import com.shrishtiias.studentmanager.domain.repository.QuestionRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class FirestoreQuestionRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) : QuestionRepository {

    private val userId: String
        get() = auth.currentUser?.uid ?: throw IllegalStateException("User must be logged in")

    private val userDocRef get() = firestore.collection("users").document(userId)

    override fun getQuestionSetsForSection(sectionId: String): Flow<List<QuestionSet>> = callbackFlow {
        val listener = userDocRef.collection("question_sets")
            .whereEqualTo("sectionId", sectionId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("QuestionRepo", "Error listening to question sets", error)
                    return@addSnapshotListener
                }
                val sets = snapshot?.documents?.mapNotNull { it.toObject(QuestionSet::class.java) }
                    ?.sortedByDescending { it.createdAt } ?: emptyList()
                trySend(sets)
            }
        awaitClose { listener.remove() }
    }

    override fun getQuestionSet(questionSetId: String): Flow<QuestionSet?> = callbackFlow {
        val listener = userDocRef.collection("question_sets").document(questionSetId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("QuestionRepo", "Error listening to question set", error)
                    return@addSnapshotListener
                }
                val set = snapshot?.toObject(QuestionSet::class.java)
                trySend(set)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun saveQuestionSet(questionSet: QuestionSet): Result<String> {
        return try {
            val docRef = if (questionSet.id.isBlank()) {
                userDocRef.collection("question_sets").document()
            } else {
                userDocRef.collection("question_sets").document(questionSet.id)
            }
            val toSave = questionSet.copy(
                id = docRef.id,
                createdBy = userId
            )
            docRef.set(toSave).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteQuestionSet(questionSetId: String): Result<Unit> {
        return try {
            userDocRef.collection("question_sets").document(questionSetId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
