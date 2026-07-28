package com.zuzex.projects.document.domain.service

import com.zuzex.projects.document.domain.model.DocumentChunk

fun interface DocumentChunker {

    fun chunk(
        content: String,
        metadata: Map<String, Any>,
    ): List<DocumentChunk>
}
