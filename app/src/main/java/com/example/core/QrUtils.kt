package com.example.core

import android.graphics.Bitmap
import android.graphics.Color
import androidx.camera.core.ImageProxy
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter

object QrUtils {

    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap {
        val hints = mapOf(
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val bitMatrix = QRCodeWriter().encode(
            content.ifBlank { "A_TO_AI" },
            BarcodeFormat.QR_CODE,
            sizePx,
            sizePx,
            hints
        )
        val width = bitMatrix.width
        val height = bitMatrix.height
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            val offset = y * width
            for (x in 0 until width) {
                pixels[offset + x] = if (bitMatrix[x, y]) Color.parseColor("#1E1B4B") else Color.WHITE
            }
        }
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, width, 0, 0, width, height)
        }
    }

    fun decodeQrFromImageProxy(image: ImageProxy): String? {
        return try {
            val plane = image.planes.firstOrNull() ?: return null
            val buffer = plane.buffer
            val data = ByteArray(buffer.remaining())
            buffer.get(data)
            val width = image.width
            val height = image.height
            val source = PlanarYUVLuminanceSource(
                data,
                plane.rowStride,
                height,
                0,
                0,
                width.coerceAtMost(plane.rowStride),
                height,
                false
            )
            val bitmap = BinaryBitmap(HybridBinarizer(source))
            val hints = mapOf(DecodeHintType.TRY_HARDER to true)
            QRCodeReader().decode(bitmap, hints)?.text
        } catch (_: Exception) {
            null
        } finally {
            image.close()
        }
    }

    fun buildExamQrPayload(examId: String, accessToken: String): String {
        return "atoai://exam/$examId?token=$accessToken"
    }

    fun buildCertificateQrPayload(verificationToken: String): String {
        return "atoai://verify/$verificationToken"
    }

    data class ParsedQrAction(
        val type: String, // "EXAM" or "CERTIFICATE"
        val primaryId: String,
        val token: String
    )

    fun parseQrPayload(raw: String): ParsedQrAction? {
        val trimmed = raw.trim()
        if (trimmed.startsWith("atoai://exam/")) {
            val withoutScheme = trimmed.removePrefix("atoai://exam/")
            val parts = withoutScheme.split("?token=")
            val examId = parts.getOrNull(0)?.trim().orEmpty()
            val token = parts.getOrNull(1)?.trim().orEmpty()
            if (examId.isNotBlank()) return ParsedQrAction("EXAM", examId, token)
        }
        if (trimmed.startsWith("atoai://verify/")) {
            val token = trimmed.removePrefix("atoai://verify/").trim()
            if (token.isNotBlank()) return ParsedQrAction("CERTIFICATE", token, token)
        }
        // Also support raw exam token or certificate verification token directly pasted
        if (trimmed.startsWith("EXAM_") || trimmed.startsWith("EX")) {
            return ParsedQrAction("EXAM_TOKEN", trimmed, trimmed)
        }
        if (trimmed.startsWith("CERT_") || trimmed.startsWith("VER_")) {
            return ParsedQrAction("CERTIFICATE", trimmed, trimmed)
        }
        return null
    }
}
