package com.zuzex.projects.document.api.mapping

import com.zuzex.projects.document.application.exception.DocumentReadingException
import com.zuzex.projects.document.domain.UploadedDocument
import org.springframework.web.multipart.MultipartFile

internal fun MultipartFile.toUploadedDocument(): UploadedDocument =
    try {
        UploadedDocument(
            fileName = originalFilename.orEmpty(),
            bytes = bytes,
        )
    } catch (exception: Exception) {
        throw DocumentReadingException(
            message = "Could not read the uploaded file",
            cause = exception,
        )
    }
