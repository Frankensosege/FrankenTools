package com.frankensosege.frankentools.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.material3.ColorScheme

// 기반 색상 (UI-UX 1-2: 다크 슬레이트/다크 틸)
val SlateTealDeep = Color(0xFF0B161A)
val SlateTeal = Color(0xFF12262E)
val SlateTealVariant = Color(0xFF1B3640)

// 포인트 색상 (민트/시안, 앰버)
val Mint = Color(0xFF26E6C8)
val MintLight = Color(0xFF4EF2D8)
val Amber = Color(0xFFFFB830)

// 라이트 테마 전용 (다크 포인트 색상을 라이트 배경 대비 4.5:1 이상으로 조정한 값)
val MintDeep = Color(0xFF007F6E)
val TealDeep = Color(0xFF00796B)
val AmberDeep = Color(0xFFA15F00)
val SignalRedDeep = Color(0xFFD32F2F)
val LightBackground = Color(0xFFF3F8F8)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE1ECEB)
val LightOnSurfaceMuted = Color(0xFF4A6366)


// 텍스트 및 경고
val OnDark = Color(0xFFE6F2F0)
val OnDarkMuted = Color(0xFF9DB4B3)
val SignalRed = Color(0xFFFF6B6B)

val ColorScheme.qualityGood: Color get() = primary
val ColorScheme.qualityCaution: Color get() = secondary
val ColorScheme.qualityUnavailable: Color get() = error