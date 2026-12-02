package com.example.skills

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AttachedDocument(
    val fileName: String,
    val content: String,
    val charCount: Int
)

object DocumentReaderSkill {

    private const val MAX_CHARS = 24_000

    suspend fun readDocument(context: Context, uri: Uri): Result<AttachedDocument> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            var displayName = "document.txt"
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        displayName = cursor.getString(idx) ?: displayName
                    }
                }
            }

            val rawText = resolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { reader ->
                val buf = CharArray(MAX_CHARS + 1)
                val read = reader.read(buf, 0, MAX_CHARS)
                if (read > 0) String(buf, 0, read) else ""
            }.orEmpty()

            if (rawText.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Selected document is empty or unreadable as text."))
            }

            Result.success(
                AttachedDocument(
                    fileName = displayName,
                    content = rawText,
                    charCount = rawText.length
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
