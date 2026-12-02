package com.shrishtiias.studentmanager.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.shrishtiias.studentmanager.domain.model.FeePayment
import com.shrishtiias.studentmanager.domain.model.Section
import com.shrishtiias.studentmanager.domain.model.Student
import com.shrishtiias.studentmanager.domain.repository.StudentRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

class FirestoreStudentRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) : StudentRepository {

    private val userId: String
        get() = auth.currentUser?.uid ?: throw IllegalStateException("User must be logged in")

    private val userDocRef get() = firestore.collection("users").document(userId)

    override fun getSections(): Flow<List<Section>> = callbackFlow {
        val userEmail = auth.currentUser?.email?.trim()?.lowercase().orEmpty()
        val mySectionsRef = userDocRef.collection("sections")
        val assignedRef = firestore.collection("all_sections")
            .whereEqualTo("assignedFacultyEmail", userEmail)
        val allSectionsRef = firestore.collection("all_sections")

        var mySections = emptyList<Section>()
        var assignedSections = emptyList<Section>()
        var allSections = emptyList<Section>()
        var isSuperAdmin = false

        fun mergeSections(local: Section, remote: Section): Section {
            return local.copy(
                name = if (remote.name.isNotBlank()) remote.name else local.name,
                details = if (remote.details.isNotBlank()) remote.details else local.details,
                startTime = if (remote.startTime.isNotBlank()) remote.startTime else local.startTime,
                endTime = if (remote.endTime.isNotBlank()) remote.endTime else local.endTime,
                startDate = if (remote.startDate.isNotBlank()) remote.startDate else local.startDate,
                endDate = if (remote.endDate.isNotBlank()) remote.endDate else local.endDate,
                assignedFacultyEmail = if (remote.assignedFacultyEmail.isNotBlank()) remote.assignedFacultyEmail else local.assignedFacultyEmail,
                assignedFacultyName = if (remote.assignedFacultyName.isNotBlank()) remote.assignedFacultyName else local.assignedFacultyName,
                assignedFacultyId = if (remote.assignedFacultyId.isNotBlank()) remote.assignedFacultyId else local.assignedFacultyId,
                createdByAdminId = if (remote.createdByAdminId.isNotBlank()) remote.createdByAdminId else local.createdByAdminId,
                isArchived = remote.isArchived || local.isArchived,
                archivedAt = if (remote.archivedAt > 0L) remote.archivedAt else local.archivedAt
            )
        }

        fun emitCombined() {
            val allMap = mutableMapOf<String, Section>()
            for (s in mySections) { allMap[s.id] = s }
            for (s in assignedSections) {
                val existing = allMap[s.id]
                allMap[s.id] = if (existing != null) mergeSections(existing, s) else s
            }
            for (s in allSections) {
                val existing = allMap[s.id]
                allMap[s.id] = if (existing != null) mergeSections(existing, s) else s
            }
            val allUnique = allMap.values.toList()

            if (isSuperAdmin) {
                // Super Admin has master visibility of ALL batches in the institute (active + archived audit records)
                val sorted = allUnique.sortedBy { it.createdAt }
                trySend(sorted)
            } else {
                // Assigned Teachers see active batches they own or are assigned to
                val filtered = allUnique
                    .filter { !it.isArchived && (it.assignedFacultyEmail.trim().lowercase() == userEmail || it.createdByAdminId == userId || mySections.any { m -> m.id == it.id }) }
                    .sortedBy { it.createdAt }
                trySend(filtered)
            }
        }

        // Initial emission
        emitCombined()

        val profileListener = userDocRef.collection("profile").document("info")
            .addSnapshotListener { snap, _ ->
                val role = snap?.getString("role") ?: "Faculty"
                isSuperAdmin = snap?.getBoolean("isSuperAdmin") ?: (role != "Student")
                emitCombined()
            }

        val lAll = allSectionsRef.addSnapshotListener { snapshot, error ->
            if (error == null && snapshot != null) {
                allSections = snapshot.documents.mapNotNull { it.toObject(Section::class.java)?.copy(id = it.id) }
                emitCombined()
            } else if (error != null) {
                android.util.Log.e("StudentRepo", "allSections listener error: ${error.message}")
                emitCombined()
            }
        }

        val lMy = mySectionsRef.addSnapshotListener { snapshot, error ->
            if (error == null && snapshot != null) {
                mySections = snapshot.documents.mapNotNull { it.toObject(Section::class.java)?.copy(id = it.id) }
                emitCombined()
                // Auto-sync personal batches to all_sections in the background so all views stay coherent
                for (sec in mySections) {
                    try {
                        firestore.collection("all_sections").document(sec.id)
                            .set(sec, com.google.firebase.firestore.SetOptions.merge())
                    } catch (_: Exception) {}
                }
            } else if (error != null) {
                android.util.Log.e("StudentRepo", "mySections listener error: ${error.message}")
                emitCombined()
            }
        }

        val lAssigned = if (userEmail.isNotBlank()) {
            assignedRef.addSnapshotListener { snapshot, error ->
                if (error == null && snapshot != null) {
                    assignedSections = snapshot.documents.mapNotNull { it.toObject(Section::class.java)?.copy(id = it.id) }
                    emitCombined()
                } else if (error != null) {
                    android.util.Log.e("StudentRepo", "assignedRef listener error: ${error.message}")
                    emitCombined()
                }
            }
        } else null

        awaitClose {
            profileListener.remove()
            lAll.remove()
            lMy.remove()
            lAssigned?.remove()
        }
    }

    override fun getSection(sectionId: String): Flow<Section?> = callbackFlow {
        var mySec: Section? = null
        var globalSec: Section? = null

        fun emitLatest() {
            val s = mySec ?: globalSec
            trySend(s)
        }

        val l1 = userDocRef.collection("sections").document(sectionId)
            .addSnapshotListener { snapshot, error ->
                if (error == null && snapshot != null && snapshot.exists()) {
                    mySec = snapshot.toObject(Section::class.java)?.copy(id = snapshot.id)
                } else {
                    mySec = null
                }
                emitLatest()
            }

        val l2 = firestore.collection("all_sections").document(sectionId)
            .addSnapshotListener { snapshot, error ->
                if (error == null && snapshot != null && snapshot.exists()) {
                    globalSec = snapshot.toObject(Section::class.java)?.copy(id = snapshot.id)
                } else {
                    globalSec = null
                }
                emitLatest()
            }

        awaitClose {
            l1.remove()
            l2.remove()
        }
    }

    override suspend fun addSection(section: Section): Result<Unit> {
        return try {
            val docRef = if (section.id.isNotBlank()) userDocRef.collection("sections").document(section.id) else userDocRef.collection("sections").document()
            val newSection = section.copy(id = docRef.id, createdByAdminId = userId)
            docRef.set(newSection).await()
            try {
                firestore.collection("all_sections").document(docRef.id).set(newSection).await()
            } catch (e: Exception) {
                android.util.Log.e("StudentRepo", "Failed to mirror to all_sections: ${e.message}")
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateSection(section: Section): Result<Unit> {
        return try {
            userDocRef.collection("sections").document(section.id).set(section).await()
            try {
                firestore.collection("all_sections").document(section.id).set(section).await()
            } catch (e: Exception) {
                android.util.Log.e("StudentRepo", "Failed to update all_sections: ${e.message}")
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteSection(sectionId: String): Result<Unit> {
        return try {
            // 1. Mark as archived in all_sections & record archival timestamp for Super Admin audit trail
            val archiveUpdates = mapOf(
                "isArchived" to true,
                "isDeleted" to true,
                "archivedAt" to System.currentTimeMillis()
            )
            try {
                firestore.collection("all_sections").document(sectionId)
                    .set(archiveUpdates, com.google.firebase.firestore.SetOptions.merge()).await()
            } catch (_: Exception) {}

            // 2. Mark as archived in user's collection so active batch filter hides it
            try {
                userDocRef.collection("sections").document(sectionId)
                    .set(archiveUpdates, com.google.firebase.firestore.SetOptions.merge()).await()
            } catch (_: Exception) {}

            // 3. Remove active batch roster mapping for students so students no longer see it
            try {
                val rosterDocs = firestore.collection("email_roster")
                    .whereEqualTo("sectionId", sectionId).get().await()
                for (doc in rosterDocs.documents) {
                    val email = doc.getString("email")?.trim()?.lowercase() ?: ""
                    if (email.isNotBlank()) {
                        firestore.collection("email_roster").document("${email}_${sectionId}").delete().await()
                        val legDoc = firestore.collection("email_roster").document(email).get().await()
                        if (legDoc.exists() && legDoc.getString("sectionId") == sectionId) {
                            legDoc.reference.delete().await()
                        }
                    }
                }
            } catch (_: Exception) {}

            // NOTE: Discussions collection is PRESERVED! Super Admin retains all discussions,
            // doubts, answers, and student records for this batch.
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun restoreSection(sectionId: String): Result<Unit> {
        return try {
            val restoreUpdates = mapOf(
                "isArchived" to false,
                "isDeleted" to false,
                "archivedAt" to 0L
            )
            try {
                firestore.collection("all_sections").document(sectionId)
                    .set(restoreUpdates, com.google.firebase.firestore.SetOptions.merge()).await()
            } catch (_: Exception) {}
            try {
                userDocRef.collection("sections").document(sectionId)
                    .set(restoreUpdates, com.google.firebase.firestore.SetOptions.merge()).await()
            } catch (_: Exception) {}
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun getStudents(): Flow<List<Student>> = callbackFlow {
        val myStudentsRef = userDocRef.collection("students")
        val allStudentsRef = firestore.collection("all_students")

        var myStudents = emptyList<Student>()
        var globalStudents = emptyList<Student>()

        fun emitCombined() {
            val combined = (myStudents + globalStudents)
                .associateBy { it.id }
                .values
                .sortedBy { it.name.lowercase() }
            trySend(combined)
        }

        val l1 = myStudentsRef.addSnapshotListener { snapshot, error ->
            if (error == null && snapshot != null) {
                myStudents = snapshot.documents.mapNotNull { it.toObject(Student::class.java)?.copy(id = it.id) }
                emitCombined()
            }
        }

        val l2 = allStudentsRef.addSnapshotListener { snapshot, error ->
            if (error == null && snapshot != null) {
                globalStudents = snapshot.documents.mapNotNull { it.toObject(Student::class.java)?.copy(id = it.id) }
                emitCombined()
            }
        }

        awaitClose {
            l1.remove()
            l2.remove()
        }
    }

    override fun getStudent(studentId: String): Flow<Student?> = callbackFlow {
        var myStudent: Student? = null
        var globalStudent: Student? = null

        fun emitLatest() {
            val s = myStudent ?: globalStudent
            trySend(s)
        }

        val l1 = userDocRef.collection("students").document(studentId)
            .addSnapshotListener { snapshot, error ->
                if (error == null && snapshot != null && snapshot.exists()) {
                    myStudent = snapshot.toObject(Student::class.java)?.copy(id = snapshot.id)
                } else {
                    myStudent = null
                }
                emitLatest()
            }

        val l2 = firestore.collection("all_students").document(studentId)
            .addSnapshotListener { snapshot, error ->
                if (error == null && snapshot != null && snapshot.exists()) {
                    globalStudent = snapshot.toObject(Student::class.java)?.copy(id = snapshot.id)
                } else {
                    globalStudent = null
                }
                emitLatest()
            }

        awaitClose {
            l1.remove()
            l2.remove()
        }
    }

    override fun getStudentsBySection(sectionId: String): Flow<List<Student>> = callbackFlow {
        val myStudentsRef = userDocRef.collection("students").whereEqualTo("sectionId", sectionId)
        val allStudentsRef = firestore.collection("all_students").whereEqualTo("sectionId", sectionId)

        var myStudents = emptyList<Student>()
        var globalStudents = emptyList<Student>()

        fun emitCombined() {
            val combined = (myStudents + globalStudents)
                .associateBy { it.id }
                .values
                .sortedBy { it.name.lowercase() }
            trySend(combined)
        }

        val l1 = myStudentsRef.addSnapshotListener { snapshot, error ->
            if (error == null && snapshot != null) {
                myStudents = snapshot.documents.mapNotNull { it.toObject(Student::class.java)?.copy(id = it.id) }
                emitCombined()
            }
        }

        val l2 = allStudentsRef.addSnapshotListener { snapshot, error ->
            if (error == null && snapshot != null) {
                globalStudents = snapshot.documents.mapNotNull { it.toObject(Student::class.java)?.copy(id = it.id) }
                emitCombined()
            }
        }

        awaitClose {
            l1.remove()
            l2.remove()
        }
    }

    override suspend fun addStudent(student: Student): Result<Unit> {
        return try {
            val docRef = userDocRef.collection("students").document()
            val newStudent = student.copy(id = docRef.id)
            docRef.set(newStudent).await()
            try {
                firestore.collection("all_students").document(docRef.id).set(newStudent).await()
            } catch (_: Exception) {}

            if (newStudent.amountPaidThisMonth > 0.0) {
                try {
                    val calendar = java.util.Calendar.getInstance()
                    val payDoc = userDocRef.collection("fee_payments").document()
                    val initialPayment = FeePayment(
                        id = payDoc.id,
                        studentId = docRef.id,
                        amountPaid = newStudent.amountPaidThisMonth,
                        paymentDate = System.currentTimeMillis(),
                        forMonth = if (newStudent.lastPaymentMonth in 1..12) newStudent.lastPaymentMonth else calendar.get(java.util.Calendar.MONTH) + 1,
                        forYear = if (newStudent.lastPaymentYear > 2000) newStudent.lastPaymentYear else calendar.get(java.util.Calendar.YEAR)
                    )
                    payDoc.set(initialPayment).await()
                    try {
                        firestore.collection("all_fee_payments").document(payDoc.id).set(initialPayment).await()
                    } catch (_: Exception) {}
                } catch (_: Exception) {}
            }

            if (student.email.isNotBlank()) {
                val cleanEmail = student.email.trim().lowercase()
                var sectionName = "Batch"
                var assignedFacultyName = ""
                try {
                    val secDoc = userDocRef.collection("sections").document(student.sectionId).get().await()
                    sectionName = secDoc.getString("name") ?: "Batch"
                    assignedFacultyName = secDoc.getString("assignedFacultyName") ?: ""
                } catch (_: Exception) {
                    try {
                        val secDoc = firestore.collection("all_sections").document(student.sectionId).get().await()
                        sectionName = secDoc.getString("name") ?: "Batch"
                        assignedFacultyName = secDoc.getString("assignedFacultyName") ?: ""
                    } catch (_: Exception) {}
                }

                val rosterEntry = mapOf(
                    "email" to cleanEmail,
                    "facultyId" to userId,
                    "sectionId" to student.sectionId,
                    "sectionName" to sectionName,
                    "assignedFacultyName" to assignedFacultyName,
                    "studentName" to student.name,
                    "studentId" to docRef.id,
                    "isActive" to true,
                    "updatedAt" to System.currentTimeMillis()
                )
                firestore.collection("email_roster").document("${cleanEmail}_${student.sectionId}").set(rosterEntry).await()
                firestore.collection("email_roster").document(cleanEmail).set(rosterEntry).await()
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun addStudents(students: List<Student>): Result<Int> {
        return try {
            if (students.isEmpty()) return Result.success(0)
            val studentsCol = userDocRef.collection("students")
            var count = 0

            var sectionName = "Batch"
            var assignedFacultyName = ""
            val targetSectionId = students.firstOrNull()?.sectionId ?: ""
            if (targetSectionId.isNotBlank()) {
                try {
                    val secDoc = userDocRef.collection("sections").document(targetSectionId).get().await()
                    sectionName = secDoc.getString("name") ?: "Batch"
                    assignedFacultyName = secDoc.getString("assignedFacultyName") ?: ""
                } catch (_: Exception) {
                    try {
                        val secDoc = firestore.collection("all_sections").document(targetSectionId).get().await()
                        sectionName = secDoc.getString("name") ?: "Batch"
                        assignedFacultyName = secDoc.getString("assignedFacultyName") ?: ""
                    } catch (_: Exception) {}
                }
            }

            // Firestore write batches allow up to 500 operations per commit
            for (chunk in students.chunked(200)) {
                val batch = firestore.batch()
                for (student in chunk) {
                    val docRef = studentsCol.document()
                    val newStudent = student.copy(id = docRef.id)
                    batch.set(docRef, newStudent)
                    batch.set(firestore.collection("all_students").document(docRef.id), newStudent)
                    count++

                    if (student.email.isNotBlank()) {
                        val cleanEmail = student.email.trim().lowercase()
                        val rosterRef = firestore.collection("email_roster").document(cleanEmail)
                        val rosterMultiRef = firestore.collection("email_roster").document("${cleanEmail}_${student.sectionId}")
                        val rosterEntry = mapOf(
                            "email" to cleanEmail,
                            "facultyId" to userId,
                            "sectionId" to student.sectionId,
                            "sectionName" to sectionName,
                            "assignedFacultyName" to assignedFacultyName,
                            "studentName" to student.name,
                            "studentId" to docRef.id,
                            "isActive" to true,
                            "updatedAt" to System.currentTimeMillis()
                        )
                        batch.set(rosterRef, rosterEntry)
                        batch.set(rosterMultiRef, rosterEntry)
                    }
                }
                // Write locally immediately; wait at most 2.5s for remote server acknowledgment
                // so the user UI never hangs indefinitely when offline or on slow networks
                withTimeoutOrNull(2500) {
                    batch.commit().await()
                }
            }
            Result.success(count)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateStudent(student: Student): Result<Unit> {
        return try {
            userDocRef.collection("students").document(student.id).set(student).await()
            try {
                firestore.collection("all_students").document(student.id).set(student).await()
            } catch (_: Exception) {}

            if (student.email.isNotBlank()) {
                val cleanEmail = student.email.trim().lowercase()
                var sectionName = "Batch"
                var assignedFacultyName = ""
                try {
                    val secDoc = userDocRef.collection("sections").document(student.sectionId).get().await()
                    sectionName = secDoc.getString("name") ?: "Batch"
                    assignedFacultyName = secDoc.getString("assignedFacultyName") ?: ""
                } catch (_: Exception) {
                    try {
                        val secDoc = firestore.collection("all_sections").document(student.sectionId).get().await()
                        sectionName = secDoc.getString("name") ?: "Batch"
                        assignedFacultyName = secDoc.getString("assignedFacultyName") ?: ""
                    } catch (_: Exception) {}
                }

                val rosterEntry = mapOf(
                    "email" to cleanEmail,
                    "facultyId" to userId,
                    "sectionId" to student.sectionId,
                    "sectionName" to sectionName,
                    "assignedFacultyName" to assignedFacultyName,
                    "studentName" to student.name,
                    "studentId" to student.id,
                    "isActive" to student.isActive,
                    "updatedAt" to System.currentTimeMillis()
                )
                firestore.collection("email_roster").document("${cleanEmail}_${student.sectionId}").set(rosterEntry).await()
                firestore.collection("email_roster").document(cleanEmail).set(rosterEntry).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteStudent(studentId: String): Result<Unit> {
        return try {
            var studentEmail = ""
            try {
                val snap = userDocRef.collection("students").document(studentId).get().await()
                studentEmail = snap.getString("email") ?: ""
            } catch (_: Exception) {}

            userDocRef.collection("students").document(studentId).delete().await()
            try {
                firestore.collection("all_students").document(studentId).delete().await()
            } catch (_: Exception) {}

            if (studentEmail.isNotBlank()) {
                val cleanEmail = studentEmail.trim().lowercase()
                try {
                    firestore.collection("email_roster").document(cleanEmail).delete().await()
                } catch (_: Exception) {}
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun getFeePayments(): Flow<List<FeePayment>> = callbackFlow {
        var myPayments = emptyList<FeePayment>()
        var globalPayments = emptyList<FeePayment>()

        fun emitCombined() {
            val combined = (myPayments + globalPayments)
                .associateBy { it.id }
                .values
                .sortedByDescending { it.paymentDate }
            trySend(combined)
        }

        val l1 = userDocRef.collection("fee_payments")
            .addSnapshotListener { snapshot, error ->
                if (error == null && snapshot != null) {
                    myPayments = snapshot.documents.mapNotNull { it.toObject(FeePayment::class.java)?.copy(id = it.id) }
                    emitCombined()
                } else if (error != null) {
                    emitCombined()
                }
            }

        val l2 = firestore.collection("all_fee_payments")
            .addSnapshotListener { snapshot, error ->
                if (error == null && snapshot != null) {
                    globalPayments = snapshot.documents.mapNotNull { it.toObject(FeePayment::class.java)?.copy(id = it.id) }
                    emitCombined()
                } else if (error != null) {
                    emitCombined()
                }
            }

        awaitClose {
            l1.remove()
            l2.remove()
        }
    }

    override fun getFeePaymentsForStudent(studentId: String): Flow<List<FeePayment>> = callbackFlow {
        var myPayments = emptyList<FeePayment>()
        var globalPayments = emptyList<FeePayment>()

        fun emitCombined() {
            val combined = (myPayments + globalPayments)
                .associateBy { it.id }
                .values
                .sortedByDescending { it.paymentDate }
            trySend(combined)
        }

        val l1 = userDocRef.collection("fee_payments")
            .whereEqualTo("studentId", studentId)
            .addSnapshotListener { snapshot, error ->
                if (error == null && snapshot != null) {
                    myPayments = snapshot.documents.mapNotNull { it.toObject(FeePayment::class.java)?.copy(id = it.id) }
                    emitCombined()
                } else if (error != null) {
                    emitCombined()
                }
            }

        val l2 = firestore.collection("all_fee_payments")
            .whereEqualTo("studentId", studentId)
            .addSnapshotListener { snapshot, error ->
                if (error == null && snapshot != null) {
                    globalPayments = snapshot.documents.mapNotNull { it.toObject(FeePayment::class.java)?.copy(id = it.id) }
                    emitCombined()
                } else if (error != null) {
                    emitCombined()
                }
            }

        awaitClose {
            l1.remove()
            l2.remove()
        }
    }

    override suspend fun addFeePayment(payment: FeePayment): Result<Unit> {
        return try {
            val docRef = if (payment.id.isNotBlank()) userDocRef.collection("fee_payments").document(payment.id) else userDocRef.collection("fee_payments").document()
            val newPayment = payment.copy(id = docRef.id)
            docRef.set(newPayment).await()
            try {
                firestore.collection("all_fee_payments").document(docRef.id).set(newPayment).await()
            } catch (_: Exception) {}
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteFeePayment(paymentId: String): Result<Unit> {
        return try {
            if (paymentId.isNotBlank()) {
                userDocRef.collection("fee_payments").document(paymentId).delete().await()
                try {
                    firestore.collection("all_fee_payments").document(paymentId).delete().await()
                } catch (_: Exception) {}
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
