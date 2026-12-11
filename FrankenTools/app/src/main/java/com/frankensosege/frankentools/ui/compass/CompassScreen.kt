package com.frankensosege.frankentools.ui.compass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.frankensosege.frankentools.data.strings.AppStrings
import com.frankensosege.frankentools.sensor.CompassDirection
import com.frankensosege.frankentools.ui.components.CalibrationDialog
import com.frankensosege.frankentools.ui.components.KeepScreenOnEffect
import com.frankensosege.frankentools.ui.components.rememberDisplayRotation
import com.frankensosege.frankentools.ui.home.MainHomeViewModel
import com.frankensosege.frankentools.ui.theme.FrankenToolsTheme
import com.frankensosege.frankentools.ui.theme.qualityCaution
import java.util.Locale

private val DialPadding = 20.dp
private const val TickCount = 72
private const val TickStepDegrees = 5f
private const val DirectionStepDegrees = 45f

@Composable
fun CompassRoute(
    strings: AppStrings,
    modifier: Modifier = Modifier,
    viewModel: CompassViewModel = viewModel(factory = CompassViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle(
        minActiveState = Lifecycle.State.RESUMED,
    )
    val displayRotation = rememberDisplayRotation()

    LaunchedEffect(displayRotation) { viewModel.onDisplayRotationChange(displayRotation) }
    KeepScreenOnEffect()

    CompassScreen(uiState = uiState, strings = strings, modifier = modifier)
}

@Composable
fun CompassScreen(
    uiState: CompassUiState,
    strings: AppStrings,
    modifier: Modifier = Modifier,
) {
    var showCalibrationDialog by rememberSaveable { mutableStateOf(false) }
    val directionLabels = remember(strings) {
        CompassDirection.entries.map { it.label(strings) }
    }
    val azimuthText = formatAzimuth(uiState.azimuth)
    val dialDescription = "$azimuthText ${uiState.direction.label(strings)}"

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {
        if (maxWidth > maxHeight) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CompassDial(
                    azimuth = uiState.azimuth,
                    directionLabels = directionLabels,
                    description = dialDescription,
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(1f),
                )
                CompassInfoPanel(
                    uiState = uiState,
                    strings = strings,
                    azimuthText = azimuthText,
                    onCalibrationClick = { showCalibrationDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                CompassDial(
                    azimuth = uiState.azimuth,
                    directionLabels = directionLabels,
                    description = dialDescription,
                    modifier = Modifier
                        .widthIn(max = 360.dp)
                        .fillMaxWidth()
                        .aspectRatio(1f),
                )
                CompassInfoPanel(
                    uiState = uiState,
                    strings = strings,
                    azimuthText = azimuthText,
                    onCalibrationClick = { showCalibrationDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showCalibrationDialog) {
        CalibrationDialog(
            title = strings.calibrationDialogTitle,
            message = strings.calibrationDialogMessage,
            confirmLabel = strings.calibrationDialogConfirm,
            onDismiss = { showCalibrationDialog = false },
        )
    }
}

@Composable
private fun CompassInfoPanel(
    uiState: CompassUiState,
    strings: AppStrings,
    azimuthText: String,
    onCalibrationClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        Text(text = azimuthText, style = MaterialTheme.typography.displaySmall)
        Text(text = uiState.direction.label(strings), style = MaterialTheme.typography.titleLarge)
        Text(
            text = if (uiState.isTrueNorth) strings.compassModeTrue else strings.compassModeMagnetic,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        if (uiState.permissionDeniedNotice) {
            NoticeText(text = strings.trueNorthPermissionDenied)
        }
        if (uiState.trueNorthStatus == TrueNorthStatus.LOCATION_UNAVAILABLE) {
            NoticeText(text = strings.trueNorthLocationUnavailable)
        }
        if (uiState.interference) {
            NoticeText(text = strings.compassInterferenceWarning)
        }
        if (uiState.accuracy.needsCalibration) {
            NoticeText(text = strings.compassAccuracyLowWarning)
        }
        OutlinedButton(onClick = onCalibrationClick) {
            Text(text = strings.calibrationButton)
        }
    }
}

@Composable
private fun NoticeText(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.qualityCaution,
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
}

@Composable
private fun CompassDial(
    azimuth: Float,
    directionLabels: List<String>,
    description: String,
    modifier: Modifier = Modifier,
) {
    val tickColor = MaterialTheme.colorScheme.outline
    val northColor = MaterialTheme.colorScheme.secondary
    val pointerColor = MaterialTheme.colorScheme.primary
    val labelStyle = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onSurface)
    val textMeasurer = rememberTextMeasurer()
    val labelLayouts = remember(directionLabels, labelStyle, textMeasurer) {
        directionLabels.map { textMeasurer.measure(text = it, style = labelStyle) }
    }

    Box(modifier = modifier.semantics { contentDescription = description }) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(DialPadding)
                .graphicsLayer { rotationZ = -azimuth },
        ) {
            drawDial(tickColor = tickColor, northColor = northColor, labelLayouts = labelLayouts)
        }
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawPointer(color = pointerColor)
        }
    }
}

private fun DrawScope.drawDial(
    tickColor: Color,
    northColor: Color,
    labelLayouts: List<TextLayoutResult>,
) {
    val radius = size.minDimension / 2f
    val dialCenter = center
    drawCircle(color = tickColor, radius = radius - 1.dp.toPx(), style = Stroke(width = 2.dp.toPx()))

    val tickInset = 3.dp.toPx()
    for (index in 0 until TickCount) {
        val isDirectionStep = index % 9 == 0
        val isMajorStep = index % 3 == 0
        val length = when {
            isDirectionStep -> 20.dp.toPx()
            isMajorStep -> 14.dp.toPx()
            else -> 8.dp.toPx()
        }
        rotate(degrees = index * TickStepDegrees, pivot = dialCenter) {
            drawLine(
                color = if (index == 0) northColor else tickColor,
                start = Offset(dialCenter.x, dialCenter.y - radius + tickInset),
                end = Offset(dialCenter.x, dialCenter.y - radius + tickInset + length),
                strokeWidth = if (isDirectionStep) 3.dp.toPx() else 1.5f.dp.toPx(),
            )
        }
    }

    val labelTop = dialCenter.y - radius + 34.dp.toPx()
    labelLayouts.forEachIndexed { index, layout ->
        rotate(degrees = index * DirectionStepDegrees, pivot = dialCenter) {
            drawText(
                textLayoutResult = layout,
                topLeft = Offset(dialCenter.x - layout.size.width / 2f, labelTop),
            )
        }
    }
}

private fun DrawScope.drawPointer(color: Color) {
    val path = Path().apply {
        moveTo(center.x - 10.dp.toPx(), 2.dp.toPx())
        lineTo(center.x + 10.dp.toPx(), 2.dp.toPx())
        lineTo(center.x, DialPadding.toPx() - 2.dp.toPx())
        close()
    }
    drawPath(path = path, color = color)
}

private fun CompassDirection.label(strings: AppStrings): String = when (this) {
    CompassDirection.N -> strings.compassDirectionN
    CompassDirection.NE -> strings.compassDirectionNe
    CompassDirection.E -> strings.compassDirectionE
    CompassDirection.SE -> strings.compassDirectionSe
    CompassDirection.S -> strings.compassDirectionS
    CompassDirection.SW -> strings.compassDirectionSw
    CompassDirection.W -> strings.compassDirectionW
    CompassDirection.NW -> strings.compassDirectionNw
}

private fun formatAzimuth(azimuth: Float): String =
    String.format(Locale.getDefault(), "%.1f°", azimuth)

private fun previewUiState(): CompassUiState = CompassUiState(
    azimuth = 123.4f,
    direction = CompassDirection.SE,
    trueNorthStatus = TrueNorthStatus.ACTIVE,
    interference = true,
)

@Preview(name = "Portrait Dark", widthDp = 360, heightDp = 640)
@Composable
private fun CompassScreenPortraitPreview() {
    FrankenToolsTheme(darkTheme = true) {
        CompassScreen(uiState = previewUiState(), strings = MainHomeViewModel.defaultStrings)
    }
}

@Preview(name = "Landscape Light", widthDp = 780, heightDp = 280)
@Composable
private fun CompassScreenLandscapePreview() {
    FrankenToolsTheme(darkTheme = false) {
        CompassScreen(uiState = previewUiState(), strings = MainHomeViewModel.defaultStrings)
    }
}