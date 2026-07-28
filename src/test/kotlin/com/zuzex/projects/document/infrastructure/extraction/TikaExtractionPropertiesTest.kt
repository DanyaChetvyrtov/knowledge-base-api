package com.zuzex.projects.document.infrastructure.extraction

import kotlin.test.Test
import kotlin.test.assertFailsWith

class TikaExtractionPropertiesTest {

    @Test
    fun `should reject non-positive maximum content length`() {
        assertFailsWith<IllegalArgumentException> {
            TikaExtractionProperties(
                maxContentLengthInCharacters = 0,
            )
        }
    }
}
