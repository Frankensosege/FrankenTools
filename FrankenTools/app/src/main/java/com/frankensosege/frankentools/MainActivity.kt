package com.frankensosege.frankentools

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.frankensosege.frankentools.ui.home.MainHomeViewModel
import com.frankensosege.frankentools.ui.navigation.FrankenToolsNavHost
import com.frankensosege.frankentools.ui.navigation.FrankenToolsRoutes
import com.frankensosege.frankentools.ui.theme.FrankenToolsTheme
import com.frankensosege.frankentools.utils.PermissionCoordinator

class MainActivity : ComponentActivity() {

    private val viewModel: MainHomeViewModel by viewModels { MainHomeViewModel.Factory }

    private var cameraPermissionRequested = false

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onCameraPermissionResult(granted)
    }

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onTrueNorthPermissionResult(granted)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val isDarkTheme = uiState.isDarkTheme

            DisposableEffect(isDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { isDarkTheme },
                    navigationBarStyle = SystemBarStyle.auto(LIGHT_SCRIM, DARK_SCRIM) { isDarkTheme },
                )
                onDispose {}
            }

            FrankenToolsTheme(darkTheme = isDarkTheme) {
                if (uiState.isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                    )
                } else {
                    val startDestination = remember {
                        if (uiState.setupDone) FrankenToolsRoutes.HOME else FrankenToolsRoutes.SETTING
                    }
                    FrankenToolsNavHost(
                        homeUiState = uiState,
                        startDestination = startDestination,
                        onMeasureClick = viewModel::onMeasureClick,
                        onCompassClick = viewModel::onCompassClick,
                        onLevelClick = viewModel::onLevelClick,
                        onThemeToggleClick = viewModel::onThemeToggleClick,
                        onLanguageChange = viewModel::onLanguageChange,
                        onUnitChange = viewModel::onUnitChange,
                        onCompassOverlayChange = viewModel::onCompassOverlayChange,
                        onLevelOverlayChange = viewModel::onLevelOverlayChange,
                        onGrantCameraClick = ::requestCameraPermission,
                        onTrueNorthChange = ::onTrueNorthChange,
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onCameraPermissionResult(
            PermissionCoordinator.isGranted(this, PermissionCoordinator.CAMERA),
        )
    }

    private fun onTrueNorthChange(enabled: Boolean) {
        when {
            !enabled -> viewModel.onTrueNorthChange(false)
            PermissionCoordinator.isGranted(this, PermissionCoordinator.COARSE_LOCATION) ->
                viewModel.onTrueNorthChange(true)
            else -> locationPermissionLauncher.launch(PermissionCoordinator.COARSE_LOCATION)
        }
    }

    private fun requestCameraPermission() {
        val blocked = cameraPermissionRequested &&
                !shouldShowRequestPermissionRationale(PermissionCoordinator.CAMERA)
        if (blocked) {
            openAppSettings()
        } else {
            cameraPermissionRequested = true
            cameraPermissionLauncher.launch(PermissionCoordinator.CAMERA)
        }
    }

    private fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
        }
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }

    private companion object {
        val LIGHT_SCRIM = Color.argb(0xE6, 0xFF, 0xFF, 0xFF)
        val DARK_SCRIM = Color.argb(0x80, 0x1B, 0x1B, 0x1B)
    }
}