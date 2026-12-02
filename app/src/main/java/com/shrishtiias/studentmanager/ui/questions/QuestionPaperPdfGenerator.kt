package com.shrishtiias.studentmanager.ui.questions

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.core.content.FileProvider
import com.shrishtiias.studentmanager.domain.model.QuestionSet
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object QuestionPaperPdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_LEFT = 40f
    private const val MARGIN_RIGHT = 555f
    private const val CONTENT_WIDTH = 515

    private fun buildFileName(questionSet: QuestionSet): String {
        val rawTitle = questionSet.title.ifBlank { questionSet.topic }.ifBlank { questionSet.subject }
        val sanitized = rawTitle.replace("[^a-zA-Z0-9]+".toRegex(), "_").trim('_').ifBlank { "Test" }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
        return "UNNATI_${sanitized}_$stamp.pdf"
    }

    private fun buildPdfDocument(
        questionSet: QuestionSet,
        includeAnswerKey: Boolean
    ): PdfDocument {
        val pdfDocument = PdfDocument()
            var pageNumber = 1
            var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            var page = pdfDocument.startPage(pageInfo)
            var canvas: Canvas = page.canvas

            val titlePaint = TextPaint().apply {
                color = Color.BLACK
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }

            val subtitlePaint = TextPaint().apply {
                color = Color.DKGRAY
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }

            val regularPaint = TextPaint().apply {
                color = Color.BLACK
                textSize = 10f
                typeface = Typeface.DEFAULT
            }

            val boldPaint = TextPaint().apply {
                color = Color.BLACK
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }

            val linePaint = Paint().apply {
                color = Color.LTGRAY
                strokeWidth = 1f
            }

            var currentY = 45f

            fun drawHeader() {
                canvas.drawText("UNNATI ACADEMY", PAGE_WIDTH / 2f, currentY, titlePaint)
                currentY += 16f
                canvas.drawText("ACADEMIC ASSESSMENT & EXAMINATION PAPER", PAGE_WIDTH / 2f, currentY, subtitlePaint)
                currentY += 12f
                canvas.drawLine(MARGIN_LEFT, currentY, MARGIN_RIGHT, currentY, linePaint)
                currentY += 16f

                // Metadata Table Box
                val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(questionSet.createdAt))
                canvas.drawText("Subject: ${questionSet.subject}", MARGIN_LEFT, currentY, boldPaint)
                canvas.drawText("Date: $dateStr", 380f, currentY, regularPaint)
                currentY += 14f

                canvas.drawText("Topic: ${questionSet.topic}", MARGIN_LEFT, currentY, boldPaint)
                canvas.drawText("Difficulty: ${questionSet.difficulty.replaceFirstChar { it.uppercase() }}", 380f, currentY, regularPaint)
                currentY += 14f

                val totalMarks = questionSet.questions.size * 2
                canvas.drawText("Total Questions: ${questionSet.questions.size}", MARGIN_LEFT, currentY, regularPaint)
                canvas.drawText("Max Marks: $totalMarks", 380f, currentY, boldPaint)
                currentY += 16f

                // Student info blank row
                canvas.drawLine(MARGIN_LEFT, currentY, MARGIN_RIGHT, currentY, linePaint)
                currentY += 14f
                canvas.drawText("Student Name: _____________________________________   Roll No: _____________", MARGIN_LEFT, currentY, regularPaint)
                currentY += 14f
                canvas.drawLine(MARGIN_LEFT, currentY, MARGIN_RIGHT, currentY, linePaint)
                currentY += 18f
            }

            drawHeader()

            fun checkNewPage(neededHeight: Float) {
                if (currentY + neededHeight > 780f) {
                    // Draw Footer on current page
                    canvas.drawText("Page $pageNumber", PAGE_WIDTH / 2f, 815f, subtitlePaint)
                    pdfDocument.finishPage(page)

                    pageNumber++
                    pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                    page = pdfDocument.startPage(pageInfo)
                    canvas = page.canvas

                    currentY = 50f
                    canvas.drawText("UNNATI ACADEMY — ${questionSet.topic} (Contd.)", PAGE_WIDTH / 2f, currentY, subtitlePaint)
                    currentY += 12f
                    canvas.drawLine(MARGIN_LEFT, currentY, MARGIN_RIGHT, currentY, linePaint)
                    currentY += 20f
                }
            }

            // Draw Questions
            for ((index, question) in questionSet.questions.withIndex()) {
                val qNumber = "Q${index + 1}. "
                val qText = qNumber + question.questionText

                val qLayout = StaticLayout.Builder.obtain(qText, 0, qText.length, regularPaint, CONTENT_WIDTH)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(0f, 1.2f)
                    .build()

                val optionsHeight = if (question.questionType == "MCQ") (question.options.size * 18f) + 10f else 60f
                val requiredHeight = qLayout.height + optionsHeight + 20f

                checkNewPage(requiredHeight)

                // Draw question text
                canvas.save()
                canvas.translate(MARGIN_LEFT, currentY)
                qLayout.draw(canvas)
                canvas.restore()
                currentY += qLayout.height + 8f

                // Draw Options or lines
                if (question.questionType == "MCQ") {
                    val letters = listOf("(A)", "(B)", "(C)", "(D)")
                    for ((optIdx, option) in question.options.withIndex()) {
                        val optLetter = letters.getOrElse(optIdx) { "•" }
                        // Draw square checkbox
                        val boxPaint = Paint().apply {
                            style = Paint.Style.STROKE
                            color = Color.BLACK
                            strokeWidth = 1f
                        }
                        canvas.drawRect(MARGIN_LEFT + 10f, currentY - 8f, MARGIN_LEFT + 18f, currentY, boxPaint)
                        canvas.drawText("$optLetter  $option", MARGIN_LEFT + 26f, currentY, regularPaint)
                        currentY += 16f
                    }
                } else {
                    // Short answer lines
                    currentY += 6f
                    canvas.drawLine(MARGIN_LEFT + 10f, currentY + 12f, MARGIN_RIGHT - 10f, currentY + 12f, linePaint)
                    canvas.drawLine(MARGIN_LEFT + 10f, currentY + 28f, MARGIN_RIGHT - 10f, currentY + 28f, linePaint)
                    canvas.drawLine(MARGIN_LEFT + 10f, currentY + 44f, MARGIN_RIGHT - 10f, currentY + 44f, linePaint)
                    currentY += 54f
                }

                currentY += 12f
            }

            // Optional Answer Key / Teacher Solutions Section
            if (includeAnswerKey) {
                checkNewPage(120f)
                currentY += 10f
                canvas.drawLine(MARGIN_LEFT, currentY, MARGIN_RIGHT, currentY, linePaint)
                currentY += 16f
                canvas.drawText("TEACHER ANSWER KEY & CONCEPTUAL EXPLANATIONS", PAGE_WIDTH / 2f, currentY, subtitlePaint)
                currentY += 18f

                val letters = listOf("A", "B", "C", "D")

                for ((index, question) in questionSet.questions.withIndex()) {
                    val ansText = if (question.questionType == "MCQ") {
                        val correctLetter = letters.getOrElse(question.correctAnswerIndex) { "A" }
                        "Q${index + 1}: Correct Option: ($correctLetter) — ${question.explanation}"
                    } else {
                        "Q${index + 1}: Answer Guideline: ${question.explanation}"
                    }

                    val ansLayout = StaticLayout.Builder.obtain(ansText, 0, ansText.length, regularPaint, CONTENT_WIDTH)
                        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                        .setLineSpacing(0f, 1.1f)
                        .build()

                    checkNewPage(ansLayout.height + 14f)

                    canvas.save()
                    canvas.translate(MARGIN_LEFT, currentY)
                    ansLayout.draw(canvas)
                    canvas.restore()
                    currentY += ansLayout.height + 8f
                }
            }

        // Page footer
        canvas.drawText("Page $pageNumber", PAGE_WIDTH / 2f, 815f, subtitlePaint)
        pdfDocument.finishPage(page)
        return pdfDocument
    }

    /**
     * Actually saves the generated Question Paper PDF into the device's Downloads/UNNATI folder via MediaStore.
     */
    fun downloadPdf(
        context: Context,
        questionSet: QuestionSet,
        includeAnswerKey: Boolean = true
    ): Boolean {
        val fileName = buildFileName(questionSet)
        var pdfDocument: PdfDocument? = null
        return try {
            pdfDocument = buildPdfDocument(questionSet, includeAnswerKey)
            val resolver = context.contentResolver
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/UNNATI")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }

            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                ?: throw IllegalStateException("Could not create file in Downloads")

            resolver.openOutputStream(uri)?.use { out ->
                pdfDocument.writeTo(out)
            } ?: throw IllegalStateException("Could not open Downloads stream")

            val updateValues = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            resolver.update(uri, updateValues, null, null)

            Toast.makeText(
                context,
                "✅ Downloaded to Downloads/UNNATI/$fileName",
                Toast.LENGTH_LONG
            ).show()
            true
        } catch (e: Exception) {
            Toast.makeText(context, "Download failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            false
        } finally {
            try {
                pdfDocument?.close()
            } catch (_: Exception) {}
        }
    }

    /**
     * Generates a PDF in cache and opens the system Share sheet with proper FileProvider permissions.
     */
    fun sharePdf(
        context: Context,
        questionSet: QuestionSet,
        includeAnswerKey: Boolean = true
    ) {
        var pdfDocument: PdfDocument? = null
        try {
            pdfDocument = buildPdfDocument(questionSet, includeAnswerKey)
            val outputDir = File(context.cacheDir, "question_papers").apply { mkdirs() }
            val fileName = buildFileName(questionSet)
            val pdfFile = File(outputDir, fileName)

            FileOutputStream(pdfFile).use { out ->
                pdfDocument.writeTo(out)
            }

            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )

            val shareText = "Question Paper: ${questionSet.title.ifBlank { questionSet.topic }}\nSubject: ${questionSet.subject} • ${questionSet.questions.size} Questions"
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, questionSet.title.ifBlank { "${questionSet.subject} Question Paper" })
                putExtra(Intent.EXTRA_TEXT, shareText)
                clipData = ClipData.newRawUri("Question Paper PDF", contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(shareIntent, "Share Question Paper PDF").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "Share failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        } finally {
            try {
                pdfDocument?.close()
            } catch (_: Exception) {}
        }
    }

    fun generateAndSharePdf(
        context: Context,
        questionSet: QuestionSet,
        includeAnswerKey: Boolean = true
    ) {
        sharePdf(context, questionSet, includeAnswerKey)
    }
}
