package com.frankensosege.frankentools.ui.level

import android.view.Surface
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.frankensosege.frankentools.FrankenToolsApp
import com.frankensosege.frankentools.data.preferences.SettingsPreferences
import com.frankensosege.frankentools.sensor.LevelEngine
import com.frankensosege.frankentools.sensor.SensorRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class LevelViewModel(
    settingsPreferences: SettingsPreferences,
    sensorRepository: SensorRepository,
) : ViewModel() {

    private val displayRotation = MutableStateFlow(Surface.ROTATION_0)

    val uiState: StateFlow<LevelUiState> = combine(
        sensorRepository.tiltUpdates { displayRotation.value },
        settingsPreferences.settings.map { it.levelTolerance }.distinctUntilChanged(),
    ) { tilt, tolerance ->
        LevelUiState(
            roll = tilt.roll,
            pitch = tilt.pitch,
            tolerance = tolerance,
            isLevel = LevelEngine.isLevel(tilt, tolerance),
        )
    }.stateIn(
        scope = viewModelScope,
        // 구독 종료 즉시 센서 리스너 해제 (Phase 2 결정 4)
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = STOP_TIMEOUT_MILLIS),
        initialValue = LevelUiState(),
    )

    fun onDisplayRotationChange(rotation: Int) {
        displayRotation.value = rotation
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 0L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as FrankenToolsApp
                LevelViewModel(
                    settingsPreferences = app.settingsPreferences,
                    sensorRepository = SensorRepository(app),
                )
            }
        }
    }
}