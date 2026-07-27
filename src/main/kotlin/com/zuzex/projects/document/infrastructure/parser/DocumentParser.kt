package com.zuzex.projects.document.infrastructure.parser

import com.zuzex.projects.document.domain.ParsedDocument
import com.zuzex.projects.document.domain.ValidatedDocument

interface DocumentParser {

    fun parse(document: ValidatedDocument): ParsedDocument
}
