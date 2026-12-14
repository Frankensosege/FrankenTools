package com.frankensosege.frankentools.ui.measurement

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.opengl.GLSurfaceView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.frankensosege.frankentools.data.strings.AppStrings
import com.frankensosege.frankentools.measurement.ArCoreRenderer
import com.frankensosege.frankentools.measurement.DepthProbe
import com.frankensosege.frankentools.ui.components.rememberDisplayRotation
import com.frankensosege.frankentools.ui.home.MainHomeViewModel
import com.frankensosege.frankentools.ui.theme.FrankenToolsTheme
import com.frankensosege.frankentools.ui.theme.qualityCaution

private class GlViewHolder {
    var view: GLSurfaceView? = null
}

@Composable
fun MeasurementRoute(
    strings: AppStrings,
    modifier: Modifier = Modifier,
    viewModel: MeasurementViewModel = viewModel(factory = MeasurementViewModel.Factory),
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val displayRotation = rememberDisplayRotation()
    val sessionController = viewModel.sessionController
    val renderer = remember(sessionController) {
        ArCoreRenderer(sessionController, DepthProbe(sessionController))
    }
    val glViewHolder = remember { GlViewHolder() }

    LaunchedEffect(displayRotation) { renderer.onDisplayRotationChange(displayRotation) }

    // 선언 순서 유지: 재개는 위→아래(Session → GL), 일시정지는 아래→위(GL → Session)
    LifecycleResumeEffect(sessionController, activity) {
        activity?.let(viewModel::onResume)
        onPauseOrDispose { viewModel.onPause() }
    }
    LifecycleResumeEffect(glViewHolder) {
        glViewHolder.view?.onResume()
        onPauseOrDispose { glViewHolder.view?.onPause() }
    }

    MeasurementScreen(
        uiState = uiState,
        strings = strings,
        onRetryClick = { activity?.let(viewModel::onRetryClick) },
        cameraContent = { cameraModifier ->
            AndroidView(
                factory = { viewContext ->
                    createGlSurfaceView(viewContext, renderer).also { glViewHolder.view = it }
                },
                modifier = cameraModifier,
                onRelease = { glViewHolder.view = null },
            )
        },
        modifier = modifier,
    )
}

@Composable
fun MeasurementScreen(
    uiState: MeasurementUiState,
    strings: AppStrings,
    onRetryClick: () -> Unit,
    cameraContent: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        when (uiState.status) {
            ArSessionStatus.RUNNING -> {
                cameraContent(Modifier.fillMaxSize())
                if (!uiState.depthSupported) {
                    DepthNotice(
                        text = strings.measureDepthUnsupported,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }
            ArSessionStatus.PREPARING -> MessagePanel(
                message = strings.measureArPreparing,
                showProgress = true,
            )
            ArSessionStatus.INSTALL_REQUIRED -> MessagePanel(
                message = strings.measureArInstallRequired,
                actionLabel = strings.measureArRetryButton,
                onActionClick = onRetryClick,
            )
            ArSessionStatus.ERROR -> MessagePanel(
                message = strings.measureArSessionError,
                actionLabel = strings.measureArRetryButton,
                onActionClick = onRetryClick,
            )
            ArSessionStatus.UNSUPPORTED -> MessagePanel(message = strings.arCoreUnsupported)
        }
    }
}

@Composable
private fun MessagePanel(
    message: String,
    modifier: Modifier = Modifier,
    showProgress: Boolean = false,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (showProgress) {
            CircularProgressIndicator(modifier = Modifier.padding(bottom = 16.dp))
        }
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onActionClick != null) {
            Button(
                onClick = onActionClick,
                modifier = Modifier.padding(top = 16.dp),
            ) {
                Text(text = actionLabel)
            }
        }
    }
}

@Composable
private fun DepthNotice(
    text: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.qualityCaution,
            modifier = Modifier.padding(12.dp),
        )
    }
}

private fun createGlSurfaceView(context: Context, renderer: GLSurfaceView.Renderer): GLSurfaceView =
    GLSurfaceView(context).apply {
        preserveEGLContextOnPause = true
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        setRenderer(renderer)
        renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        setWillNotDraw(false)
    }

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun previewStrings(): AppStrings = MainHomeViewModel.defaultStrings

@Preview(name = "Portrait Dark (no depth)", widthDp = 360, heightDp = 640)
@Composable
private fun MeasurementScreenPortraitPreview() {
    FrankenToolsTheme(darkTheme = true) {
        MeasurementScreen(
            uiState = MeasurementUiState(status = ArSessionStatus.RUNNING, depthSupported = false),
            strings = previewStrings(),
            onRetryClick = {},
            cameraContent = { Box(modifier = it) },
        )
    }
}

@Preview(name = "Landscape Light (error)", widthDp = 780, heightDp = 280)
@Composable
private fun MeasurementScreenLandscapePreview() {
    FrankenToolsTheme(darkTheme = false) {
        MeasurementScreen(
            uiState = MeasurementUiState(status = ArSessionStatus.ERROR),
            strings = previewStrings(),
            onRetryClick = {},
            cameraContent = { Box(modifier = it) },
        )
    }
}