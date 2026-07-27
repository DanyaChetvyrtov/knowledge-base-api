package com.zuzex.projects.document.application.chunking

import com.zuzex.projects.document.domain.DocumentLanguage

fun interface SentenceSplitter {

    fun split(
        text: String,
        language: DocumentLanguage,
    ): List<String>
}