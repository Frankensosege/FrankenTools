package com.frankensosege.frankentools.ui.setting

import com.frankensosege.frankentools.data.model.LevelTolerance
import com.frankensosege.frankentools.data.model.SelectedUnit
import com.frankensosege.frankentools.data.strings.AppStrings
import com.frankensosege.frankentools.data.strings.SupportedLanguage

data class SettingUiState(
    val strings: AppStrings,
    val isLoading: Boolean = true,
    val language: SupportedLanguage = SupportedLanguage.Default,
    val unit: SelectedUnit = SelectedUnit.METRIC,
    val trueNorthEnabled: Boolean = false,
    val levelTolerance: LevelTolerance = LevelTolerance.Default,
    val setupDone: Boolean = false,
)