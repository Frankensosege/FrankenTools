package com.frankensosege.frankentools.ui.measurement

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
import com.frankensosege.frankentools.sensor.HeadingSample
import com.frankensosege.frankentools.sensor.MagneticDeclinationProvider
import com.frankensosege.frankentools.sensor.SensorRepository
import com.frankensosege.frankentools.sensor.TiltSample
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest

/** 측정 HUD용 방위·수평 스트림. 측정 시점에는 현재 값이 스냅샷으로 결과에 기록됨. */
class MeasurementHudViewModel(
    settingsPreferences: SettingsPreferences,
    sensorRepository: SensorRepository,
    private val declinationProvider: MagneticDeclinationProvider,
) : ViewModel() {

    private val displayRotation = MutableStateFlow(Surface.ROTATION_0)

    /** null이 아니면 진북 사용 중이며 값은 자기 편각(도)임. 권한 거부 시 설정 복귀는 나침반 화면이 담당함. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val declination: Flow<Float?> = settingsPreferences.settings
        .map { it.trueNorthEnabled }
        .distinctUntilChanged()
        .transformLatest { enabled ->
            emit(null)
            if (enabled) {
                val result = declinationProvider.resolve()
                if (result is DeclinationResult.Success) emit(result.degrees)
            }
        }

    // 센서가 없는 기기에서도 combine이 동작하도록 null로 시작함
    private val heading: Flow<HeadingSample?> = sensorRepository
        .cameraHeadingUpdates { displayRotation.value }
        .map<HeadingSample, HeadingSample?> { it }
        .onStart { emit(null) }

    private val tilt: Flow<TiltSample?> = sensorRepository
        .tiltUpdates { displayRotation.value }
        .map<TiltSample, TiltSample?> { it }
        .onStart { emit(null) }

    val sensors: StateFlow<SensorSnapshot> = combine(heading, tilt, declination) { head, level, offset ->
        SensorSnapshot(
            azimuth = head?.let {
                CompassEngine.truncateToTenth(
                    CompassEngine.toDisplayAzimuth(it.magneticAzimuth, offset ?: 0f, offset != null),
                )
            },
            isTrueNorth = offset != null,
            roll = level?.roll,
            pitch = level?.pitch,
        )
    }.stateIn(
        scope = viewModelScope,
        // 구독 종료 즉시 센서 리스너 해제 (Phase 2 결정 4)
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 0L),
        initialValue = SensorSnapshot(),
    )

    fun onDisplayRotationChange(rotation: Int) {
        displayRotation.value = rotation
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as FrankenToolsApp
                MeasurementHudViewModel(
                    settingsPreferences = app.settingsPreferences,
                    sensorRepository = SensorRepository(app),
                    declinationProvider = MagneticDeclinationProvider(app),
                )
            }
        }
    }
}
