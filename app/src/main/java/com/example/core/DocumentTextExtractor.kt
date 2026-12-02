package com.example.core

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.ByteArrayOutputStream

object DocumentTextExtractor {

    data class ExtractedDocument(
        val fileName: String,
        val mimeType: String,
        val textPreview: String,
        val chunks: List<String>,
        val pdfBytesIfBinary: ByteArray? = null
    )

    fun extractFromUri(context: Context, uri: Uri): Result<ExtractedDocument> {
        return try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri) ?: "application/octet-stream"
            var fileName = "document"
            resolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && cursor.moveToFirst()) {
                    fileName = cursor.getString(nameIndex) ?: fileName
                }
            }

            val bytes = resolver.openInputStream(uri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0
                val maxBytes = 8 * 1024 * 1024 // 8MB safety limit
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) break
                    out.write(buffer, 0, read)
                }
                out.toByteArray()
            } ?: return Result.failure(IllegalStateException("Could not read selected file."))

            val isPdf = mimeType.contains("pdf", ignoreCase = true) || fileName.endsWith(".pdf", ignoreCase = true)
            val rawText = if (isPdf) {
                extractTextFromPdfBytes(bytes)
            } else {
                bytes.toString(Charsets.UTF_8)
            }

            val cleaned = rawText
                .replace(Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F]"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()

            val chunks = chunkText(cleaned, chunkSize = 800, overlap = 120)
            val preview = if (cleaned.isNotBlank()) {
                cleaned.take(900)
            } else if (isPdf) {
                "PDF document uploaded ($fileName). Gemini multimodal analysis will extract content directly."
            } else {
                "Empty document ($fileName)."
            }

            Result.success(
                ExtractedDocument(
                    fileName = fileName.take(180),
                    mimeType = mimeType.take(100),
                    textPreview = preview,
                    chunks = chunks.take(35),
                    pdfBytesIfBinary = if (isPdf && bytes.size <= 4 * 1024 * 1024) bytes else null
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun extractTextFromPdfBytes(bytes: ByteArray): String {
        // Lightweight PDF text stream extractor for uncompressed/Tj/TJ text blocks
        val content = String(bytes, Charsets.ISO_8859_1)
        val matches = Regex("\\(([^()]{2,200})\\)\\s*Tj").findAll(content)
        val sb = StringBuilder()
        for (m in matches) {
            val part = m.groupValues[1]
                .replace("\\(", "(")
                .replace("\\)", ")")
                .replace("\\n", " ")
            if (part.any { it.isLetterOrDigit() }) {
                sb.append(part).append(' ')
            }
            if (sb.length > 20000) break
        }
        return sb.toString().trim()
    }

    fun chunkText(text: String, chunkSize: Int = 800, overlap: Int = 120): List<String> {
        if (text.isBlank()) return emptyList()
        val result = mutableListOf<String>()
        var start = 0
        while (start < text.length && result.size < 35) {
            val end = (start + chunkSize).coerceAtMost(text.length)
            result.add(text.substring(start, end))
            if (end >= text.length) break
            start = (end - overlap).coerceAtLeast(start + 1)
        }
        return result
    }

    fun retrieveRelevantChunks(chunks: List<String>, query: String, topK: Int = 5): List<String> {
        if (chunks.isEmpty()) return emptyList()
        val terms = query.lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 2 }
            .toSet()
        if (terms.isEmpty()) return chunks.take(topK)
        return chunks
            .mapIndexed { idx, chunk ->
                val lower = chunk.lowercase()
                val score = terms.sumOf { term ->
                    var count = 0
                    var pos = lower.indexOf(term)
                    while (pos >= 0) {
                        count++
                        pos = lower.indexOf(term, pos + term.length)
                    }
                    count
                }
                Triple(idx, score, chunk)
            }
            .sortedWith(compareByDescending<Triple<Int, Int, String>> { it.second }.thenBy { it.first })
            .take(topK)
            .map { it.third }
    }
}
