package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = LightPurple,
    secondary = CyberYellow,
    tertiary = ElectricBlue,
    background = Color(0xFF1C1B1F),
    surface = Color(0xFF25232A),
    onBackground = Color(0xFFE6E1E5),
    onSurface = Color(0xFFE6E1E5),
    surfaceVariant = Color(0xFF49454F),
    outlineVariant = Color(0xFF35333A)
  )

private val LightColorScheme =
  lightColorScheme(
    primary = DeepPurple,
    secondary = LightPurple,
    tertiary = ElectricBlue,
    background = LightBackgroundVal,
    surface = LightSurfaceVal,
    onBackground = LightTextVal,
    onSurface = LightTextVal,
    surfaceVariant = Color(0xFFEADDFF),
    outlineVariant = Color(0xFFCAC4D0)
  )

@Composable
fun ComicCraftTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Dynamic color is available on Android 12+
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
