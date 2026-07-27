package com.zuzex.projects.document.domain

import java.util.UUID

data class ParsedDocument(
    val documentId: UUID,
    val fileName: String,
    val mediaType: String,
    val size: Long,
    val contentHash: String,
    val text: String,
    val metadata: Map<String, Any>,
)
