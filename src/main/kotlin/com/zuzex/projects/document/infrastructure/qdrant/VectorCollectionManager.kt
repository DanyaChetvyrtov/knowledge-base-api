package com.zuzex.projects.document.infrastructure.qdrant

fun interface VectorCollectionManager {

    fun ensureExists(vectorSize: Int)

    fun exists(): Boolean = true
}
