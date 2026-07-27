package com.zuzex.projects.document.application.exception

class DocumentParsingException(
    message: String,
    cause: Throwable? = null,
) : RuntimeException(message, cause)
