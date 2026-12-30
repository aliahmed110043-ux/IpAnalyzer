package com.talkground.ipanalyzer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Ink = Color(0xFF100E1A)
private val Plum = Color(0xFF1D1930)
private val Gold = Color(0xFFE8C27A)

private val Colors = darkColorScheme(
    primary = Gold,
    onPrimary = Ink,
    secondaryContainer = Color(0xFF3A3158),
    background = Ink,
    onBackground = Color(0xFFF3EFFA),
    surface = Ink,
    onSurface = Color(0xFFF3EFFA),
    surfaceVariant = Plum,
    onSurfaceVariant = Color(0xFFBBB3D1),
    surfaceContainer = Plum,
    surfaceContainerHighest = Plum
)

@Composable
fun IpAnalyzerTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = Colors, content = content)
