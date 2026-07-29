package com.zuzex.projects.document.application

import com.zuzex.projects.document.domain.model.DocumentChunk
import com.zuzex.projects.document.domain.model.ExtractedDocument
import com.zuzex.projects.document.domain.service.ChunkIndex
import com.zuzex.projects.document.domain.service.DocumentChunker
import com.zuzex.projects.document.domain.service.DocumentContentExtractor
import java.io.InputStream
import kotlin.test.Test
import kotlin.test.assertEquals

class DocumentFileIndexingServiceTest {

    @Test
    fun `should extract file content and pass it to document indexing`() {
        val extractor = RecordingDocumentContentExtractor()
        val chunker = RecordingDocumentChunker()
        val indexingService = DocumentIndexingService(
            documentChunker = chunker,
            chunkIndex = RecordingChunkIndex(),
        )
        val service = DocumentFileIndexingService(
            documentContentExtractor = extractor,
            documentIndexingService = indexingService,
        )

        val result = "raw file content".byteInputStream().use { content ->
            service.index(
                documentId = "document-42",
                fileName = "handbook.pdf",
                content = content,
                metadata = mapOf(
                    "department" to "engineering",
                    "fileName" to "must-be-overridden",
                    "contentType" to "must-be-overridden",
                ),
            )
        }

        assertEquals("handbook.pdf", extractor.fileName)
        assertEquals("raw file content", extractor.rawContent)
        assertEquals("Text extracted by Tika", chunker.content)
        assertEquals(
            mapOf(
                "department" to "engineering",
                "title" to "Engineering handbook",
                "fileName" to "handbook.pdf",
                "contentType" to "application/pdf",
                "documentId" to "document-42",
            ),
            chunker.metadata,
        )
        assertEquals(
            DocumentIndexingResult(
                documentId = "document-42",
                chunkIds = listOf("chunk-id-0"),
            ),
            result,
        )
    }

    private class RecordingDocumentContentExtractor : DocumentContentExtractor {

        lateinit var fileName: String
        lateinit var rawContent: String

        override fun extract(
            content: InputStream,
            fileName: String,
        ): ExtractedDocument {
            this.fileName = fileName
            rawContent = content.bufferedReader().readText()

            return ExtractedDocument(
                content = "Text extracted by Tika",
                contentType = "application/pdf",
                metadata = mapOf(
                    "title" to "Engineering handbook",
                ),
            )
        }
    }

    private class RecordingDocumentChunker : DocumentChunker {

        lateinit var content: String
        lateinit var metadata: Map<String, Any>

        override fun chunk(
            content: String,
            metadata: Map<String, Any>,
        ): List<DocumentChunk> {
            this.content = content
            this.metadata = metadata

            return listOf(
                DocumentChunk(
                    index = 0,
                    content = content,
                    metadata = metadata,
                ),
            )
        }
    }

    private class RecordingChunkIndex : ChunkIndex {

        override fun replace(
            documentId: String,
            chunks: List<DocumentChunk>,
        ): List<String> =
            chunks.map { chunk -> "chunk-id-${chunk.index}" }
    }
}
