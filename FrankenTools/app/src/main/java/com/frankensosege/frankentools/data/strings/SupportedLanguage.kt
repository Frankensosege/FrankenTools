package com.frankensosege.frankentools.data.strings

enum class SupportedLanguage(val code: String) {
    ENGLISH("en"),
    KOREAN("ko"),
    JAPANESE("ja"),
    CHINESE("zh");

    companion object {
        val Default = KOREAN

        fun fromCode(code: String?): SupportedLanguage =
            entries.firstOrNull { it.code == code } ?: Default
    }
}