package com.zuzex.projects.document.api.dto

import java.util.*

data class ParseDocumentRs(
    val documentId: UUID,
    val fileName: String,
    val mediaType: String,
    val size: Long,
    val contentHash: String,
    val text: String,
    val metadata: Map<String, Any>,
)