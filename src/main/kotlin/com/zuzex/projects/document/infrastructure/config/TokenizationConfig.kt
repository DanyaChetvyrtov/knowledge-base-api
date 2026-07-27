package com.zuzex.projects.document.infrastructure.config

import com.zuzex.projects.document.application.chunking.TokenCounter
import org.springframework.ai.tokenizer.JTokkitTokenCountEstimator
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration(proxyBeanMethods = false)
class TokenizationConfig {

    @Bean
    fun tokenCounter(): TokenCounter {
        val estimator = JTokkitTokenCountEstimator()

        return TokenCounter { text ->
            estimator.estimate(text)
        }
    }
}