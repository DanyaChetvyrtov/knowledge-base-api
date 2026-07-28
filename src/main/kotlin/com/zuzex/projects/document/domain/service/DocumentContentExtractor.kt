package com.zuzex.projects.document.domain.service

import com.zuzex.projects.document.domain.model.ExtractedDocument
import java.io.InputStream

fun interface DocumentContentExtractor {

    fun extract(
        content: InputStream,
        fileName: String,
    ): ExtractedDocument
}
