package com.zuzex.projects.document.infrastructure.chunking

import dev.langchain4j.data.document.splitter.DocumentSplitters
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LangChain4jDocumentChunkerTest {

    @Test
    fun `should return no chunks for blank content`() {
        val chunker = createChunker(maxSegmentSize = 100)

        val chunks = chunker.chunk(
            content = "  \n\t",
            metadata = mapOf("documentId" to "document-1"),
        )

        assertTrue(chunks.isEmpty())
    }

    @Test
    fun `should keep short document in one chunk and preserve metadata`() {
        val chunker = createChunker(maxSegmentSize = 200, maxOverlapSize = 40)
        val content = "Первый абзац.\n\nSecond paragraph."

        val chunks = chunker.chunk(
            content = content,
            metadata = mapOf(
                "documentId" to "document-1",
                "version" to 2,
            ),
        )

        assertEquals(1, chunks.size)
        assertEquals(content, chunks.single().content)
        assertEquals(0, chunks.single().index)
        assertEquals("document-1", chunks.single().metadata["documentId"])
        assertEquals(2, chunks.single().metadata["version"])
        assertEquals(0, chunks.single().metadata["index"])
    }

    @Test
    fun `should recursively split oversized multilingual content`() {
        val chunker = createChunker(maxSegmentSize = 40)
        val content = """
            Какое-то большое предложение на русском языке. Гпт по приколу написал его на какой-то кириллице.

            Second long paragraph contains several English words without short lines.
        """.trimIndent()

        val chunks = chunker.chunk(content, mapOf())

        assertTrue(chunks.size > 2)
        assertTrue(chunks.all { it.content.length <= 40 })
        assertTrue(chunks.any { it.content.contains("Какое-то большое") })
        assertTrue(chunks.any { it.content.contains("English") })
        assertEquals(chunks.indices.toList(), chunks.map { it.index })
    }

    @Test
    fun `should add overlap using complete sentences`() {
        val chunker = createChunker(
            maxSegmentSize = 38,
            maxOverlapSize = 16,
        )
        val content = """
            Alpha is first.

            Bravo is second.

            Charlie is third.
        """.trimIndent()

        val chunks = chunker.chunk(content, mapOf())

        assertTrue(chunks.size >= 2)
        assertTrue(
            chunks.zipWithNext().any { (current, next) ->
                current.content.contains("Bravo is second.") &&
                    next.content.contains("Bravo is second.")
            },
        )
    }

    @Test
    fun `should add twenty percent overlap between adjacent chunks`() {
        val maxSegmentSize = 55
        val maxOverlapSize = maxSegmentSize * 20 / 100 // 11

        val chunker = createChunker(
            maxSegmentSize = maxSegmentSize,
            maxOverlapSize = maxOverlapSize,
        )

        val content = listOf(
            "Block-01.",
            "Block-02.",
            "Block-03.",
            "Block-04.",
            "Block-05.",
            "Block-06.",
        ).joinToString("\n\n")

        val chunks = chunker.chunk(content, mapOf())

        assertEquals(2, chunks.size)

        assertEquals(
            """
            Block-01.

            Block-02.

            Block-03.

            Block-04.

            Block-05.
        """.trimIndent(),
            chunks[0].content,
        )

        assertEquals(
            """
            Block-05.

            Block-06.
        """.trimIndent(),
            chunks[1].content,
        )
    }

    private fun createChunker(
        maxSegmentSize: Int,
        maxOverlapSize: Int = 0,
    ) = LangChain4jDocumentChunker(
        DocumentSplitters.recursive(
            maxSegmentSize,
            maxOverlapSize,
        ),
    )
}
