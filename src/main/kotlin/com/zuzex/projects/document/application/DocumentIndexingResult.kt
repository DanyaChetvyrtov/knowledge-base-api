package com.zuzex.projects.document.application

data class DocumentIndexingResult(
    val documentId: String,
    val chunkIds: List<String>,
) {

    val indexedChunkCount: Int
        get() = chunkIds.size
}
