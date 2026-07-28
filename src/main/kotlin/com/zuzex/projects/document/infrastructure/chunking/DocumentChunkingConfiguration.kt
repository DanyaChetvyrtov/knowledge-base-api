package com.zuzex.projects.document.infrastructure.chunking

import dev.langchain4j.data.document.DocumentSplitter
import dev.langchain4j.data.document.splitter.DocumentSplitters
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
@EnableConfigurationProperties(DocumentChunkingProperties::class)
class DocumentChunkingConfiguration {

    @Bean
    fun documentSplitter(properties: DocumentChunkingProperties): DocumentSplitter =
        DocumentSplitters.recursive(
            properties.maxSegmentSizeInCharacters,
            properties.maxOverlapSizeInCharacters,
        )
}
