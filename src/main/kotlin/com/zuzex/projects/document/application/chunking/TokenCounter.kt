package com.zuzex.projects.document.application.chunking

fun interface TokenCounter {

    fun count(text: String): Int
}