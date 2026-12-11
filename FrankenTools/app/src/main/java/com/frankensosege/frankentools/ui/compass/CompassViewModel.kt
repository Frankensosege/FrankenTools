package com.frankensosege.frankentools.ui.compass

import android.view.Surface
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.frankensosege.frankentools.FrankenToolsApp
import com.frankensosege.frankentools.data.preferences.SettingsPreferences
import com.frankensosege.frankentools.sensor.CompassEngine
import com.frankensosege.frankentools.sensor.DeclinationResult
import com.frankensosege.frankentools.sensor.MagneticDeclinationProvider
import com.frankensosege.frankentools.sensor.SensorRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest

class CompassViewModel(
    private val settingsPreferences: SettingsPreferences,
    sensorRepository: SensorRepository,
    private val declinationProvider: MagneticDeclinationProvider,
) : ViewModel() {

    private val displayRotation = MutableStateFlow(Surface.ROTATION_0)
    private val permissionDeniedNotice = MutableStateFlow(false)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val trueNorth: Flow<TrueNorth> = settingsPreferences.settings
        .map { it.trueNorthEnabled }
        .distinctUntilChanged()
        .transformLatest { enabled ->
            emit(TrueNorth(TrueNorthStatus.OFF))
            if (!enabled) return@transformLatest
            permissionDeniedNotice.value = false
            when (val result = declinationProvider.resolve()) {
                is DeclinationResult.Success ->
                    emit(TrueNorth(TrueNorthStatus.ACTIVE, result.degrees))
                DeclinationResult.PermissionDenied -> {
                    // 권한 거부(또는 외부 회수) 시 설정값을 "사용 안 함"으로 복귀 (Phase 2 결정 2)
                    permissionDeniedNotice.value = true
                    settingsPreferences.setTrueNorthEnabled(false)
                }
                DeclinationResult.LocationUnavailable ->
                    emit(TrueNorth(TrueNorthStatus.LOCATION_UNAVAILABLE))
            }
        }

    val uiState: StateFlow<CompassUiState> = combine(
        sensorRepository.headingUpdates { displayRotation.value },
        trueNorth,
        permissionDeniedNotice,
    ) { sample, northState, denied ->
        val useTrueNorth = northState.status == TrueNorthStatus.ACTIVE
        val azimuth = CompassEngine.truncateToTenth(
            CompassEngine.toDisplayAzimuth(sample.magneticAzimuth, northState.declination, useTrueNorth),
        )
        CompassUiState(
            azimuth = azimuth,
            direction = CompassEngine.directionOf(azimuth),
            trueNorthStatus = northState.status,
            permissionDeniedNotice = denied,
            accuracy = sample.accuracy,
            interference = CompassEngine.isInterference(sample.fieldStrengthMicroTesla),
        )
    }.stateIn(
        scope = viewModelScope,
        // 구독 종료 즉시 센서 리스너 해제 (Phase 2 결정 4)
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = STOP_TIMEOUT_MILLIS),
        initialValue = CompassUiState(),
    )

    fun onDisplayRotationChange(rotation: Int) {
        displayRotation.value = rotation
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 0L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as FrankenToolsApp
                CompassViewModel(
                    settingsPreferences = app.settingsPreferences,
                    sensorRepository = SensorRepository(app),
                    declinationProvider = MagneticDeclinationProvider(app),
                )
            }
        }
    }
}

private data class TrueNorth(
    val status: TrueNorthStatus,
    val declination: Float = 0f,
)