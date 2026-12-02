package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.R
import com.example.model.CourseCertificate
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CertificatePdfGenerator {

    // Landscape A4 in points (72 dpi): 842 x 595
    private const val PAGE_WIDTH = 842
    private const val PAGE_HEIGHT = 595

    fun generateCertificatePdf(context: Context, cert: CourseCertificate): Result<Uri> {
        return try {
            val document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = document.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            drawCertificatePage(context, canvas, cert)

            document.finishPage(page)

            val dir = File(context.filesDir, "certificates").apply { mkdirs() }
            val safeNum = cert.certificateNumber.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            val file = File(dir, "AtoAI_Certificate_$safeNum.pdf")
            FileOutputStream(file).use { out ->
                document.writeTo(out)
            }
            document.close()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            Result.success(uri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun drawCertificatePage(context: Context, canvas: Canvas, cert: CourseCertificate) {
        // 1. Soft cream-white academic background
        canvas.drawColor(Color.parseColor("#FDFCFF"))

        // Subtle lavender top header band
        val headerPaint = Paint().apply { color = Color.parseColor("#F3F0FF") }
        canvas.drawRect(24f, 24f, PAGE_WIDTH - 24f, 130f, headerPaint)

        // Outer indigo border & inner gold border
        val outerBorder = Paint().apply {
            color = Color.parseColor("#5B4CE4")
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawRoundRect(RectF(20f, 20f, PAGE_WIDTH - 20f, PAGE_HEIGHT - 20f), 14f, 14f, outerBorder)

        val innerBorder = Paint().apply {
            color = Color.parseColor("#C7A043")
            style = Paint.Style.STROKE
            strokeWidth = 1.8f
        }
        canvas.drawRoundRect(RectF(30f, 30f, PAGE_WIDTH - 30f, PAGE_HEIGHT - 30f), 10f, 10f, innerBorder)

        // 2. Branding Header
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5B4CE4")
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText("A to AI", 56f, 72f, brandPaint)

        val platformSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5B5F7A")
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText("AI-POWERED LEARNING PLATFORM  •  OFFICIAL ACADEMIC CREDENTIAL", 56f, 92f, platformSubPaint)

        // Academic Seal Crest on top right
        val sealBitmap = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_certificate_seal)
        }.getOrNull()
        if (sealBitmap != null) {
            val dest = Rect(PAGE_WIDTH - 140, 42, PAGE_WIDTH - 54, 128)
            canvas.drawBitmap(sealBitmap, null, dest, Paint(Paint.FILTER_BITMAP_FLAG))
        }

        // 3. Certificate Title
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E1B4B")
            textSize = 34f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Certificate of Completion", PAGE_WIDTH / 2f, 185f, titlePaint)

        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5B5F7A")
            textSize = 14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("THIS IS PROUDLY PRESENTED TO", PAGE_WIDTH / 2f, 224f, subtitlePaint)

        // 4. Student Full Name
        val studentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4338CA")
            textSize = 32f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(cert.studentName, PAGE_WIDTH / 2f, 274f, studentPaint)

        // Divider line under name
        val linePaint = Paint().apply {
            color = Color.parseColor("#D8D2F8")
            strokeWidth = 1.5f
        }
        canvas.drawLine(210f, 290f, PAGE_WIDTH - 210f, 290f, linePaint)

        // 5. Course Details
        canvas.drawText("for successfully satisfying all curriculum, assessment, and completion requirements of", PAGE_WIDTH / 2f, 326f, subtitlePaint)

        val coursePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E1B4B")
            textSize = 23f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(cert.courseName, PAGE_WIDTH / 2f, 366f, coursePaint)

        val subjectPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3B82F6")
            textSize = 14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Subject: ${cert.courseSubject}", PAGE_WIDTH / 2f, 394f, subjectPaint)

        // Status Stamp if Revoked
        if (cert.status == "REVOKED") {
            val revokedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#DC2626")
                textSize = 18f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("STATUS: REVOKED (${cert.revocationReason})", PAGE_WIDTH / 2f, 424f, revokedPaint)
        }

        // 6. Footer: Faculty Signature, Completion Date, Certificate ID & QR Code
        val dateStr = SimpleDateFormat("MMMM dd, yyyy", Locale.US).format(Date(cert.completionDateMillis))

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5B5F7A")
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.LEFT
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E1B4B")
            textSize = 14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }

        // Left: Faculty Signature
        canvas.drawText(cert.facultyName, 60f, 488f, valuePaint)
        canvas.drawLine(60f, 496f, 260f, 496f, linePaint)
        canvas.drawText("Authorized Faculty Instructor", 60f, 514f, labelPaint)

        // Center: Date & Certificate ID
        canvas.drawText(dateStr, 315f, 488f, valuePaint)
        canvas.drawLine(315f, 496f, 515f, 496f, linePaint)
        canvas.drawText("Date of Completion", 315f, 514f, labelPaint)

        val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4338CA")
            textSize = 11f
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText("Certificate ID: ${cert.certificateNumber}", 60f, 548f, monoPaint)
        canvas.drawText("Issued by A to AI  •  Scan QR to Verify", 315f, 548f, labelPaint)

        // Right: Verification QR Code
        val qrBitmap: Bitmap = QrUtils.generateQrBitmap(
            QrUtils.buildCertificateQrPayload(cert.verificationToken),
            sizePx = 180
        )
        val qrRect = Rect(PAGE_WIDTH - 156, 444, PAGE_WIDTH - 56, 544)
        canvas.drawBitmap(qrBitmap, null, qrRect, null)
    }

    fun exportCsvFile(context: Context, fileName: String, csvContent: String): Result<Uri> {
        return try {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = fileName.replace(Regex("[^a-zA-Z0-9_.\\-]"), "_")
            val file = File(dir, safeName)
            file.writeText(csvContent, Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            Result.success(uri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
