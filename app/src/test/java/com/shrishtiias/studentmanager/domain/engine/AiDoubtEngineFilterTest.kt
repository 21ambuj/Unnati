package com.shrishtiias.studentmanager.domain.engine

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiDoubtEngineFilterTest {

    @Test
    fun `rejects Hinglish and English schedule logistics and greetings`() {
        val nonAcademicMessages = listOf(
            "hi",
            "hello bhai",
            "kal clas hai kya",
            "kal class h kya?",
            "aaj chutti hai kya",
            "is there class tomorrow?",
            "sir aayenge kya aaj?",
            "notes bhejo please",
            "fees kitni hai sir",
            "ok sir samajh gaya",
            "Follow-up question on 'Binary search': kal clas hai kya"
        )

        nonAcademicMessages.forEach { msg ->
            assertFalse("Expected non-academic for: $msg", AiDoubtEngine.isAcademicDoubt(msg, "DSA Batch"))
        }
    }

    @Test
    fun `allows genuine educational doubts in English and Hinglish`() {
        val academicDoubts = listOf(
            "What is binary search?",
            "binary search",
            "recursion kya hota hai",
            "explain OOP polymorphism with java example",
            "kal ke exam ke liye Dijkstra algorithm explain karo",
            "Why does SQL INNER JOIN filter unmatched rows?",
            "Follow-up question on 'Binary search O(log n)': why use low + (high - low) / 2?"
        )

        academicDoubts.forEach { msg ->
            assertTrue("Expected academic doubt for: $msg", AiDoubtEngine.isAcademicDoubt(msg, "DSA Batch"))
        }
    }
}
