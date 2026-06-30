package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.material3.MaterialTheme

val DeepPurple = Color(0xFF381E72)
val LightPurple = Color(0xFFD0BCFE)

val LightBackgroundVal = Color(0xFFFEF7FF)
val LightTextVal = Color(0xFF1D1B20)
val LightSurfaceVal = Color(0xFFF3EDF7)

val ImmersiveBackground: Color
    @Composable
    get() = MaterialTheme.colorScheme.background

val ImmersiveText: Color
    @Composable
    get() = MaterialTheme.colorScheme.onBackground

val SurfaceLight: Color
    @Composable
    get() = MaterialTheme.colorScheme.surface

val SurfaceVariant: Color
    @Composable
    get() = MaterialTheme.colorScheme.surfaceVariant

val OutlineVariant: Color
    @Composable
    get() = MaterialTheme.colorScheme.outlineVariant

val ProgressTrack: Color
    @Composable
    get() = MaterialTheme.colorScheme.surfaceVariant

val ElectricBlue = Color(0xFF38BDF8)
val CyberYellow = Color(0xFFFACC15)
val ComicRed = Color(0xFFEF4444)

val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)

val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)
