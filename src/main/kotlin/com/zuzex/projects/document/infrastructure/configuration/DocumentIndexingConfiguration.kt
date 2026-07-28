package com.zuzex.projects.document.infrastructure.configuration

import com.zuzex.projects.document.infrastructure.indexing.DocumentIndexingProperties
import dev.langchain4j.data.segment.TextSegment
import dev.langchain4j.model.embedding.EmbeddingModel
import dev.langchain4j.model.ollama.OllamaEmbeddingModel
import dev.langchain4j.store.embedding.EmbeddingStore
import dev.langchain4j.store.embedding.qdrant.QdrantEmbeddingStore
import io.qdrant.client.QdrantClient
import io.qdrant.client.QdrantGrpcClient
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
@EnableConfigurationProperties(
    DocumentIndexingProperties::class,
    EmbeddingModelProperties::class,
    QdrantProperties::class,
)
class DocumentIndexingConfiguration {

    @Bean
    fun embeddingModel(properties: EmbeddingModelProperties): EmbeddingModel =
        OllamaEmbeddingModel.builder()
            .baseUrl(properties.baseUrl)
            .modelName(properties.modelName)
            .timeout(properties.timeout)
            .build()

    @Bean(destroyMethod = "close")
    fun qdrantClient(properties: QdrantProperties): QdrantClient {
        val grpcClientBuilder = QdrantGrpcClient.newBuilder(
            properties.host,
            properties.port,
            properties.useTls,
        )
        properties.apiKey
            ?.takeIf(String::isNotBlank)
            ?.let(grpcClientBuilder::withApiKey)

        return QdrantClient(grpcClientBuilder.build())
    }

    @Bean(destroyMethod = "")
    fun embeddingStore(
        qdrantClient: QdrantClient,
        properties: QdrantProperties,
    ): EmbeddingStore<TextSegment> =
        QdrantEmbeddingStore.builder()
            .client(qdrantClient)
            .collectionName(properties.collectionName)
            .build()
}
