package com.zuzex.projects.document.api

import com.zuzex.projects.document.api.dto.ParseDocumentRs
import com.zuzex.projects.document.api.mapping.toResponse
import com.zuzex.projects.document.api.mapping.toUploadedDocument
import com.zuzex.projects.document.application.DocumentProcessingService
import org.springframework.http.MediaType
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestPart
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile

@RestController
@RequestMapping("/api/v1/documents")
class DocumentController(
    private val documentProcessingService: DocumentProcessingService,
) {

    @PostMapping(
        consumes = [MediaType.MULTIPART_FORM_DATA_VALUE],
    )
    fun parse(
        @RequestPart("file") file: MultipartFile,
    ): ParseDocumentRs =
        file
            .toUploadedDocument()
            .let(documentProcessingService::process)
            .toResponse()
}
