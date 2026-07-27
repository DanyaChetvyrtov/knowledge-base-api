package com.zuzex.projects.document.infrastructure.chunking

object ChunkerConstants {

    val PARAGRAPH_SEPARATOR = Regex("""\n[ \t]*\n+""")
    val LINE_SEPARATOR = Regex("""\n+""")
    val WORD_SEPARATOR = Regex("""\s+""")

    const val MIN_FRAGMENT_LANGUAGE_DETECTION_LENGTH = 100
}