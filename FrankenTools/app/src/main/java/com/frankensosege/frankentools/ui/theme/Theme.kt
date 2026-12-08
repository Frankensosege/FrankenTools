package com.frankensosege.frankentools.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val FrankenDarkColorScheme = darkColorScheme(
    primary = Mint,
    onPrimary = SlateTealDeep,
    secondary = AmberDeep,
    onSecondary = SlateTealDeep,
    tertiary = MintLight,
    onTertiary = SlateTealDeep,
    background = SlateTealDeep,
    onBackground = OnDark,
    surface = SlateTeal,
    onSurface = OnDark,
    surfaceVariant = SlateTealVariant,
    onSurfaceVariant = OnDarkMuted,
    outline = OnDarkMuted,
    error = SignalRed,
    onError = SlateTealDeep,
)

private val FrankenLightColorScheme = lightColorScheme(
    primary = MintDeep,
    onPrimary = Color.White,
    secondary = AmberDeep,
    onSecondary = Color.White,
    tertiary = TealDeep,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = SlateTealDeep,
    surface = LightSurface,
    onSurface = SlateTealDeep,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceMuted,
    outline = LightOnSurfaceMuted,
    error = SignalRedDeep,
    onError = Color.White,
)

@Composable
fun FrankenToolsTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) FrankenDarkColorScheme else FrankenLightColorScheme,
        typography = Typography,
        content = content,
    )
}