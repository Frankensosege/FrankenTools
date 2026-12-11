package com.frankensosege.frankentools.ui.home

import com.frankensosege.frankentools.data.model.SelectedUnit
import com.frankensosege.frankentools.data.model.ThemeMode
import com.frankensosege.frankentools.data.strings.AppStrings
import com.frankensosege.frankentools.data.strings.SupportedLanguage
import com.frankensosege.frankentools.measurement.ArCoreSupport
import com.frankensosege.frankentools.sensor.SensorAvailability

enum class MainTab {
    MEASURE,
    COMPASS,
    LEVEL,
}

data class MainHomeUiState(
    val strings: AppStrings,
    val isLoading: Boolean = true,
    val selectedTab: MainTab = MainTab.MEASURE,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val language: SupportedLanguage = SupportedLanguage.Default,
    val unit: SelectedUnit = SelectedUnit.METRIC,
    val showCompassOverlay: Boolean = true,
    val showLevelOverlay: Boolean = true,
    val setupDone: Boolean = false,
    val cameraPermissionGranted: Boolean = false,
    val arCoreSupport: ArCoreSupport = ArCoreSupport.UNKNOWN,
    val sensorAvailability: SensorAvailability = SensorAvailability.Assumed,
    val trueNorthPermissionDenied: Boolean = false,
) {
    val isDarkTheme: Boolean get() = themeMode == ThemeMode.DARK
}