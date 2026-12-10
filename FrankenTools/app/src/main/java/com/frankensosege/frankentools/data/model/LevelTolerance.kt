package com.frankensosege.frankentools.data.model

enum class LevelTolerance(val degrees: Float, val label: String) {
    HALF(0.5f, "±0.5°"),
    ONE(1.0f, "±1.0°"),
    TWO(2.0f, "±2.0°");

    companion object {
        val Default = ONE

        fun fromName(name: String?): LevelTolerance =
            entries.firstOrNull { it.name == name } ?: Default
    }
}