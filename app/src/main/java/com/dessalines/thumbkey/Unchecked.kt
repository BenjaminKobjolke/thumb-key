package com.dessalines.thumbkey

// Java platform APIs can return null even when their Kotlin signature is non-null.
@Suppress("UNCHECKED_CAST")
internal fun <T> unchecked(value: T?): T = value as T
