package com.zuzex.projects.document.infrastructure.extraction

class DocumentExtractionException(
    fileName: String,
    cause: Exception,
) : RuntimeException(
    "Failed to extract content from '$fileName'",
    cause,
)
