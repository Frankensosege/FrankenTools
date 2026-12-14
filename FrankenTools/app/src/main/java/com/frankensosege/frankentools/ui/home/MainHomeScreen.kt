package com.frankensosege.frankentools.ui.home

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Adjust
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.frankensosege.frankentools.R
import com.frankensosege.frankentools.data.model.SelectedUnit
import com.frankensosege.frankentools.data.model.ThemeMode
import com.frankensosege.frankentools.data.strings.AppStrings
import com.frankensosege.frankentools.data.strings.SupportedLanguage
import com.frankensosege.frankentools.measurement.ArCoreSupport
import com.frankensosege.frankentools.ui.components.SelectableRow
import com.frankensosege.frankentools.ui.theme.FrankenToolsTheme
import kotlinx.coroutines.launch

@Composable
fun MainHomeScreen(
    uiState: MainHomeUiState,
    onMeasureClick: () -> Unit,
    onCompassClick: () -> Unit,
    onLevelClick: () -> Unit,
    onThemeToggleClick: () -> Unit,
    onLanguageChange: (SupportedLanguage) -> Unit,
    onUnitChange: (SelectedUnit) -> Unit,
    onCompassOverlayChange: (Boolean) -> Unit,
    onLevelOverlayChange: (Boolean) -> Unit,
    onGrantCameraClick: () -> Unit,
    onSettingClick: () -> Unit,
    measureContent: @Composable (Modifier) -> Unit,
    compassContent: @Composable (Modifier) -> Unit,
    levelContent: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerContent = {
            MainDrawerContent(
                uiState = uiState,
                onLanguageChange = onLanguageChange,
                onUnitChange = onUnitChange,
                onCompassOverlayChange = onCompassOverlayChange,
                onLevelOverlayChange = onLevelOverlayChange,
                onSettingClick = {
                    scope.launch {
                        drawerState.snapTo(DrawerValue.Closed)
                        onSettingClick()
                    }
                },
            )
        },
        modifier = modifier,
        drawerState = drawerState,
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                MainTopBar(
                    strings = uiState.strings,
                    isDarkTheme = uiState.isDarkTheme,
                    onMenuClick = { scope.launch { drawerState.open() } },
                    onThemeToggleClick = onThemeToggleClick,
                )
            },
            bottomBar = {
                MainBottomBar(
                    strings = uiState.strings,
                    selectedTab = uiState.selectedTab,
                    onMeasureClick = onMeasureClick,
                    onCompassClick = onCompassClick,
                    onLevelClick = onLevelClick,
                )
            },
        ) { innerPadding ->
            MainTabContent(
                uiState = uiState,
                onGrantCameraClick = onGrantCameraClick,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                measureContent = measureContent,
                compassContent = compassContent,
                levelContent = levelContent,
            )
        }
    }
}

@Composable
private fun MainTopBar(
    strings: AppStrings,
    isDarkTheme: Boolean,
    onMenuClick: () -> Unit,
    onThemeToggleClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            )
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onMenuClick) {
            Icon(
                imageVector = Icons.Filled.Menu,
                contentDescription = strings.menuOpenDescription,
            )
        }
        Image(
            painter = painterResource(id = R.drawable.img_franken_concept),
            contentDescription = null,
            modifier = Modifier.size(36.dp),
        )
        Text(
            text = strings.appTitle,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp),
        )
        IconButton(onClick = onThemeToggleClick) {
            Image(
                painter = painterResource(
                    id = if (isDarkTheme) R.drawable.ic_theme_dark else R.drawable.ic_theme_light,
                ),
                contentDescription = if (isDarkTheme) {
                    strings.themeToggleToLightDescription
                } else {
                    strings.themeToggleToDarkDescription
                },
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

@Composable
private fun MainBottomBar(
    strings: AppStrings,
    selectedTab: MainTab,
    onMeasureClick: () -> Unit,
    onCompassClick: () -> Unit,
    onLevelClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationBar(modifier = modifier) {
        NavigationBarItem(
            selected = selectedTab == MainTab.MEASURE,
            onClick = onMeasureClick,
            icon = { Icon(imageVector = Icons.Filled.Straighten, contentDescription = null) },
            label = { Text(text = strings.tabMeasure) },
        )
        NavigationBarItem(
            selected = selectedTab == MainTab.COMPASS,
            onClick = onCompassClick,
            icon = { Icon(imageVector = Icons.Filled.Explore, contentDescription = null) },
            label = { Text(text = strings.tabCompass) },
        )
        NavigationBarItem(
            selected = selectedTab == MainTab.LEVEL,
            onClick = onLevelClick,
            icon = { Icon(imageVector = Icons.Filled.Adjust, contentDescription = null) },
            label = { Text(text = strings.tabLevel) },
        )
    }
}

@Composable
private fun MainTabContent(
    uiState: MainHomeUiState,
    onGrantCameraClick: () -> Unit,
    measureContent: @Composable (Modifier) -> Unit,
    compassContent: @Composable (Modifier) -> Unit,
    levelContent: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = uiState.strings
    when (uiState.selectedTab) {
        MainTab.MEASURE -> when {
            !uiState.cameraPermissionGranted -> NoticePanel(
                message = strings.cameraPermissionRationale,
                modifier = modifier,
                actionLabel = strings.grantPermissionButton,
                onActionClick = onGrantCameraClick,
            )
            uiState.arCoreSupport == ArCoreSupport.UNSUPPORTED -> NoticePanel(
                message = strings.arCoreUnsupported,
                modifier = modifier,
            )
            else -> measureContent(modifier)
        }
        MainTab.COMPASS -> if (uiState.sensorAvailability.compass) {
            compassContent(modifier)
        } else {
            NoticePanel(message = strings.sensorUnavailableCompass, modifier = modifier)
        }
        MainTab.LEVEL -> if (uiState.sensorAvailability.level) {
            levelContent(modifier)
        } else {
            NoticePanel(message = strings.sensorUnavailableLevel, modifier = modifier)
        }
    }
}

@Composable
private fun PlaceholderPanel(
    label: String,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun NoticePanel(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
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
private fun MainDrawerContent(
    uiState: MainHomeUiState,
    onLanguageChange: (SupportedLanguage) -> Unit,
    onUnitChange: (SelectedUnit) -> Unit,
    onCompassOverlayChange: (Boolean) -> Unit,
    onLevelOverlayChange: (Boolean) -> Unit,
    onSettingClick: () -> Unit,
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

    ModalDrawerSheet(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            Text(text = strings.drawerTitle, style = MaterialTheme.typography.titleLarge)

            DrawerSectionLabel(text = strings.languageLabel)
            languageOptions.forEach { (language, label) ->
                SelectableRow(
                    label = label,
                    selected = uiState.language == language,
                    onClick = { onLanguageChange(language) },
                )
            }

            DrawerSectionLabel(text = strings.unitLabel)
            unitOptions.forEach { (unit, label) ->
                SelectableRow(
                    label = label,
                    selected = uiState.unit == unit,
                    onClick = { onUnitChange(unit) },
                )
            }

            DrawerSectionLabel(text = strings.tabMeasure)
            SwitchRow(
                label = strings.overlayCompassToggle,
                checked = uiState.showCompassOverlay,
                onCheckedChange = onCompassOverlayChange,
            )
            SwitchRow(
                label = strings.overlayLevelToggle,
                checked = uiState.showLevelOverlay,
                onCheckedChange = onLevelOverlayChange,
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            DrawerNavRow(label = strings.drawerAllSettings, onClick = onSettingClick)
        }
    }
}

@Composable
private fun DrawerSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(top = 16.dp, bottom = 4.dp),
    )
}

@Composable
private fun DrawerNavRow(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = Icons.Filled.Settings, contentDescription = null)
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, onValueChange = onCheckedChange, role = Role.Switch),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = null)
    }
}

private fun previewUiState(): MainHomeUiState = MainHomeUiState(
    strings = MainHomeViewModel.defaultStrings,
    isLoading = false,
)

@Preview(name = "Portrait Dark", widthDp = 360, heightDp = 780)
@Composable
private fun MainHomeScreenPortraitPreview() {
    FrankenToolsTheme(darkTheme = true) {
        MainHomeScreen(
            uiState = previewUiState(),
            onMeasureClick = {},
            onCompassClick = {},
            onLevelClick = {},
            onThemeToggleClick = {},
            onLanguageChange = {},
            onUnitChange = {},
            onCompassOverlayChange = {},
            onLevelOverlayChange = {},
            onGrantCameraClick = {},
            onSettingClick = {},
            measureContent = { PlaceholderPanel(label = previewUiState().strings.tabMeasure, modifier = it) },
            compassContent = { PlaceholderPanel(label = previewUiState().strings.tabCompass, modifier = it) },
            levelContent = { PlaceholderPanel(label = previewUiState().strings.tabLevel, modifier = it) },
        )
    }
}

@Preview(name = "Landscape Light", widthDp = 780, heightDp = 360)
@Composable
private fun MainHomeScreenLandscapePreview() {
    FrankenToolsTheme(darkTheme = false) {
        MainHomeScreen(
            uiState = previewUiState().copy(themeMode = ThemeMode.LIGHT),
            onMeasureClick = {},
            onCompassClick = {},
            onLevelClick = {},
            onThemeToggleClick = {},
            onLanguageChange = {},
            onUnitChange = {},
            onCompassOverlayChange = {},
            onLevelOverlayChange = {},
            onGrantCameraClick = {},
            onSettingClick = {},
            measureContent = { PlaceholderPanel(label = previewUiState().strings.tabMeasure, modifier = it) },
            compassContent = { PlaceholderPanel(label = previewUiState().strings.tabCompass, modifier = it) },
            levelContent = { PlaceholderPanel(label = previewUiState().strings.tabLevel, modifier = it) },
        )
    }
}