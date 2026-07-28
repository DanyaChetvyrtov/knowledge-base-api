package com.zuzex.projects.document.infrastructure.extraction

import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Configuration

@Configuration
@EnableConfigurationProperties(TikaExtractionProperties::class)
class TikaExtractionConfiguration
