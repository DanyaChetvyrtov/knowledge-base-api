package com.zuzex.projects.document.infrastructure.chunking

import jakarta.validation.constraints.Min
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.validation.annotation.Validated

@Validated
@ConfigurationProperties("app.document.chunking")
data class DocumentChunkingProperties(
    @field:Min(1)
    val maxSegmentSizeInCharacters: Int = 2000,
    @field:Min(0)
    val maxOverlapSizeInCharacters: Int = 200,
) {

    init {
        require(maxSegmentSizeInCharacters > 0) {
            "Maximum segment size must be greater than zero"
        }
        require(maxOverlapSizeInCharacters >= 0) {
            "Maximum overlap size must not be negative"
        }
        require(maxOverlapSizeInCharacters < maxSegmentSizeInCharacters) {
            "Maximum overlap size must be smaller than maximum segment size"
        }
    }
}
