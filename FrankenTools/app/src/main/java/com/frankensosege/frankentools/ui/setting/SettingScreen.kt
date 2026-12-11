package com.frankensosege.frankentools.ui.setting

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.frankensosege.frankentools.data.model.LevelTolerance
import com.frankensosege.frankentools.data.model.SelectedUnit
import com.frankensosege.frankentools.data.strings.SupportedLanguage
import com.frankensosege.frankentools.ui.components.CalibrationDialog
import com.frankensosege.frankentools.ui.components.SelectableRow
import com.frankensosege.frankentools.ui.components.SettingSectionCard
import com.frankensosege.frankentools.ui.components.SubScreenTopBar
import com.frankensosege.frankentools.ui.home.MainHomeViewModel
import com.frankensosege.frankentools.ui.theme.FrankenToolsTheme
import com.frankensosege.frankentools.ui.theme.qualityCaution
import com.frankensosege.frankentools.ui.theme.qualityGood
import com.frankensosege.frankentools.ui.theme.qualityUnavailable

@Composable
fun SettingScreen(
    uiState: SettingUiState,
    trueNorthPermissionDenied: Boolean,
    onBackClick: () -> Unit,
    onLanguageChange: (SupportedLanguage) -> Unit,
    onUnitChange: (SelectedUnit) -> Unit,
    onTrueNorthChange: (Boolean) -> Unit,
    onLevelToleranceChange: (LevelTolerance) -> Unit,
    onLicenseClick: () -> Unit,
    onStartClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = uiState.strings
    val isInitialSetup = !uiState.isLoading && !uiState.setupDone
    var showCalibrationDialog by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            SubScreenTopBar(
                title = strings.drawerTitle,
                backDescription = strings.licenseBackDescription,
                showBackButton = !isInitialSetup,
                onBackClick = onBackClick,
            )
        },
        bottomBar = {
            if (isInitialSetup) {
                StartBar(label = strings.saveAndStartButton, onStartClick = onStartClick)
            }
        },
    ) { innerPadding ->
        SettingContent(
            uiState = uiState,
            trueNorthPermissionDenied = trueNorthPermissionDenied,
            onLanguageChange = onLanguageChange,
            onUnitChange = onUnitChange,
            onTrueNorthChange = onTrueNorthChange,
            onLevelToleranceChange = onLevelToleranceChange,
            onCalibrationClick = { showCalibrationDialog = true },
            onLicenseClick = onLicenseClick,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        )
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
private fun SettingContent(
    uiState: SettingUiState,
    trueNorthPermissionDenied: Boolean,
    onLanguageChange: (SupportedLanguage) -> Unit,
    onUnitChange: (SelectedUnit) -> Unit,
    onTrueNorthChange: (Boolean) -> Unit,
    onLevelToleranceChange: (LevelTolerance) -> Unit,
    onCalibrationClick: () -> Unit,
    onLicenseClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = uiState.strings
    val languageOptions = remember(strings) {
        listOf(
            SupportedLanguage.ENGLISH to strings.languageEnglish,
            SupportedLanguage.KOREAN to strings.languageKorean,
            SupportedLanguage.JAPANESE to strings.languageJapanese,
            SupportedLanguage.CHINESE to strings.languageChinese,
        )
    }
    val unitOptions = remember(strings) {
        listOf(
            SelectedUnit.METRIC to strings.unitMetric,
            SelectedUnit.IMPERIAL to strings.unitImperial,
        )
    }
    val trueNorthOptions = remember(strings) {
        listOf(
            true to strings.trueNorthEnabled,
            false to strings.trueNorthDisabled,
        )
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingSectionCard(title = strings.languageLabel) {
                languageOptions.forEach { (language, label) ->
                    SelectableRow(
                        label = label,
                        selected = uiState.language == language,
                        onClick = { onLanguageChange(language) },
                    )
                }
            }

            SettingSectionCard(title = strings.unitLabel) {
                unitOptions.forEach { (unit, label) ->
                    SelectableRow(
                        label = label,
                        selected = uiState.unit == unit,
                        onClick = { onUnitChange(unit) },
                    )
                }
            }

            SettingSectionCard(title = strings.trueNorthLabel) {
                trueNorthOptions.forEach { (enabled, label) ->
                    SelectableRow(
                        label = label,
                        selected = uiState.trueNorthEnabled == enabled,
                        onClick = { onTrueNorthChange(enabled) },
                    )
                }
                if (trueNorthPermissionDenied) {
                    Text(
                        text = strings.trueNorthPermissionDenied,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                OutlinedButton(
                    onClick = onCalibrationClick,
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    Text(text = strings.calibrationButton)
                }
            }

            SettingSectionCard(title = strings.levelToleranceLabel) {
                LevelTolerance.entries.forEach { tolerance ->
                    SelectableRow(
                        label = tolerance.label,
                        selected = uiState.levelTolerance == tolerance,
                        onClick = { onLevelToleranceChange(tolerance) },
                    )
                }
            }

            SettingSectionCard(title = strings.qualityGuideTitle) {
                QualityRow(
                    color = MaterialTheme.colorScheme.qualityGood,
                    text = strings.qualityGoodDescription,
                )
                QualityRow(
                    color = MaterialTheme.colorScheme.qualityCaution,
                    text = strings.qualityCautionDescription,
                )
                QualityRow(
                    color = MaterialTheme.colorScheme.qualityUnavailable,
                    text = strings.qualityUnavailableDescription,
                )
                Text(
                    text = strings.qualityLimitsNote,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            LicenseMenuRow(
                label = strings.settingOpenSourceLicense,
                onClick = onLicenseClick,
            )
        }
    }
}

@Composable
private fun QualityRow(
    color: Color,
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .size(12.dp)
                .background(color = color, shape = CircleShape),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun LicenseMenuRow(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(role = Role.Button, onClick = onClick),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
    }
}

@Composable
private fun StartBar(
    label: String,
    onStartClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
            )
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Button(
            onClick = onStartClick,
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth(),
        ) {
            Text(text = label)
        }
    }
}

private fun previewUiState(): SettingUiState = SettingUiState(
    strings = MainHomeViewModel.defaultStrings,
    isLoading = false,
)

@Preview(name = "Portrait Dark (initial)", widthDp = 360, heightDp = 780)
@Composable
private fun SettingScreenPortraitPreview() {
    FrankenToolsTheme(darkTheme = true) {
        SettingScreen(
            uiState = previewUiState(),
            onBackClick = {},
            onLanguageChange = {},
            onUnitChange = {},
            onTrueNorthChange = {},
            onLevelToleranceChange = {},
            onLicenseClick = {},
            onStartClick = {},
            trueNorthPermissionDenied = false,
        )
    }
}

@Preview(name = "Landscape Light", widthDp = 780, heightDp = 360)
@Composable
private fun SettingScreenLandscapePreview() {
    FrankenToolsTheme(darkTheme = false) {
        SettingScreen(
            uiState = previewUiState().copy(setupDone = true),
            onBackClick = {},
            onLanguageChange = {},
            onUnitChange = {},
            onTrueNorthChange = {},
            onLevelToleranceChange = {},
            onLicenseClick = {},
            onStartClick = {},
            trueNorthPermissionDenied = true,
        )
    }
}