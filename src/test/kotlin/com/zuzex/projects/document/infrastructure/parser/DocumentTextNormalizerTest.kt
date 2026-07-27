package com.zuzex.projects.document.infrastructure.parser

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DocumentTextNormalizerTest {

    @Test
    fun `should preserve paragraphs and remove excessive blank lines`() {
        val text = "First paragraph.  \r\n\r\n\r\nSecond\u00A0paragraph.\r\n"

        val result = DocumentTextNormalizer.normalize(text)

        assertEquals(
            "First paragraph.\n\nSecond paragraph.",
            result,
        )
    }
}
