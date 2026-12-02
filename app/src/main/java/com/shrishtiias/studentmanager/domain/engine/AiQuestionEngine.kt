package com.shrishtiias.studentmanager.domain.engine

import com.shrishtiias.studentmanager.domain.model.GeneratedQuestion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

object AiQuestionEngine {

    suspend fun generateQuestions(
        subject: String,
        topic: String,
        difficulty: String,
        count: Int,
        questionType: String,
        apiKey: String? = null
    ): List<GeneratedQuestion> = withContext(Dispatchers.IO) {
        val safeCount = count.coerceIn(1, 20)

        if (!apiKey.isNullOrBlank()) {
            try {
                val aiQuestions = callGeminiForQuestions(subject, topic, difficulty, safeCount, questionType, apiKey)
                if (aiQuestions.isNotEmpty()) return@withContext aiQuestions
            } catch (e: Exception) {
                // Fallback to deterministic question templates
            }
        }

        return@withContext buildDeterministicQuestions(subject, topic, difficulty, safeCount, questionType)
    }

    private fun buildDeterministicQuestions(
        subject: String,
        topic: String,
        difficulty: String,
        count: Int,
        questionType: String
    ): List<GeneratedQuestion> {
        val questions = mutableListOf<GeneratedQuestion>()

        for (i in 1..count) {
            if (questionType == "MCQ") {
                questions.add(
                    GeneratedQuestion(
                        id = UUID.randomUUID().toString(),
                        questionText = "[$difficulty] In $subject, which of the following statements is conceptually correct regarding $topic (Concept $i)?",
                        options = listOf(
                            "Option A: Fundamental property holds true under standard conditions.",
                            "Option B: Inversely proportional relation across all variables.",
                            "Option C: Depends solely on boundary constraints.",
                            "Option D: Inapplicable in non-linear states."
                        ),
                        correctAnswerIndex = 0,
                        explanation = "Option A correctly reflects the foundational premise of $topic as covered in standard $subject curriculum.",
                        topic = topic,
                        difficulty = difficulty,
                        questionType = "MCQ"
                    )
                )
            } else {
                questions.add(
                    GeneratedQuestion(
                        id = UUID.randomUUID().toString(),
                        questionText = "State and explain the fundamental principle of $topic in $subject with an illustrative example.",
                        options = emptyList(),
                        correctAnswerIndex = -1,
                        explanation = "A complete answer should define $topic, present the governing formula or rule, and illustrate it with a practical problem.",
                        topic = topic,
                        difficulty = difficulty,
                        questionType = "SHORT_ANSWER"
                    )
                )
            }
        }

        return questions
    }

    private fun callGeminiForQuestions(
        subject: String,
        topic: String,
        difficulty: String,
        count: Int,
        questionType: String,
        apiKey: String
    ): List<GeneratedQuestion> {
        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=$apiKey"
        val url = URL(endpoint)
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("Content-Type", "application/json")
        conn.connectTimeout = 10000
        conn.readTimeout = 15000
        conn.doOutput = true

        val prompt = """
            You are an Academic Question Author in the UNNATI system.
            Generate $count $difficulty level $questionType questions for the subject '$subject' on the topic '$topic'.
            
            Respond ONLY with a JSON array of questions in this format:
            [
              {
                "questionText": "...",
                "options": ["A", "B", "C", "D"], // exactly 4 items for MCQ, empty for SHORT_ANSWER
                "correctAnswerIndex": 0, // index of correct option (0-3), or -1 for SHORT_ANSWER
                "explanation": "..."
              }
            ]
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

                val array = org.json.JSONArray(text)
                val resultList = mutableListOf<GeneratedQuestion>()
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val qText = obj.optString("questionText", "")
                    val optsJson = obj.optJSONArray("options")
                    val opts = mutableListOf<String>()
                    if (optsJson != null) {
                        for (j in 0 until optsJson.length()) opts.add(optsJson.getString(j))
                    }
                    val correctIdx = obj.optInt("correctAnswerIndex", 0)
                    val expl = obj.optString("explanation", "")

                    resultList.add(
                        GeneratedQuestion(
                            id = UUID.randomUUID().toString(),
                            questionText = qText,
                            options = opts,
                            correctAnswerIndex = correctIdx,
                            explanation = expl,
                            topic = topic,
                            difficulty = difficulty,
                            questionType = questionType
                        )
                    )
                }
                return resultList
            }
        }
        return emptyList()
    }
}
