package com.zuzex.projects.document.application.chunking

import com.zuzex.projects.document.domain.DocumentLanguage

fun interface DocumentLanguageDetector {

    fun detect(text: String): DocumentLanguage
}