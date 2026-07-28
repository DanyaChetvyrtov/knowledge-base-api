package com.zuzex.projects.document.infrastructure.configuration

import jakarta.validation.constraints.NotBlank
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.validation.annotation.Validated
import java.time.Duration

@Validated
@ConfigurationProperties("app.ai.embedding")
data class EmbeddingModelProperties(
    @field:NotBlank
    val baseUrl: String = "http://localhost:11434",
    @field:NotBlank
    val modelName: String = "bge-m3",
    val timeout: Duration = Duration.ofSeconds(60),
) {

    init {
        require(baseUrl.isNotBlank()) {
            "Embedding model base URL must not be blank"
        }
        require(modelName.isNotBlank()) {
            "Embedding model name must not be blank"
        }
        require(!timeout.isZero && !timeout.isNegative) {
            "Embedding model timeout must be greater than zero"
        }
    }
}
