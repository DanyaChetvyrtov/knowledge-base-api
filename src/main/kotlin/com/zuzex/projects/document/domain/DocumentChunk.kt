package com.zuzex.projects.document.domain

import java.util.UUID

data class DocumentChunk(
    val documentId: UUID,
    val index: Int,
    val text: String,
    val tokenCount: Int,
) {

    init {
        require(index >= 0) {
            "Chunk index must not be negative"
        }
        require(text.isNotBlank()) {
            "Chunk text must not be blank"
        }
        require(tokenCount > 0) {
            "Chunk token count must be positive"
        }
    }
}