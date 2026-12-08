package com.frankensosege.frankentools.data.model

enum class SelectedUnit {
    METRIC,
    IMPERIAL;

    companion object {
        fun fromName(name: String?): SelectedUnit = entries.firstOrNull { it.name == name } ?: METRIC
    }
}