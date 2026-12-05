package com.tasp.keyboard.theme

import android.content.Context

/**
 * Key Customizer - customize individual key appearance and behavior.
 *
 * Lets users customize key colors, shapes, sizes, labels, and popup
 * behavior for different key types (letters, numbers, symbols, function).
 */
data class KeyStyle(
    val keyType: KeyType,
    val backgroundColor: Int,
    val textColor: Int,
    val accentColor: Int,
    val cornerRadius: Float,
    val borderWidth: Float,
    val borderColor: Int,
    val textSize: Float,
    val isBold: Boolean,
    val popupEnabled: Boolean
)

enum class KeyType {
    LETTER, NUMBER, SYMBOL, FUNCTION, SPACE, SHIFT, BACKSPACE, ENTER, MODE_SWITCH
}

class KeyCustomizerManager(private val context: Context) {

    private var keyStyles = mutableMapOf<KeyType, KeyStyle>()

    init {
        registerDefaultKeyStyles()
    }

    private fun registerDefaultKeyStyles() {
        keyStyles[KeyType.LETTER] = KeyStyle(
            keyType = KeyType.LETTER,
            backgroundColor = 0xFF6D5DFC.toInt(),
            textColor = 0xFFFFFFFF.toInt(),
            accentColor = 0xFFFFD54F.toInt(),
            cornerRadius = 8f,
            borderWidth = 1f,
            borderColor = 0xFF5A48E8.toInt(),
            textSize = 18f,
            isBold = false,
            popupEnabled = true
        )
        keyStyles[KeyType.NUMBER] = KeyStyle(
            keyType = KeyType.NUMBER,
            backgroundColor = 0xFF5A48E8.toInt(),
            textColor = 0xFFFFFFFF.toInt(),
            accentColor = 0xFFFFEB3B.toInt(),
            cornerRadius = 8f,
            borderWidth = 1f,
            borderColor = 0xFF4A3ED8.toInt(),
            textSize = 18f,
            isBold = false,
            popupEnabled = true
        )
        keyStyles[KeyType.SYMBOL] = KeyStyle(
            keyType = KeyType.SYMBOL,
            backgroundColor = 0xFF4A3ED8.toInt(),
            textColor = 0xFFFFFFFF.toInt(),
            accentColor = 0xFF00FF88.toInt(),
            cornerRadius = 8f,
            borderWidth = 1f,
            borderColor = 0xFF3A2EB8.toInt(),
            textSize = 18f,
            isBold = false,
            popupEnabled = true
        )
        keyStyles[KeyType.FUNCTION] = KeyStyle(
            keyType = KeyType.FUNCTION,
            backgroundColor = 0xFF3A2EB8.toInt(),
            textColor = 0xFFFFFFFF.toInt(),
            accentColor = 0xFF64FFDA.toInt(),
            cornerRadius = 8f,
            borderWidth = 1f,
            borderColor = 0xFF2A1EA8.toInt(),
            textSize = 16f,
            isBold = true,
            popupEnabled = false
        )
        keyStyles[KeyType.SPACE] = KeyStyle(
            keyType = KeyType.SPACE,
            backgroundColor = 0xFF6D5DFC.toInt(),
            textColor = 0xFFFFFFFF.toInt(),
            accentColor = 0xFFFFD54F.toInt(),
            cornerRadius = 12f,
            borderWidth = 1f,
            borderColor = 0xFF5A48E8.toInt(),
            textSize = 16f,
            isBold = false,
            popupEnabled = false
        )
        keyStyles[KeyType.SHIFT] = KeyStyle(
            keyType = KeyType.SHIFT,
            backgroundColor = 0xFF5A48E8.toInt(),
            textColor = 0xFFFFFFFF.toInt(),
            accentColor = 0xFF00FF88.toInt(),
            cornerRadius = 8f,
            borderWidth = 1f,
            borderColor = 0xFF4A3ED8.toInt(),
            textSize = 18f,
            isBold = true,
            popupEnabled = false
        )
        keyStyles[KeyType.BACKSPACE] = KeyStyle(
            keyType = KeyType.BACKSPACE,
            backgroundColor = 0xFF5A48E8.toInt(),
            textColor = 0xFFFFFFFF.toInt(),
            accentColor = 0xFFFF5252.toInt(),
            cornerRadius = 8f,
            borderWidth = 1f,
            borderColor = 0xFF4A3ED8.toInt(),
            textSize = 18f,
            isBold = true,
            popupEnabled = false
        )
        keyStyles[KeyType.ENTER] = KeyStyle(
            keyType = KeyType.ENTER,
            backgroundColor = 0xFF5A48E8.toInt(),
            textColor = 0xFFFFFFFF.toInt(),
            accentColor = 0xFF00FF88.toInt(),
            cornerRadius = 8f,
            borderWidth = 1f,
            borderColor = 0xFF4A3ED8.toInt(),
            textSize = 16f,
            isBold = true,
            popupEnabled = false
        )
        keyStyles[KeyType.MODE_SWITCH] = KeyStyle(
            keyType = KeyType.MODE_SWITCH,
            backgroundColor = 0xFF3A2EB8.toInt(),
            textColor = 0xFFFFFFFF.toInt(),
            accentColor = 0xFF64FFDA.toInt(),
            cornerRadius = 8f,
            borderWidth = 1f,
            borderColor = 0xFF2A1EA8.toInt(),
            textSize = 16f,
            isBold = true,
            popupEnabled = true
        )
    }

    /**
     * Get all key styles.
     */
    fun getAllKeyStyles(): Map<KeyType, KeyStyle> = keyStyles.toMap()

    /**
     * Get key style by type.
     */
    fun getKeyStyle(type: KeyType): KeyStyle? = keyStyles[type]

    /**
     * Update a key style.
     */
    fun updateKeyStyle(type: KeyType, style: KeyStyle) {
        keyStyles[type] = style
    }

    /**
     * Reset a specific key style to default.
     */
    fun resetKeyStyle(type: KeyType) {
        // Re-register just this type
        val defaultStyles = mutableMapOf<KeyType, KeyStyle>()
        // Temporarily register defaults
        val tempManager = KeyCustomizerManager(context)
        tempManager.getKeyStyle(type)?.let { keyStyles[type] = it }
    }

    /**
     * Reset all key styles to defaults.
     */
    fun resetAllToDefaults() {
        keyStyles.clear()
        registerDefaultKeyStyles()
    }

    /**
     * Get key styles as JSON-serializable map for sharing/export.
     */
    fun exportStyles(): Map<String, Map<String, Any>> {
        return keyStyles.map { (type, style) ->
            type.name to mapOf(
                "backgroundColor" to style.backgroundColor,
                "textColor" to style.textColor,
                "accentColor" to style.accentColor,
                "cornerRadius" to style.cornerRadius,
                "borderWidth" to style.borderWidth,
                "borderColor" to style.borderColor,
                "textSize" to style.textSize,
                "isBold" to style.isBold,
                "popupEnabled" to style.popupEnabled
            )
        }.toMap()
    }

    companion object {
        @Volatile
        private var instance: KeyCustomizerManager? = null

        fun getInstance(context: Context): KeyCustomizerManager {
            return instance ?: synchronized(this) {
                instance ?: KeyCustomizerManager(context).also { instance = it }
            }
        }
    }
}
