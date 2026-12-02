package com.shrishtiias.studentmanager.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.shrishtiias.studentmanager.domain.model.AppNotification
import com.shrishtiias.studentmanager.domain.model.Assessment
import com.shrishtiias.studentmanager.domain.model.AssessmentResult
import com.shrishtiias.studentmanager.domain.model.AttendanceSession
import com.shrishtiias.studentmanager.domain.repository.AcademicRepository
import com.shrishtiias.studentmanager.domain.repository.NotificationRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class FirestoreAcademicRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val notificationRepository: NotificationRepository
) : AcademicRepository {

    private val userId: String
        get() = auth.currentUser?.uid ?: throw IllegalStateException("User must be logged in")

    private val userDocRef get() = firestore.collection("users").document(userId)

    private fun getTargetDocRef(facultyId: String = "") =
        if (facultyId.isNotBlank()) firestore.collection("users").document(facultyId) else userDocRef

    // ==================== ATTENDANCE ====================

    override fun getAttendanceSessions(sectionId: String, facultyId: String): Flow<List<AttendanceSession>> = callbackFlow {
        val listener = getTargetDocRef(facultyId).collection("attendance_sessions")
            .whereEqualTo("sectionId", sectionId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("AcademicRepo", "Error listening to attendance sessions", error)
                    return@addSnapshotListener
                }
                val sessions = snapshot?.documents?.mapNotNull { it.toObject(AttendanceSession::class.java) }
                    ?.sortedByDescending { it.date } ?: emptyList()
                trySend(sessions)
            }
        awaitClose { listener.remove() }
    }

    override fun getAttendanceSession(sessionId: String): Flow<AttendanceSession?> = callbackFlow {
        val listener = userDocRef.collection("attendance_sessions").document(sessionId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("AcademicRepo", "Error listening to attendance session", error)
                    return@addSnapshotListener
                }
                val session = snapshot?.toObject(AttendanceSession::class.java)
                trySend(session)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun saveAttendanceSession(session: AttendanceSession): Result<Unit> {
        return try {
            val docRef = if (session.id.isBlank()) {
                userDocRef.collection("attendance_sessions").document()
            } else {
                userDocRef.collection("attendance_sessions").document(session.id)
            }
            val toSave = session.copy(
                id = docRef.id,
                createdBy = userId
            )
            docRef.set(toSave).await()
            notificationRepository.sendNotification(
                AppNotification(
                    title = "Attendance Recorded",
                    message = "Your batch attendance session has been updated.",
                    type = "ATTENDANCE",
                    sectionId = session.sectionId,
                    targetRole = "Student",
                    senderId = userId
                )
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteAttendanceSession(sessionId: String): Result<Unit> {
        return try {
            userDocRef.collection("attendance_sessions").document(sessionId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun getAttendanceSessionsForStudent(studentId: String): Flow<List<AttendanceSession>> = callbackFlow {
        // Query all completed sessions in user's scope and filter for student presence
        val listener = userDocRef.collection("attendance_sessions")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("AcademicRepo", "Error listening to student attendance sessions", error)
                    return@addSnapshotListener
                }
                val sessions = snapshot?.documents?.mapNotNull { doc ->
                    val session = doc.toObject(AttendanceSession::class.java)
                    if (session != null && session.records.containsKey(studentId)) session else null
                }?.sortedByDescending { it.date } ?: emptyList()
                trySend(sessions)
            }
        awaitClose { listener.remove() }
    }

    // ==================== ASSESSMENTS ====================

    override fun getAssessments(sectionId: String, facultyId: String): Flow<List<Assessment>> = callbackFlow {
        val listener = getTargetDocRef(facultyId).collection("assessments")
            .whereEqualTo("sectionId", sectionId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("AcademicRepo", "Error listening to assessments", error)
                    return@addSnapshotListener
                }
                val assessments = snapshot?.documents?.mapNotNull { it.toObject(Assessment::class.java) }
                    ?.sortedByDescending { it.assessmentDate } ?: emptyList()
                trySend(assessments)
            }
        awaitClose { listener.remove() }
    }

    override fun getAssessment(assessmentId: String): Flow<Assessment?> = callbackFlow {
        val listener = userDocRef.collection("assessments").document(assessmentId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("AcademicRepo", "Error listening to assessment", error)
                    return@addSnapshotListener
                }
                val assessment = snapshot?.toObject(Assessment::class.java)
                trySend(assessment)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun createAssessment(assessment: Assessment): Result<String> {
        return try {
            val docRef = if (assessment.id.isBlank()) {
                userDocRef.collection("assessments").document()
            } else {
                userDocRef.collection("assessments").document(assessment.id)
            }
            val toSave = assessment.copy(
                id = docRef.id,
                createdBy = userId
            )
            docRef.set(toSave).await()
            notificationRepository.sendNotification(
                AppNotification(
                    title = "New Assessment: ${assessment.title}",
                    message = "${assessment.subject} (${assessment.maxMarks.toInt()} Marks)",
                    type = "ASSESSMENT",
                    sectionId = assessment.sectionId,
                    targetRole = "Student",
                    senderId = userId
                )
            )
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateAssessment(assessment: Assessment): Result<Unit> {
        return try {
            userDocRef.collection("assessments").document(assessment.id).set(assessment).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteAssessment(assessmentId: String): Result<Unit> {
        return try {
            userDocRef.collection("assessments").document(assessmentId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==================== ASSESSMENT RESULTS ====================

    override fun getResultsForAssessment(assessmentId: String, facultyId: String): Flow<List<AssessmentResult>> = callbackFlow {
        val targetRef = getTargetDocRef(facultyId)
        val listener = targetRef.collection("assessment_results")
            .whereEqualTo("assessmentId", assessmentId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("AcademicRepo", "Error listening to assessment results", error)
                    return@addSnapshotListener
                }
                val results = snapshot?.documents?.mapNotNull { it.toObject(AssessmentResult::class.java) } ?: emptyList()
                trySend(results)
            }
        awaitClose { listener.remove() }
    }

    override fun getResultsForStudent(studentId: String, facultyId: String): Flow<List<AssessmentResult>> = callbackFlow {
        val targetRef = getTargetDocRef(facultyId)
        val listener = targetRef.collection("assessment_results")
            .whereEqualTo("studentId", studentId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("AcademicRepo", "Error listening to student results", error)
                    return@addSnapshotListener
                }
                val results = snapshot?.documents?.mapNotNull { it.toObject(AssessmentResult::class.java) }
                    ?.sortedByDescending { it.recordedAt } ?: emptyList()
                trySend(results)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun saveAssessmentResult(result: AssessmentResult): Result<Unit> {
        return try {
            val docRef = if (result.id.isBlank()) {
                userDocRef.collection("assessment_results").document()
            } else {
                userDocRef.collection("assessment_results").document(result.id)
            }
            val toSave = result.copy(id = docRef.id)
            docRef.set(toSave).await()
            result.assessmentId.takeIf { it.isNotBlank() }?.let { assessId ->
                try {
                    val assessDoc = userDocRef.collection("assessments").document(assessId).get().await()
                    val sectionId = assessDoc.getString("sectionId").orEmpty()
                    val title = assessDoc.getString("title").orEmpty().ifBlank { "Assessment" }
                    if (sectionId.isNotBlank()) {
                        notificationRepository.sendNotification(
                            AppNotification(
                                title = "Marks Published: $title",
                                message = "Scored ${result.totalMarks} / ${result.maximumMarks}. Tap to view your breakdown.",
                                type = "MARKS",
                                sectionId = sectionId,
                                recipientId = result.studentId,
                                targetRole = "Student",
                                senderId = userId
                            )
                        )
                    }
                } catch (_: Exception) { }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun saveAssessmentResultsBatch(results: List<AssessmentResult>): Result<Unit> {
        return try {
            val batch = firestore.batch()
            for (result in results) {
                val docRef = if (result.id.isBlank()) {
                    userDocRef.collection("assessment_results").document()
                } else {
                    userDocRef.collection("assessment_results").document(result.id)
                }
                val toSave = result.copy(id = docRef.id)
                batch.set(docRef, toSave)
            }
            batch.commit().await()
            results.firstOrNull()?.assessmentId?.takeIf { it.isNotBlank() }?.let { assessId ->
                try {
                    val assessDoc = userDocRef.collection("assessments").document(assessId).get().await()
                    val secId = assessDoc.getString("sectionId").orEmpty()
                    val title = assessDoc.getString("title").orEmpty().ifBlank { "Assessment" }
                    if (secId.isNotBlank()) {
                        notificationRepository.sendNotification(
                            AppNotification(
                                title = "Marks Published: $title",
                                message = "New graded marks have been uploaded for your batch.",
                                type = "MARKS",
                                sectionId = secId,
                                targetRole = "Student",
                                senderId = userId
                            )
                        )
                    }
                } catch (_: Exception) {}
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
