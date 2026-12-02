package com.shrishtiias.studentmanager.domain.repository

import com.shrishtiias.studentmanager.domain.model.Assessment
import com.shrishtiias.studentmanager.domain.model.AssessmentResult
import com.shrishtiias.studentmanager.domain.model.AttendanceSession
import kotlinx.coroutines.flow.Flow

interface AcademicRepository {
    // Attendance
    fun getAttendanceSessions(sectionId: String, facultyId: String = ""): Flow<List<AttendanceSession>>
    fun getAttendanceSession(sessionId: String): Flow<AttendanceSession?>
    suspend fun saveAttendanceSession(session: AttendanceSession): Result<Unit>
    suspend fun deleteAttendanceSession(sessionId: String): Result<Unit>
    fun getAttendanceSessionsForStudent(studentId: String): Flow<List<AttendanceSession>>

    // Assessments
    fun getAssessments(sectionId: String, facultyId: String = ""): Flow<List<Assessment>>
    fun getAssessment(assessmentId: String): Flow<Assessment?>
    suspend fun createAssessment(assessment: Assessment): Result<String> // returns assessmentId
    suspend fun updateAssessment(assessment: Assessment): Result<Unit>
    suspend fun deleteAssessment(assessmentId: String): Result<Unit>

    // Assessment Results
    fun getResultsForAssessment(assessmentId: String, facultyId: String = ""): Flow<List<AssessmentResult>>
    fun getResultsForStudent(studentId: String, facultyId: String = ""): Flow<List<AssessmentResult>>
    suspend fun saveAssessmentResult(result: AssessmentResult): Result<Unit>
    suspend fun saveAssessmentResultsBatch(results: List<AssessmentResult>): Result<Unit>
}
