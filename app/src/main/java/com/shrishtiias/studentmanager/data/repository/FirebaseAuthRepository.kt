package com.shrishtiias.studentmanager.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.shrishtiias.studentmanager.domain.model.AppUser
import com.shrishtiias.studentmanager.domain.repository.AuthRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

import com.google.firebase.firestore.FirebaseFirestore

class FirebaseAuthRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : AuthRepository {

    override val currentUser: Flow<AppUser?> = callbackFlow {
        var profileListener: com.google.firebase.firestore.ListenerRegistration? = null
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            if (user != null) {
                profileListener?.remove()
                val profileRef = firestore.collection("users").document(user.uid).collection("profile").document("info")
                profileListener = profileRef.addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        android.util.Log.e("AuthRepo", "Error listening to profile info", error)
                        return@addSnapshotListener
                    }
                    val adminId = snapshot?.getString("adminId") ?: generateAdminId(user.uid)
                    val role = snapshot?.getString("role") ?: "Faculty"
                    val isSuperAdmin = snapshot?.getBoolean("isSuperAdmin") ?: (role != "Student")
                    val enrolledFacultyId = snapshot?.getString("enrolledFacultyId") ?: ""
                    val enrolledSectionId = snapshot?.getString("enrolledSectionId") ?: ""
                    val enrolledSectionName = snapshot?.getString("enrolledSectionName") ?: ""
                    val studentProfileId = snapshot?.getString("studentProfileId") ?: ""

                    val rawBatches = snapshot?.get("enrolledBatches") as? List<Map<String, Any>> ?: emptyList()
                    val batchList = rawBatches.mapNotNull { bMap ->
                        val sId = bMap["sectionId"] as? String ?: ""
                        val sName = bMap["sectionName"] as? String ?: "Batch"
                        val fId = bMap["facultyId"] as? String ?: ""
                        val pId = bMap["studentProfileId"] as? String ?: ""
                        val facName = bMap["assignedFacultyName"] as? String ?: bMap["facultyName"] as? String ?: ""
                        val isArchived = bMap["isArchived"] as? Boolean ?: false
                        if (sId.isNotBlank() && !isArchived) com.shrishtiias.studentmanager.domain.model.EnrolledBatch(sId, sName, fId, pId, facName) else null
                    }.toMutableList()

                    if (batchList.isEmpty() && enrolledSectionId.isNotBlank()) {
                        batchList.add(
                            com.shrishtiias.studentmanager.domain.model.EnrolledBatch(
                                sectionId = enrolledSectionId,
                                sectionName = enrolledSectionName.ifBlank { "Enrolled Batch" },
                                facultyId = enrolledFacultyId,
                                studentProfileId = studentProfileId,
                                assignedFacultyName = snapshot?.getString("assignedFacultyName") ?: ""
                            )
                        )
                    }

                    trySend(
                        AppUser(
                            uid = user.uid,
                            email = user.email ?: "",
                            name = snapshot?.getString("name") ?: user.displayName ?: "",
                            adminId = adminId,
                            role = role,
                            isSuperAdmin = isSuperAdmin,
                            enrolledFacultyId = enrolledFacultyId,
                            enrolledSectionId = enrolledSectionId,
                            enrolledSectionName = enrolledSectionName,
                            studentProfileId = studentProfileId,
                            enrolledBatches = batchList
                        )
                    )
                }
            } else {
                profileListener?.remove()
                trySend(null)
            }
        }
        auth.addAuthStateListener(listener)
        awaitClose {
            auth.removeAuthStateListener(listener)
            profileListener?.remove()
        }
    }

    override suspend fun login(email: String, password: String, selectedRole: String): Result<Unit> {
        return try {
            auth.signInWithEmailAndPassword(email, password).await()
            val user = auth.currentUser
            if (user != null) {
                val cleanEmail = (user.email ?: email).trim().lowercase()
                val profileRef = firestore.collection("users").document(user.uid).collection("profile").document("info")
                val updates = mutableMapOf<String, Any>(
                    "email" to cleanEmail
                )
                if (selectedRole.isNotBlank()) {
                    updates["role"] = selectedRole
                }
                profileRef.set(updates, com.google.firebase.firestore.SetOptions.merge()).await()
                try {
                    syncBatchAllocationByEmail()
                } catch (_: Exception) {}
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun signUp(email: String, password: String, name: String, role: String): Result<Unit> {
        return try {
            val result = auth.createUserWithEmailAndPassword(email, password).await()
            val user = result.user
            if (user != null) {
                if (name.isNotBlank()) {
                    val profileUpdates = com.google.firebase.auth.UserProfileChangeRequest.Builder()
                        .setDisplayName(name)
                        .build()
                    user.updateProfile(profileUpdates).await()
                }
                val adminId = generateAdminId(user.uid)
                
                var enrolledFacultyId = ""
                var enrolledSectionId = ""
                var enrolledSectionName = ""
                var studentProfileId = ""
                var finalRole = role
                var studentName = name

                // Check auto-allocation from email_roster
                val cleanEmail = email.trim().lowercase()
                try {
                    val rosterDoc = firestore.collection("email_roster").document(cleanEmail).get().await()
                    if (rosterDoc.exists() && rosterDoc.getBoolean("isActive") != false) {
                        enrolledFacultyId = rosterDoc.getString("facultyId") ?: ""
                        enrolledSectionId = rosterDoc.getString("sectionId") ?: ""
                        enrolledSectionName = rosterDoc.getString("sectionName") ?: ""
                        studentProfileId = rosterDoc.getString("studentId") ?: ""
                        finalRole = "Student" // Enrolled in email roster -> always Student!
                        if (studentName.isBlank()) {
                            studentName = rosterDoc.getString("studentName") ?: ""
                        }
                    }
                } catch (_: Exception) {}

                // Save to Firestore
                firestore.collection("users").document(user.uid).collection("profile").document("info")
                    .set(
                        mapOf(
                            "adminId" to adminId,
                            "name" to studentName,
                            "email" to cleanEmail,
                            "role" to finalRole,
                            "enrolledFacultyId" to enrolledFacultyId,
                            "enrolledSectionId" to enrolledSectionId,
                            "enrolledSectionName" to enrolledSectionName,
                            "studentProfileId" to studentProfileId
                        )
                    )
                    .await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun syncBatchAllocationByEmail(): Result<Pair<String, String>> {
        val user = auth.currentUser ?: return Result.failure(Exception("Not logged in"))
        val email = user.email?.trim()?.lowercase() ?: return Result.failure(Exception("No email associated with account"))
        return try {
            val profileRef = firestore.collection("users").document(user.uid).collection("profile").document("info")
            val profileSnap = profileRef.get().await()

            val existingBatches = (profileSnap.get("enrolledBatches") as? List<Map<String, Any>> ?: emptyList())
                .associateBy { it["sectionId"] as? String ?: "" }
                .toMutableMap()

            var latestSectionId = profileSnap.getString("enrolledSectionId") ?: ""
            var latestSectionName = profileSnap.getString("enrolledSectionName") ?: ""
            var latestFacultyId = profileSnap.getString("enrolledFacultyId") ?: ""
            var latestStudentId = profileSnap.getString("studentProfileId") ?: ""
            var studentName = profileSnap.getString("name") ?: ""

            // Query all roster documents matching student's email
            val rosterQuery = firestore.collection("email_roster").whereEqualTo("email", email).get().await()
            for (doc in rosterQuery.documents) {
                if (doc.getBoolean("isActive") != false) {
                    val secId = doc.getString("sectionId") ?: ""
                    val secName = doc.getString("sectionName") ?: "Batch"
                    val facId = doc.getString("facultyId") ?: ""
                    val studId = doc.getString("studentId") ?: ""
                    val facName = doc.getString("assignedFacultyName") ?: doc.getString("facultyName") ?: ""
                    val nameInDoc = doc.getString("studentName") ?: ""
                    if (nameInDoc.isNotBlank()) studentName = nameInDoc

                    if (secId.isNotBlank()) {
                        existingBatches[secId] = mapOf(
                            "sectionId" to secId,
                            "sectionName" to secName,
                            "facultyId" to facId,
                            "studentProfileId" to studId,
                            "assignedFacultyName" to facName
                        )
                        if (latestSectionId.isBlank()) {
                            latestSectionId = secId
                            latestSectionName = secName
                            latestFacultyId = facId
                            latestStudentId = studId
                        }
                    }
                }
            }

            // Also check single legacy document if needed
            val legacyDoc = firestore.collection("email_roster").document(email).get().await()
            if (legacyDoc.exists() && legacyDoc.getBoolean("isActive") != false) {
                val secId = legacyDoc.getString("sectionId") ?: ""
                val secName = legacyDoc.getString("sectionName") ?: "Batch"
                val facId = legacyDoc.getString("facultyId") ?: ""
                val studId = legacyDoc.getString("studentId") ?: ""
                val facName = legacyDoc.getString("assignedFacultyName") ?: legacyDoc.getString("facultyName") ?: ""
                val nameInDoc = legacyDoc.getString("studentName") ?: ""
                if (nameInDoc.isNotBlank()) studentName = nameInDoc

                if (secId.isNotBlank()) {
                    existingBatches[secId] = mapOf(
                        "sectionId" to secId,
                        "sectionName" to secName,
                        "facultyId" to facId,
                        "studentProfileId" to studId,
                        "assignedFacultyName" to facName
                    )
                    if (latestSectionId.isBlank()) {
                        latestSectionId = secId
                        latestSectionName = secName
                        latestFacultyId = facId
                        latestStudentId = studId
                    }
                }
            }

            // Filter out any batches that have been archived or deleted from active student view
            val activeKeys = mutableSetOf<String>()
            for (secId in existingBatches.keys) {
                try {
                    val secDoc = firestore.collection("all_sections").document(secId).get().await()
                    if (secDoc.exists() && secDoc.getBoolean("isArchived") != true && secDoc.getBoolean("isDeleted") != true) {
                        activeKeys.add(secId)
                        val curr = (existingBatches[secId] ?: emptyMap()).toMutableMap()
                        curr["startTime"] = secDoc.getString("startTime") ?: ""
                        curr["endTime"] = secDoc.getString("endTime") ?: ""
                        curr["startDate"] = secDoc.getString("startDate") ?: ""
                        curr["endDate"] = secDoc.getString("endDate") ?: ""
                        curr["assignedFacultyEmail"] = secDoc.getString("assignedFacultyEmail") ?: ""
                        val facName = secDoc.getString("assignedFacultyName") ?: ""
                        if (facName.isNotBlank()) curr["assignedFacultyName"] = facName
                        existingBatches[secId] = curr
                    }
                } catch (_: Exception) {
                    activeKeys.add(secId)
                }
            }
            existingBatches.keys.retainAll(activeKeys)

            if (!existingBatches.containsKey(latestSectionId)) {
                latestSectionId = existingBatches.keys.firstOrNull() ?: ""
                latestSectionName = existingBatches[latestSectionId]?.get("sectionName") as? String ?: ""
                latestFacultyId = existingBatches[latestSectionId]?.get("facultyId") as? String ?: ""
                latestStudentId = existingBatches[latestSectionId]?.get("studentProfileId") as? String ?: ""
            }

            if (existingBatches.isNotEmpty()) {
                val activeBatch = existingBatches[latestSectionId] ?: existingBatches.values.first()
                val activeSecId = activeBatch["sectionId"] as? String ?: latestSectionId
                val activeSecName = activeBatch["sectionName"] as? String ?: latestSectionName
                val activeFacId = activeBatch["facultyId"] as? String ?: latestFacultyId
                val activeStudId = activeBatch["studentProfileId"] as? String ?: latestStudentId

                val updates = mutableMapOf<String, Any>(
                    "role" to "Student",
                    "email" to email,
                    "enrolledBatches" to existingBatches.values.toList(),
                    "enrolledFacultyId" to activeFacId,
                    "enrolledSectionId" to activeSecId,
                    "enrolledSectionName" to activeSecName,
                    "studentProfileId" to activeStudId
                )
                if (studentName.isNotBlank()) {
                    updates["name"] = studentName
                }
                profileRef.set(updates, com.google.firebase.firestore.SetOptions.merge()).await()
                Result.success(Pair(activeSecId, activeSecName))
            } else {
                profileRef.set(
                    mapOf(
                        "enrolledBatches" to emptyList<Map<String, Any>>(),
                        "enrolledSectionId" to "",
                        "enrolledSectionName" to "",
                        "enrolledFacultyId" to "",
                        "studentProfileId" to ""
                    ),
                    com.google.firebase.firestore.SetOptions.merge()
                ).await()
                Result.failure(Exception("No active batch found for $email"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun switchActiveBatch(sectionId: String): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(Exception("Not logged in"))
        return try {
            val profileRef = firestore.collection("users").document(user.uid).collection("profile").document("info")
            val snap = profileRef.get().await()
            val rawBatches = snap.get("enrolledBatches") as? List<Map<String, Any>> ?: emptyList()
            val targetBatch = rawBatches.find { it["sectionId"] == sectionId }
            if (targetBatch != null) {
                profileRef.set(
                    mapOf(
                        "enrolledSectionId" to (targetBatch["sectionId"] as? String ?: ""),
                        "enrolledSectionName" to (targetBatch["sectionName"] as? String ?: "Batch"),
                        "enrolledFacultyId" to (targetBatch["facultyId"] as? String ?: ""),
                        "studentProfileId" to (targetBatch["studentProfileId"] as? String ?: "")
                    ),
                    com.google.firebase.firestore.SetOptions.merge()
                ).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateUserRole(role: String): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(Exception("Not logged in"))
        return try {
            val profileRef = firestore.collection("users").document(user.uid).collection("profile").document("info")
            profileRef.set(
                mapOf("role" to role),
                com.google.firebase.firestore.SetOptions.merge()
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun googleSignIn(idToken: String, preferredRole: String): Result<Unit> {
        return try {
            val credential = com.google.firebase.auth.GoogleAuthProvider.getCredential(idToken, null)
            val authResult = auth.signInWithCredential(credential).await()
            val user = authResult.user
            if (user != null) {
                val cleanEmail = user.email?.trim()?.lowercase() ?: ""
                var resolvedRole = preferredRole

                // If no role pre-selected, auto-detect from email_roster
                if (resolvedRole.isBlank()) {
                    var isEnrolledStudent = false
                    if (cleanEmail.isNotBlank()) {
                        try {
                            val rosterDoc = firestore.collection("email_roster").document(cleanEmail).get().await()
                            if (rosterDoc.exists() && rosterDoc.getBoolean("isActive") != false) {
                                isEnrolledStudent = true
                            }
                        } catch (_: Exception) {}
                    }
                    resolvedRole = if (isEnrolledStudent) "Student" else "Faculty"
                }

                val profileRef = firestore.collection("users").document(user.uid).collection("profile").document("info")
                val snap = profileRef.get().await()
                val adminId = snap.getString("adminId") ?: generateAdminId(user.uid)
                profileRef.set(
                    mapOf(
                        "adminId" to adminId,
                        "name" to (user.displayName ?: ""),
                        "email" to (user.email ?: ""),
                        "role" to resolvedRole
                    ),
                    com.google.firebase.firestore.SetOptions.merge()
                ).await()

                if (resolvedRole == "Student") {
                    try {
                        syncBatchAllocationByEmail()
                    } catch (_: Exception) {}
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteAccount(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val tokenResult = user.getIdToken(false).await()
            val authTimeSeconds = (tokenResult.claims["auth_time"] as? Number)?.toLong() ?: 0L
            val ageSeconds = (System.currentTimeMillis() / 1000L) - authTimeSeconds
            if (authTimeSeconds > 0L && ageSeconds > 270L) {
                return Result.failure(
                    IllegalStateException("For security verification, please sign out and sign back in once before deleting your account.")
                )
            }
            try {
                firestore.collection("users")
                    .document(user.uid)
                    .collection("profile")
                    .document("info")
                    .delete()
                    .await()
            } catch (_: Exception) {}
            user.delete().await()
            auth.signOut()
            Result.success(Unit)
        } catch (e: com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException) {
            Result.failure(
                IllegalStateException("For security verification, please sign out and sign back in once before deleting your account.")
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun logout() {
        auth.signOut()
    }

    private fun generateAdminId(uid: String): String {
        val letters = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        val digits = "0123456789"
        var hash = uid.hashCode().toLong()
        if (hash < 0) hash = -hash
        
        val l1 = letters[(hash % 26).toInt()]
        hash /= 26
        val l2 = letters[(hash % 26).toInt()]
        hash /= 26
        
        val d1 = digits[(hash % 10).toInt()]
        hash /= 10
        val d2 = digits[(hash % 10).toInt()]
        hash /= 10
        val d3 = digits[(hash % 10).toInt()]
        hash /= 10
        
        val l3 = letters[(hash % 26).toInt()]
        
        return "$l1$l2$d1$d2$d3$l3"
    }
}
