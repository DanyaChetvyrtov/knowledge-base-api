package com.zuzex.projects.document.application

import com.zuzex.projects.document.domain.model.DocumentChunk
import com.zuzex.projects.document.domain.service.ChunkIndex
import com.zuzex.projects.document.domain.service.DocumentChunker
import kotlin.test.Test
import kotlin.test.assertEquals

class DocumentIndexingServiceTest {

    @Test
    fun `should enrich chunks with document ID and return indexed chunk IDs`() {
        val chunker = RecordingDocumentChunker()
        val chunkIndex = RecordingChunkIndex()
        val service = DocumentIndexingService(chunker, chunkIndex)

        val result = service.index(
            documentId = "document-42",
            content = "First paragraph.\n\nSecond paragraph.",
            metadata = mapOf(
                "documentId" to "must-be-overridden",
                "fileName" to "handbook.md",
            ),
        )

        assertEquals("document-42", chunker.metadata["documentId"])
        assertEquals("handbook.md", chunker.metadata["fileName"])
        assertEquals("document-42", chunkIndex.documentId)
        assertEquals(chunker.chunks, chunkIndex.chunks)
        assertEquals(
            DocumentIndexingResult(
                documentId = "document-42",
                chunkIds = listOf("chunk-id-0", "chunk-id-1"),
            ),
            result,
        )
        assertEquals(2, result.indexedChunkCount)
    }

    private class RecordingDocumentChunker : DocumentChunker {

        lateinit var metadata: Map<String, Any>

        val chunks = listOf(
            DocumentChunk(
                index = 0,
                content = "First paragraph.",
                metadata = mapOf("documentId" to "document-42"),
            ),
            DocumentChunk(
                index = 1,
                content = "Second paragraph.",
                metadata = mapOf("documentId" to "document-42"),
            ),
        )

        override fun chunk(
            content: String,
            metadata: Map<String, Any>,
        ): List<DocumentChunk> {
            this.metadata = metadata
            return chunks
        }
    }

    private class RecordingChunkIndex : ChunkIndex {

        lateinit var documentId: String
        lateinit var chunks: List<DocumentChunk>

        override fun replace(
            documentId: String,
            chunks: List<DocumentChunk>,
        ): List<String> {
            this.documentId = documentId
            this.chunks = chunks
            return chunks.map { chunk -> "chunk-id-${chunk.index}" }
        }
    }
}
