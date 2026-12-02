package com.frankensosege.frankentools.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val FrankenDarkColorScheme = darkColorScheme(
    primary = Mint,
    onPrimary = SlateTealDeep,
    secondary = Amber,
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

@Composable
fun FrankenToolsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FrankenDarkColorScheme,
        typography = Typography,
        content = content,
    )
}