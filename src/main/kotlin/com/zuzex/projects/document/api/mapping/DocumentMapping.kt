package com.zuzex.projects.document.api.mapping

import com.zuzex.projects.document.api.dto.ParseDocumentRs
import com.zuzex.projects.document.domain.ParsedDocument

internal fun ParsedDocument.toResponse(): ParseDocumentRs =
    ParseDocumentRs(
        documentId = documentId,
        fileName = fileName,
        mediaType = mediaType,
        size = size,
        contentHash = contentHash,
        text = text,
        metadata = metadata,
    )
