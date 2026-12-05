package com.tasp.keyboard.util

import java.io.File

fun readTextOrNull(file: File): String? =
    if (file.exists()) runCatching { file.readText() }.getOrNull() else null

fun writeTextSafely(file: File, content: String) {
    runCatching { file.writeText(content) }
}
