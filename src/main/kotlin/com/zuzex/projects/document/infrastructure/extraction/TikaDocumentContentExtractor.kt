package com.zuzex.projects.document.infrastructure.extraction

import com.zuzex.projects.document.domain.model.ExtractedDocument
import com.zuzex.projects.document.domain.service.DocumentContentExtractor
import org.apache.tika.metadata.Metadata
import org.apache.tika.metadata.TikaCoreProperties
import org.apache.tika.parser.AutoDetectParser
import org.apache.tika.parser.ParseContext
import org.apache.tika.sax.BodyContentHandler
import org.springframework.stereotype.Component
import java.io.InputStream

@Component
class TikaDocumentContentExtractor(
    private val properties: TikaExtractionProperties,
) : DocumentContentExtractor {

    private val parser = AutoDetectParser()

    override fun extract(
        content: InputStream,
        fileName: String,
    ): ExtractedDocument {
        require(fileName.isNotBlank()) {
            "File name must not be blank"
        }

        val tikaMetadata = Metadata().apply {
            set(TikaCoreProperties.RESOURCE_NAME_KEY, fileName)
        }
        val handler = BodyContentHandler(
            properties.maxContentLengthInCharacters,
        )

        try {
            parser.parse(
                content,
                handler,
                tikaMetadata,
                ParseContext(),
            )
        } catch (exception: Exception) {
            throw DocumentExtractionException(fileName, exception)
        }

        return ExtractedDocument(
            content = handler.toString().trim(),
            contentType = tikaMetadata.get(Metadata.CONTENT_TYPE)
                ?: DEFAULT_CONTENT_TYPE,
            metadata = tikaMetadata.toMap(),
        )
    }

    private fun Metadata.toMap(): Map<String, String> =
        names().associateWith { name ->
            getValues(name).joinToString(MULTI_VALUE_SEPARATOR)
        }

    private companion object {
        const val DEFAULT_CONTENT_TYPE = "application/octet-stream"
        const val MULTI_VALUE_SEPARATOR = "; "
    }
}
