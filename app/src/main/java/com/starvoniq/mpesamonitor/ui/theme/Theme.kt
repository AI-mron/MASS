package com.starvoniq.mpesamonitor.ui.theme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
private val AppColorScheme = lightColorScheme(
    primary = GreenPrimary, onPrimary = GreenOnPrimary,
    primaryContainer = GreenContainer, onPrimaryContainer = GreenOnContainer,
    background = AppBackground, onBackground = AppText,
    surface = AppSurface, onSurface = AppText, onSurfaceVariant = AppMuted
)
@Composable
fun MPesaMonitorTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = AppColorScheme, content = content)
}
