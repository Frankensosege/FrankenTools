package com.frankensosege.frankentools.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.frankensosege.frankentools.data.model.OpenSourceLicenses
import com.frankensosege.frankentools.data.model.SelectedUnit
import com.frankensosege.frankentools.data.strings.SupportedLanguage
import com.frankensosege.frankentools.ui.home.MainHomeScreen
import com.frankensosege.frankentools.ui.home.MainHomeUiState
import com.frankensosege.frankentools.ui.setting.OpenSourceLicenseScreen
import com.frankensosege.frankentools.ui.setting.SettingScreen
import com.frankensosege.frankentools.ui.setting.SettingViewModel

object FrankenToolsRoutes {
    const val HOME = "home"
    const val SETTING = "setting"
    const val LICENSE = "license"
}

@Composable
fun FrankenToolsNavHost(
    homeUiState: MainHomeUiState,
    startDestination: String,
    onMeasureClick: () -> Unit,
    onCompassClick: () -> Unit,
    onLevelClick: () -> Unit,
    onThemeToggleClick: () -> Unit,
    onLanguageChange: (SupportedLanguage) -> Unit,
    onUnitChange: (SelectedUnit) -> Unit,
    onCompassOverlayChange: (Boolean) -> Unit,
    onLevelOverlayChange: (Boolean) -> Unit,
    onGrantCameraClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
    ) {
        composable(FrankenToolsRoutes.HOME) {
            MainHomeScreen(
                uiState = homeUiState,
                onMeasureClick = onMeasureClick,
                onCompassClick = onCompassClick,
                onLevelClick = onLevelClick,
                onThemeToggleClick = onThemeToggleClick,
                onLanguageChange = onLanguageChange,
                onUnitChange = onUnitChange,
                onCompassOverlayChange = onCompassOverlayChange,
                onLevelOverlayChange = onLevelOverlayChange,
                onGrantCameraClick = onGrantCameraClick,
                onSettingClick = { navController.navigate(FrankenToolsRoutes.SETTING) },
            )
        }
        composable(FrankenToolsRoutes.SETTING) {
            SettingRoute(
                onBackClick = { navController.popBackStack() },
                onLicenseClick = { navController.navigate(FrankenToolsRoutes.LICENSE) },
                onSetupSaved = {
                    navController.navigate(FrankenToolsRoutes.HOME) {
                        popUpTo(FrankenToolsRoutes.SETTING) { inclusive = true }
                    }
                },
            )
        }
        composable(FrankenToolsRoutes.LICENSE) {
            OpenSourceLicenseScreen(
                strings = homeUiState.strings,
                licenses = OpenSourceLicenses.items,
                onBackClick = { navController.popBackStack() },
            )
        }
    }
}

@Composable
private fun SettingRoute(
    onBackClick: () -> Unit,
    onLicenseClick: () -> Unit,
    onSetupSaved: () -> Unit,
    modifier: Modifier = Modifier,
    settingViewModel: SettingViewModel = viewModel(factory = SettingViewModel.Factory),
) {
    val settingState by settingViewModel.uiState.collectAsStateWithLifecycle()

    SettingScreen(
        uiState = settingState,
        onBackClick = onBackClick,
        onLanguageChange = settingViewModel::onLanguageChange,
        onUnitChange = settingViewModel::onUnitChange,
        onTrueNorthChange = settingViewModel::onTrueNorthChange,
        onLevelToleranceChange = settingViewModel::onLevelToleranceChange,
        onLicenseClick = onLicenseClick,
        onStartClick = { settingViewModel.onSaveAndStartClick(onSetupSaved) },
        modifier = modifier,
    )
}