package com.zuzex.projects.document.infrastructure.config.properties

import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.util.unit.DataSize

@ConfigurationProperties(prefix = "app.document.upload")
data class DocumentUploadProperties(
    val maxSize: DataSize = DataSize.ofMegabytes(20),
    val allowedMediaTypes: Set<String> = DEFAULT_ALLOWED_MEDIA_TYPES,
) {

    private companion object {
        val DEFAULT_ALLOWED_MEDIA_TYPES = setOf(
            "application/pdf",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/xhtml+xml",
            "text/html",
            "text/plain",
        )
    }
}