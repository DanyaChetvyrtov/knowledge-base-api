package com.zuzex.projects.document.infrastructure.nlp

import com.zuzex.projects.document.application.chunking.DocumentLanguageDetector
import com.zuzex.projects.document.domain.DocumentLanguage
import jakarta.annotation.PreDestroy
import opennlp.tools.langdetect.LanguageDetectorModel
import opennlp.tools.langdetect.ThreadSafeLanguageDetectorME
import org.springframework.stereotype.Component

@Component
class OpenNlpDocumentLanguageDetector : DocumentLanguageDetector, AutoCloseable {

    private val detector =
        OpenNlpModelLoader
            .open(NlpConstants.LANGUAGE_MODEL)
            .use { input ->
                ThreadSafeLanguageDetectorME(
                    LanguageDetectorModel(input),
                )
            }

    override fun detect(text: String): DocumentLanguage {
        require(text.isNotBlank()) {
            "Text for language detection must not be blank"
        }

        val prediction =
            detector
                .predictLanguages(text)
                .asSequence()
                .filter { it.lang in languageByCode }
                .maxByOrNull { it.confidence }
                ?: error("Could not detect Russian or English language")

        return languageByCode.getValue(prediction.lang)
    }

    @PreDestroy
    override fun close() {
        detector.close()
    }

    private companion object {
        val languageByCode =
            mapOf(
                "rus" to DocumentLanguage.RUSSIAN,
                "eng" to DocumentLanguage.ENGLISH,
            )
    }
}