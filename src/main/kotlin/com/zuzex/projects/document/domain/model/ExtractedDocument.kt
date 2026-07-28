package com.zuzex.projects.document.domain.model

data class ExtractedDocument(
    val content: String,
    val contentType: String,
    val metadata: Map<String, String>,
)
