package com.frankensosege.frankentools.data.strings

object StringsSeed {

    fun entities(): List<StringEntity> = buildList {
        SupportedLanguage.entries.forEach { language ->
            textsOf(language).forEach { (key, text) ->
                add(StringEntity(language = language.code, stringKey = key.name, text = text))
            }
        }
    }

    internal fun textsOf(language: SupportedLanguage): Map<StringKey, String> = when (language) {
        SupportedLanguage.KOREAN -> korean
        SupportedLanguage.ENGLISH -> english
        SupportedLanguage.JAPANESE -> japanese
        SupportedLanguage.CHINESE -> chinese
    }

    private val korean = mapOf(
        StringKey.APP_TITLE to "프랑켄툴즈",
        StringKey.TAB_MEASURE to "측정",
        StringKey.TAB_COMPASS to "나침반",
        StringKey.TAB_LEVEL to "수평",
        StringKey.MENU_OPEN_DESCRIPTION to "메뉴 열기",
        StringKey.THEME_TOGGLE_TO_LIGHT_DESCRIPTION to "라이트 테마로 전환",
        StringKey.THEME_TOGGLE_TO_DARK_DESCRIPTION to "다크 테마로 전환",
        StringKey.DRAWER_TITLE to "설정",
        StringKey.LANGUAGE_LABEL to "언어",
        StringKey.LANGUAGE_ENGLISH to "English",
        StringKey.LANGUAGE_KOREAN to "한국어",
        StringKey.LANGUAGE_JAPANESE to "日本語",
        StringKey.LANGUAGE_CHINESE to "中文",
        StringKey.UNIT_LABEL to "단위",
        StringKey.UNIT_METRIC to "미터법",
        StringKey.UNIT_IMPERIAL to "야드법",
        StringKey.OVERLAY_COMPASS_TOGGLE to "상단 방위 표시",
        StringKey.OVERLAY_LEVEL_TOGGLE to "좌우 수평 표시",
        StringKey.CAMERA_PERMISSION_RATIONALE to "측정 기능을 사용하려면 카메라 권한이 필요합니다.",
        StringKey.GRANT_PERMISSION_BUTTON to "권한 허용",
        StringKey.AR_CORE_UNSUPPORTED to "이 기기는 ARCore를 지원하지 않아 측정 기능을 사용할 수 없습니다. 나침반과 수평계는 사용할 수 있습니다.",
        StringKey.SENSOR_UNAVAILABLE_COMPASS to "이 기기에서는 나침반에 필요한 센서를 사용할 수 없습니다.",
        StringKey.SENSOR_UNAVAILABLE_LEVEL to "이 기기에서는 수평계에 필요한 센서를 사용할 수 없습니다.",
        StringKey.SETTING_OPEN_SOURCE_LICENSE to "오픈소스 라이선스",
        StringKey.LICENSE_SCREEN_TITLE to "오픈소스 라이선스",
        StringKey.LICENSE_TYPE_LABEL to "라이선스",
        StringKey.LICENSE_BACK_DESCRIPTION to "뒤로 가기",
        StringKey.SAVE_LOCATION_NOTICE to "저장된 이미지는 앱 전용 폴더에 보관되며 갤러리에는 표시되지 않습니다. 앱을 삭제하면 함께 삭제됩니다.",
    )

    private val english = mapOf(
        StringKey.APP_TITLE to "Franken Tools",
        StringKey.TAB_MEASURE to "Measure",
        StringKey.TAB_COMPASS to "Compass",
        StringKey.TAB_LEVEL to "Level",
        StringKey.MENU_OPEN_DESCRIPTION to "Open menu",
        StringKey.THEME_TOGGLE_TO_LIGHT_DESCRIPTION to "Switch to light theme",
        StringKey.THEME_TOGGLE_TO_DARK_DESCRIPTION to "Switch to dark theme",
        StringKey.DRAWER_TITLE to "Settings",
        StringKey.LANGUAGE_LABEL to "Language",
        StringKey.LANGUAGE_ENGLISH to "English",
        StringKey.LANGUAGE_KOREAN to "한국어",
        StringKey.LANGUAGE_JAPANESE to "日本語",
        StringKey.LANGUAGE_CHINESE to "中文",
        StringKey.UNIT_LABEL to "Unit",
        StringKey.UNIT_METRIC to "Metric",
        StringKey.UNIT_IMPERIAL to "Imperial (yd)",
        StringKey.OVERLAY_COMPASS_TOGGLE to "Show compass heading",
        StringKey.OVERLAY_LEVEL_TOGGLE to "Show level indicators",
        StringKey.CAMERA_PERMISSION_RATIONALE to "Camera permission is required to use measurement.",
        StringKey.GRANT_PERMISSION_BUTTON to "Grant permission",
        StringKey.AR_CORE_UNSUPPORTED to "This device does not support ARCore, so measurement is unavailable. Compass and level can still be used.",
        StringKey.SENSOR_UNAVAILABLE_COMPASS to "The sensors required for the compass are not available on this device.",
        StringKey.SENSOR_UNAVAILABLE_LEVEL to "The sensors required for the level are not available on this device.",
        StringKey.SETTING_OPEN_SOURCE_LICENSE to "Open Source Licenses",
        StringKey.LICENSE_SCREEN_TITLE to "Open Source Licenses",
        StringKey.LICENSE_TYPE_LABEL to "License",
        StringKey.LICENSE_BACK_DESCRIPTION to "Back",
        StringKey.SAVE_LOCATION_NOTICE to "Saved images are kept in the app's private folder and are not shown in the gallery. They are deleted when the app is uninstalled.",
    )

    private val japanese = mapOf(
        StringKey.APP_TITLE to "フランケンツールズ",
        StringKey.TAB_MEASURE to "測定",
        StringKey.TAB_COMPASS to "コンパス",
        StringKey.TAB_LEVEL to "水平",
        StringKey.MENU_OPEN_DESCRIPTION to "メニューを開く",
        StringKey.THEME_TOGGLE_TO_LIGHT_DESCRIPTION to "ライトテーマに切り替え",
        StringKey.THEME_TOGGLE_TO_DARK_DESCRIPTION to "ダークテーマに切り替え",
        StringKey.DRAWER_TITLE to "設定",
        StringKey.LANGUAGE_LABEL to "言語",
        StringKey.LANGUAGE_ENGLISH to "English",
        StringKey.LANGUAGE_KOREAN to "한국어",
        StringKey.LANGUAGE_JAPANESE to "日本語",
        StringKey.LANGUAGE_CHINESE to "中文",
        StringKey.UNIT_LABEL to "単位",
        StringKey.UNIT_METRIC to "メートル法",
        StringKey.UNIT_IMPERIAL to "ヤード・ポンド法",
        StringKey.OVERLAY_COMPASS_TOGGLE to "上部の方位を表示",
        StringKey.OVERLAY_LEVEL_TOGGLE to "左右の水平を表示",
        StringKey.CAMERA_PERMISSION_RATIONALE to "測定機能を使用するにはカメラの権限が必要です。",
        StringKey.GRANT_PERMISSION_BUTTON to "権限を許可",
        StringKey.AR_CORE_UNSUPPORTED to "この端末はARCoreに対応していないため、測定機能は使用できません。コンパスと水平器は使用できます。",
        StringKey.SENSOR_UNAVAILABLE_COMPASS to "この端末ではコンパスに必要なセンサーを使用できません。",
        StringKey.SENSOR_UNAVAILABLE_LEVEL to "この端末では水平器に必要なセンサーを使用できません。",
        StringKey.SETTING_OPEN_SOURCE_LICENSE to "オープンソースライセンス",
        StringKey.LICENSE_SCREEN_TITLE to "オープンソースライセンス",
        StringKey.LICENSE_TYPE_LABEL to "ライセンス",
        StringKey.LICENSE_BACK_DESCRIPTION to "戻る",
        StringKey.SAVE_LOCATION_NOTICE to "保存した画像はアプリ専用フォルダに保存され、ギャラリーには表示されません。アプリを削除すると一緒に削除されます。",
    )

    private val chinese = mapOf(
        StringKey.APP_TITLE to "弗兰肯工具",
        StringKey.TAB_MEASURE to "测量",
        StringKey.TAB_COMPASS to "指南针",
        StringKey.TAB_LEVEL to "水平",
        StringKey.MENU_OPEN_DESCRIPTION to "打开菜单",
        StringKey.THEME_TOGGLE_TO_LIGHT_DESCRIPTION to "切换到浅色主题",
        StringKey.THEME_TOGGLE_TO_DARK_DESCRIPTION to "切换到深色主题",
        StringKey.DRAWER_TITLE to "设置",
        StringKey.LANGUAGE_LABEL to "语言",
        StringKey.LANGUAGE_ENGLISH to "English",
        StringKey.LANGUAGE_KOREAN to "한국어",
        StringKey.LANGUAGE_JAPANESE to "日本語",
        StringKey.LANGUAGE_CHINESE to "中文",
        StringKey.UNIT_LABEL to "单位",
        StringKey.UNIT_METRIC to "公制",
        StringKey.UNIT_IMPERIAL to "英制",
        StringKey.OVERLAY_COMPASS_TOGGLE to "显示顶部方位",
        StringKey.OVERLAY_LEVEL_TOGGLE to "显示左右水平",
        StringKey.CAMERA_PERMISSION_RATIONALE to "使用测量功能需要相机权限。",
        StringKey.GRANT_PERMISSION_BUTTON to "允许权限",
        StringKey.AR_CORE_UNSUPPORTED to "此设备不支持 ARCore，无法使用测量功能。指南针和水平仪仍可使用。",
        StringKey.SENSOR_UNAVAILABLE_COMPASS to "此设备没有指南针所需的传感器。",
        StringKey.SENSOR_UNAVAILABLE_LEVEL to "此设备没有水平仪所需的传感器。",
        StringKey.SETTING_OPEN_SOURCE_LICENSE to "开源许可",
        StringKey.LICENSE_SCREEN_TITLE to "开源许可",
        StringKey.LICENSE_TYPE_LABEL to "许可证",
        StringKey.LICENSE_BACK_DESCRIPTION to "返回",
        StringKey.SAVE_LOCATION_NOTICE to "已保存的图片存放在应用专用文件夹中，不会显示在相册中，卸载应用后会一并删除。",
    )
}