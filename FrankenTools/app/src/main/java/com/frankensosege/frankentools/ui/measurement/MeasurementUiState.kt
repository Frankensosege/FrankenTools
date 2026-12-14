package com.frankensosege.frankentools.ui.measurement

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