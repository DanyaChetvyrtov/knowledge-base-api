package com.zuzex.projects.document.infrastructure.nlp

import com.zuzex.projects.document.application.chunking.SentenceSplitter
import com.zuzex.projects.document.domain.DocumentLanguage
import com.zuzex.projects.document.infrastructure.nlp.NlpConstants
import jakarta.annotation.PreDestroy
import opennlp.tools.sentdetect.SentenceModel
import opennlp.tools.sentdetect.ThreadSafeSentenceDetectorME
import org.springframework.stereotype.Component

@Component
class OpenNlpSentenceSplitter : SentenceSplitter, AutoCloseable {

    private val detectors =
        mapOf(
            DocumentLanguage.RUSSIAN to createDetector(NlpConstants.RUSSIAN_MODEL),
            DocumentLanguage.ENGLISH to createDetector(NlpConstants.ENGLISH_MODEL),
        )

    override fun split(
        text: String,
        language: DocumentLanguage,
    ): List<String> {
        if (text.isBlank()) {
            return emptyList()
        }

        return detectors
            .getValue(language)
            .sentDetect(text)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    @PreDestroy
    override fun close() {
        detectors.values.forEach { it.close() }
    }

    private fun createDetector(
        modelResource: String,
    ): ThreadSafeSentenceDetectorME =
        OpenNlpModelLoader
            .open(modelResource)
            .use { input ->
                ThreadSafeSentenceDetectorME(
                    SentenceModel(input),
                )
            }
}