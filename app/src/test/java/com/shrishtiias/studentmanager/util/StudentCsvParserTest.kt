package com.shrishtiias.studentmanager.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class StudentCsvParserTest {

    @Test
    fun parse_standardCsvWithHeader_success() {
        val csv = """
            Name, Phone, MonthlyFee, Details, Address
            Aarav Sharma, 9876543210, 1500, Roll: 101, New Delhi
            Priya Patel, 9876543211, 2000, Roll: 102, Mumbai
        """.trimIndent()

        val result = StudentCsvParser.parse(ByteArrayInputStream(csv.toByteArray()), "sec1")

        assertEquals(2, result.students.size)
        assertEquals(0, result.skippedRows)
        assertEquals("Aarav Sharma", result.students[0].name)
        assertEquals("9876543210", result.students[0].phone)
        assertEquals(1500.0, result.students[0].monthlyFeeAmount, 0.001)
        assertEquals("Roll: 101", result.students[0].details)
        assertEquals("New Delhi", result.students[0].address)
        assertEquals("sec1", result.students[0].sectionId)

        assertEquals("Priya Patel", result.students[1].name)
        assertEquals(2000.0, result.students[1].monthlyFeeAmount, 0.001)
    }

    @Test
    fun parse_csvWithEmail_success() {
        val csv = """
            Name, Email, Phone, MonthlyFee
            Dev Anand, dev@college.edu, 9876543210, 1800
        """.trimIndent()

        val result = StudentCsvParser.parse(ByteArrayInputStream(csv.toByteArray()), "sec1")

        assertEquals(1, result.students.size)
        assertEquals("Dev Anand", result.students[0].name)
        assertEquals("dev@college.edu", result.students[0].email)
        assertEquals(1800.0, result.students[0].monthlyFeeAmount, 0.001)
    }

    @Test
    fun parse_csvWithQuotedCommas_success() {
        val csv = """
            Name, Phone, MonthlyFee, Details, Address
            "Sharma, Aarav", 9876543210, 1500, "Section A, Roll 101", "Sector 14, New Delhi"
        """.trimIndent()

        val result = StudentCsvParser.parse(ByteArrayInputStream(csv.toByteArray()), "sec1")

        assertEquals(1, result.students.size)
        assertEquals("Sharma, Aarav", result.students[0].name)
        assertEquals("Section A, Roll 101", result.students[0].details)
        assertEquals("Sector 14, New Delhi", result.students[0].address)
    }

    @Test
    fun parse_semicolonSeparator_success() {
        val csv = """
            Name; Phone; MonthlyFee; Details
            Rohan Gupta; 9876543212; 1800; Physics Batch
        """.trimIndent()

        val result = StudentCsvParser.parse(ByteArrayInputStream(csv.toByteArray()), "sec1")

        assertEquals(1, result.students.size)
        assertEquals("Rohan Gupta", result.students[0].name)
        assertEquals(1800.0, result.students[0].monthlyFeeAmount, 0.001)
    }

    @Test
    fun parse_currencySymbolsAndCommasInFee_parsedCorrectly() {
        val csv = """
            Student Name, Contact, Fee Amount
            John Doe, 1234567890, "₹2,500.00"
        """.trimIndent()

        val result = StudentCsvParser.parse(ByteArrayInputStream(csv.toByteArray()), "sec1")

        assertEquals(1, result.students.size)
        assertEquals("John Doe", result.students[0].name)
        assertEquals(2500.0, result.students[0].monthlyFeeAmount, 0.001)
    }

    @Test
    fun parse_blankNames_areSkipped() {
        val csv = """
            Name, Phone, MonthlyFee
            Valid Student, 9999999999, 1000
            , 8888888888, 1000
            Another Student, 7777777777, 1200
        """.trimIndent()

        val result = StudentCsvParser.parse(ByteArrayInputStream(csv.toByteArray()), "sec1")

        assertEquals(2, result.students.size)
        assertEquals(1, result.skippedRows)
        assertEquals("Valid Student", result.students[0].name)
        assertEquals("Another Student", result.students[1].name)
    }

    @Test
    fun parse_emptyInput_returnsEmptyResult() {
        val csv = ""
        val result = StudentCsvParser.parse(ByteArrayInputStream(csv.toByteArray()), "sec1")

        assertTrue(result.students.isEmpty())
        assertEquals(0, result.totalRowsRead)
    }
}
