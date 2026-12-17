package com.frankensosege.frankentools.ui.measurement

import com.frankensosege.frankentools.measurement.Dimensions
import com.frankensosege.frankentools.measurement.Distances
import com.frankensosege.frankentools.measurement.QualityAssessment

/** 측정 시점의 센서 값. 센서를 사용할 수 없는 항목은 null임. */
data class SensorSnapshot(
    val azimuth: Float? = null,
    val isTrueNorth: Boolean = false,
    val roll: Float? = null,
    val pitch: Float? = null,
)

sealed interface TargetState {
    data object Idle : TargetState
    data object Processing : TargetState
    data object NoTarget : TargetState
    data object DepthNotReady : TargetState
    data class Measured(
        val distances: Distances,
        val dimensions: Dimensions?,
        val assessment: QualityAssessment,
        val sensors: SensorSnapshot,
    ) : TargetState
}

enum class ArSessionStatus {
    PREPARING,
    RUNNING,
    INSTALL_REQUIRED,
    UNSUPPORTED,
    ERROR,
}

data class MeasurementUiState(
    val status: ArSessionStatus = ArSessionStatus.PREPARING,
    val depthSupported: Boolean = true,
)