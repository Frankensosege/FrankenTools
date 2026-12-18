package com.frankensosege.frankentools.ui.measurement

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.frankensosege.frankentools.data.model.SelectedUnit
import com.frankensosege.frankentools.data.strings.AppStrings
import com.frankensosege.frankentools.measurement.Dimensions
import com.frankensosege.frankentools.measurement.Distances
import com.frankensosege.frankentools.measurement.MeasurementQuality
import com.frankensosege.frankentools.measurement.OverlayPoints
import com.frankensosege.frankentools.measurement.QualityAssessment
import com.frankensosege.frankentools.measurement.QualityReason
import com.frankensosege.frankentools.sensor.CompassDirection
import com.frankensosege.frankentools.sensor.CompassEngine
import com.frankensosege.frankentools.ui.home.MainHomeViewModel
import com.frankensosege.frankentools.ui.theme.FrankenToolsTheme
import com.frankensosege.frankentools.ui.theme.qualityCaution
import com.frankensosege.frankentools.ui.theme.qualityGood
import com.frankensosege.frankentools.ui.theme.qualityUnavailable
import java.util.Locale
import kotlin.math.hypot

/** 카메라 프리뷰 위에 겹치는 레이어: 터치 수신, 마스크 점, 상단 방위, 좌우 수평. */
@Composable
fun MeasurementViewfinder(
    strings: AppStrings,
    showCompass: Boolean,
    showLevel: Boolean,
    sensors: () -> SensorSnapshot,
    overlay: () -> OverlayPoints?,
    onTap: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnTap by rememberUpdatedState(onTap)
    val maskColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { offset -> currentOnTap(offset.x, offset.y) }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val points = overlay() ?: return@Canvas
            // 깊이 픽셀 한 칸을 채운 사각형으로 그려 마스크가 면으로 보이게 함
            val measured = hypot(points.pitchX * size.width, points.pitchY * size.height)
            val side = if (measured > 0f) measured + 1f else 6.dp.toPx()
            for (i in 0 until points.count) {
                drawRect(
                    color = maskColor,
                    topLeft = Offset(points.xy[i * 2] * size.width - side / 2, points.xy[i * 2 + 1] * size.height - side / 2),
                    size = Size(side, side),
                )
            }
        }
        if (showCompass) {
            HeadingIndicator(
                strings = strings,
                sensors = sensors,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(8.dp),
            )
        }
        if (showLevel) {
            TiltIndicator(
                label = strings.levelRollLabel,
                value = { sensors().roll },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(8.dp),
            )
            TiltIndicator(
                label = strings.levelPitchLabel,
                value = { sensors().pitch },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(8.dp),
            )
        }
    }
}

@Composable
private fun HeadingIndicator(
    strings: AppStrings,
    sensors: () -> SensorSnapshot,
    modifier: Modifier = Modifier,
) {
    val snapshot = sensors()
    val azimuth = snapshot.azimuth ?: return
    val mode = if (snapshot.isTrueNorth) strings.compassModeTrue else strings.compassModeMagnetic
    HudChip(modifier = modifier) {
        Text(
            text = String.format(
                Locale.US,
                "+ %s %.1f° · %s",
                directionLabel(CompassEngine.directionOf(azimuth), strings),
                azimuth,
                mode,
            ),
            style = MaterialTheme.typography.labelLarge.tabular(),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun TiltIndicator(
    label: String,
    value: () -> Float?,
    modifier: Modifier = Modifier,
) {
    val degrees = value() ?: return
    HudChip(modifier = modifier) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 좁은 화면 가장자리에 맞도록 괄호 안 약칭(Roll/Pitch)만 표시함
            Text(
                text = label.substringAfter('(').substringAfter('（').trimEnd(')', '）'),
                style = MaterialTheme.typography.labelMedium,
            )
            Text(
                text = String.format(Locale.US, "%+.1f°", degrees),
                style = MaterialTheme.typography.labelLarge.tabular(),
            )
        }
    }
}

@Composable
private fun HudChip(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
        content = content,
    )
}

/** 거리·치수·품질 카드. */
@Composable
fun MeasurementResultCard(
    state: TargetState,
    unit: SelectedUnit,
    strings: AppStrings,
    onClearClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (state) {
                TargetState.Idle -> Message(text = strings.measureTapHint)
                TargetState.Processing -> Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator()
                    Message(text = strings.measureProcessing)
                }
                TargetState.NoTarget -> Message(text = strings.measureNoTarget)
                TargetState.DepthNotReady -> Message(text = strings.measureDepthNotReady)
                is TargetState.Measured -> MeasuredContent(state = state, unit = unit, strings = strings)
            }
            if (state is TargetState.Measured) {
                TextButton(
                    onClick = onClearClick,
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text(text = strings.measureClearButton)
                }
            }
        }
    }
}

@Composable
private fun Message(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

@Composable
private fun MeasuredContent(
    state: TargetState.Measured,
    unit: SelectedUnit,
    strings: AppStrings,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val (label, color) = when (state.assessment.quality) {
        MeasurementQuality.GOOD -> strings.qualityGoodLabel to scheme.qualityGood
        MeasurementQuality.CAUTION -> strings.qualityCautionLabel to scheme.qualityCaution
        MeasurementQuality.UNMEASURABLE -> strings.qualityUnmeasurableLabel to scheme.qualityUnavailable
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text = label, style = MaterialTheme.typography.titleMedium, color = color)
        state.assessment.reasons.forEach { reason ->
            Text(
                text = reasonLabel(reason, strings),
                style = MaterialTheme.typography.bodyMedium,
                color = color,
            )
        }
        if (state.assessment.quality != MeasurementQuality.UNMEASURABLE) {
            Text(
                text = strings.measureDistanceRepresentative,
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
            )
            Text(
                text = MeasurementFormatter.distance(state.distances.representative, unit),
                style = MaterialTheme.typography.displaySmall,
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                Metric(
                    label = strings.measureDistanceSurface,
                    value = MeasurementFormatter.distance(state.distances.surface, unit),
                    modifier = Modifier.weight(1f),
                )
                Metric(
                    label = strings.measureDistanceCenter,
                    value = MeasurementFormatter.distance(state.distances.center, unit),
                    modifier = Modifier.weight(1f),
                )
            }
        }
        state.dimensions?.let { size ->
            Row(modifier = Modifier.fillMaxWidth()) {
                Metric(
                    label = strings.measureWidth,
                    value = MeasurementFormatter.size(size.width, unit),
                    modifier = Modifier.weight(1f),
                )
                Metric(
                    label = strings.measureHeight,
                    value = MeasurementFormatter.size(size.height, unit),
                    modifier = Modifier.weight(1f),
                )
                Metric(
                    label = strings.measureDepthSize,
                    value = MeasurementFormatter.size(size.depth, unit),
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = strings.measureSingleViewNotice,
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Metric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = value, style = MaterialTheme.typography.titleMedium.tabular())
    }
}

private fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

private fun directionLabel(direction: CompassDirection, strings: AppStrings): String = when (direction) {
    CompassDirection.N -> strings.compassDirectionN
    CompassDirection.NE -> strings.compassDirectionNe
    CompassDirection.E -> strings.compassDirectionE
    CompassDirection.SE -> strings.compassDirectionSe
    CompassDirection.S -> strings.compassDirectionS
    CompassDirection.SW -> strings.compassDirectionSw
    CompassDirection.W -> strings.compassDirectionW
    CompassDirection.NW -> strings.compassDirectionNw
}

private fun reasonLabel(reason: QualityReason, strings: AppStrings): String = when (reason) {
    QualityReason.TOO_FEW_POINTS -> strings.qualityReasonTooFewPoints
    QualityReason.LOW_VALID_RATIO -> strings.qualityReasonLowValidRatio
    QualityReason.OUT_OF_RANGE -> strings.qualityReasonOutOfRange
    QualityReason.MODERATE_VALID_RATIO -> strings.qualityReasonModerateValidRatio
    QualityReason.MODERATE_POINT_COUNT -> strings.qualityReasonModeratePointCount
    QualityReason.HIGH_DISPERSION -> strings.qualityReasonHighDispersion
}

private fun previewMeasured(): TargetState.Measured = TargetState.Measured(
    distances = Distances(representative = 1.24f, surface = 1.18f, center = 1.27f),
    dimensions = Dimensions(width = 0.312f, height = 0.205f, depth = 0.087f),
    assessment = QualityAssessment(MeasurementQuality.CAUTION, setOf(QualityReason.MODERATE_VALID_RATIO)),
    sensors = SensorSnapshot(),
)

@Preview(name = "Result Portrait Dark", widthDp = 360)
@Composable
private fun MeasurementResultCardPortraitPreview() {
    FrankenToolsTheme(darkTheme = true) {
        MeasurementResultCard(
            state = previewMeasured(),
            unit = SelectedUnit.METRIC,
            strings = MainHomeViewModel.defaultStrings,
            onClearClick = {},
        )
    }
}

@Preview(name = "Result Landscape Light", widthDp = 300, heightDp = 280)
@Composable
private fun MeasurementResultCardLandscapePreview() {
    FrankenToolsTheme(darkTheme = false) {
        MeasurementResultCard(
            state = previewMeasured(),
            unit = SelectedUnit.IMPERIAL,
            strings = MainHomeViewModel.defaultStrings,
            onClearClick = {},
        )
    }
}

@Preview(name = "Viewfinder Portrait Dark", widthDp = 360, heightDp = 420)
@Composable
private fun MeasurementViewfinderPortraitPreview() {
    FrankenToolsTheme(darkTheme = true) {
        MeasurementViewfinder(
            strings = MainHomeViewModel.defaultStrings,
            showCompass = true,
            showLevel = true,
            sensors = { SensorSnapshot(azimuth = 42.5f, roll = 1.2f, pitch = 78.4f) },
            overlay = { null },
            onTap = { _, _ -> },
        )
    }
}

@Preview(name = "Viewfinder Landscape Light", widthDp = 480, heightDp = 280)
@Composable
private fun MeasurementViewfinderLandscapePreview() {
    FrankenToolsTheme(darkTheme = false) {
        MeasurementViewfinder(
            strings = MainHomeViewModel.defaultStrings,
            showCompass = true,
            showLevel = true,
            sensors = { SensorSnapshot(azimuth = 270f, roll = -0.4f, pitch = 85.1f) },
            overlay = { null },
            onTap = { _, _ -> },
        )
    }
}
