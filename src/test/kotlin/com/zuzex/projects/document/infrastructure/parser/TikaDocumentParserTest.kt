package com.zuzex.projects.document.infrastructure.parser

import com.zuzex.projects.document.application.exception.DocumentParsingException
import com.zuzex.projects.document.domain.ValidatedDocument
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class TikaDocumentParserTest {

    private val parser = TikaDocumentParser()

    @Test
    fun `should extract and normalize text`() {
        val content = "First paragraph.\n\n\nSecond paragraph."
        val document = ValidatedDocument(
            fileName = "knowledge.txt",
            bytes = content.toByteArray(),
            mediaType = "text/plain",
            contentHash = "hash",
        )

        val result = parser.parse(document)

        assertEquals("knowledge.txt", result.fileName)
        assertEquals("text/plain", result.mediaType)
        assertEquals(content.toByteArray().size.toLong(), result.size)
        assertEquals("First paragraph.\n\nSecond paragraph.", result.text)
    }

    @Test
    fun `should reject document without extractable text`() {
        val document = ValidatedDocument(
            fileName = "blank.txt",
            bytes = "   \n\n".toByteArray(),
            mediaType = "text/plain",
            contentHash = "hash",
        )

        assertThrows(DocumentParsingException::class.java) {
            parser.parse(document)
        }
    }
}
