package com.zuzex.projects.document.infrastructure.parser

import com.zuzex.projects.document.application.exception.DocumentParsingException
import com.zuzex.projects.document.domain.ParsedDocument
import com.zuzex.projects.document.domain.ValidatedDocument
import org.springframework.ai.document.Document
import org.springframework.ai.reader.tika.TikaDocumentReader
import org.springframework.core.io.ByteArrayResource
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class TikaDocumentParser : DocumentParser {

    override fun parse(document: ValidatedDocument): ParsedDocument {
        val extractedDocuments = read(document)
        val text = extractedDocuments
            .asSequence()
            .mapNotNull(Document::getText)
            .joinToString(separator = "\n\n")
            .let(DocumentTextNormalizer::normalize)

        if (text.isBlank()) {
            throw DocumentParsingException(
                message = "The uploaded document does not contain extractable text",
            )
        }

        return ParsedDocument(
            documentId = UUID.randomUUID(),
            fileName = document.fileName,
            mediaType = document.mediaType,
            size = document.bytes.size.toLong(),
            contentHash = document.contentHash,
            text = text,
            metadata = extractedDocuments.mergeMetadata(),
        )
    }

    private fun read(document: ValidatedDocument): List<Document> =
        try {
            TikaDocumentReader(
                NamedByteArrayResource(
                    bytes = document.bytes,
                    fileName = document.fileName,
                ),
            ).read()
        } catch (exception: Exception) {
            throw DocumentParsingException(
                message = "Could not extract text from '${document.fileName}'",
                cause = exception,
            )
        }

    private fun List<Document>.mergeMetadata(): Map<String, Any> =
        asSequence()
            .flatMap { it.metadata.asSequence() }
            .associate { it.key to it.value }

    private class NamedByteArrayResource(
        bytes: ByteArray,
        private val fileName: String,
    ) : ByteArrayResource(bytes) {

        override fun getFilename(): String = fileName
    }
}
