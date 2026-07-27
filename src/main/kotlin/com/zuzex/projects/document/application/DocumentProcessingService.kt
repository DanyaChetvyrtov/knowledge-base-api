package com.zuzex.projects.document.application

import com.zuzex.projects.document.domain.ParsedDocument
import com.zuzex.projects.document.domain.UploadedDocument
import com.zuzex.projects.document.infrastructure.parser.DocumentParser
import com.zuzex.projects.document.infrastructure.validation.DocumentFileValidator
import org.springframework.stereotype.Service

@Service
class DocumentProcessingService(
    private val documentFileValidator: DocumentFileValidator,
    private val documentParser: DocumentParser,
) {

    fun process(document: UploadedDocument): ParsedDocument =
        documentFileValidator
            .validate(document)
            .let(documentParser::parse)
}
