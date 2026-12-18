package com.frankensosege.frankentools.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.frankensosege.frankentools.FrankenToolsApp
import com.frankensosege.frankentools.data.model.SelectedUnit
import com.frankensosege.frankentools.data.model.ThemeMode
import com.frankensosege.frankentools.data.preferences.AppSettings
import com.frankensosege.frankentools.data.preferences.SettingsPreferences
import com.frankensosege.frankentools.data.strings.AppStrings
import com.frankensosege.frankentools.data.strings.StringsRepository
import com.frankensosege.frankentools.data.strings.SupportedLanguage
import java.time.LocalTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.frankensosege.frankentools.measurement.ArCoreManager
import com.frankensosege.frankentools.measurement.ArCoreSupport
import com.frankensosege.frankentools.sensor.SensorAvailability
import com.frankensosege.frankentools.sensor.SensorRepository
import kotlinx.coroutines.Dispatchers

class MainHomeViewModel(
    private val settingsPreferences: SettingsPreferences,
    stringsRepository: StringsRepository,
    private val sensorRepository: SensorRepository,
    private val arCoreManager: ArCoreManager,
    private val currentHour: () -> Int = { LocalTime.now().hour },
) : ViewModel() {

    private val selectedTab = MutableStateFlow(MainTab.MEASURE)
    private val cameraPermissionGranted = MutableStateFlow(false)
    private val arCoreSupport = MutableStateFlow(ArCoreSupport.UNKNOWN)
    private val sensorAvailability = MutableStateFlow(SensorAvailability.Assumed)
    private val trueNorthPermissionDenied = MutableStateFlow(false)

    private val deviceState: Flow<DeviceState> = combine(
        cameraPermissionGranted,
        arCoreSupport,
        sensorAvailability,
        trueNorthPermissionDenied,
    ) { camera, arCore, sensors, denied ->
        DeviceState(camera, arCore, sensors, denied)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val settingsWithStrings: Flow<Pair<AppSettings, AppStrings>> =
        settingsPreferences.settings.flatMapLatest { settings ->
            stringsRepository.observeStrings(settings.language, defaultStrings)
                .map { strings -> settings to strings }
        }

    val uiState: StateFlow<MainHomeUiState> =
        combine(
            settingsWithStrings,
            selectedTab,
            deviceState,
        ) { (settings, strings), tab, device ->
            MainHomeUiState(
                strings = strings,
                isLoading = false,
                selectedTab = tab,
                themeMode = settings.themeMode ?: ThemeMode.fromHour(currentHour()),
                language = settings.language,
                unit = settings.unit,
                showCompassOverlay = settings.showCompassOverlay,
                showLevelOverlay = settings.showLevelOverlay,
                setupDone = settings.setupDone,
                cameraPermissionGranted = device.cameraPermissionGranted,
                arCoreSupport = device.arCoreSupport,
                sensorAvailability = device.sensorAvailability,
                trueNorthPermissionDenied = device.trueNorthPermissionDenied,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = MainHomeUiState(strings = defaultStrings),
        )

    init {
        viewModelScope.launch(Dispatchers.Default) {
            sensorAvailability.value = sensorRepository.checkAvailability()
            arCoreSupport.value = arCoreManager.checkSupport()
        }
    }

    fun onCameraPermissionResult(granted: Boolean) {
        cameraPermissionGranted.value = granted
    }

    fun onMeasureClick() {
        selectedTab.value = MainTab.MEASURE
    }

    fun onCompassClick() {
        selectedTab.value = MainTab.COMPASS
    }

    fun onLevelClick() {
        selectedTab.value = MainTab.LEVEL
    }

    fun onThemeToggleClick() {
        val next = if (uiState.value.isDarkTheme) ThemeMode.LIGHT else ThemeMode.DARK
        viewModelScope.launch { settingsPreferences.setThemeMode(next) }
    }

    fun onLanguageChange(language: SupportedLanguage) {
        viewModelScope.launch { settingsPreferences.setLanguage(language) }
    }

    fun onUnitChange(unit: SelectedUnit) {
        viewModelScope.launch { settingsPreferences.setUnit(unit) }
    }

    fun onCompassOverlayChange(show: Boolean) {
        viewModelScope.launch { settingsPreferences.setShowCompassOverlay(show) }
    }

    fun onLevelOverlayChange(show: Boolean) {
        viewModelScope.launch { settingsPreferences.setShowLevelOverlay(show) }
    }

    fun onTrueNorthChange(enabled: Boolean) {
        trueNorthPermissionDenied.value = false
        viewModelScope.launch { settingsPreferences.setTrueNorthEnabled(enabled) }
    }

    fun onTrueNorthPermissionResult(granted: Boolean) {
        if (granted) {
            onTrueNorthChange(true)
        } else {
            trueNorthPermissionDenied.value = true
            viewModelScope.launch { settingsPreferences.setTrueNorthEnabled(false) }
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as FrankenToolsApp
                MainHomeViewModel(
                    settingsPreferences = app.settingsPreferences,
                    stringsRepository = app.stringsRepository,
                    sensorRepository = SensorRepository(app),
                    arCoreManager = ArCoreManager(app),
                )
            }
        }

        val defaultStrings = AppStrings(
            appTitle = "프랑켄툴즈",
            tabMeasure = "측정",
            tabCompass = "나침반",
            tabLevel = "수평",
            menuOpenDescription = "메뉴 열기",
            themeToggleToLightDescription = "라이트 테마로 전환",
            themeToggleToDarkDescription = "다크 테마로 전환",
            drawerTitle = "설정",
            languageLabel = "언어",
            languageEnglish = "English",
            languageKorean = "한국어",
            languageJapanese = "日本語",
            languageChinese = "中文",
            unitLabel = "단위",
            unitMetric = "미터법",
            unitImperial = "야드법",
            overlayCompassToggle = "상단 방위 표시",
            overlayLevelToggle = "좌우 수평 표시",
            cameraPermissionRationale = "측정 기능을 사용하려면 카메라 권한이 필요합니다.",
            grantPermissionButton = "권한 허용",
            arCoreUnsupported = "이 기기는 ARCore를 지원하지 않아 측정 기능을 사용할 수 없습니다. 나침반과 수평계는 사용할 수 있습니다.",
            sensorUnavailableCompass = "이 기기에서는 나침반에 필요한 센서를 사용할 수 없습니다.",
            sensorUnavailableLevel = "이 기기에서는 수평계에 필요한 센서를 사용할 수 없습니다.",
            settingOpenSourceLicense = "오픈소스 라이선스",
            licenseScreenTitle = "오픈소스 라이선스",
            licenseTypeLabel = "라이선스",
            licenseBackDescription = "뒤로 가기",
            saveLocationNotice = "저장된 이미지는 앱 전용 폴더에 보관되며 갤러리에는 표시되지 않습니다. 앱을 삭제하면 함께 삭제됩니다.",
            drawerAllSettings = "전체 설정",
            trueNorthLabel = "진북 사용",
            trueNorthEnabled = "사용",
            trueNorthDisabled = "사용 안 함",
            calibrationButton = "나침반 보정",
            calibrationDialogTitle = "나침반 보정",
            calibrationDialogMessage = "기기를 들고 가로로 누운 8자(∞) 모양으로 천천히 여러 번 움직여 주세요. 철제 구조물, 자석, 스피커 등 자기장 간섭이 있는 곳에서는 멀리 떨어진 뒤 보정해 주세요.",
            calibrationDialogConfirm = "확인",
            levelToleranceLabel = "수평 허용 오차",
            qualityGuideTitle = "측정 품질 안내",
            qualityGoodDescription = "양호: 유효 깊이 정보가 충분하여 측정값을 신뢰할 수 있습니다.",
            qualityCautionDescription = "주의: 깊이 정보가 일부 부족하여 측정값에 오차가 클 수 있습니다.",
            qualityUnavailableDescription = "측정 불가: 유효한 깊이 정보가 부족하여 측정할 수 없습니다.",
            qualityLimitsNote = "반사·투명 표면, 검은색이거나 무늬 없는 표면, 강한 햇빛, 작은 물체, 가림, 원거리(약 0.5~5m 범위 밖)에서는 정확도가 떨어질 수 있습니다. 측정값은 참고용이며 모든 환경에서 ±1~2cm 정확도를 보장하지 않습니다.",
            saveAndStartButton = "저장하고 시작",
            compassDirectionN = "북",
            compassDirectionNe = "북동",
            compassDirectionE = "동",
            compassDirectionSe = "남동",
            compassDirectionS = "남",
            compassDirectionSw = "남서",
            compassDirectionW = "서",
            compassDirectionNw = "북서",
            compassModeMagnetic = "자기 북쪽",
            compassModeTrue = "진북",
            compassInterferenceWarning = "자기장 간섭이 감지되었습니다. 금속·자석·스피커에서 멀리 떨어진 뒤 보정해 주세요.",
            compassAccuracyLowWarning = "센서 정확도가 낮습니다. 나침반 보정을 진행해 주세요.",
            trueNorthPermissionDenied = "위치 권한이 거부되어 진북을 사용할 수 없습니다. 자기 북쪽 기준으로 표시합니다.",
            trueNorthLocationUnavailable = "위치를 확인할 수 없어 자기 북쪽 기준으로 표시합니다.",
            levelStatusLevel = "수평입니다",
            levelStatusTilted = "기울어져 있습니다",
            levelRollLabel = "좌우 기울기(Roll)",
            levelPitchLabel = "앞뒤 기울기(Pitch)",
            measureArPreparing = "AR 준비 중입니다…",
            measureArInstallRequired = "측정 기능을 사용하려면 Google Play 서비스 AR(ARCore) 설치가 필요합니다. 설치 후 다시 시도해 주세요.",
            measureArSessionError = "AR 세션을 시작할 수 없습니다. 카메라를 사용 중인 다른 앱을 종료한 뒤 다시 시도해 주세요.",
            measureArRetryButton = "다시 시도",
            measureDepthUnsupported = "이 기기는 깊이(Depth) 기능을 지원하지 않아 거리·치수 측정이 제한됩니다.",
            measureTapHint = "측정할 사물을 터치해 주세요.",
            measureProcessing = "측정 중입니다. 기기를 잠시 고정해 주세요…",
            measureNoTarget = "대상을 찾지 못했습니다. 사물의 다른 지점을 터치해 주세요.",
            measureDepthNotReady = "깊이 정보를 준비하지 못했습니다. 기기를 천천히 좌우로 움직인 뒤 다시 터치해 주세요.",
            measureClearButton = "선택 해제",
            measureDistanceRepresentative = "대표 거리",
            measureDistanceSurface = "표면 거리",
            measureDistanceCenter = "중심 거리",
            measureWidth = "가로",
            measureHeight = "세로",
            measureDepthSize = "깊이",
            qualityGoodLabel = "양호",
            qualityCautionLabel = "주의",
            qualityUnmeasurableLabel = "측정 불가",
            qualityReasonTooFewPoints = "깊이 점이 너무 적습니다.",
            qualityReasonLowValidRatio = "유효한 깊이 비율이 너무 낮습니다.",
            qualityReasonOutOfRange = "측정 가능 거리(0.5~5m)를 벗어났습니다.",
            qualityReasonModerateValidRatio = "깊이 정보가 일부 비어 있습니다.",
            qualityReasonModeratePointCount = "깊이 점이 많지 않습니다. 조금 더 가까이에서 측정해 보세요.",
            qualityReasonHighDispersion = "깊이 값의 편차가 큽니다.",
            measureSingleViewNotice = "한 시점 측정이므로 보이지 않는 뒷면은 깊이에 포함되지 않습니다.",
        )
    }
}

private data class DeviceState(
    val cameraPermissionGranted: Boolean,
    val arCoreSupport: ArCoreSupport,
    val sensorAvailability: SensorAvailability,
    val trueNorthPermissionDenied: Boolean,
)