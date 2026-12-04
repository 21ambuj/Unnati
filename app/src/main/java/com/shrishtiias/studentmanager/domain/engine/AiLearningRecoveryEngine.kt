package com.shrishtiias.studentmanager.domain.engine

import com.shrishtiias.studentmanager.domain.model.RecoveryPlan
import com.shrishtiias.studentmanager.domain.model.RecoveryTask
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

object AiLearningRecoveryEngine {

    /**
     * Synthesizes academic evidence into an actionable, personalized recovery plan.
     * Uses Gemini when an API key / endpoint is reachable; otherwise gracefully falls back
     * to pedagogical rules derived from measured facts.
     */
    
    suspend fun generateRecoveryPlan(
        profile: StudentAcademicProfile,
        sectionId: String,
        apiKey: String? = null
    ): RecoveryPlan = withContext(Dispatchers.IO) {
        val deterministicPlan = buildDeterministicPlan(profile, sectionId)

        if (apiKey.isNullOrBlank()) {
            return@withContext deterministicPlan
        }

        try {
            val aiEnhancedPlan = callGeminiForRecoveryPlan(profile, sectionId, apiKey)
            return@withContext aiEnhancedPlan ?: deterministicPlan
        } catch (e: Exception) {
            // Safe fallback to rule-based plan if network / API times out
            return@withContext deterministicPlan
        }
    }

    private fun buildDeterministicPlan(
        profile: StudentAcademicProfile,
        sectionId: String
    ): RecoveryPlan {
        val tasks = mutableListOf<RecoveryTask>()

        // 1. Weak topics tasks
        for (topic in profile.weakTopics) {
            tasks.add(
                RecoveryTask(
                    id = UUID.randomUUID().toString(),
                    title = "Revise $topic Fundamentals",
                    description = "Review class notes, foundational formulas, and solved examples for $topic.",
                    priority = "high",
                    isCompleted = false
                )
            )
            tasks.add(
                RecoveryTask(
                    id = UUID.randomUUID().toString(),
                    title = "Targeted Practice: $topic",
                    description = "Solve 10 curated practice problems focused specifically on $topic difficulty areas.",
                    priority = "medium",
                    isCompleted = false
                )
            )
        }

        // 2. Attendance tasks if attendance is below benchmark
        if (profile.attendancePercentage < AcademicIntelligenceEngine.ATTENDANCE_BENCHMARK) {
            tasks.add(
                RecoveryTask(
                    id = UUID.randomUUID().toString(),
                    title = "Catch Up on Missed Lectures",
                    description = "Attendance is at ${profile.attendancePercentage.toInt()}%. Obtain missed class notes and schedule a doubt session with the teacher.",
                    priority = "high",
                    isCompleted = false
                )
            )
        }

        // 3. Trend analysis task
        if (profile.performanceTrend == PerformanceTrend.DECLINING) {
            tasks.add(
                RecoveryTask(
                    id = UUID.randomUUID().toString(),
                    title = "Test Paper Error Review",
                    description = "Analyze the latest test paper to categorize errors into conceptual gaps vs. calculation slips.",
                    priority = "high",
                    isCompleted = false
                )
            )
        }

        // 4. Milestone follow-up assessment
        tasks.add(
            RecoveryTask(
                id = UUID.randomUUID().toString(),
                title = "Attempt Follow-Up Diagnostic Test",
                description = "Complete the teacher-assigned follow-up test to measure learning recovery.",
                priority = "high",
                isCompleted = false
            )
        )

        val summary = when (profile.riskLevel) {
            AcademicRiskLevel.NEEDS_ATTENTION ->
                "${profile.studentName} requires immediate intervention due to low scores in ${profile.weakTopics.joinToString()} and an attendance rate of ${profile.attendancePercentage.toInt()}%."
            AcademicRiskLevel.MODERATE_CONCERN ->
                "${profile.studentName} has minor learning gaps in ${profile.weakTopics.joinToString().ifBlank { "recent concepts" }}. Targeted revision is advised."
            AcademicRiskLevel.PERFORMING_WELL ->
                "${profile.studentName} is performing consistently well. Optional enrichment tasks are suggested."
            AcademicRiskLevel.INSUFFICIENT_DATA ->
                "Preliminary plan formulated while waiting for additional assessment records."
        }

        return RecoveryPlan(
            id = UUID.randomUUID().toString(),
            studentId = profile.studentId,
            sectionId = sectionId,
            studentName = profile.studentName,
            identifiedGaps = profile.weakTopics,
            evidence = profile.evidenceStatements,
            summary = summary,
            tasks = tasks,
            teacherApproved = false,
            createdAt = System.currentTimeMillis(),
            status = "pending",
            preInterventionScore = profile.latestScorePercentage ?: 0.0,
            postInterventionScore = null,
            followUpAssessmentId = null
        )
    }

    private fun callGeminiForRecoveryPlan(
        profile: StudentAcademicProfile,
        sectionId: String,
        apiKey: String
    ): RecoveryPlan? {
        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=$apiKey"
        val url = URL(endpoint)
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("Content-Type", "application/json")
        conn.connectTimeout = 10000
        conn.readTimeout = 15000
        conn.doOutput = true

        val prompt = """
            You are an Academic Recovery Assistant in the UNNATI system.
            Based on the student's verified academic evidence, output a personalized recovery plan in strict JSON.
            
            Student: ${profile.studentName}
            Attendance: ${profile.attendancePercentage}%
            Score Trend: ${profile.performanceTrend.label} (Delta: ${profile.trendDelta}%)
            Weak Topics: ${profile.weakTopics.joinToString()}
            Evidence Statements:
            ${profile.evidenceStatements.joinToString("\n")}
            
            Respond ONLY with a JSON object in this format:
            {
              "summary": "...",
              "identifiedGaps": ["..."],
              "tasks": [
                {
                  "title": "...",
                  "description": "...",
                  "priority": "high" // or "medium" or "low"
                }
              ]
            }
        """.trimIndent()

        val jsonBody = JSONObject().apply {
            val contents = org.json.JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", org.json.JSONArray().apply {
                        put(JSONObject().apply { put("text", prompt) })
                    })
                })
            }
            put("contents", contents)
            put("generationConfig", JSONObject().apply {
                put("responseMimeType", "application/json")
            })
        }

        OutputStreamWriter(conn.outputStream).use { it.write(jsonBody.toString()) }

        if (conn.responseCode == HttpURLConnection.HTTP_OK) {
            val responseText = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
            val root = JSONObject(responseText)
            val candidates = root.getJSONArray("candidates")
            if (candidates.length() > 0) {
                val content = candidates.getJSONObject(0).getJSONObject("content")
                val text = content.getJSONArray("parts").getJSONObject(0).getString("text")

                val parsedJson = JSONObject(text)
                val summary = parsedJson.optString("summary", "Personalized academic recovery plan.")
                val gapsJson = parsedJson.optJSONArray("identifiedGaps")
                val gaps = mutableListOf<String>()
                if (gapsJson != null) {
                    for (i in 0 until gapsJson.length()) gaps.add(gapsJson.getString(i))
                }

                val tasksJson = parsedJson.optJSONArray("tasks")
                val tasks = mutableListOf<RecoveryTask>()
                if (tasksJson != null) {
                    for (i in 0 until tasksJson.length()) {
                        val taskObj = tasksJson.getJSONObject(i)
                        tasks.add(
                            RecoveryTask(
                                id = UUID.randomUUID().toString(),
                                title = taskObj.optString("title", "Study Task"),
                                description = taskObj.optString("description", ""),
                                priority = taskObj.optString("priority", "medium"),
                                isCompleted = false
                            )
                        )
                    }
                }

                return RecoveryPlan(
                    id = UUID.randomUUID().toString(),
                    studentId = profile.studentId,
                    sectionId = sectionId,
                    studentName = profile.studentName,
                    identifiedGaps = if (gaps.isNotEmpty()) gaps else profile.weakTopics,
                    evidence = profile.evidenceStatements,
                    summary = summary,
                    tasks = tasks,
                    teacherApproved = false,
                    createdAt = System.currentTimeMillis(),
                    status = "pending",
                    preInterventionScore = profile.latestScorePercentage ?: 0.0,
                    postInterventionScore = null,
                    followUpAssessmentId = null
                )
            }
        }
        return null
    }
}
