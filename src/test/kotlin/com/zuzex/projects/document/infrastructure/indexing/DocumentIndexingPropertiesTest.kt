package com.zuzex.projects.document.infrastructure.indexing

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DocumentIndexingPropertiesTest {

    @Test
    fun `should use safe default batch size`() {
        val properties = DocumentIndexingProperties()

        assertEquals(64, properties.batchSize)
    }

    @Test
    fun `should reject non-positive batch size`() {
        assertFailsWith<IllegalArgumentException> {
            DocumentIndexingProperties(batchSize = 0)
        }
    }
}
