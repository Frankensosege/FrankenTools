package com.frankensosege.frankentools.data.model

enum class ThemeMode {
    LIGHT,
    DARK;

    companion object {
        private const val LIGHT_START_HOUR = 6
        private const val DARK_START_HOUR = 18

        fun fromHour(hour: Int): ThemeMode =
            if (hour in LIGHT_START_HOUR until DARK_START_HOUR) LIGHT else DARK

        fun fromName(name: String?): ThemeMode? = entries.firstOrNull { it.name == name }
    }
}