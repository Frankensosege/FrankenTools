package com.frankensosege.frankentools.data.strings

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class StringsRepository(private val stringsDao: StringsDao) {

    fun observeStrings(language: SupportedLanguage, fallback: AppStrings): Flow<AppStrings> =
        stringsDao.observeByLanguage(language.code).map { rows ->
            rows.associate { it.stringKey to it.text }.toAppStrings(fallback)
        }

    suspend fun seed() {
        stringsDao.upsertAll(StringsSeed.entities())
    }
}

private fun Map<String, String>.toAppStrings(fallback: AppStrings): AppStrings {
    fun text(key: StringKey, default: String): String = this[key.name] ?: default

    return AppStrings(
        appTitle = text(StringKey.APP_TITLE, fallback.appTitle),
        tabMeasure = text(StringKey.TAB_MEASURE, fallback.tabMeasure),
        tabCompass = text(StringKey.TAB_COMPASS, fallback.tabCompass),
        tabLevel = text(StringKey.TAB_LEVEL, fallback.tabLevel),
        menuOpenDescription = text(StringKey.MENU_OPEN_DESCRIPTION, fallback.menuOpenDescription),
        themeToggleToLightDescription = text(StringKey.THEME_TOGGLE_TO_LIGHT_DESCRIPTION, fallback.themeToggleToLightDescription),
        themeToggleToDarkDescription = text(StringKey.THEME_TOGGLE_TO_DARK_DESCRIPTION, fallback.themeToggleToDarkDescription),
        drawerTitle = text(StringKey.DRAWER_TITLE, fallback.drawerTitle),
        languageLabel = text(StringKey.LANGUAGE_LABEL, fallback.languageLabel),
        languageEnglish = text(StringKey.LANGUAGE_ENGLISH, fallback.languageEnglish),
        languageKorean = text(StringKey.LANGUAGE_KOREAN, fallback.languageKorean),
        languageJapanese = text(StringKey.LANGUAGE_JAPANESE, fallback.languageJapanese),
        languageChinese = text(StringKey.LANGUAGE_CHINESE, fallback.languageChinese),
        unitLabel = text(StringKey.UNIT_LABEL, fallback.unitLabel),
        unitMetric = text(StringKey.UNIT_METRIC, fallback.unitMetric),
        unitImperial = text(StringKey.UNIT_IMPERIAL, fallback.unitImperial),
        overlayCompassToggle = text(StringKey.OVERLAY_COMPASS_TOGGLE, fallback.overlayCompassToggle),
        overlayLevelToggle = text(StringKey.OVERLAY_LEVEL_TOGGLE, fallback.overlayLevelToggle),
        cameraPermissionRationale = text(StringKey.CAMERA_PERMISSION_RATIONALE, fallback.cameraPermissionRationale),
        grantPermissionButton = text(StringKey.GRANT_PERMISSION_BUTTON, fallback.grantPermissionButton),
        arCoreUnsupported = text(StringKey.AR_CORE_UNSUPPORTED, fallback.arCoreUnsupported),
        sensorUnavailableCompass = text(StringKey.SENSOR_UNAVAILABLE_COMPASS, fallback.sensorUnavailableCompass),
        sensorUnavailableLevel = text(StringKey.SENSOR_UNAVAILABLE_LEVEL, fallback.sensorUnavailableLevel),
        settingOpenSourceLicense = text(StringKey.SETTING_OPEN_SOURCE_LICENSE, fallback.settingOpenSourceLicense),
        licenseScreenTitle = text(StringKey.LICENSE_SCREEN_TITLE, fallback.licenseScreenTitle),
        licenseTypeLabel = text(StringKey.LICENSE_TYPE_LABEL, fallback.licenseTypeLabel),
        licenseBackDescription = text(StringKey.LICENSE_BACK_DESCRIPTION, fallback.licenseBackDescription),
        saveLocationNotice = text(StringKey.SAVE_LOCATION_NOTICE, fallback.saveLocationNotice),
        drawerAllSettings = text(StringKey.DRAWER_ALL_SETTINGS, fallback.drawerAllSettings),
        trueNorthLabel = text(StringKey.TRUE_NORTH_LABEL, fallback.trueNorthLabel),
        trueNorthEnabled = text(StringKey.TRUE_NORTH_ENABLED, fallback.trueNorthEnabled),
        trueNorthDisabled = text(StringKey.TRUE_NORTH_DISABLED, fallback.trueNorthDisabled),
        calibrationButton = text(StringKey.CALIBRATION_BUTTON, fallback.calibrationButton),
        calibrationDialogTitle = text(StringKey.CALIBRATION_DIALOG_TITLE, fallback.calibrationDialogTitle),
        calibrationDialogMessage = text(StringKey.CALIBRATION_DIALOG_MESSAGE, fallback.calibrationDialogMessage),
        calibrationDialogConfirm = text(StringKey.CALIBRATION_DIALOG_CONFIRM, fallback.calibrationDialogConfirm),
        levelToleranceLabel = text(StringKey.LEVEL_TOLERANCE_LABEL, fallback.levelToleranceLabel),
        qualityGuideTitle = text(StringKey.QUALITY_GUIDE_TITLE, fallback.qualityGuideTitle),
        qualityGoodDescription = text(StringKey.QUALITY_GOOD_DESCRIPTION, fallback.qualityGoodDescription),
        qualityCautionDescription = text(StringKey.QUALITY_CAUTION_DESCRIPTION, fallback.qualityCautionDescription),
        qualityUnavailableDescription = text(StringKey.QUALITY_UNAVAILABLE_DESCRIPTION, fallback.qualityUnavailableDescription),
        qualityLimitsNote = text(StringKey.QUALITY_LIMITS_NOTE, fallback.qualityLimitsNote),
        saveAndStartButton = text(StringKey.SAVE_AND_START_BUTTON, fallback.saveAndStartButton),
        compassDirectionN = text(StringKey.COMPASS_DIRECTION_N, fallback.compassDirectionN),
        compassDirectionNe = text(StringKey.COMPASS_DIRECTION_NE, fallback.compassDirectionNe),
        compassDirectionE = text(StringKey.COMPASS_DIRECTION_E, fallback.compassDirectionE),
        compassDirectionSe = text(StringKey.COMPASS_DIRECTION_SE, fallback.compassDirectionSe),
        compassDirectionS = text(StringKey.COMPASS_DIRECTION_S, fallback.compassDirectionS),
        compassDirectionSw = text(StringKey.COMPASS_DIRECTION_SW, fallback.compassDirectionSw),
        compassDirectionW = text(StringKey.COMPASS_DIRECTION_W, fallback.compassDirectionW),
        compassDirectionNw = text(StringKey.COMPASS_DIRECTION_NW, fallback.compassDirectionNw),
        compassModeMagnetic = text(StringKey.COMPASS_MODE_MAGNETIC, fallback.compassModeMagnetic),
        compassModeTrue = text(StringKey.COMPASS_MODE_TRUE, fallback.compassModeTrue),
        compassInterferenceWarning = text(StringKey.COMPASS_INTERFERENCE_WARNING, fallback.compassInterferenceWarning),
        compassAccuracyLowWarning = text(StringKey.COMPASS_ACCURACY_LOW_WARNING, fallback.compassAccuracyLowWarning),
        trueNorthPermissionDenied = text(StringKey.TRUE_NORTH_PERMISSION_DENIED, fallback.trueNorthPermissionDenied),
        trueNorthLocationUnavailable = text(StringKey.TRUE_NORTH_LOCATION_UNAVAILABLE, fallback.trueNorthLocationUnavailable),
        levelStatusLevel = text(StringKey.LEVEL_STATUS_LEVEL, fallback.levelStatusLevel),
        levelStatusTilted = text(StringKey.LEVEL_STATUS_TILTED, fallback.levelStatusTilted),
        levelRollLabel = text(StringKey.LEVEL_ROLL_LABEL, fallback.levelRollLabel),
        levelPitchLabel = text(StringKey.LEVEL_PITCH_LABEL, fallback.levelPitchLabel),
        measureArPreparing = text(StringKey.MEASURE_AR_PREPARING, fallback.measureArPreparing),
        measureArInstallRequired = text(StringKey.MEASURE_AR_INSTALL_REQUIRED, fallback.measureArInstallRequired),
        measureArSessionError = text(StringKey.MEASURE_AR_SESSION_ERROR, fallback.measureArSessionError),
        measureArRetryButton = text(StringKey.MEASURE_AR_RETRY_BUTTON, fallback.measureArRetryButton),
        measureDepthUnsupported = text(StringKey.MEASURE_DEPTH_UNSUPPORTED, fallback.measureDepthUnsupported),
        measureTapHint = text(StringKey.MEASURE_TAP_HINT, fallback.measureTapHint),
        measureProcessing = text(StringKey.MEASURE_PROCESSING, fallback.measureProcessing),
        measureNoTarget = text(StringKey.MEASURE_NO_TARGET, fallback.measureNoTarget),
        measureDepthNotReady = text(StringKey.MEASURE_DEPTH_NOT_READY, fallback.measureDepthNotReady),
        measureClearButton = text(StringKey.MEASURE_CLEAR_BUTTON, fallback.measureClearButton),
        measureDistanceRepresentative = text(StringKey.MEASURE_DISTANCE_REPRESENTATIVE, fallback.measureDistanceRepresentative),
        measureDistanceSurface = text(StringKey.MEASURE_DISTANCE_SURFACE, fallback.measureDistanceSurface),
        measureDistanceCenter = text(StringKey.MEASURE_DISTANCE_CENTER, fallback.measureDistanceCenter),
        measureWidth = text(StringKey.MEASURE_WIDTH, fallback.measureWidth),
        measureHeight = text(StringKey.MEASURE_HEIGHT, fallback.measureHeight),
        measureDepthSize = text(StringKey.MEASURE_DEPTH_SIZE, fallback.measureDepthSize),
        qualityGoodLabel = text(StringKey.QUALITY_GOOD_LABEL, fallback.qualityGoodLabel),
        qualityCautionLabel = text(StringKey.QUALITY_CAUTION_LABEL, fallback.qualityCautionLabel),
        qualityUnmeasurableLabel = text(StringKey.QUALITY_UNMEASURABLE_LABEL, fallback.qualityUnmeasurableLabel),
        qualityReasonTooFewPoints = text(StringKey.QUALITY_REASON_TOO_FEW_POINTS, fallback.qualityReasonTooFewPoints),
        qualityReasonLowValidRatio = text(StringKey.QUALITY_REASON_LOW_VALID_RATIO, fallback.qualityReasonLowValidRatio),
        qualityReasonOutOfRange = text(StringKey.QUALITY_REASON_OUT_OF_RANGE, fallback.qualityReasonOutOfRange),
        qualityReasonModerateValidRatio = text(StringKey.QUALITY_REASON_MODERATE_VALID_RATIO, fallback.qualityReasonModerateValidRatio),
        qualityReasonModeratePointCount = text(StringKey.QUALITY_REASON_MODERATE_POINT_COUNT, fallback.qualityReasonModeratePointCount),
        qualityReasonHighDispersion = text(StringKey.QUALITY_REASON_HIGH_DISPERSION, fallback.qualityReasonHighDispersion),
        measureSingleViewNotice = text(StringKey.MEASURE_SINGLE_VIEW_NOTICE, fallback.measureSingleViewNotice),
    )
}