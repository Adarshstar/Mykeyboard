package com.tasp.keyboard.expansion

data class QuickPhrase(
    val id: String,
    val category: String,
    val label: String,
    val text: String,
    val favorite: Boolean = false,
    val useCount: Int = 0
)
