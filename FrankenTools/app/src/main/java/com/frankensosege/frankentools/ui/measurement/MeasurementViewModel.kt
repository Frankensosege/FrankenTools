package com.frankensosege.frankentools.ui.measurement

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.frankensosege.frankentools.measurement.ArCoreSessionController
import com.frankensosege.frankentools.measurement.SessionResult
import com.frankensosege.frankentools.measurement.MaskFiller
import com.frankensosege.frankentools.measurement.MeasurementFrameProcessor
import com.frankensosege.frankentools.measurement.MeasurementResult
import com.frankensosege.frankentools.measurement.ObjectMeasurer
import com.frankensosege.frankentools.measurement.TapCapture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MeasurementViewModel(
    val sessionController: ArCoreSessionController,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MeasurementUiState())
    val uiState: StateFlow<MeasurementUiState> = _uiState.asStateFlow()

    val frameProcessor = MeasurementFrameProcessor()
    private val measurer = ObjectMeasurer()

    // Session 상태(uiState)와 분리해 회전·재개 시에도 측정 결과를 유지함
    private val _target = MutableStateFlow<TargetState>(TargetState.Idle)
    val target: StateFlow<TargetState> = _target.asStateFlow()

    private var measureJob: Job? = null
    private var requestId = 0

    fun onTap(viewX: Float, viewY: Float, sensors: SensorSnapshot) {
        measureJob?.cancel()
        val id = ++requestId
        frameProcessor.clear()
        _target.value = TargetState.Processing
        frameProcessor.requestTap(viewX, viewY) { capture ->
            // GL 스레드 콜백. viewModelScope(Main)로 옮겨 최신 요청인지 확인함
            viewModelScope.launch {
                if (id == requestId) measureJob = launch { handleCapture(id, capture, sensors) }
            }
        }
    }

    fun onClearClick() {
        measureJob?.cancel()
        requestId++
        frameProcessor.clear()
        _target.value = TargetState.Idle
    }

    private suspend fun handleCapture(id: Int, capture: TapCapture, sensors: SensorSnapshot) {
        when (capture) {
            TapCapture.DepthNotReady -> _target.value = TargetState.DepthNotReady
            TapCapture.OutsideDepth -> _target.value = TargetState.NoTarget
            is TapCapture.Ready -> {
                val (result, cloud) = withContext(Dispatchers.Default) {
                    val measured = measurer.measure(
                        capture.snapshot,
                        capture.seedX,
                        capture.seedY,
                        capture.screenRightX,
                        capture.screenRightY,
                    )
                    // 표시용 점군은 빈틈을 메운 마스크를 사용함(치수 계산에는 영향 없음)
                    measured to (measured as? MeasurementResult.Measured)?.let {
                        MaskFiller.displayCloud(capture.snapshot, it.mask)
                    }
                }
                if (id != requestId) return
                _target.value = when (result) {
                    MeasurementResult.NoTarget -> TargetState.NoTarget
                    is MeasurementResult.Measured -> TargetState.Measured(
                        distances = result.distances,
                        dimensions = result.dimensions,
                        assessment = result.assessment,
                        sensors = sensors,
                    )
                }
                val pixelPitch = (result as? MeasurementResult.Measured)
                    ?.let { it.distances.representative / capture.snapshot.intrinsics.fx } ?: 0f
                cloud?.let { frameProcessor.showPoints(it, pixelPitch) }
            }
        }
    }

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