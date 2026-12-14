package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

sealed interface DocumentImportResult {
    data class TextNotes(
        val fileName: String,
        val suggestedTitle: String,
        val text: String,
        val wasTruncated: Boolean
    ) : DocumentImportResult

    data class PdfDocument(
        val fileName: String,
        val suggestedTitle: String,
        val pdfBytes: ByteArray,
        val pageCount: Int,
        val sizeKb: Int,
        val previewBitmap: Bitmap?
    ) : DocumentImportResult

    data class Error(val message: String) : DocumentImportResult
}

object DocumentNoteUtils {

    const val MAX_PDF_BYTES = 15 * 1024 * 1024 // 15 MB (well below Gemini 20 MB inline payload limit)
    const val MAX_TEXT_CHARS = 30_000

    val SUPPORTED_MIME_TYPES = arrayOf(
        "application/pdf",
        "text/plain",
        "text/markdown",
        "text/csv"
    )

    suspend fun readDocumentFromUri(context: Context, uri: Uri): DocumentImportResult =
        withContext(Dispatchers.IO) {
            try {
                val resolver = context.contentResolver
                val mimeType = resolver.getType(uri).orEmpty().lowercase()
                val fileName = resolveFileName(context, uri)
                val suggestedTitle = suggestLessonTitle(fileName)

                return@withContext when {
                    isPdfDocument(mimeType, fileName) -> {
                        readPdfDocument(context, uri, fileName, suggestedTitle)
                    }
                    isTextDocument(mimeType, fileName) -> {
                        readTextDocument(context, uri, fileName, suggestedTitle)
                    }
                    else -> {
                        DocumentImportResult.Error(
                            "Unsupported file type ($fileName). Please choose a PDF, TXT, MD, or CSV handout."
                        )
                    }
                }
            } catch (e: SecurityException) {
                DocumentImportResult.Error("Permission to read this file was denied. Please try picking it again.")
            } catch (e: Exception) {
                DocumentImportResult.Error(
                    e.localizedMessage ?: "Could not open the selected document."
                )
            }
        }

    internal fun isPdfDocument(mimeType: String, fileName: String): Boolean {
        val lowerMime = mimeType.lowercase()
        val lowerName = fileName.lowercase()
        return lowerMime == "application/pdf" || lowerName.endsWith(".pdf")
    }

    internal fun isTextDocument(mimeType: String, fileName: String): Boolean {
        val lowerMime = mimeType.lowercase()
        val lowerName = fileName.lowercase()
        return lowerMime.startsWith("text/") ||
            lowerName.endsWith(".txt") ||
            lowerName.endsWith(".md") ||
            lowerName.endsWith(".csv")
    }

    internal fun suggestLessonTitle(fileName: String): String {
        val withoutExt = fileName.substringBeforeLast('.', fileName)
        return withoutExt
            .replace('_', ' ')
            .replace('-', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(80)
    }

    private fun resolveFileName(context: Context, uri: Uri): String {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    val name = cursor.getString(idx)
                    if (!name.isNullOrBlank()) return name
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "Lecture_Handout" }
            ?: "Lecture_Handout"
    }

    private fun readTextDocument(
        context: Context,
        uri: Uri,
        fileName: String,
        suggestedTitle: String
    ): DocumentImportResult {
        val rawText = context.contentResolver.openInputStream(uri)?.use { stream ->
            stream.bufferedReader(Charsets.UTF_8).readText()
        } ?: return DocumentImportResult.Error("Could not read text from $fileName.")

        val normalized = rawText.trim()
        if (normalized.isBlank()) {
            return DocumentImportResult.Error("$fileName appears to be empty.")
        }

        val wasTruncated = normalized.length > MAX_TEXT_CHARS
        val clipped = if (wasTruncated) normalized.take(MAX_TEXT_CHARS) else normalized
        return DocumentImportResult.TextNotes(
            fileName = fileName,
            suggestedTitle = suggestedTitle,
            text = clipped,
            wasTruncated = wasTruncated
        )
    }

    private fun readPdfDocument(
        context: Context,
        uri: Uri,
        fileName: String,
        suggestedTitle: String
    ): DocumentImportResult {
        val resolver = context.contentResolver
        val bytes = resolver.openInputStream(uri)?.use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                total += read
                if (total > MAX_PDF_BYTES) {
                    return DocumentImportResult.Error(
                        "$fileName exceeds the 15 MB PDF limit. Try compressing it or splitting chapters."
                    )
                }
                output.write(buffer, 0, read)
            }
            output.toByteArray()
        } ?: return DocumentImportResult.Error("Could not read PDF file $fileName.")

        if (bytes.isEmpty()) {
            return DocumentImportResult.Error("$fileName is empty.")
        }

        var pageCount = 1
        var previewBitmap: Bitmap? = null
        try {
            resolver.openFileDescriptor(uri, "r")?.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    pageCount = renderer.pageCount.coerceAtLeast(1)
                    if (renderer.pageCount > 0) {
                        renderer.openPage(0).use { page ->
                            val targetWidth = 180
                            val aspect = page.height.toFloat() / page.width.coerceAtLeast(1).toFloat()
                            val targetHeight = (targetWidth * aspect).toInt().coerceIn(120, 260)
                            val bmp = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                            Canvas(bmp).drawColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            previewBitmap = bmp
                        }
                    }
                }
            }
        } catch (e: SecurityException) {
            return DocumentImportResult.Error(
                "$fileName is password-protected. Please remove the PDF password before importing."
            )
        } catch (_: Exception) {
            // If preview rendering fails on an unusual PDF, still allow sending raw PDF bytes to Gemini
            pageCount = 1
            previewBitmap = null
        }

        val sizeKb = (bytes.size / 1024).coerceAtLeast(1)
        return DocumentImportResult.PdfDocument(
            fileName = fileName,
            suggestedTitle = suggestedTitle,
            pdfBytes = bytes,
            pageCount = pageCount,
            sizeKb = sizeKb,
            previewBitmap = previewBitmap
        )
    }
}
