package com.frankensosege.frankentools.ui.measurement

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.frankensosege.frankentools.measurement.ArCoreSessionController
import com.frankensosege.frankentools.measurement.SessionResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MeasurementViewModel(
    val sessionController: ArCoreSessionController,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MeasurementUiState())
    val uiState: StateFlow<MeasurementUiState> = _uiState.asStateFlow()

    fun onResume(activity: Activity) {
        _uiState.value = when (val result = sessionController.resume(activity)) {
            is SessionResult.Running -> MeasurementUiState(
                status = ArSessionStatus.RUNNING,
                depthSupported = result.depthSupported,
            )
            SessionResult.InstallPending -> MeasurementUiState(status = ArSessionStatus.PREPARING)
            SessionResult.InstallRequired -> MeasurementUiState(status = ArSessionStatus.INSTALL_REQUIRED)
            SessionResult.Unsupported -> MeasurementUiState(status = ArSessionStatus.UNSUPPORTED)
            SessionResult.Error -> MeasurementUiState(status = ArSessionStatus.ERROR)
        }
    }

    fun onPause() {
        sessionController.pause()
    }

    fun onRetryClick(activity: Activity) {
        sessionController.resetInstallRequest()
        _uiState.value = MeasurementUiState(status = ArSessionStatus.PREPARING)
        onResume(activity)
    }

    override fun onCleared() {
        sessionController.close()
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { MeasurementViewModel(ArCoreSessionController()) }
        }
    }
}