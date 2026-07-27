package com.zuzex.projects.document.infrastructure.parser

internal object DocumentTextNormalizer {

    private val excessiveBlankLines = Regex("""\n[ \t]*\n(?:[ \t]*\n)+""")

    fun normalize(text: String): String =
        text
            .replace('\u00A0', ' ')
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .lineSequence()
            .joinToString("\n") { it.trimEnd() }
            .replace(excessiveBlankLines, "\n\n")
            .trim()
}
