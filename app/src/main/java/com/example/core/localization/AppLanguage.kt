package com.example.core.localization

enum class AppLanguage(
    val tag: String,
    val nativeName: String,
    val isRtl: Boolean
) {
    ENGLISH("en", "English", false),
    ARABIC("ar", "العربية", true),
    KURDISH_BADINI("kmr-Arab", "کوردی (بادینی)", true),
    KURDISH_SORANI("ckb", "کوردی (سۆرانی)", true),
    TURKISH("tr", "Türkçe", false),
    PERSIAN("fa", "فارسی", true),
    URDU("ur", "اردو", true),
    INDONESIAN("id", "Bahasa Indonesia", false),
    FRENCH("fr", "Français", false);

    companion object {
        fun fromTag(tag: String): AppLanguage {
            val normalized = tag.lowercase()
            return entries.firstOrNull { normalized == it.tag.lowercase() }
                ?: entries.firstOrNull { normalized.startsWith(it.tag.substringBefore("-").lowercase()) }
                ?: if (normalized.startsWith("in")) INDONESIAN else ENGLISH
        }
    }
}
