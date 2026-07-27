package com.zuzex.projects.document.domain

class ValidatedDocument(
    val fileName: String,
    val bytes: ByteArray,
    val mediaType: String,
    val contentHash: String,
)
