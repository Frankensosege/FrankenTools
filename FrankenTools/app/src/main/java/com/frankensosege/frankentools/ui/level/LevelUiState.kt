package com.frankensosege.frankentools.ui.level

import com.frankensosege.frankentools.data.model.LevelTolerance

data class LevelUiState(
    val roll: Float = 0f,
    val pitch: Float = 0f,
    val tolerance: LevelTolerance = LevelTolerance.Default,
    val isLevel: Boolean = false,
)