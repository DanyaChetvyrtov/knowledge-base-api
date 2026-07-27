package com.zuzex.projects.document.api

import com.zuzex.projects.document.api.error.DocumentExceptionHandler
import com.zuzex.projects.document.application.DocumentProcessingService
import com.zuzex.projects.document.infrastructure.config.properties.DocumentUploadProperties
import com.zuzex.projects.document.infrastructure.parser.TikaDocumentParser
import com.zuzex.projects.document.infrastructure.validation.DocumentFileValidator
import org.apache.tika.Tika
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.mock.web.MockMultipartFile
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.MockMvcBuilders

class DocumentControllerTest {

    private lateinit var mockMvc: MockMvc

    @BeforeEach
    fun setUp() {
        val service = DocumentProcessingService(
            documentFileValidator = DocumentFileValidator(
                properties = DocumentUploadProperties(),
                tika = Tika()
            ),
            documentParser = TikaDocumentParser(),
        )

        mockMvc = MockMvcBuilders
            .standaloneSetup(DocumentController(service))
            .setControllerAdvice(DocumentExceptionHandler())
            .build()
    }

    @Test
    fun `should parse uploaded text document`() {
        val file = textFile(
            fileName = "knowledge.txt",
            content = "Company knowledge.",
        )

        mockMvc
            .perform(
                multipart("/api/v1/documents/parse")
                    .file(file),
            )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.fileName").value("knowledge.txt"))
            .andExpect(jsonPath("$.mediaType").value("text/plain"))
            .andExpect(jsonPath("$.contentHash").isNotEmpty)
            .andExpect(jsonPath("$.text").value("Company knowledge."))
    }

    @Test
    fun `should return bad request for empty document`() {
        val file = textFile(
            fileName = "empty.txt",
            content = "",
        )

        mockMvc
            .perform(
                multipart("/api/v1/documents/parse")
                    .file(file),
            )
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.code").value("empty_file"))
    }

    @Test
    fun `should return unsupported media type for binary document`() {
        val file = MockMultipartFile(
            "file",
            "binary.bin",
            "text/plain",
            byteArrayOf(0, 1, 2, 3),
        )

        mockMvc
            .perform(
                multipart("/api/v1/documents/parse")
                    .file(file),
            )
            .andExpect(status().isUnsupportedMediaType)
            .andExpect(jsonPath("$.code").value("unsupported_media_type"))
    }

    private fun textFile(
        fileName: String,
        content: String,
    ): MockMultipartFile =
        MockMultipartFile(
            "file",
            fileName,
            "text/plain",
            content.toByteArray(),
        )
}
