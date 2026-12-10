package com.frankensosege.frankentools.ui.setting

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.frankensosege.frankentools.FrankenToolsApp
import com.frankensosege.frankentools.data.model.LevelTolerance
import com.frankensosege.frankentools.data.model.SelectedUnit
import com.frankensosege.frankentools.data.preferences.SettingsPreferences
import com.frankensosege.frankentools.data.strings.StringsRepository
import com.frankensosege.frankentools.data.strings.SupportedLanguage
import com.frankensosege.frankentools.ui.home.MainHomeViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingViewModel(
    private val settingsPreferences: SettingsPreferences,
    stringsRepository: StringsRepository,
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<SettingUiState> = settingsPreferences.settings
        .flatMapLatest { settings ->
            stringsRepository.observeStrings(settings.language, MainHomeViewModel.defaultStrings)
                .map { strings ->
                    SettingUiState(
                        strings = strings,
                        isLoading = false,
                        language = settings.language,
                        unit = settings.unit,
                        trueNorthEnabled = settings.trueNorthEnabled,
                        levelTolerance = settings.levelTolerance,
                        setupDone = settings.setupDone,
                    )
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = SettingUiState(strings = MainHomeViewModel.defaultStrings),
        )

    fun onLanguageChange(language: SupportedLanguage) {
        viewModelScope.launch { settingsPreferences.setLanguage(language) }
    }

    fun onUnitChange(unit: SelectedUnit) {
        viewModelScope.launch { settingsPreferences.setUnit(unit) }
    }

    fun onTrueNorthChange(enabled: Boolean) {
        viewModelScope.launch { settingsPreferences.setTrueNorthEnabled(enabled) }
    }

    fun onLevelToleranceChange(tolerance: LevelTolerance) {
        viewModelScope.launch { settingsPreferences.setLevelTolerance(tolerance) }
    }

    fun onSaveAndStartClick(onSaved: () -> Unit) {
        viewModelScope.launch {
            settingsPreferences.setSetupDone(true)
            onSaved()
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as FrankenToolsApp
                SettingViewModel(
                    settingsPreferences = app.settingsPreferences,
                    stringsRepository = app.stringsRepository,
                )
            }
        }
    }
}