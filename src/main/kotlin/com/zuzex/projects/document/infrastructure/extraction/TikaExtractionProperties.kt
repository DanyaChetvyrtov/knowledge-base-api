package com.zuzex.projects.document.infrastructure.extraction

import jakarta.validation.constraints.Min
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.validation.annotation.Validated

@Validated
@ConfigurationProperties("app.document.extraction")
data class TikaExtractionProperties(
    @field:Min(1)
    val maxContentLengthInCharacters: Int = 10_000_000,
) {

    init {
        require(maxContentLengthInCharacters > 0) {
            "Maximum extracted content length must be greater than zero"
        }
    }
}
