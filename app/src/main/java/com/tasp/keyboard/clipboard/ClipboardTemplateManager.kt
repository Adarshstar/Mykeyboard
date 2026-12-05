package com.tasp.keyboard.clipboard

import android.content.Context

/**
 * Clipboard Templates - save and reuse common text templates.
 *
 * Templates for emails, messages, code snippets, signatures, and more.
 * Insert with one tap from the clipboard history view.
 */
data class ClipboardTemplate(
    val id: String,
    val name: String,
    val content: String,
    val category: String,
    val createdAt: Long,
    val useCount: Int = 0
)

class ClipboardTemplateManager(private val context: Context) {

    private val templates = mutableListOf<ClipboardTemplate>()

    private val defaultTemplates = listOf(
        ClipboardTemplate("email_sig", "Email Signature", "Best regards,\n{name}\n{title}\n{phone}\n{email}", "Work", System.currentTimeMillis()),
        ClipboardTemplate("meeting_req", "Meeting Request", "Hi {name},\n\nAre you available for a meeting on {date} at {time}?\n\nBest,\n{myName}", "Work", System.currentTimeMillis()),
        ClipboardTemplate("thank_you", "Thank You Note", "Hi {name},\n\nThank you so much for {reason}. I really appreciate it!\n\nWarmly,\n{myName}", "Personal", System.currentTimeMillis()),
        ClipboardTemplate("address", "Home Address", "{street}\n{city}, {state} {zip}\n{country}", "Personal", System.currentTimeMillis()),
        ClipboardTemplate("ooo", "Out of Office Reply", "Hi,\n\nI'm out of the office until {date} with limited email access.\n\nFor urgent matters, please contact {contact} at {phone}.\n\nBest regards,\n{myName}", "Work", System.currentTimeMillis()),
        ClipboardTemplate("follow_up", "Follow Up", "Hi {name},\n\nJust following up on {topic}. Let me know if you have any questions.\n\nThanks,\n{myName}", "Work", System.currentTimeMillis()),
        ClipboardTemplate("code_header", "Code File Header", "/*\n * {filename}\n * {description}\n * Author: {author}\n * Date: {date}\n */", "Code", System.currentTimeMillis()),
        ClipboardTemplate("lorem", "Lorem Ipsum", "Lorem ipsum dolor sit amet, consectetur adipiscing elit. Sed do eiusmod tempor incididunt ut labore et dolore magna aliqua.", "Text", System.currentTimeMillis())
    )

    init {
        templates.addAll(defaultTemplates)
    }

    /**
     * Get all templates.
     */
    fun getAllTemplates(): List<ClipboardTemplate> = templates.toList()

    /**
     * Get templates by category.
     */
    fun getTemplatesByCategory(category: String): List<ClipboardTemplate> =
        templates.filter { it.category == category }

    /**
     * Get all categories.
     */
    fun getCategories(): List<String> = templates.map { it.category }.distinct()

    /**
     * Add a custom template.
     */
    fun addTemplate(template: ClipboardTemplate) {
        templates.add(template)
    }

    /**
     * Remove a template.
     */
    fun removeTemplate(id: String) {
        templates.removeAll { it.id == id }
    }

    /**
     * Get a template by ID and increment use count.
     */
    fun getTemplate(id: String): ClipboardTemplate? {
        val index = templates.indexOfFirst { it.id == id }
        if (index >= 0) {
            val template = templates[index]
            templates[index] = template.copy(useCount = template.useCount + 1)
            return template
        }
        return null
    }

    /**
     * Search templates by name or content.
     */
    fun searchTemplates(query: String): List<ClipboardTemplate> {
        if (query.isBlank()) return templates.toList()
        val q = query.lowercase()
        return templates.filter {
            it.name.lowercase().contains(q) || it.content.lowercase().contains(q) || it.category.lowercase().contains(q)
        }
    }

    companion object {
        @Volatile
        private var instance: ClipboardTemplateManager? = null

        fun getInstance(context: Context): ClipboardTemplateManager {
            return instance ?: synchronized(this) {
                instance ?: ClipboardTemplateManager(context).also { instance = it }
            }
        }
    }
}
