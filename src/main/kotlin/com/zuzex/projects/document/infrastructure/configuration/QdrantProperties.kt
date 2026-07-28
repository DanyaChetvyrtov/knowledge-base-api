package com.zuzex.projects.document.infrastructure.configuration

import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.validation.annotation.Validated

@Validated
@ConfigurationProperties("app.ai.qdrant")
data class QdrantProperties(
    @field:NotBlank
    val host: String = "localhost",
    @field:Min(1)
    @field:Max(65535)
    val port: Int = 6334,
    val useTls: Boolean = false,
    val apiKey: String? = null,
    @field:NotBlank
    val collectionName: String = "knowledge-base-chunks",
) {

    init {
        require(host.isNotBlank()) {
            "Qdrant host must not be blank"
        }
        require(port in 1..65535) {
            "Qdrant port must be between 1 and 65535"
        }
        require(collectionName.isNotBlank()) {
            "Qdrant collection name must not be blank"
        }
    }
}
