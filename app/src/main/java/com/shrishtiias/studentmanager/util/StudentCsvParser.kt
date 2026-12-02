package com.shrishtiias.studentmanager.util

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.shrishtiias.studentmanager.domain.model.Student
import java.io.BufferedReader
import java.io.File
import java.io.InputStream
import java.io.InputStreamReader

data class CsvParseResult(
    val students: List<Student>,
    val totalRowsRead: Int,
    val skippedRows: Int,
    val errors: List<String>
)

object StudentCsvParser {

    const val SAMPLE_CSV_HEADER = "Name, Email, Phone, MonthlyFee, Details, Address"

    val SAMPLE_CSV_CONTENT = """
        Name, Email, Phone, MonthlyFee, Details, Address
        Aarav Sharma, aarav@gmail.com, 9876543210, 1500, Roll: 101, New Delhi
        Priya Patel, priya@gmail.com, 9876543211, 1500, Roll: 102, Mumbai
        Rohan Gupta, rohan@gmail.com, 9876543212, 1200, Roll: 103, Jaipur
        Sneha Singh, sneha@gmail.com, 9876543213, 1500, Roll: 104, Lucknow
    """.trimIndent()

    /**
     * Parses an input stream of a CSV file into a list of Student domain models.
     * Supports both comma (,) and semicolon (;) separators, quoted fields, and dynamic header matching.
     */
    fun parse(inputStream: InputStream, sectionId: String): CsvParseResult {
        val reader = BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8))
        val rawLines = mutableListOf<String>()

        reader.useLines { lines ->
            lines.forEach { line ->
                val cleaned = line.trim().removePrefix("\uFEFF") // Remove UTF-8 BOM if present
                if (cleaned.isNotBlank()) {
                    rawLines.add(cleaned)
                }
            }
        }

        if (rawLines.isEmpty()) {
            return CsvParseResult(emptyList(), 0, 0, listOf("The selected file is empty."))
        }

        // Detect separator: comma or semicolon
        val firstLine = rawLines.first()
        val commaCount = firstLine.count { it == ',' }
        val semiCount = firstLine.count { it == ';' }
        val separator = if (semiCount > commaCount) ';' else ','

        val parsedTokensList = rawLines.map { parseCsvLine(it, separator) }

        // Analyze header
        val headerTokens = parsedTokensList.first().map { it.lowercase().trim() }
        val isHeader = headerTokens.any { token ->
            token.contains("name") || token.contains("student") ||
            token.contains("email") || token.contains("mail") ||
            token.contains("phone") || token.contains("mobile") ||
            token.contains("fee") || token.contains("roll") ||
            token.contains("detail") || token.contains("address")
        }

        var nameCol = 0
        var emailCol = -1
        var phoneCol = 1
        var feeCol = 2
        var detailsCol = 3
        var addressCol = 4

        val dataRows = if (isHeader) {
            // Dynamically assign column indices based on header names
            headerTokens.forEachIndexed { index, title ->
                when {
                    title.contains("email") || title.contains("mail") -> emailCol = index
                    title.contains("name") || title.contains("student") -> nameCol = index
                    title.contains("phone") || title.contains("mobile") || title.contains("contact") -> phoneCol = index
                    title.contains("fee") || title.contains("amount") || title.contains("price") -> feeCol = index
                    title.contains("detail") || title.contains("roll") || title.contains("note") || title.contains("remark") -> detailsCol = index
                    title.contains("address") || title.contains("city") || title.contains("location") -> addressCol = index
                }
            }
            parsedTokensList.drop(1)
        } else {
            parsedTokensList
        }

        val students = mutableListOf<Student>()
        var skippedCount = 0
        val errors = mutableListOf<String>()

        dataRows.forEachIndexed { rowIndex, tokens ->
            val name = tokens.getOrNull(nameCol)?.trim().orEmpty()
            if (name.isBlank()) {
                skippedCount++
                errors.add("Row ${rowIndex + 1}: Name was blank, skipped.")
                return@forEachIndexed
            }

            // Detect email if column mapped or from any token with @ and .
            val detectedEmail = if (emailCol != -1) {
                tokens.getOrNull(emailCol)?.trim().orEmpty()
            } else {
                tokens.firstOrNull { it.contains("@") && it.contains(".") }?.trim().orEmpty()
            }

            val phone = tokens.getOrNull(phoneCol)?.trim().orEmpty()
            val rawFee = tokens.getOrNull(feeCol)?.trim().orEmpty()
                .replace("₹", "")
                .replace("$", "")
                .replace(",", "")
            val feeAmount = rawFee.toDoubleOrNull() ?: 0.0
            val details = tokens.getOrNull(detailsCol)?.trim().orEmpty()
            val address = tokens.getOrNull(addressCol)?.trim().orEmpty()

            students.add(
                Student(
                    name = name,
                    email = detectedEmail.lowercase(),
                    phone = phone,
                    monthlyFeeAmount = feeAmount,
                    details = details,
                    address = address,
                    sectionId = sectionId,
                    amountPaidThisMonth = 0.0,
                    entryDate = System.currentTimeMillis(),
                    isActive = true
                )
            )
        }

        return CsvParseResult(
            students = students,
            totalRowsRead = rawLines.size,
            skippedRows = skippedCount,
            errors = errors
        )
    }

    /**
     * Parses a single CSV line with proper support for quoted values containing delimiters.
     */
    private fun parseCsvLine(line: String, delimiter: Char): List<String> {
        val tokens = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < line.length) {
            val c = line[i]
            when {
                c == '\"' -> {
                    // Check for escaped quote ("")
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '\"') {
                        sb.append('\"')
                        i++ // Skip escaped quote
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                c == delimiter && !inQuotes -> {
                    tokens.add(sb.toString().trim())
                    sb.clear()
                }
                else -> {
                    sb.append(c)
                }
            }
            i++
        }
        tokens.add(sb.toString().trim())
        return tokens
    }

    /**
     * Generates a template CSV file in the app cache and returns a content URI for sharing or downloading.
     */
    fun getSampleCsvUri(context: Context): Uri? {
        return try {
            val file = File(context.cacheDir, "sample_students_template.csv")
            file.writeText(SAMPLE_CSV_CONTENT, Charsets.UTF_8)
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        } catch (e: Exception) {
            null
        }
    }
}
