package com.zuzex.projects.document.infrastructure.validation

import com.zuzex.projects.document.application.exception.DocumentValidationException
import com.zuzex.projects.document.application.exception.DocumentValidationFailure
import com.zuzex.projects.document.domain.UploadedDocument
import com.zuzex.projects.document.infrastructure.config.properties.DocumentUploadProperties
import org.apache.tika.Tika
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.springframework.util.unit.DataSize

class DocumentFileValidatorTest {

    @Test
    fun `should validate text document and calculate metadata`() {
        val validator = DocumentFileValidator(DocumentUploadProperties(), Tika())
        val document = UploadedDocument(
            fileName = """C:\documents\knowledge.txt""",
            bytes = "Hello".toByteArray(),
        )

        val result = validator.validate(document)

        assertEquals("knowledge.txt", result.fileName)
        assertEquals("text/plain", result.mediaType)
        assertEquals(
            "185f8db32271fe25f561a6fc938b2e264306ec304eda518007d1764826381969",
            result.contentHash,
        )
    }

    @Test
    fun `should reject empty document`() {
        val exception = assertThrows(DocumentValidationException::class.java) {
            DocumentFileValidator(DocumentUploadProperties(), Tika())
                .validate(
                    UploadedDocument(
                        fileName = "empty.txt",
                        bytes = byteArrayOf(),
                    ),
                )
        }

        assertEquals(DocumentValidationFailure.EMPTY_FILE, exception.reason)
    }

    @Test
    fun `should reject document exceeding configured size`() {
        val properties = DocumentUploadProperties(
            maxSize = DataSize.ofBytes(3),
        )

        val exception = assertThrows(DocumentValidationException::class.java) {
            DocumentFileValidator(properties, Tika())
                .validate(
                    UploadedDocument(
                        fileName = "large.txt",
                        bytes = "large".toByteArray(),
                    ),
                )
        }

        assertEquals(DocumentValidationFailure.FILE_TOO_LARGE, exception.reason)
    }

    @Test
    fun `should reject unsupported media type`() {
        val exception = assertThrows(DocumentValidationException::class.java) {
            DocumentFileValidator(DocumentUploadProperties(), Tika())
                .validate(
                    UploadedDocument(
                        fileName = "binary.bin",
                        bytes = byteArrayOf(0, 1, 2, 3),
                    ),
                )
        }

        assertEquals(
            DocumentValidationFailure.UNSUPPORTED_MEDIA_TYPE,
            exception.reason,
        )
    }
}
