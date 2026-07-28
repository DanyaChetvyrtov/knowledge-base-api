package com.zuzex.projects.document.infrastructure.indexing

import jakarta.validation.constraints.Min
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.validation.annotation.Validated

@Validated
@ConfigurationProperties("app.document.indexing")
data class DocumentIndexingProperties(
    @field:Min(1)
    val batchSize: Int = 64,
) {

    init {
        require(batchSize > 0) {
            "Document indexing batch size must be greater than zero"
        }
    }
}
