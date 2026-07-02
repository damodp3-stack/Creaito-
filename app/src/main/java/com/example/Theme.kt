package com.example

import androidx.compose.animation.core.*
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.geometry.Offset

// Neural Dark Theme (Primary)
val InkBlack = Color(0xFF0A0A0F)          // Deep space black
val ComicRed = Color(0xFFFF1744)          // Signature red
val NeonYellow = Color(0xFFFFEA00)        // Action yellow
val ElectricBlue = Color(0xFF00B0FF)      // Digital blue
val HoloPurple = Color(0xFF7C4DFF)        // AI purple
val NeonGreen = Color(0xFF00E676)         // Success green
val WarmAmber = Color(0xFFFFAB40)         // Warning amber
val DeepGold = Color(0xFFFFD700)          // Premium gold

// Surface System (Dark)
val Surface0 = Color(0xFF0D0D14)          // Deepest background
val Surface1 = Color(0xFF13131E)          // Card background
val Surface2 = Color(0xFF1A1A28)          // Elevated card
val Surface3 = Color(0xFF222235)          // Tooltip/menu
val Surface4 = Color(0xFF2A2A40)          // Overlay
val Surface5 = Color(0xFF333350)          // Highest elevation

// Light Theme variants
val LightSurface = Color(0xFFFAFAFF)
val LightCard = Color(0xFFFFFFFF)
val LightElevated = Color(0xFFF0F0FF)

// ==========================================
// 1. TYPOGRAPHY SYSTEM
// ==========================================
object ComicTypography {
    val ComicTitle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 60.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-2).sp,
        lineHeight = 64.sp,
        shadow = Shadow(
            color = Color.Black.copy(alpha = 0.5f),
            offset = Offset(4f, 4f),
            blurRadius = 0f
        )
    )
    val ComicHeadline = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 32.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-1).sp,
        lineHeight = 36.sp
    )
    val ComicBody = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 22.sp
    )
    val ComicCaption = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 1.sp,
        lineHeight = 16.sp
    )
    val ComicSFX = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 48.sp,
        fontWeight = FontWeight.ExtraBold,
        fontStyle = FontStyle.Italic,
        lineHeight = 52.sp
    )
    val ComicNarration = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 13.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 18.sp,
        color = Color(0xFF4E342E) // Slight sepia
    )

    val Display = ComicTitle
    val HeadlineLarge = ComicHeadline
    val HeadlineMedium = ComicHeadline.copy(fontSize = 28.sp)
    val TitleLarge = ComicHeadline.copy(fontSize = 22.sp)
    val TitleMedium = ComicBody.copy(fontSize = 16.sp)
    val BodyLarge = ComicBody
    val BodyMedium = ComicBody.copy(fontSize = 14.sp)
    val Label = ComicCaption
    val Caption = ComicCaption

    // Comic Font (Legacy support if needed, but using the specific ones above is preferred)
    val ComicFont = ComicHeadline
}

// ==========================================
// 2. COLOR SYSTEM
// ==========================================
@Stable
class ComicColors(
    val primary: Color,
    val primaryVariant: Color,
    val onPrimary: Color,
    val secondary: Color,
    val secondaryVariant: Color,
    val onSecondary: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val surfaceElevated: Color,
    // Semantic
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val info: Color,
    val infoContainer: Color,
    // Comic-specific
    val panelBorder: Color,
    val speechBubble: Color,
    val thoughtBubble: Color,
    val captionBox: Color,
    val sfxColor: Color,
    val isDark: Boolean
) {
    fun toMaterialColorScheme(): ColorScheme {
        return if (isDark) {
            darkColorScheme(
                primary = primary,
                onPrimary = onPrimary,
                primaryContainer = primaryVariant,
                secondary = secondary,
                onSecondary = onSecondary,
                tertiary = tertiary,
                onTertiary = onTertiary,
                background = background,
                surface = surface,
                surfaceVariant = surfaceVariant
            )
        } else {
            lightColorScheme(
                primary = primary,
                onPrimary = onPrimary,
                primaryContainer = primaryVariant,
                secondary = secondary,
                onSecondary = onSecondary,
                tertiary = tertiary,
                onTertiary = onTertiary,
                background = background,
                surface = surface,
                surfaceVariant = surfaceVariant
            )
        }
    }
}

val LightComicColors = ComicColors(
    primary = ComicRed,
    primaryVariant = Color(0xFFD50000),
    onPrimary = Color.White,
    secondary = NeonYellow,
    secondaryVariant = DeepGold,
    onSecondary = InkBlack,
    tertiary = ElectricBlue,
    onTertiary = Color.White,
    background = LightSurface,
    surface = LightCard,
    surfaceVariant = LightElevated,
    surfaceElevated = Color(0xFFE8E8FF),
    success = NeonGreen,
    successContainer = Color(0xFFE8F5E9),
    warning = WarmAmber,
    warningContainer = Color(0xFFFFF8E1),
    info = ElectricBlue,
    infoContainer = Color(0xFFE1F5FE),
    panelBorder = InkBlack,
    speechBubble = Color.White,
    thoughtBubble = Color.White,
    captionBox = Color(0xFFFFF9C4),
    sfxColor = ComicRed,
    isDark = false
)

val DarkComicColors = ComicColors(
    primary = ComicRed,
    primaryVariant = Color(0xFFFF5252),
    onPrimary = Color.White,
    secondary = NeonYellow,
    secondaryVariant = DeepGold,
    onSecondary = InkBlack,
    tertiary = HoloPurple,
    onTertiary = Color.White,
    background = InkBlack,
    surface = Surface1,
    surfaceVariant = Surface2,
    surfaceElevated = Surface3,
    success = NeonGreen,
    successContainer = Color(0xFF1B5E20),
    warning = WarmAmber,
    warningContainer = Color(0xFFE65100),
    info = ElectricBlue,
    infoContainer = Color(0xFF01579B),
    panelBorder = Color.White,
    speechBubble = Surface2,
    thoughtBubble = Surface3,
    captionBox = Surface4,
    sfxColor = NeonYellow,
    isDark = true
)

val LocalComicColors = staticCompositionLocalOf { LightComicColors }

// ==========================================
// 3. SHAPE SYSTEM
// ==========================================
object ComicShapes {
    val ExtraSmall = 4.dp
    val Small = 8.dp
    val Medium = 12.dp
    val Large = 16.dp
    val ExtraLarge = 28.dp
    val Full = 50.dp // Pill shape
    val PanelCorner = 6.dp // Comic panels
    val CardCorner = 16.dp
    val BottomSheetTop = 28.dp
}

// ==========================================
// 4. SHADOW SYSTEM
// ==========================================
object ComicShadows {
    val PanelShadow = Shadow(
        color = Color.Black.copy(alpha = 0.8f),
        offset = Offset(4f, 4f),
        blurRadius = 0f
    )
    val CardShadow = Shadow(
        color = Color.Black.copy(alpha = 0.25f),
        offset = Offset(0f, 4f),
        blurRadius = 12f
    )
}

// ==========================================
// 5. ELEVATION SYSTEM
// ==========================================
object ComicElevation {
    val Level0 = 0.dp
    val Level1 = 1.dp
    val Level2 = 3.dp
    val Level3 = 6.dp
    val Level4 = 8.dp
    val Level5 = 12.dp
}

// ==========================================
// 6. SPACING SYSTEM
// ==========================================
object ComicSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp
    val xxl = 48.dp
}

// ==========================================
// 7. ANIMATION CONSTANTS
// ==========================================
object ComicAnimations {
    val AIThinkDuration = 2400
    val PanelRevealDuration = 800
    val BubbleSpringStiffness = 500f
    val PageTurnDuration = 600
    val WorkflowStepDuration = 400
    val MicroInteraction = 150
    
    val FastAnimation = tween<Float>(MicroInteraction, easing = LinearOutSlowInEasing)
    val StandardAnimation = tween<Float>(WorkflowStepDuration, easing = FastOutSlowInEasing)
    val SlowAnimation = tween<Float>(PanelRevealDuration, easing = FastOutSlowInEasing)
    
    fun <T> springDefault() = spring<T>(
        dampingRatio = 0.7f,
        stiffness = 400f
    )
    
    fun <T> springBounce() = spring<T>(
        dampingRatio = 0.4f,
        stiffness = BubbleSpringStiffness
    )
}

// ==========================================
// 8. GRADIENT SYSTEM
// ==========================================
val HeroGradient = Brush.linearGradient(
    listOf(Color(0xFF0D0D14), Color(0xFF1A0A2E), Color(0xFF0A0D1A))
)
val AIGradient = Brush.linearGradient(
    listOf(Color(0xFF7C4DFF), Color(0xFF00B0FF), Color(0xFF00E676))
)
val ComicGradient = Brush.linearGradient(
    listOf(Color(0xFFFF1744), Color(0xFFFF6D00), Color(0xFFFFEA00))
)
val DarkGlassGradient = Brush.linearGradient(
    listOf(Color(0x40FFFFFF), Color(0x10FFFFFF))
)

// ==========================================
// MAIN THEME COMPOSABLE
// ==========================================
@Composable
fun ComicCreatorProTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val comicColors = if (darkTheme) DarkComicColors else LightComicColors
    val materialScheme = comicColors.toMaterialColorScheme()

    val m3Typography = Typography(
        displayLarge = ComicTypography.Display,
        headlineLarge = ComicTypography.HeadlineLarge,
        headlineMedium = ComicTypography.HeadlineMedium,
        titleLarge = ComicTypography.TitleLarge,
        titleMedium = ComicTypography.TitleMedium,
        bodyLarge = ComicTypography.BodyLarge,
        bodyMedium = ComicTypography.BodyMedium,
        labelLarge = ComicTypography.Label,
        labelMedium = ComicTypography.Label,
        labelSmall = ComicTypography.Caption
    )

    CompositionLocalProvider(
        LocalComicColors provides comicColors
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = m3Typography,
            content = content
        )
    }
}
