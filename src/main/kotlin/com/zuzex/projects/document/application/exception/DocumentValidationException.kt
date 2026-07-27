package com.zuzex.projects.document.application.exception

class DocumentValidationException(
    val reason: DocumentValidationFailure,
    message: String,
) : RuntimeException(message)

enum class DocumentValidationFailure {
    EMPTY_FILE,
    INVALID_FILE_NAME,
    FILE_TOO_LARGE,
    UNSUPPORTED_MEDIA_TYPE,
    MEDIA_TYPE_DETECTION_FAILED,
}
