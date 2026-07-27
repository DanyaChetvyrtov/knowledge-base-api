package com.zuzex.projects.document.application.chunking

import com.zuzex.projects.document.domain.DocumentChunk
import com.zuzex.projects.document.domain.ParsedDocument

fun interface DocumentChunker {

    fun chunk(document: ParsedDocument): List<DocumentChunk>
}