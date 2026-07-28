package com.zuzex.projects.document.infrastructure.configuration

import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class EmbeddingModelPropertiesTest {

    @Test
    fun `should use Ollama bge m3 defaults`() {
        val properties = EmbeddingModelProperties()

        assertEquals("http://localhost:11434", properties.baseUrl)
        assertEquals("bge-m3", properties.modelName)
        assertEquals(Duration.ofSeconds(60), properties.timeout)
    }

    @Test
    fun `should reject non-positive timeout`() {
        assertFailsWith<IllegalArgumentException> {
            EmbeddingModelProperties(timeout = Duration.ZERO)
        }
    }
}
