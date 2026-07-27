package com.zuzex.projects.document.infrastructure.config.properties

import jakarta.validation.constraints.Min
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.validation.annotation.Validated

@Validated
@ConfigurationProperties(prefix = "app.document.chunking")
data class DocumentChunkingProperties(

    @field:Min(1)
    val maxTokens: Int = 500,

    @field:Min(0)
    val overlapTokens: Int = 50,
) {

    init {
        require(overlapTokens < maxTokens) {
            "Chunk overlap must be less than the maximum chunk size"
        }
    }
}