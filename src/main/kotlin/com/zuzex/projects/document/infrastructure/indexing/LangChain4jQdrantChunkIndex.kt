package com.zuzex.projects.document.infrastructure.indexing

import com.zuzex.projects.document.domain.model.DocumentChunk
import com.zuzex.projects.document.domain.service.ChunkIndex
import com.zuzex.projects.document.infrastructure.qdrant.VectorCollectionManager
import dev.langchain4j.data.document.Metadata
import dev.langchain4j.data.segment.TextSegment
import dev.langchain4j.model.embedding.EmbeddingModel
import dev.langchain4j.store.embedding.EmbeddingStore
import dev.langchain4j.store.embedding.filter.MetadataFilterBuilder.metadataKey
import org.springframework.stereotype.Component
import java.nio.charset.StandardCharsets.UTF_8
import java.util.UUID
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

@Component
class LangChain4jQdrantChunkIndex(
    private val embeddingModel: EmbeddingModel,
    private val embeddingStore: EmbeddingStore<TextSegment>,
    private val vectorCollectionManager: VectorCollectionManager,
    private val properties: DocumentIndexingProperties,
) : ChunkIndex {

    private val replacementLocks = Array(REPLACEMENT_LOCK_COUNT) {
        ReentrantLock()
    }

    override fun replace(
        documentId: String,
        chunks: List<DocumentChunk>,
    ): List<String> {
        require(documentId.isNotBlank()) {
            "Document ID must not be blank"
        }

        return replacementLock(documentId).withLock {
            replaceDocument(documentId, chunks)
        }
    }

    private fun replaceDocument(
        documentId: String,
        chunks: List<DocumentChunk>,
    ): List<String> {
        if (chunks.isEmpty()) {
            removeDocumentIfCollectionExists(documentId)
            return emptyList()
        }

        val indexingVersion = UUID.randomUUID().toString()
        val chunkIds = chunks.chunked(properties.batchSize)
            .flatMap { batch ->
                addBatch(
                    documentId = documentId,
                    indexingVersion = indexingVersion,
                    chunks = batch,
                )
            }

        removeStaleChunks(
            documentId = documentId,
            currentIndexingVersion = indexingVersion,
        )

        return chunkIds
    }

    private fun addBatch(
        documentId: String,
        indexingVersion: String,
        chunks: List<DocumentChunk>,
    ): List<String> {
        val chunkIds = chunks.map { chunk ->
            generateChunkId(documentId, chunk)
        }
        val segments = chunks.zip(chunkIds) { chunk, chunkId ->
            toTextSegment(
                documentId = documentId,
                indexingVersion = indexingVersion,
                chunk = chunk,
                chunkId = chunkId,
            )
        }
        val embeddings = embeddingModel.embedAll(segments).content()

        check(embeddings.size == segments.size) {
            "Embedding model returned ${embeddings.size} embeddings for ${segments.size} chunks"
        }

        vectorCollectionManager.ensureExists(embeddings.first().dimension())
        embeddingStore.addAll(chunkIds, embeddings, segments)

        return chunkIds
    }

    private fun generateChunkId(
        documentId: String,
        chunk: DocumentChunk,
    ): String {
        val source = "$documentId:${chunk.index}"

        return UUID.nameUUIDFromBytes(source.toByteArray(UTF_8)).toString()
    }

    private fun toTextSegment(
        documentId: String,
        indexingVersion: String,
        chunk: DocumentChunk,
        chunkId: String,
    ): TextSegment {
        val metadata = chunk.metadata + mapOf(
            DOCUMENT_ID_METADATA_KEY to documentId,
            CHUNK_ID_METADATA_KEY to chunkId,
            CHUNK_INDEX_METADATA_KEY to chunk.index,
            INDEXING_VERSION_METADATA_KEY to indexingVersion,
        )

        return TextSegment.from(
            chunk.content,
            Metadata.from(metadata),
        )
    }

    private fun removeStaleChunks(
        documentId: String,
        currentIndexingVersion: String,
    ) {
        val staleChunksFilter = metadataKey(DOCUMENT_ID_METADATA_KEY)
            .isEqualTo(documentId)
            .and(
                metadataKey(INDEXING_VERSION_METADATA_KEY)
                    .isNotEqualTo(currentIndexingVersion),
            )

        embeddingStore.removeAll(staleChunksFilter)
    }

    private fun removeDocumentIfCollectionExists(documentId: String) {
        if (!vectorCollectionManager.exists()) {
            return
        }

        embeddingStore.removeAll(
            metadataKey(DOCUMENT_ID_METADATA_KEY)
                .isEqualTo(documentId),
        )
    }

    private fun replacementLock(documentId: String): ReentrantLock {
        val lockIndex = (documentId.hashCode() and Int.MAX_VALUE) % replacementLocks.size
        return replacementLocks[lockIndex]
    }

    private companion object {
        const val REPLACEMENT_LOCK_COUNT = 64
        const val DOCUMENT_ID_METADATA_KEY = "documentId"
        const val CHUNK_ID_METADATA_KEY = "chunkId"
        const val CHUNK_INDEX_METADATA_KEY = "chunkIndex"
        const val INDEXING_VERSION_METADATA_KEY = "indexingVersion"
    }
}
