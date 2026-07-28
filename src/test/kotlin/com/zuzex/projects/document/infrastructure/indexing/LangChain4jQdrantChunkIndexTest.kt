package com.zuzex.projects.document.infrastructure.indexing

import com.zuzex.projects.document.domain.model.DocumentChunk
import com.zuzex.projects.document.infrastructure.qdrant.VectorCollectionManager
import dev.langchain4j.data.embedding.Embedding
import dev.langchain4j.data.segment.TextSegment
import dev.langchain4j.model.embedding.EmbeddingModel
import dev.langchain4j.model.output.Response
import dev.langchain4j.store.embedding.EmbeddingSearchRequest
import dev.langchain4j.store.embedding.EmbeddingSearchResult
import dev.langchain4j.store.embedding.EmbeddingStore
import java.nio.charset.StandardCharsets.UTF_8
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LangChain4jQdrantChunkIndexTest {

    @Test
    fun `should embed and store chunks in configured batches with metadata`() {
        val embeddingModel = RecordingEmbeddingModel()
        val embeddingStore = RecordingEmbeddingStore()
        val requestedVectorSizes = mutableListOf<Int>()
        val chunkIndex = LangChain4jQdrantChunkIndex(
            embeddingModel = embeddingModel,
            embeddingStore = embeddingStore,
            vectorCollectionManager = VectorCollectionManager { vectorSize ->
                requestedVectorSizes += vectorSize
            },
            properties = DocumentIndexingProperties(batchSize = 2),
        )
        val chunks = (0..2).map { index ->
            DocumentChunk(
                index = index,
                content = "Chunk $index",
                metadata = mapOf(
                    "documentId" to "document-42",
                    "fileName" to "handbook.md",
                ),
            )
        }

        val chunkIds = chunkIndex.addAll(chunks)

        assertEquals(listOf(2, 1), embeddingModel.batchSizes)
        assertEquals(listOf(2, 1), embeddingStore.batches.map { it.ids.size })
        assertEquals(listOf(3, 3), requestedVectorSizes)
        assertEquals(3, chunkIds.size)

        val expectedFirstChunkId = UUID.nameUUIDFromBytes(
            "document-42:0".toByteArray(UTF_8),
        ).toString()
        assertEquals(expectedFirstChunkId, chunkIds.first())

        val firstStoredSegment = embeddingStore.batches.first().segments.first()
        val firstStoredMetadata = firstStoredSegment.metadata().toMap()
        assertEquals("Chunk 0", firstStoredSegment.text())
        assertEquals("document-42", firstStoredMetadata["documentId"])
        assertEquals("handbook.md", firstStoredMetadata["fileName"])
        assertEquals(expectedFirstChunkId, firstStoredMetadata["chunkId"])
        assertEquals(0, firstStoredMetadata["chunkIndex"])
        assertEquals(
            chunkIds,
            embeddingStore.batches.flatMap { batch -> batch.ids },
        )
    }

    @Test
    fun `should not call embedding model or Qdrant for empty chunk list`() {
        val embeddingModel = RecordingEmbeddingModel()
        val embeddingStore = RecordingEmbeddingStore()
        var collectionWasInitialized = false
        val chunkIndex = LangChain4jQdrantChunkIndex(
            embeddingModel = embeddingModel,
            embeddingStore = embeddingStore,
            vectorCollectionManager = VectorCollectionManager {
                collectionWasInitialized = true
            },
            properties = DocumentIndexingProperties(),
        )

        val chunkIds = chunkIndex.addAll(emptyList())

        assertTrue(chunkIds.isEmpty())
        assertTrue(embeddingModel.batchSizes.isEmpty())
        assertTrue(embeddingStore.batches.isEmpty())
        assertEquals(false, collectionWasInitialized)
    }

    private class RecordingEmbeddingModel : EmbeddingModel {

        val batchSizes = mutableListOf<Int>()

        override fun embedAll(textSegments: List<TextSegment>): Response<List<Embedding>> {
            batchSizes += textSegments.size

            return Response.from(
                textSegments.mapIndexed { index, _ ->
                    Embedding.from(floatArrayOf(index + 1f, 0f, 0f))
                },
            )
        }
    }

    private class RecordingEmbeddingStore : EmbeddingStore<TextSegment> {

        val batches = mutableListOf<StoredBatch>()

        override fun addAll(
            ids: List<String>,
            embeddings: List<Embedding>,
            embedded: List<TextSegment>,
        ) {
            batches += StoredBatch(
                ids = ids,
                embeddings = embeddings,
                segments = embedded,
            )
        }

        override fun add(embedding: Embedding): String =
            error("Unexpected single-embedding operation")

        override fun add(
            id: String,
            embedding: Embedding,
        ) {
            error("Unexpected single-embedding operation")
        }

        override fun add(
            embedding: Embedding,
            embedded: TextSegment,
        ): String = error("Unexpected single-embedding operation")

        override fun addAll(embeddings: List<Embedding>): List<String> =
            error("Unexpected embedding-only operation")

        override fun search(
            request: EmbeddingSearchRequest,
        ): EmbeddingSearchResult<TextSegment> =
            error("Unexpected search operation")
    }

    private data class StoredBatch(
        val ids: List<String>,
        val embeddings: List<Embedding>,
        val segments: List<TextSegment>,
    )
}
