package com.zuzex.projects.document.application

import com.zuzex.projects.document.domain.service.ChunkIndex
import com.zuzex.projects.document.domain.service.DocumentChunker
import org.springframework.stereotype.Service

@Service
class DocumentIndexingService(
    private val documentChunker: DocumentChunker,
    private val chunkIndex: ChunkIndex,
) {

    fun index(
        documentId: String,
        content: String,
        metadata: Map<String, Any> = emptyMap(),
    ): DocumentIndexingResult {
        require(documentId.isNotBlank()) {
            "Document ID must not be blank"
        }

        val chunks = documentChunker.chunk(
            content = content,
            metadata = metadata + (DOCUMENT_ID_METADATA_KEY to documentId),
        )
        val chunkIds = chunkIndex.replace(
            documentId = documentId,
            chunks = chunks,
        )

        check(chunkIds.size == chunks.size) {
            "Chunk index returned ${chunkIds.size} IDs for ${chunks.size} chunks"
        }

        return DocumentIndexingResult(
            documentId = documentId,
            chunkIds = chunkIds,
        )
    }

    private companion object {
        const val DOCUMENT_ID_METADATA_KEY = "documentId"
    }
}
