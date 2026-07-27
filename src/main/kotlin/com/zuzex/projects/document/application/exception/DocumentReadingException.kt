package com.zuzex.projects.document.application.exception

class DocumentReadingException(
    message: String,
    cause: Throwable,
) : RuntimeException(message, cause)
