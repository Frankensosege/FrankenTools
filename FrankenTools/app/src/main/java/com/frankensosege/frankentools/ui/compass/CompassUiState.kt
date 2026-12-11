package com.frankensosege.frankentools.ui.compass

import com.frankensosege.frankentools.sensor.CompassAccuracy
import com.frankensosege.frankentools.sensor.CompassDirection

enum class TrueNorthStatus {
    OFF,
    ACTIVE,
    LOCATION_UNAVAILABLE,
}

data class CompassUiState(
    val azimuth: Float = 0f,
    val direction: CompassDirection = CompassDirection.N,
    val trueNorthStatus: TrueNorthStatus = TrueNorthStatus.OFF,
    val permissionDeniedNotice: Boolean = false,
    val accuracy: CompassAccuracy = CompassAccuracy.UNKNOWN,
    val interference: Boolean = false,
) {
    val isTrueNorth: Boolean get() = trueNorthStatus == TrueNorthStatus.ACTIVE
}