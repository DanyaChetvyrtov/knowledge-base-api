package com.zuzex.projects.document.infrastructure.qdrant

import com.zuzex.projects.document.infrastructure.configuration.QdrantProperties
import io.qdrant.client.QdrantClient
import io.qdrant.client.grpc.Collections
import org.springframework.stereotype.Component
import java.util.concurrent.ExecutionException
import java.util.concurrent.Future

@Component
class QdrantVectorCollectionManager(
    private val qdrantClient: QdrantClient,
    private val properties: QdrantProperties,
) : VectorCollectionManager {

    @Volatile
    private var initializedVectorSize: Int? = null

    override fun exists(): Boolean =
        initializedVectorSize != null || collectionExists()

    override fun ensureExists(vectorSize: Int) {
        require(vectorSize > 0) {
            "Vector size must be greater than zero"
        }

        initializedVectorSize?.let { initializedSize ->
            check(initializedSize == vectorSize) {
                "Qdrant collection was initialized for vectors of size " +
                    "$initializedSize, but the embedding model returned $vectorSize"
            }
            return
        }

        synchronized(this) {
            initializedVectorSize?.let { initializedSize ->
                check(initializedSize == vectorSize) {
                    "Qdrant collection was initialized for vectors of size " +
                        "$initializedSize, but the embedding model returned $vectorSize"
                }
                return
            }

            val collectionName = properties.collectionName
            if (!collectionExists()) {
                val vectorParams = Collections.VectorParams.newBuilder()
                    .setSize(vectorSize.toLong())
                    .setDistance(Collections.Distance.Cosine)
                    .build()

                await(
                    qdrantClient.createCollectionAsync(collectionName, vectorParams),
                    "create Qdrant collection '$collectionName'",
                )
            }

            initializedVectorSize = vectorSize
        }
    }

    private fun collectionExists(): Boolean {
        val collectionName = properties.collectionName

        return await(
            qdrantClient.collectionExistsAsync(collectionName),
            "check whether Qdrant collection '$collectionName' exists",
        )
    }

    private fun <T> await(
        future: Future<T>,
        operation: String,
    ): T =
        try {
            future.get()
        } catch (exception: InterruptedException) {
            Thread.currentThread().interrupt()
            throw IllegalStateException("Interrupted while attempting to $operation", exception)
        } catch (exception: ExecutionException) {
            throw IllegalStateException("Failed to $operation", exception.cause ?: exception)
        }
}
