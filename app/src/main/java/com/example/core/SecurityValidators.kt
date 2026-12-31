package com.example.core

import java.util.Locale

object SecurityValidators {

    private val allowedDocMimePrefixes = listOf(
        "application/pdf",
        "image/",
        "text/plain",
        "text/csv"
    )

    const val MAX_DOC_FILE_BYTES: Long = 52_428_800L // 50 MB

    /**
     * Allows only Android content:// URIs or blank string.
     * Blocks file://, javascript:, data:, http://, intent://, etc.
     */
    fun isSafeContentUri(uri: String?): Boolean {
        if (uri.isNullOrBlank()) return true
        val trimmed = uri.trim()
        if (trimmed.length > 500) return false
        return trimmed.startsWith("content://", ignoreCase = true) &&
            !trimmed.contains('\n') &&
            !trimmed.contains('\r') &&
            !trimmed.contains("..")
    }

    /**
     * Strips path traversal segments, control characters, and unsafe punctuation from display filenames.
     */
    fun sanitizeFileName(raw: String?): String {
        val base = raw.orEmpty()
            .replace('\\', '/')
            .substringAfterLast('/')
            .replace(Regex("[\\u0000-\\u001F\\u007F]"), "")
            .replace("..", "")
            .trim()
        return base.ifBlank { "document" }.take(200)
    }

    fun isAllowedMimeType(mime: String?): Boolean {
        if (mime.isNullOrBlank()) return false
        val normalized = mime.trim().lowercase(Locale.US)
        if (normalized.length > 100) return false
        return allowedDocMimePrefixes.any { prefix ->
            if (prefix.endsWith("/")) normalized.startsWith(prefix) else normalized == prefix
        }
    }

    fun validateDocumentMetadata(
        fileName: String,
        mimeType: String,
        sizeBytes: Long,
        localUri: String
    ): String? {
        if (!isSafeContentUri(localUri)) {
            return "Only private Android document URIs (content://) are allowed."
        }
        if (sizeBytes < 0L || sizeBytes > MAX_DOC_FILE_BYTES) {
            return "Document exceeds the 50 MB safety limit."
        }
        if (!isAllowedMimeType(mimeType)) {
            return "Unsupported file type. Choose PDF, image, plain text, or CSV."
        }
        val cleanName = sanitizeFileName(fileName)
        if (cleanName.isBlank()) {
            return "Invalid file name."
        }
        return null
    }
}
