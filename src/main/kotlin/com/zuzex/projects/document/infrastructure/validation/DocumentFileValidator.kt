package com.zuzex.projects.document.infrastructure.validation

import com.zuzex.projects.document.application.exception.DocumentValidationException
import com.zuzex.projects.document.application.exception.DocumentValidationFailure
import com.zuzex.projects.document.domain.UploadedDocument
import com.zuzex.projects.document.domain.ValidatedDocument
import com.zuzex.projects.document.infrastructure.config.properties.DocumentUploadProperties
import org.apache.tika.Tika
import org.springframework.stereotype.Component
import java.security.MessageDigest
import java.util.*

@Component
class DocumentFileValidator(
    private val properties: DocumentUploadProperties,
    private val tika: Tika,
) {

    fun validate(document: UploadedDocument): ValidatedDocument {
        validateContent(document.bytes)

        val fileName = document.fileName.toSafeFileName()
        val mediaType = detectMediaType(document.bytes, fileName)

        if (mediaType !in properties.allowedMediaTypes) {
            throw DocumentValidationException(
                reason = DocumentValidationFailure.UNSUPPORTED_MEDIA_TYPE,
                message = "Files with media type '$mediaType' are not supported",
            )
        }

        return ValidatedDocument(
            fileName = fileName,
            bytes = document.bytes,
            mediaType = mediaType,
            contentHash = document.bytes.sha256(),
        )
    }

    private fun validateContent(bytes: ByteArray) {
        if (bytes.isEmpty()) {
            throw DocumentValidationException(
                reason = DocumentValidationFailure.EMPTY_FILE,
                message = "The uploaded file is empty",
            )
        }

        if (bytes.size.toLong() > properties.maxSize.toBytes()) {
            throw DocumentValidationException(
                reason = DocumentValidationFailure.FILE_TOO_LARGE,
                message = "The uploaded file exceeds the maximum size of ${properties.maxSize}",
            )
        }
    }

    private fun detectMediaType(
        bytes: ByteArray,
        fileName: String,
    ): String =
        try {
            tika
                .detect(bytes, fileName)
                .substringBefore(';')
                .lowercase(Locale.ROOT)
        } catch (_: Exception) {
            throw DocumentValidationException(
                reason = DocumentValidationFailure.MEDIA_TYPE_DETECTION_FAILED,
                message = "Could not determine the uploaded file type",
            )
        }

    private fun String.toSafeFileName(): String {
        val safeFileName = replace('\\', '/')
            .substringAfterLast('/')
            .trim()

        if (
            safeFileName.isEmpty() ||
            safeFileName == "." ||
            safeFileName == ".." ||
            safeFileName.length > MAX_FILE_NAME_LENGTH ||
            safeFileName.any { it.code == 0 }
        ) {
            throw DocumentValidationException(
                reason = DocumentValidationFailure.INVALID_FILE_NAME,
                message = "The uploaded file name is invalid",
            )
        }

        return safeFileName
    }

    private fun ByteArray.sha256(): String =
        MessageDigest
            .getInstance(SHA_256)
            .digest(this)
            .let { HexFormat.of().formatHex(it) }

    private companion object {
        const val MAX_FILE_NAME_LENGTH = 255
        const val SHA_256 = "SHA-256"
    }
}
