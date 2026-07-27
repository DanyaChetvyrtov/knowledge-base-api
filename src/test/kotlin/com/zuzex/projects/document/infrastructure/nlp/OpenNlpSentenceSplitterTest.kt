package com.zuzex.projects.document.infrastructure.nlp

import com.zuzex.projects.document.domain.DocumentLanguage
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test

class OpenNlpSentenceSplitterTest {

    private val splitter = OpenNlpSentenceSplitter()

    @AfterEach
    fun closeSplitters() {
        splitter.close()
    }

    @Test
    fun `should split Russian text into sentences`() {
        val text = "Первое предложение. Это второе предложение! А это третье?"

        val result = splitter.split(text, DocumentLanguage.RUSSIAN)

        assertEquals(
            listOf(
                "Первое предложение.",
                "Это второе предложение!",
                "А это третье?",
            ),
            result,
        )
    }

    @Test
    fun `should split English text into sentences`() {
        val text = "This is the first sentence. This is the second one! Is this the third?"

        val result = splitter.split(text, DocumentLanguage.ENGLISH)

        assertEquals(
            listOf(
                "This is the first sentence.",
                "This is the second one!",
                "Is this the third?",
            ),
            result,
        )
    }

    @Test
    fun `should trim detected sentences`() {
        val text = "  First sentence. Second sentence.  "

        val result = splitter.split(text, DocumentLanguage.ENGLISH)

        assertEquals(
            listOf(
                "First sentence.",
                "Second sentence.",
            ),
            result,
        )
    }

    @Test
    fun `should return empty list for blank text`() {
        val result = splitter.split(" \n\t ", DocumentLanguage.RUSSIAN)

        assertTrue(result.isEmpty())
    }
}