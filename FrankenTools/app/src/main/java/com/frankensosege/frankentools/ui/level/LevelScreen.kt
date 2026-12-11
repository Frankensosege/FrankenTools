package com.frankensosege.frankentools.ui.level

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.frankensosege.frankentools.data.model.LevelTolerance
import com.frankensosege.frankentools.data.strings.AppStrings
import com.frankensosege.frankentools.ui.components.KeepScreenOnEffect
import com.frankensosege.frankentools.ui.components.rememberDisplayRotation
import com.frankensosege.frankentools.ui.home.MainHomeViewModel
import com.frankensosege.frankentools.ui.theme.FrankenToolsTheme
import com.frankensosege.frankentools.ui.theme.qualityCaution
import com.frankensosege.frankentools.ui.theme.qualityGood
import java.util.Locale
import kotlin.math.abs

private const val MAX_RANGE_DEGREES = 5f
private val BubbleRadius = 12.dp
private const val ZERO_DISPLAY_THRESHOLD = 0.05f

@Composable
fun LevelRoute(
    strings: AppStrings,
    modifier: Modifier = Modifier,
    viewModel: LevelViewModel = viewModel(factory = LevelViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle(
        minActiveState = Lifecycle.State.RESUMED,
    )
    val displayRotation = rememberDisplayRotation()

    LaunchedEffect(displayRotation) { viewModel.onDisplayRotationChange(displayRotation) }
    KeepScreenOnEffect()

    LevelScreen(uiState = uiState, strings = strings, modifier = modifier)
}

@Composable
fun LevelScreen(
    uiState: LevelUiState,
    strings: AppStrings,
    modifier: Modifier = Modifier,
) {
    val rollText = formatDegrees(uiState.roll)
    val pitchText = formatDegrees(uiState.pitch)
    val statusText = if (uiState.isLevel) strings.levelStatusLevel else strings.levelStatusTilted
    val description = "${strings.levelRollLabel} $rollText, ${strings.levelPitchLabel} $pitchText, $statusText"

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
                LevelIndicator(
                    uiState = uiState,
                    description = description,
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(1f),
                )
                LevelInfoPanel(
                    uiState = uiState,
                    strings = strings,
                    rollText = rollText,
                    pitchText = pitchText,
                    statusText = statusText,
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
                LevelIndicator(
                    uiState = uiState,
                    description = description,
                    modifier = Modifier
                        .widthIn(max = 360.dp)
                        .fillMaxWidth()
                        .aspectRatio(1f),
                )
                LevelInfoPanel(
                    uiState = uiState,
                    strings = strings,
                    rollText = rollText,
                    pitchText = pitchText,
                    statusText = statusText,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun LevelInfoPanel(
    uiState: LevelUiState,
    strings: AppStrings,
    rollText: String,
    pitchText: String,
    statusText: String,
    modifier: Modifier = Modifier,
) {
    val statusColor = if (uiState.isLevel) {
        MaterialTheme.colorScheme.qualityGood
    } else {
        MaterialTheme.colorScheme.qualityCaution
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        Text(
            text = statusText,
            style = MaterialTheme.typography.titleLarge,
            color = statusColor,
        )
        ValueRow(label = strings.levelRollLabel, value = rollText)
        ValueRow(label = strings.levelPitchLabel, value = pitchText)
        Text(
            text = "${strings.levelToleranceLabel}: ${uiState.tolerance.label}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = value, style = MaterialTheme.typography.displaySmall)
    }
}

@Composable
private fun LevelIndicator(
    uiState: LevelUiState,
    description: String,
    modifier: Modifier = Modifier,
) {
    val frameColor = MaterialTheme.colorScheme.outline
    val bubbleColor = if (uiState.isLevel) {
        MaterialTheme.colorScheme.qualityGood
    } else {
        MaterialTheme.colorScheme.qualityCaution
    }
    val toleranceColor = MaterialTheme.colorScheme.primary

    Canvas(modifier = modifier.semantics { contentDescription = description }) {
        drawLevel(
            roll = uiState.roll,
            pitch = uiState.pitch,
            toleranceDegrees = uiState.tolerance.degrees,
            frameColor = frameColor,
            toleranceColor = toleranceColor,
            bubbleColor = bubbleColor,
        )
    }
}

private fun DrawScope.drawLevel(
    roll: Float,
    pitch: Float,
    toleranceDegrees: Float,
    frameColor: Color,
    toleranceColor: Color,
    bubbleColor: Color,
) {
    val radius = size.minDimension / 2f
    val bubbleRadius = BubbleRadius.toPx()
    val scale = radius / MAX_RANGE_DEGREES
    val maxOffset = radius - bubbleRadius

    drawCircle(color = frameColor, radius = radius - 1.dp.toPx(), style = Stroke(width = 2.dp.toPx()))
    drawLine(
        color = frameColor,
        start = Offset(center.x - radius, center.y),
        end = Offset(center.x + radius, center.y),
        strokeWidth = 1.dp.toPx(),
    )
    drawLine(
        color = frameColor,
        start = Offset(center.x, center.y - radius),
        end = Offset(center.x, center.y + radius),
        strokeWidth = 1.dp.toPx(),
    )
    drawCircle(
        color = toleranceColor,
        radius = toleranceDegrees * scale,
        style = Stroke(width = 2.dp.toPx()),
    )

    // 버블은 높은 쪽으로 이동: 오른쪽이 낮으면(roll +) 왼쪽, 위쪽이 높으면(pitch +) 위쪽
    val offset = Offset(x = -roll * scale, y = -pitch * scale)
    val distance = offset.getDistance()
    val clamped = if (distance > maxOffset) offset * (maxOffset / distance) else offset
    drawCircle(color = bubbleColor, radius = bubbleRadius, center = center + clamped)
}

private fun formatDegrees(value: Float): String {
    val shown = if (abs(value) < ZERO_DISPLAY_THRESHOLD) 0f else value
    return String.format(Locale.getDefault(), "%+.1f°", shown)
}

@Preview(name = "Portrait Dark", widthDp = 360, heightDp = 640)
@Composable
private fun LevelScreenPortraitPreview() {
    FrankenToolsTheme(darkTheme = true) {
        LevelScreen(
            uiState = LevelUiState(roll = 1.8f, pitch = -2.4f, tolerance = LevelTolerance.ONE),
            strings = MainHomeViewModel.defaultStrings,
        )
    }
}

@Preview(name = "Landscape Light (level)", widthDp = 780, heightDp = 280)
@Composable
private fun LevelScreenLandscapePreview() {
    FrankenToolsTheme(darkTheme = false) {
        LevelScreen(
            uiState = LevelUiState(roll = 0.2f, pitch = -0.1f, tolerance = LevelTolerance.ONE, isLevel = true),
            strings = MainHomeViewModel.defaultStrings,
        )
    }
}