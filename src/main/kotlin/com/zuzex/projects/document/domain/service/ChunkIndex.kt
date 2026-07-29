package com.zuzex.projects.document.domain.service

import com.zuzex.projects.document.domain.model.DocumentChunk

fun interface ChunkIndex {

    fun replace(
        documentId: String,
        chunks: List<DocumentChunk>,
    ): List<String>
}
