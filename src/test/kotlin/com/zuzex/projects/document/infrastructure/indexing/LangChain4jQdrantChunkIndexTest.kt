package com.zuzex.projects.document.infrastructure.indexing

import com.zuzex.projects.document.domain.model.DocumentChunk
import com.zuzex.projects.document.infrastructure.qdrant.VectorCollectionManager
import dev.langchain4j.data.document.Metadata
import dev.langchain4j.data.embedding.Embedding
import dev.langchain4j.data.segment.TextSegment
import dev.langchain4j.model.embedding.EmbeddingModel
import dev.langchain4j.model.output.Response
import dev.langchain4j.store.embedding.EmbeddingSearchRequest
import dev.langchain4j.store.embedding.EmbeddingSearchResult
import dev.langchain4j.store.embedding.EmbeddingStore
import dev.langchain4j.store.embedding.filter.Filter
import java.nio.charset.StandardCharsets.UTF_8
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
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
                    "documentId" to "must-be-overridden",
                    "fileName" to "handbook.md",
                ),
            )
        }

        val chunkIds = chunkIndex.replace(
            documentId = "document-42",
            chunks = chunks,
        )

        assertEquals(listOf(2, 1), embeddingModel.batchSizes)
        assertEquals(listOf(2, 1), embeddingStore.batches.map { it.ids.size })
        assertEquals(listOf(3, 3), requestedVectorSizes)
        assertEquals(3, chunkIds.size)
        assertEquals(listOf("add", "add", "remove"), embeddingStore.operations)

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
        val indexingVersion = firstStoredMetadata["indexingVersion"] as String
        assertTrue(indexingVersion.isNotBlank())
        assertTrue(
            embeddingStore.batches
                .flatMap(StoredBatch::segments)
                .all { segment ->
                    segment.metadata().getString("indexingVersion") == indexingVersion
                },
        )
        assertEquals(
            chunkIds,
            embeddingStore.batches.flatMap { batch -> batch.ids },
        )

        val staleChunkFilter = embeddingStore.removalFilters.single()
        assertTrue(
            staleChunkFilter.test(
                Metadata.from(
                    mapOf(
                        "documentId" to "document-42",
                        "indexingVersion" to "previous-version",
                    ),
                ),
            ),
        )
        assertTrue(
            staleChunkFilter.test(
                Metadata.from(
                    mapOf(
                        "documentId" to "document-42",
                    ),
                ),
            ),
        )
        assertFalse(
            staleChunkFilter.test(
                Metadata.from(
                    mapOf(
                        "documentId" to "document-42",
                        "indexingVersion" to indexingVersion,
                    ),
                ),
            ),
        )
        assertFalse(
            staleChunkFilter.test(
                Metadata.from(
                    mapOf(
                        "documentId" to "another-document",
                        "indexingVersion" to "previous-version",
                    ),
                ),
            ),
        )
    }

    @Test
    fun `should remove stale tail when reindexing produces fewer chunks`() {
        val embeddingModel = RecordingEmbeddingModel()
        val embeddingStore = RecordingEmbeddingStore()
        val chunkIndex = LangChain4jQdrantChunkIndex(
            embeddingModel = embeddingModel,
            embeddingStore = embeddingStore,
            vectorCollectionManager = VectorCollectionManager { },
            properties = DocumentIndexingProperties(batchSize = 2),
        )

        val initialChunkIds = chunkIndex.replace(
            documentId = "document-42",
            chunks = chunks(
                documentId = "document-42",
                count = 3,
                contentPrefix = "Old",
            ),
        )
        val updatedChunkIds = chunkIndex.replace(
            documentId = "document-42",
            chunks = chunks(
                documentId = "document-42",
                count = 1,
                contentPrefix = "Updated",
            ),
        )

        assertEquals(initialChunkIds.first(), updatedChunkIds.single())
        assertEquals(1, embeddingStore.storedSegments.size)
        assertEquals(
            "Updated chunk 0",
            embeddingStore.storedSegments.values.single().text(),
        )
        val firstVersion = embeddingStore.batches.first()
            .segments.first()
            .metadata()
            .getString("indexingVersion")
        val secondVersion = embeddingStore.batches.last()
            .segments.first()
            .metadata()
            .getString("indexingVersion")
        assertNotEquals(firstVersion, secondVersion)
        assertEquals(
            listOf("add", "add", "remove", "add", "remove"),
            embeddingStore.operations,
        )
    }

    @Test
    fun `should remove all document chunks when replacement is empty`() {
        val embeddingModel = RecordingEmbeddingModel()
        val embeddingStore = RecordingEmbeddingStore()
        val chunkIndex = LangChain4jQdrantChunkIndex(
            embeddingModel = embeddingModel,
            embeddingStore = embeddingStore,
            vectorCollectionManager = VectorCollectionManager { },
            properties = DocumentIndexingProperties(),
        )
        chunkIndex.replace(
            documentId = "document-42",
            chunks = chunks(
                documentId = "document-42",
                count = 2,
                contentPrefix = "Removed",
            ),
        )
        chunkIndex.replace(
            documentId = "document-43",
            chunks = chunks(
                documentId = "document-43",
                count = 1,
                contentPrefix = "Preserved",
            ),
        )

        val chunkIds = chunkIndex.replace(
            documentId = "document-42",
            chunks = emptyList(),
        )

        assertTrue(chunkIds.isEmpty())
        assertEquals(1, embeddingStore.storedSegments.size)
        assertEquals(
            "document-43",
            embeddingStore.storedSegments.values
                .single()
                .metadata()
                .getString("documentId"),
        )
        assertEquals(listOf(2, 1), embeddingModel.batchSizes)
    }

    @Test
    fun `should not call Qdrant for empty chunks when collection does not exist`() {
        val embeddingModel = RecordingEmbeddingModel()
        val embeddingStore = RecordingEmbeddingStore()
        val chunkIndex = LangChain4jQdrantChunkIndex(
            embeddingModel = embeddingModel,
            embeddingStore = embeddingStore,
            vectorCollectionManager = AbsentVectorCollectionManager(),
            properties = DocumentIndexingProperties(),
        )

        val chunkIds = chunkIndex.replace(
            documentId = "document-42",
            chunks = emptyList(),
        )

        assertTrue(chunkIds.isEmpty())
        assertTrue(embeddingModel.batchSizes.isEmpty())
        assertTrue(embeddingStore.batches.isEmpty())
        assertTrue(embeddingStore.removalFilters.isEmpty())
    }

    @Test
    fun `should not run stale cleanup when storing a new version fails`() {
        val embeddingStore = FailingEmbeddingStore(failOnBatch = 2)
        val chunkIndex = LangChain4jQdrantChunkIndex(
            embeddingModel = RecordingEmbeddingModel(),
            embeddingStore = embeddingStore,
            vectorCollectionManager = VectorCollectionManager { },
            properties = DocumentIndexingProperties(batchSize = 2),
        )

        assertFailsWith<IllegalStateException> {
            chunkIndex.replace(
                documentId = "document-42",
                chunks = chunks(
                    documentId = "document-42",
                    count = 3,
                    contentPrefix = "Updated",
                ),
            )
        }

        assertTrue(embeddingStore.removalFilters.isEmpty())
        assertEquals(listOf("add"), embeddingStore.operations)
    }

    private fun chunks(
        documentId: String,
        count: Int,
        contentPrefix: String,
    ): List<DocumentChunk> =
        (0 until count).map { index ->
            DocumentChunk(
                index = index,
                content = "$contentPrefix chunk $index",
                metadata = mapOf(
                    "documentId" to documentId,
                ),
            )
        }

    private class AbsentVectorCollectionManager : VectorCollectionManager {

        override fun ensureExists(vectorSize: Int) {
            error("Collection must not be initialized for an empty replacement")
        }

        override fun exists(): Boolean = false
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

    private open class RecordingEmbeddingStore : EmbeddingStore<TextSegment> {

        val batches = mutableListOf<StoredBatch>()
        val removalFilters = mutableListOf<Filter>()
        val operations = mutableListOf<String>()
        val storedSegments = linkedMapOf<String, TextSegment>()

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
            ids.zip(embedded).forEach { (id, segment) ->
                storedSegments[id] = segment
            }
            operations += "add"
        }

        override fun removeAll(filter: Filter) {
            removalFilters += filter
            val idsToRemove = storedSegments
                .filterValues { segment ->
                    filter.test(segment.metadata())
                }
                .keys

            storedSegments.keys.removeAll(idsToRemove)
            operations += "remove"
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

    private class FailingEmbeddingStore(
        private val failOnBatch: Int,
    ) : RecordingEmbeddingStore() {

        private var batchNumber = 0

        override fun addAll(
            ids: List<String>,
            embeddings: List<Embedding>,
            embedded: List<TextSegment>,
        ) {
            batchNumber++
            if (batchNumber == failOnBatch) {
                throw IllegalStateException("Qdrant write failed")
            }
            super.addAll(ids, embeddings, embedded)
        }
    }

    private data class StoredBatch(
        val ids: List<String>,
        val embeddings: List<Embedding>,
        val segments: List<TextSegment>,
    )
}
