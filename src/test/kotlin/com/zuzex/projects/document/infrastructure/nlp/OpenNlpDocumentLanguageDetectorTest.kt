package com.zuzex.projects.document.infrastructure.nlp

import com.zuzex.projects.document.domain.DocumentLanguage
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test

class OpenNlpDocumentLanguageDetectorTest {

    private val detector = OpenNlpDocumentLanguageDetector()

    @AfterEach
    fun closeDetector() {
        detector.close()
    }

    @Test
    fun `should detect Russian text`() {
        val text =
            """
            Система обрабатывает загруженные документы и извлекает из них текст.
            После этого текст разбивается на фрагменты для дальнейшего поиска.
            """.trimIndent()

        val result = detector.detect(text)

        assertEquals(DocumentLanguage.RUSSIAN, result)
    }

    @Test
    fun `should detect English text`() {
        val text =
            """
            The system processes uploaded documents and extracts their text.
            The extracted text is then divided into chunks for semantic search.
            """.trimIndent()

        val result = detector.detect(text)

        assertEquals(DocumentLanguage.ENGLISH, result)
    }

    @Test
    fun `should reject blank text`() {
        assertFailsWith<IllegalArgumentException> {
            detector.detect(" \n\t ")
        }
    }
}