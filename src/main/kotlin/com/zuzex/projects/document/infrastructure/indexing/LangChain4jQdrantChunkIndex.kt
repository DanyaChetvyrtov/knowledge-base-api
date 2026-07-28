package com.zuzex.projects.document.infrastructure.indexing

import com.zuzex.projects.document.domain.model.DocumentChunk
import com.zuzex.projects.document.domain.service.ChunkIndex
import com.zuzex.projects.document.infrastructure.qdrant.VectorCollectionManager
import dev.langchain4j.data.document.Metadata
import dev.langchain4j.data.segment.TextSegment
import dev.langchain4j.model.embedding.EmbeddingModel
import dev.langchain4j.store.embedding.EmbeddingStore
import org.springframework.stereotype.Component
import java.nio.charset.StandardCharsets.UTF_8
import java.util.UUID

@Component
class LangChain4jQdrantChunkIndex(
    private val embeddingModel: EmbeddingModel,
    private val embeddingStore: EmbeddingStore<TextSegment>,
    private val vectorCollectionManager: VectorCollectionManager,
    private val properties: DocumentIndexingProperties,
) : ChunkIndex {

    override fun addAll(chunks: List<DocumentChunk>): List<String> =
        chunks.chunked(properties.batchSize)
            .flatMap(::addBatch)

    private fun addBatch(chunks: List<DocumentChunk>): List<String> {
        val chunkIds = chunks.map(::generateChunkId)
        val segments = chunks.zip(chunkIds, ::toTextSegment)
        val embeddings = embeddingModel.embedAll(segments).content()

        check(embeddings.size == segments.size) {
            "Embedding model returned ${embeddings.size} embeddings for ${segments.size} chunks"
        }

        vectorCollectionManager.ensureExists(embeddings.first().dimension())
        embeddingStore.addAll(chunkIds, embeddings, segments)

        return chunkIds
    }

    private fun generateChunkId(chunk: DocumentChunk): String {
        val documentId = chunk.metadata[DOCUMENT_ID_METADATA_KEY]
            ?.toString()
            ?.takeIf(String::isNotBlank)
            ?: throw IllegalArgumentException(
                "Chunk metadata must contain a non-blank '$DOCUMENT_ID_METADATA_KEY'",
            )
        val source = "$documentId:${chunk.index}"

        return UUID.nameUUIDFromBytes(source.toByteArray(UTF_8)).toString()
    }

    private fun toTextSegment(
        chunk: DocumentChunk,
        chunkId: String,
    ): TextSegment {
        val metadata = chunk.metadata + mapOf(
            CHUNK_ID_METADATA_KEY to chunkId,
            CHUNK_INDEX_METADATA_KEY to chunk.index,
        )

        return TextSegment.from(
            chunk.content,
            Metadata.from(metadata),
        )
    }

    private companion object {
        const val DOCUMENT_ID_METADATA_KEY = "documentId"
        const val CHUNK_ID_METADATA_KEY = "chunkId"
        const val CHUNK_INDEX_METADATA_KEY = "chunkIndex"
    }
}
