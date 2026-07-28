package com.zuzex.projects.document.infrastructure.chunking

import com.zuzex.projects.document.application.chunking.DocumentLanguageDetector
import com.zuzex.projects.document.domain.DocumentLanguage
import com.zuzex.projects.document.domain.ParsedDocument
import com.zuzex.projects.document.infrastructure.config.properties.DocumentChunkingProperties
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertAll
import java.util.*
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RecursiveDocumentChunkerTest {

    @Test
    fun `should return one chunk for short document`() {
        val document = document("Short document.")
        val chunker = chunker(maxTokens = 20)

        val result = chunker.chunk(document)

        assertAll(
            { assertEquals(1, result.size) },
            { assertEquals(document.documentId, result.single().documentId) },
            { assertEquals("Short document.", result.single().text) },
            { assertEquals(15, result.single().tokenCount) },
        )
    }

    @Test
    fun `should split large document by paragraphs`() {
        val document = document("First paragraph.\n\nSecond paragraph.")
        val chunker = chunker(maxTokens = 20)

        val result = chunker.chunk(document)

        assertEquals(
            listOf(
                "First paragraph.",
                "Second paragraph.",
            ),
            result.map { it.text },
        )
    }

    @Test
    fun `should merge adjacent parts while they fit into chunk`() {
        val document = document("a\n\nbb\n\nccc")
        val chunker = chunker(maxTokens = 8)

        val result = chunker.chunk(document)

        assertEquals(
            listOf(
                "a\n\nbb",
                "ccc",
            ),
            result.map { it.text },
        )
    }

    @Test
    fun `should split large paragraph by lines`() {
        val document = document("first line\nsecond line")
        val chunker = chunker(maxTokens = 12)

        val result = chunker.chunk(document)

        assertEquals(
            listOf(
                "first line",
                "second line",
            ),
            result.map { it.text },
        )
    }

    @Test
    fun `should split large paragraph by sentences`() {
        val document = document("First sentence. Second sentence.")
        val chunker = chunker(maxTokens = 20)

        val result = chunker.chunk(document)

        assertEquals(
            listOf(
                "First sentence.",
                "Second sentence.",
            ),
            result.map { it.text },
        )
    }

    @Test
    fun `should split large sentence by words`() {
        val document = document("alpha beta gamma")
        val chunker = chunker(maxTokens = 10)

        val result = chunker.chunk(document)

        assertEquals(
            listOf(
                "alpha beta",
                "gamma",
            ),
            result.map { it.text },
        )
    }

    @Test
    fun `should split oversized word by characters`() {
        val document = document("abcdefghij")
        val chunker = chunker(maxTokens = 4)

        val result = chunker.chunk(document)

        assertEquals(
            listOf(
                "abcd",
                "efgh",
                "ij",
            ),
            result.map { it.text },
        )
    }

    @Test
    fun `should keep every chunk within token limit`() {
        val document =
            document(
                """
                First paragraph contains several words.

                Second paragraph contains another long sentence. And one more sentence.
                """.trimIndent(),
            )
        val chunker = chunker(maxTokens = 18)

        val result = chunker.chunk(document)

        assertTrue(result.isNotEmpty())
        assertTrue(result.all { it.tokenCount <= 18 })
    }

    @Test
    fun `should assign sequential indexes`() {
        val document = document("abcdefghij")
        val chunker = chunker(maxTokens = 4)

        val result = chunker.chunk(document)

        assertEquals(listOf(0, 1, 2), result.map { it.index })
    }

    @Test
    fun `should use fragment language for large mixed-language sections`() {
        val russianText =
            """
            Это достаточно длинный русский фрагмент документа.
            Он содержит несколько предложений для корректного определения языка.
            """.trimIndent()

        val englishText =
            """
            This is a sufficiently long English section of the document.
            It contains multiple sentences for reliable language detection.
            """.trimIndent()

        val detectedSentenceLanguages = mutableListOf<DocumentLanguage>()
        val languageDetector =
            DocumentLanguageDetector { text ->
                if (text.any { character -> character in '\u0400'..'\u04FF' }) {
                    DocumentLanguage.RUSSIAN
                } else {
                    DocumentLanguage.ENGLISH
                }
            }
        val chunker =
            RecursiveDocumentChunker(
                properties =
                    DocumentChunkingProperties(
                        maxTokens = 40,
                        overlapTokens = 0,
                    ),
                tokenCounter = { text -> text.length },
                sentenceSplitter = { text, language ->
                    detectedSentenceLanguages += language
                    text.split(Regex("""(?<=[.!?])\s+"""))
                },
                languageDetector = languageDetector,
            )

        chunker.chunk(document("$russianText\n\n$englishText"))

        assertTrue(DocumentLanguage.RUSSIAN in detectedSentenceLanguages)
        assertTrue(DocumentLanguage.ENGLISH in detectedSentenceLanguages)
    }

    @Test
    fun `should return empty list for blank document`() {
        val document = document(" \n\t ")
        val languageDetector =
            DocumentLanguageDetector {
                error("Language detection must not be called for blank text")
            }
        val chunker =
            chunker(
                maxTokens = 10,
                languageDetector = languageDetector,
            )

        val result = chunker.chunk(document)

        assertTrue(result.isEmpty())
    }

    private fun chunker(
        maxTokens: Int,
        languageDetector: DocumentLanguageDetector =
            DocumentLanguageDetector {
                DocumentLanguage.ENGLISH
            },
    ): RecursiveDocumentChunker =
        RecursiveDocumentChunker(
            properties =
                DocumentChunkingProperties(
                    maxTokens = maxTokens,
                    overlapTokens = 0,
                ),
            tokenCounter = { text -> text.length },
            sentenceSplitter = { text, _ -> text.split(Regex("""(?<=[.!?])\s+""")) },
            languageDetector = languageDetector,
        )

    private fun document(text: String): ParsedDocument =
        ParsedDocument(
            documentId = UUID.randomUUID(),
            fileName = "document.txt",
            mediaType = "text/plain",
            size = text.length.toLong(),
            contentHash = "hash",
            text = text,
            metadata = emptyMap(),
        )
}