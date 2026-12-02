package com.shrishtiias.studentmanager.domain.engine

import com.shrishtiias.studentmanager.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class AcademicIntelligenceEngineTest {

    @Test
    fun testAttendanceCalculation_presentAndLateHandledCorrectly() {
        val student = Student(id = "s1", name = "Test Student")
        val sessions = listOf(
            AttendanceSession(id = "1", date = 1000L, records = mapOf("s1" to "present")),
            AttendanceSession(id = "2", date = 2000L, records = mapOf("s1" to "late")),
            AttendanceSession(id = "3", date = 3000L, records = mapOf("s1" to "absent")),
            AttendanceSession(id = "4", date = 4000L, records = mapOf("s1" to "excused")) // Excused shouldn't count in denominator
        )

        val profile = AcademicIntelligenceEngine.evaluateStudent(
            student = student,
            sessions = sessions,
            assessments = emptyList(),
            results = emptyList()
        )

        // Eligible sessions: 3 (present, late, absent).
        // Attendance score: 1 (present) + 0.5 (late) = 1.5 out of 3 = 50.0%
        assertEquals(3, profile.totalSessionsEligible)
        assertEquals(50.0, profile.attendancePercentage, 0.1)
    }

    @Test
    fun testDecliningTrendAndGapDetection() {
        val student = Student(id = "s1", name = "Student A")
        val sessions = listOf(
            AttendanceSession(id = "1", records = mapOf("s1" to "present")),
            AttendanceSession(id = "2", records = mapOf("s1" to "present")),
            AttendanceSession(id = "3", records = mapOf("s1" to "absent"))
        )

        val topics = listOf(
            AssessmentTopic("t1", "Algebra", 30.0),
            AssessmentTopic("t2", "Linear Equations", 30.0),
            AssessmentTopic("t3", "Geometry", 40.0)
        )

        val assessment1 = Assessment(id = "a1", topics = topics, maxMarks = 100.0)
        val assessment2 = Assessment(id = "a2", topics = topics, maxMarks = 100.0)

        // Test 1: 78/100
        val result1 = AssessmentResult(
            id = "r1",
            assessmentId = "a1",
            studentId = "s1",
            totalMarks = 78.0,
            maximumMarks = 100.0,
            recordedAt = 1000L
        )

        // Test 2: 43/100 (Algebra: 10/30, Linear: 8/30, Geometry: 25/40)
        val result2 = AssessmentResult(
            id = "r2",
            assessmentId = "a2",
            studentId = "s1",
            totalMarks = 43.0,
            maximumMarks = 100.0,
            topicScores = mapOf(
                "t1" to TopicScore(10.0, 30.0), // 33.3% -> weak
                "t2" to TopicScore(8.0, 30.0),  // 26.7% -> weak
                "t3" to TopicScore(25.0, 40.0)  // 62.5% -> good
            ),
            recordedAt = 2000L
        )

        val profile = AcademicIntelligenceEngine.evaluateStudent(
            student = student,
            sessions = sessions,
            assessments = listOf(assessment1, assessment2),
            results = listOf(result1, result2)
        )

        assertEquals(PerformanceTrend.DECLINING, profile.performanceTrend)
        assertTrue(profile.weakTopics.contains("Algebra"))
        assertTrue(profile.weakTopics.contains("Linear Equations"))
        assertFalse(profile.weakTopics.contains("Geometry"))
        assertEquals(AcademicRiskLevel.NEEDS_ATTENTION, profile.riskLevel)
        assertTrue(profile.evidenceStatements.any { it.contains("declined") })
    }
}
