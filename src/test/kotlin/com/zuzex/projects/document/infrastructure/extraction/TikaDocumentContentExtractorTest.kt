package com.zuzex.projects.document.infrastructure.extraction

import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.PDPageContentStream
import org.apache.pdfbox.pdmodel.font.PDType1Font
import org.apache.pdfbox.pdmodel.font.Standard14Fonts
import org.apache.poi.xwpf.usermodel.XWPFDocument
import java.io.ByteArrayOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TikaDocumentContentExtractorTest {

    private val extractor = TikaDocumentContentExtractor(
        TikaExtractionProperties(),
    )

    @Test
    fun `should extract UTF-8 text from TXT`() {
        val document = extractor.extract(
            content = "Русский и English text".byteInputStream(),
            fileName = "notes.txt",
        )

        assertEquals("Русский и English text", document.content)
        assertTrue(document.contentType.startsWith("text/plain"))
    }

    @Test
    fun `should extract visible text from HTML without markup`() {
        val html = """
            <!doctype html>
            <html>
                <head>
                    <title>Knowledge base</title>
                    <style>.hidden { display: none; }</style>
                </head>
                <body>
                    <h1>База знаний</h1>
                    <p>English paragraph</p>
                    <script>ignored()</script>
                </body>
            </html>
        """.trimIndent()

        val document = extractor.extract(
            content = html.byteInputStream(),
            fileName = "knowledge-base.html",
        )

        assertTrue("База знаний" in document.content)
        assertTrue("English paragraph" in document.content)
        assertFalse("<h1>" in document.content)
        assertFalse("ignored()" in document.content)
        assertTrue(document.contentType.startsWith("text/html"))
    }

    @Test
    fun `should extract text from PDF`() {
        val document = extractor.extract(
            content = createPdf("Knowledge base PDF"),
            fileName = "knowledge-base.pdf",
        )

        assertTrue("Knowledge base PDF" in document.content)
        assertEquals("application/pdf", document.contentType)
    }

    @Test
    fun `should extract text from DOCX`() {
        val document = extractor.extract(
            content = createDocx("Knowledge base DOCX"),
            fileName = "knowledge-base.docx",
        )

        assertTrue("Knowledge base DOCX" in document.content)
        assertEquals(
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            document.contentType,
        )
    }

    @Test
    fun `should reject content exceeding configured extraction limit`() {
        val limitedExtractor = TikaDocumentContentExtractor(
            TikaExtractionProperties(
                maxContentLengthInCharacters = 10,
            ),
        )

        assertFailsWith<DocumentExtractionException> {
            limitedExtractor.extract(
                content = "Content longer than ten characters".byteInputStream(),
                fileName = "large.txt",
            )
        }
    }

    private fun createPdf(text: String) =
        ByteArrayOutputStream().use { output ->
            PDDocument().use { document ->
                val page = PDPage()
                document.addPage(page)

                PDPageContentStream(document, page).use { content ->
                    content.beginText()
                    content.setFont(
                        PDType1Font(Standard14Fonts.FontName.HELVETICA),
                        12f,
                    )
                    content.newLineAtOffset(72f, 720f)
                    content.showText(text)
                    content.endText()
                }

                document.save(output)
            }

            output.toByteArray().inputStream()
        }

    private fun createDocx(text: String) =
        ByteArrayOutputStream().use { output ->
            XWPFDocument().use { document ->
                document.createParagraph()
                    .createRun()
                    .setText(text)
                document.write(output)
            }

            output.toByteArray().inputStream()
        }
}
