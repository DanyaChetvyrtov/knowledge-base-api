package com.zuzex.projects.document.domain.model

data class DocumentChunk(
    val index: Int,
    val content: String,
    val metadata: Map<String, Any>,
)
