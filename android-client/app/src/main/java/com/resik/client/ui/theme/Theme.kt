package com.resik.client.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ResikColorScheme = darkColorScheme(
    primary = GreenPrimary,
    onPrimary = BgWhite,
    primaryContainer = GopayBlueSoft,
    onPrimaryContainer = BgWhite,
    secondary = GreenLight,
    onSecondary = CanvasTop,
    secondaryContainer = GreenMint,
    onSecondaryContainer = GreenLight,
    background = CanvasTop,
    onBackground = TextPrimary,
    surface = ObsidianCard,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurface2,
    onSurfaceVariant = TextSecondary,
    outline = BorderLight,
    error = RedLogout,
    onError = BgWhite,
)

@Composable
fun ResikTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ResikColorScheme,
        typography = ResikTypography,
        content = content,
    )
}
