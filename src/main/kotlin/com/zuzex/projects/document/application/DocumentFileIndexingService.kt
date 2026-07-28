package com.zuzex.projects.document.application

import com.zuzex.projects.document.domain.service.DocumentContentExtractor
import org.springframework.stereotype.Service
import java.io.InputStream

@Service
class DocumentFileIndexingService(
    private val documentContentExtractor: DocumentContentExtractor,
    private val documentIndexingService: DocumentIndexingService,
) {

    fun index(
        documentId: String,
        fileName: String,
        content: InputStream,
        metadata: Map<String, Any> = emptyMap(),
    ): DocumentIndexingResult {
        require(fileName.isNotBlank()) {
            "File name must not be blank"
        }

        val extractedDocument = documentContentExtractor.extract(
            content = content,
            fileName = fileName,
        )
        val indexingMetadata = metadata +
            extractedDocument.metadata +
            mapOf(
                FILE_NAME_METADATA_KEY to fileName,
                CONTENT_TYPE_METADATA_KEY to extractedDocument.contentType,
            )

        return documentIndexingService.index(
            documentId = documentId,
            content = extractedDocument.content,
            metadata = indexingMetadata,
        )
    }

    private companion object {
        const val FILE_NAME_METADATA_KEY = "fileName"
        const val CONTENT_TYPE_METADATA_KEY = "contentType"
    }
}
