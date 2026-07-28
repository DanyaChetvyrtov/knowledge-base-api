package com.zuzex.projects.document.infrastructure.chunking

import com.zuzex.projects.document.domain.model.DocumentChunk
import com.zuzex.projects.document.domain.service.DocumentChunker
import dev.langchain4j.data.document.Document
import dev.langchain4j.data.document.DocumentSplitter
import dev.langchain4j.data.document.Metadata
import org.springframework.stereotype.Component

@Component
class LangChain4jDocumentChunker(
    private val documentSplitter: DocumentSplitter,
) : DocumentChunker {

    override fun chunk(
        content: String,
        metadata: Map<String, Any>,
    ): List<DocumentChunk> {
        if (content.isBlank()) {
            return emptyList()
        }

        val document = Document.from(content, Metadata.from(metadata))

        return documentSplitter.split(document)
            .map { segment ->
                val segmentMetadata = segment.metadata().toMap()
                val index = segmentMetadata.getValue(INDEX_METADATA_KEY)
                    .toString()
                    .toInt()

                DocumentChunk(
                    index = index,
                    content = segment.text(),
                    metadata = segmentMetadata + (INDEX_METADATA_KEY to index),
                )
            }
    }

    private companion object {
        const val INDEX_METADATA_KEY = "index"
    }
}
