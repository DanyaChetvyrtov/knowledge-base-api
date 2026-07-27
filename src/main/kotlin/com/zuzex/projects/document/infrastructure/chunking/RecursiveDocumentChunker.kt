package com.zuzex.projects.document.infrastructure.chunking

import com.zuzex.projects.document.application.chunking.DocumentChunker
import com.zuzex.projects.document.application.chunking.DocumentLanguageDetector
import com.zuzex.projects.document.application.chunking.SentenceSplitter
import com.zuzex.projects.document.application.chunking.TokenCounter
import com.zuzex.projects.document.domain.DocumentChunk
import com.zuzex.projects.document.domain.DocumentLanguage
import com.zuzex.projects.document.domain.ParsedDocument
import com.zuzex.projects.document.infrastructure.config.properties.DocumentChunkingProperties
import org.springframework.stereotype.Component

@Component
class RecursiveDocumentChunker(
    private val properties: DocumentChunkingProperties,
    private val tokenCounter: TokenCounter,
    private val sentenceSplitter: SentenceSplitter,
    private val languageDetector: DocumentLanguageDetector,
) : DocumentChunker {

    override fun chunk(document: ParsedDocument): List<DocumentChunk> {
        val text = document.text.trim()
        if (text.isEmpty()) {
            return emptyList()
        }

        val chunkTexts =
            if (fitsIntoChunk(text)) {
                listOf(text)
            } else {
                splitRecursively(
                    text = text,
                    level = SplitLevel.PARAGRAPH,
                    dominantLanguage = languageDetector.detect(text),
                    isWholeDocument = true,
                )
            }

        return chunkTexts.mapIndexed { index, chunkText ->
            val tokenCount = tokenCounter.count(chunkText)

            check(tokenCount in 1..properties.maxTokens) {
                "Chunk token count must be between 1 and ${properties.maxTokens}, " +
                        "but was $tokenCount"
            }

            DocumentChunk(
                documentId = document.documentId,
                index = index,
                text = chunkText,
                tokenCount = tokenCount,
            )
        }
    }

    private fun splitRecursively(
        text: String,
        level: SplitLevel,
        dominantLanguage: DocumentLanguage,
        isWholeDocument: Boolean,
    ): List<String> {
        val trimmedText = text.trim()
        if (trimmedText.isEmpty()) {
            return emptyList()
        }
        if (fitsIntoChunk(trimmedText)) {
            return listOf(trimmedText)
        }

        if (level == SplitLevel.CHARACTER) {
            return splitByCharacters(trimmedText)
        }

        val parts = splitAtLevel(
            text = trimmedText,
            level = level,
            dominantLanguage = dominantLanguage,
            isWholeDocument = isWholeDocument,
        )

        if (parts.size <= 1) {
            return splitRecursively(
                text = trimmedText,
                level = level.next(),
                dominantLanguage = dominantLanguage,
                isWholeDocument = isWholeDocument,
            )
        }

        return mergeOrSplitParts(
            parts = parts,
            separator = level.joinSeparator,
            nextLevel = level.next(),
            dominantLanguage = dominantLanguage,
        )
    }

    private fun splitAtLevel(
        text: String,
        level: SplitLevel,
        dominantLanguage: DocumentLanguage,
        isWholeDocument: Boolean,
    ): List<String> =
        when (level) {
            SplitLevel.PARAGRAPH -> text.split(ChunkerConstants.PARAGRAPH_SEPARATOR)
            SplitLevel.LINE -> text.split(ChunkerConstants.LINE_SEPARATOR)
            SplitLevel.SENTENCE ->
                sentenceSplitter.split(
                    text = text,
                    language = resolveLanguage(text, dominantLanguage, isWholeDocument),
                )
            SplitLevel.WORD -> text.split(ChunkerConstants.WORD_SEPARATOR)
            SplitLevel.CHARACTER -> error("Character splitting is handled separately")
        }.map(String::trim)
            .filter(String::isNotEmpty)

    private fun mergeOrSplitParts(
        parts: List<String>,
        separator: String,
        nextLevel: SplitLevel,
        dominantLanguage: DocumentLanguage,
    ): List<String> {
        val chunks = mutableListOf<String>()
        var currentChunk: String? = null

        fun flushCurrentChunk() {
            currentChunk?.let(chunks::add)
            currentChunk = null
        }

        parts.forEach { part ->
            if (!fitsIntoChunk(part)) {
                flushCurrentChunk()
                chunks +=
                    splitRecursively(
                        text = part,
                        level = nextLevel,
                        dominantLanguage = dominantLanguage,
                        isWholeDocument = false,
                    )
                return@forEach
            }

            val candidate =
                currentChunk
                    ?.let { "$it$separator$part" }
                    ?: part

            if (fitsIntoChunk(candidate)) {
                currentChunk = candidate
            } else {
                flushCurrentChunk()
                currentChunk = part
            }
        }

        flushCurrentChunk()
        return chunks
    }

    private fun resolveLanguage(
        text: String,
        dominantLanguage: DocumentLanguage,
        isWholeDocument: Boolean,
    ): DocumentLanguage {
        if (isWholeDocument || text.length < ChunkerConstants.MIN_FRAGMENT_LANGUAGE_DETECTION_LENGTH) {
            return dominantLanguage
        }

        return languageDetector.detect(text)
    }

    private fun splitByCharacters(text: String): List<String> {
        val chunks = mutableListOf<String>()
        val currentChunk = StringBuilder()
        val codePoints = text.codePoints().toArray()

        codePoints.forEach { codePoint ->
            val candidate =
                buildString {
                    append(currentChunk)
                    appendCodePoint(codePoint)
                }

            if (fitsIntoChunk(candidate)) {
                currentChunk.appendCodePoint(codePoint)
            } else {
                check(currentChunk.isNotEmpty()) {
                    "A single character exceeds the maximum chunk size of " +
                            "${properties.maxTokens} tokens"
                }

                chunks += currentChunk.toString()
                currentChunk.clear()

                val singleCharacter = String(Character.toChars(codePoint))
                check(fitsIntoChunk(singleCharacter)) {
                    "A single character exceeds the maximum chunk size of " +
                            "${properties.maxTokens} tokens"
                }
                currentChunk.appendCodePoint(codePoint)
            }
        }

        if (currentChunk.isNotEmpty()) {
            chunks += currentChunk.toString()
        }

        return chunks
    }

    private fun fitsIntoChunk(text: String): Boolean =
        tokenCounter.count(text) <= properties.maxTokens

    private enum class SplitLevel(
        val joinSeparator: String,
    ) {
        PARAGRAPH("\n\n"),
        LINE("\n"),
        SENTENCE(" "),
        WORD(" "),
        CHARACTER(""),
        ;

        fun next(): SplitLevel =
            entries.getOrElse(ordinal + 1) {
                error("No split level exists after $this")
            }
    }
}