package com.southerntw.stride.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val ColorScheme =
  lightColorScheme(
    primary = StrideColors.Ink,
    onPrimary = StrideColors.OnInk,
    background = StrideColors.Background,
    onBackground = StrideColors.Ink,
    surface = StrideColors.Background,
    onSurface = StrideColors.Ink,
    onSurfaceVariant = StrideColors.Muted,
    outline = StrideColors.Off,
    outlineVariant = StrideColors.Divider,
  )

/** The design is a single light, monochrome theme. */
@Composable
fun StrideTheme(content: @Composable () -> Unit) {
  MaterialTheme(colorScheme = ColorScheme, typography = Typography, content = content)
}
