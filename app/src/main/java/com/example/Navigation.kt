package com.example

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset

enum class ComicScreen(
    val route: String,
    val label: String,
    val filledIcon: ImageVector,
    val outlinedIcon: ImageVector,
    val isSpecial: Boolean = false
) {
    Home("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    Create("create", "Create", Icons.Filled.AddCircle, Icons.Outlined.AddCircle, isSpecial = true),
    Studio("studio", "Studio", Icons.Filled.Palette, Icons.Outlined.Palette),
    Library("library", "Library", Icons.Filled.AutoStories, Icons.Outlined.AutoStories),
    AIHub("ai_hub", "AI Hub", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome)
}

// Hexagon Shape
val HexagonShape = GenericShape { size, _ ->
    val width = size.width
    val height = size.height
    val radius = width / 2f
    
    val centerX = width / 2f
    val centerY = height / 2f
    
    val path = Path()
    for (i in 0 until 6) {
        val angle = Math.toRadians((i * 60 - 30).toDouble())
        val x = centerX + radius * Math.cos(angle).toFloat()
        val y = centerY + radius * Math.sin(angle).toFloat()
        if (i == 0) {
            path.moveTo(x, y)
        } else {
            path.lineTo(x, y)
        }
    }
    path.close()
    addPath(path)
}

@Composable
fun ComicBottomNavigationBar(
    currentScreen: ComicScreen,
    onScreenSelected: (ComicScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current

    Surface(
        tonalElevation = ComicElevation.Level4,
        color = colors.surface,
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val strokeWidth = 2.dp.toPx()
                drawLine(
                    color = colors.panelBorder,
                    start = Offset(0f, strokeWidth / 2f),
                    end = Offset(size.width, strokeWidth / 2f),
                    strokeWidth = strokeWidth
                )
            }
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
                .padding(horizontal = ComicSpacing.sm),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ComicScreen.values().forEach { screen ->
                val isSelected = currentScreen == screen
                val isCreateTab = screen.isSpecial

                if (isCreateTab) {
                    // Special elevated CREATE button
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(72.dp)
                            .offset(y = (-12).dp)
                    ) {
                        // Glow
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .blur(12.dp)
                                .clip(HexagonShape)
                                .background(ComicRed.copy(alpha = 0.3f))
                        )
                        
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(HexagonShape)
                                .background(ComicRed)
                                .comicBorder(colors.panelBorder, 2.5.dp, HexagonShape)
                                .premiumPressEffect()
                                .clickable { onScreenSelected(screen) }
                        ) {
                            Icon(
                                imageVector = screen.filledIcon,
                                contentDescription = screen.label,
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                } else {
                    // Regular tabs
                    val interactionSource = remember { MutableInteractionSource() }
                    val tabColor = if (isSelected) {
                        if (screen == ComicScreen.AIHub) HoloPurple else colors.primary
                    } else {
                        colors.panelBorder.copy(alpha = 0.5f)
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .premiumPressEffect()
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(bounded = false, radius = 32.dp),
                                onClick = { onScreenSelected(screen) }
                            )
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                imageVector = if (isSelected) screen.filledIcon else screen.outlinedIcon,
                                contentDescription = screen.label,
                                tint = tabColor,
                                modifier = Modifier.size(24.dp)
                            )
                            if (screen == ComicScreen.AIHub) {
                                // Pulsing purple dot for AI Hub
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .offset(x = 4.dp, y = (-4).dp)
                                        .clip(CircleShape)
                                        .background(HoloPurple)
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(ComicSpacing.xs))
                        
                        Text(
                            text = screen.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Black else FontWeight.Medium,
                                fontSize = 10.sp,
                                color = tabColor
                            )
                        )
                        
                        if (isSelected) {
                            // Animated indicator line
                            Box(
                                modifier = Modifier
                                    .width(16.dp)
                                    .height(2.dp)
                                    .clip(CircleShape)
                                    .background(tabColor)
                                    .offset(y = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
