package com.zuzex.projects.document.infrastructure.nlp

import java.io.InputStream

internal object OpenNlpModelLoader {

    fun open(resourceName: String): InputStream =
        checkNotNull(javaClass.classLoader.getResourceAsStream(resourceName)) {
            "OpenNLP model was not found on the classpath: $resourceName"
        }
}