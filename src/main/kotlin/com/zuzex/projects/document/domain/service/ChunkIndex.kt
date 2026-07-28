package com.zuzex.projects.document.domain.service

import com.zuzex.projects.document.domain.model.DocumentChunk

fun interface ChunkIndex {

    fun addAll(chunks: List<DocumentChunk>): List<String>
}
