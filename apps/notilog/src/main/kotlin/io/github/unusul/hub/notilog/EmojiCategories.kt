package io.github.unusul.hub.notilog

import android.content.Context

/**
 * Emoji → external category sent to Financial (e.g. 🛒 → "spesa").
 * A new emoji is registered with an empty category, to be filled in settings.
 */
class EmojiCategories(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    init {
        if (!prefs.getBoolean(KEY_SEEDED, false)) seedDefaults()
    }

    /** The category for [emoji], or null when unknown or still empty. */
    fun categoryOf(emoji: String?): String? =
        emoji?.let { prefs.getString(PREFIX + it, null) }?.trim()?.ifEmpty { null }

    /** Adds [emoji] with an empty category if it has never been seen. */
    fun register(emoji: String?) {
        if (emoji != null && !prefs.contains(PREFIX + emoji)) set(emoji, "")
    }

    fun set(emoji: String, category: String) = prefs.edit().putString(PREFIX + emoji, category.trim()).apply()

    /** Every known emoji with its category ("" when empty), sorted by emoji. */
    fun all(): List<Pair<String, String>> = prefs.all
        .filterKeys { it.startsWith(PREFIX) }
        .map { (key, value) -> key.removePrefix(PREFIX) to (value as? String).orEmpty() }
        .sortedBy { it.first }

    private fun seedDefaults() {
        DEFAULTS.forEach { (emoji, category) -> set(emoji, category) }
        prefs.edit().putBoolean(KEY_SEEDED, true).apply()
    }

    private companion object {
        const val PREFS = "emoji_categories"
        const val PREFIX = "e:"
        const val KEY_SEEDED = "seeded"
        val DEFAULTS = listOf("🛒" to "spesa", "🛍" to "acquisti")
    }
}
