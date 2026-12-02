package com.shrishtiias.studentmanager.domain.engine

import com.shrishtiias.studentmanager.domain.model.Assessment
import com.shrishtiias.studentmanager.domain.model.AssessmentResult
import com.shrishtiias.studentmanager.domain.model.AttendanceSession
import com.shrishtiias.studentmanager.domain.model.AttendanceStatus
import com.shrishtiias.studentmanager.domain.model.Student

enum class AcademicRiskLevel(val label: String, val description: String) {
    NEEDS_ATTENTION("Needs Attention", "Academic metrics or attendance require immediate teacher intervention."),
    MODERATE_CONCERN("Moderate Concern", "Some topics or attendance numbers are dipping below target."),
    PERFORMING_WELL("Performing Well", "Student is consistently meeting or exceeding academic standards."),
    INSUFFICIENT_DATA("Insufficient Data", "More test or attendance records are needed for a confident evaluation.")
}

enum class PerformanceTrend(val label: String) {
    IMPROVING("Improving"),
    STABLE("Stable"),
    DECLINING("Declining"),
    UNKNOWN("Unknown")
}

data class TopicPerformance(
    val topicId: String,
    val topicName: String,
    val totalObtained: Double,
    val totalMaximum: Double,
    val percentage: Double,
    val isWeak: Boolean
)

data class StudentAcademicProfile(
    val studentId: String,
    val studentName: String,
    val attendancePercentage: Double,
    val totalSessionsEligible: Int,
    val latestScorePercentage: Double?,
    val averageScorePercentage: Double?,
    val performanceTrend: PerformanceTrend,
    val trendDelta: Double,
    val topicBreakdown: List<TopicPerformance>,
    val weakTopics: List<String>,
    val riskLevel: AcademicRiskLevel,
    val evidenceStatements: List<String>,
    val hasSufficientData: Boolean
)

object AcademicIntelligenceEngine {

    const val ATTENDANCE_BENCHMARK = 75.0
    const val ATTENDANCE_CRITICAL = 65.0
    const val SCORE_PASSING_BENCHMARK = 50.0
    const val SCORE_GOOD_BENCHMARK = 65.0

    /**
     * Analyses a student using deterministic, explainable mathematical rules.
     * Evaluates attendance percentage, score trends, topic-wise gaps, and produces
     * evidence-backed risk indicators without making unsupported claims.
     */
    fun evaluateStudent(
        student: Student,
        sessions: List<AttendanceSession>,
        assessments: List<Assessment>,
        results: List<AssessmentResult>
    ): StudentAcademicProfile {
        // 1. Attendance Analysis
        var presentCount = 0
        var eligibleCount = 0

        for (session in sessions) {
            val statusStr = session.records[student.id] ?: continue
            when (AttendanceStatus.fromValue(statusStr)) {
                AttendanceStatus.PRESENT -> {
                    presentCount++
                    eligibleCount++
                }
                AttendanceStatus.ABSENT, AttendanceStatus.LATE -> {
                    eligibleCount++
                }
                AttendanceStatus.EXCUSED, AttendanceStatus.UNMARKED -> {
                    // Excused or unmarked sessions omitted from denominator
                }
            }
        }

        val attendancePct = if (eligibleCount > 0) {
            val raw = (presentCount.toDouble() / eligibleCount) * 100.0
            Math.round(raw * 10.0) / 10.0
        } else {
            100.0
        }

        // 2. Assessment Results Analysis (sorted chronologically)
        val studentResults = results.filter { it.studentId == student.id }
            .sortedBy { it.recordedAt }

        val assessmentMap = assessments.associateBy { it.id }

        val scorePercentages = studentResults.mapNotNull { res ->
            if (res.maximumMarks > 0) {
                (res.totalMarks / res.maximumMarks) * 100.0
            } else null
        }

        val latestScorePct = scorePercentages.lastOrNull()
        val averageScorePct = if (scorePercentages.isNotEmpty()) {
            Math.round(scorePercentages.average() * 10.0) / 10.0
        } else null

        // 3. Trend Calculation
        val (trend, trendDelta) = when {
            scorePercentages.size >= 2 -> {
                val previous = scorePercentages[scorePercentages.size - 2]
                val latest = scorePercentages.last()
                val delta = Math.round((latest - previous) * 10.0) / 10.0
                when {
                    delta >= 5.0 -> Pair(PerformanceTrend.IMPROVING, delta)
                    delta <= -5.0 -> Pair(PerformanceTrend.DECLINING, delta)
                    else -> Pair(PerformanceTrend.STABLE, delta)
                }
            }
            scorePercentages.size == 1 -> Pair(PerformanceTrend.STABLE, 0.0)
            else -> Pair(PerformanceTrend.UNKNOWN, 0.0)
        }

        // 4. Topic-wise Performance Aggregation
        val topicAggregates = mutableMapOf<String, Pair<Double, Double>>() // topicId -> (obtained, max)
        val topicNameMap = mutableMapOf<String, String>()

        for (res in studentResults) {
            val assessment = assessmentMap[res.assessmentId]
            assessment?.topics?.forEach { topic ->
                topicNameMap[topic.topicId] = topic.name
            }

            for ((topicId, score) in res.topicScores) {
                val current = topicAggregates.getOrDefault(topicId, Pair(0.0, 0.0))
                topicAggregates[topicId] = Pair(current.first + score.obtained, current.second + score.maximum)
            }
        }

        val topicBreakdown = topicAggregates.map { (topicId, pair) ->
            val obtained = pair.first
            val max = pair.second
            val pct = if (max > 0) Math.round((obtained / max) * 1000.0) / 10.0 else 0.0
            val isWeak = pct < SCORE_PASSING_BENCHMARK
            TopicPerformance(
                topicId = topicId,
                topicName = topicNameMap[topicId] ?: "Topic",
                totalObtained = obtained,
                totalMaximum = max,
                percentage = pct,
                isWeak = isWeak
            )
        }.sortedBy { it.percentage }

        val weakTopics = topicBreakdown.filter { it.isWeak }.map { it.topicName }

        // 5. Evidence Formulation & Risk Classification
        val evidence = mutableListOf<String>()
        val hasSufficientData = eligibleCount >= 3 && scorePercentages.size >= 1

        if (eligibleCount > 0) {
            if (attendancePct < ATTENDANCE_BENCHMARK) {
                evidence.add("Attendance is $attendancePct% (below the $ATTENDANCE_BENCHMARK% target).")
            } else {
                evidence.add("Attendance is consistent at $attendancePct%.")
            }
        }

        if (latestScorePct != null) {
            evidence.add("Latest assessment score: ${latestScorePct.toInt()}% (Average: ${averageScorePct?.toInt()}%).")
        }

        if (trend == PerformanceTrend.DECLINING) {
            evidence.add("Academic performance has declined by ${Math.abs(trendDelta)}% from the previous test.")
        } else if (trend == PerformanceTrend.IMPROVING) {
            evidence.add("Academic performance improved by +$trendDelta% compared to earlier tests.")
        }

        if (weakTopics.isNotEmpty()) {
            val weakDetails = topicBreakdown.filter { it.isWeak }
                .joinToString(", ") { "${it.topicName} (${it.percentage.toInt()}%)" }
            evidence.add("Identified weak topic(s): $weakDetails.")
        }

        val riskLevel = when {
            !hasSufficientData -> {
                evidence.add("Evaluation is preliminary due to limited data history.")
                AcademicRiskLevel.INSUFFICIENT_DATA
            }
            attendancePct < ATTENDANCE_CRITICAL ||
            (latestScorePct != null && latestScorePct < SCORE_PASSING_BENCHMARK) ||
            trend == PerformanceTrend.DECLINING && (latestScorePct ?: 100.0) < SCORE_GOOD_BENCHMARK ||
            weakTopics.size >= 2 -> {
                AcademicRiskLevel.NEEDS_ATTENTION
            }
            attendancePct < ATTENDANCE_BENCHMARK ||
            (averageScorePct != null && averageScorePct < SCORE_GOOD_BENCHMARK) ||
            weakTopics.size == 1 -> {
                AcademicRiskLevel.MODERATE_CONCERN
            }
            else -> {
                AcademicRiskLevel.PERFORMING_WELL
            }
        }

        return StudentAcademicProfile(
            studentId = student.id,
            studentName = student.name,
            attendancePercentage = attendancePct,
            totalSessionsEligible = eligibleCount,
            latestScorePercentage = latestScorePct,
            averageScorePercentage = averageScorePct,
            performanceTrend = trend,
            trendDelta = trendDelta,
            topicBreakdown = topicBreakdown,
            weakTopics = weakTopics,
            riskLevel = riskLevel,
            evidenceStatements = evidence,
            hasSufficientData = hasSufficientData
        )
    }
}
