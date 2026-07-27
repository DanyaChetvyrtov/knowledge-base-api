package com.zuzex.projects.document.api.error

import com.zuzex.projects.document.api.DocumentController
import com.zuzex.projects.document.application.exception.DocumentParsingException
import com.zuzex.projects.document.application.exception.DocumentReadingException
import com.zuzex.projects.document.application.exception.DocumentValidationException
import com.zuzex.projects.document.application.exception.DocumentValidationFailure
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.multipart.MaxUploadSizeExceededException

@RestControllerAdvice(
    basePackageClasses = [DocumentController::class],
)
class DocumentExceptionHandler {

    @ExceptionHandler(DocumentValidationException::class)
    fun handleValidation(
        exception: DocumentValidationException,
    ): ResponseEntity<ProblemDetail> {
        val status = exception.reason.toHttpStatus()

        return problem(
            status = status,
            title = "Document validation failed",
            detail = exception.message,
            code = exception.reason.name.lowercase(),
        )
    }

    @ExceptionHandler(
        DocumentParsingException::class,
        DocumentReadingException::class,
    )
    fun handleProcessing(
        exception: RuntimeException,
    ): ResponseEntity<ProblemDetail> =
        problem(
            status = HttpStatus.UNPROCESSABLE_ENTITY,
            title = "Document processing failed",
            detail = exception.message,
            code = "document_processing_failed",
        )

    @ExceptionHandler(MaxUploadSizeExceededException::class)
    fun handleUploadLimit(): ResponseEntity<ProblemDetail> =
        problem(
            status = HttpStatus.PAYLOAD_TOO_LARGE,
            title = "Document validation failed",
            detail = "The uploaded file exceeds the configured multipart limit",
            code = "file_too_large",
        )

    private fun problem(
        status: HttpStatus,
        title: String,
        detail: String?,
        code: String,
    ): ResponseEntity<ProblemDetail> {
        val problem = ProblemDetail.forStatusAndDetail(
            status,
            detail ?: status.reasonPhrase,
        ).apply {
            this.title = title
            setProperty("code", code)
        }

        return ResponseEntity
            .status(status)
            .body(problem)
    }

    private fun DocumentValidationFailure.toHttpStatus(): HttpStatus =
        when (this) {
            DocumentValidationFailure.EMPTY_FILE,
            DocumentValidationFailure.INVALID_FILE_NAME -> HttpStatus.BAD_REQUEST

            DocumentValidationFailure.FILE_TOO_LARGE -> HttpStatus.PAYLOAD_TOO_LARGE
            DocumentValidationFailure.UNSUPPORTED_MEDIA_TYPE -> HttpStatus.UNSUPPORTED_MEDIA_TYPE
            DocumentValidationFailure.MEDIA_TYPE_DETECTION_FAILED -> HttpStatus.UNPROCESSABLE_ENTITY
        }
}