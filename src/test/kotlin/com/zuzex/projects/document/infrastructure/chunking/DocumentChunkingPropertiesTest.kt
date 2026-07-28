package com.zuzex.projects.document.infrastructure.chunking

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DocumentChunkingPropertiesTest {

    @Test
    fun `should use safe defaults`() {
        val properties = DocumentChunkingProperties()

        assertEquals(2000, properties.maxSegmentSizeInCharacters)
        assertEquals(200, properties.maxOverlapSizeInCharacters)
    }

    @Test
    fun `should reject overlap equal to segment size`() {
        assertFailsWith<IllegalArgumentException> {
            DocumentChunkingProperties(
                maxSegmentSizeInCharacters = 100,
                maxOverlapSizeInCharacters = 100,
            )
        }
    }
}
