package com.example

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SplashScreen(
    onAnimationComplete: () -> Unit
) {
    var step by remember { mutableStateOf(0) }
    
    val infiniteTransition = rememberInfiniteTransition()
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(tween(1000), RepeatMode.Reverse)
    )

    LaunchedEffect(Unit) {
        delay(500)
        step = 1 // Pulse Dot
        delay(1000)
        step = 2 // Hexagon Logo
        delay(1000)
        step = 3 // Orbiting Icons & Text
        delay(2000)
        step = 4 // Final Reveal
        delay(1500)
        onAnimationComplete()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(InkBlack),
        contentAlignment = Alignment.Center
    ) {
        if (step >= 1) {
            // Neural Core Pulse
            Box(
                modifier = Modifier
                    .size(if (step >= 2) 120.dp else 24.dp)
                    .scale(if (step == 1) pulseScale else 1f)
                    .clip(if (step >= 2) HexagonShape else CircleShape)
                    .background(HoloPurple)
                    .animateContentSize()
            )
        }

        if (step >= 2) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.offset(y = 120.dp)
            ) {
                Text(
                    if (step == 2) "NEURAL CORE INITIALIZING..." else "SYSTEM READY",
                    style = ComicTypography.ComicCaption.copy(color = ElectricBlue, letterSpacing = 2.sp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (step >= 3) {
                    LoadingMessage()
                }
            }
        }

        if (step >= 3) {
            OrbitingIcons()
        }

        if (step >= 4) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(InkBlack.copy(alpha = 0.8f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "AI COMIC CREATOR",
                        style = ComicTypography.ComicTitle.copy(fontSize = 32.sp, color = ComicRed)
                    )
                    Text(
                        "PRO EDITION",
                        style = ComicTypography.ComicHeadline.copy(fontSize = 24.sp, color = DeepGold)
                    )
                }
            }
        }

        // Version Info
        Text(
            "v4.2.0-PRO",
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp)
                .alpha(0.4f),
            style = ComicTypography.ComicCaption,
            color = Color.White
        )
    }
}

@Composable
fun OrbitingIcons() {
    val infiniteTransition = rememberInfiniteTransition()
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing))
    )

    val icons = listOf(
        Icons.Default.Palette to ElectricBlue,
        Icons.Default.Edit to NeonGreen,
        Icons.Default.AutoAwesome to HoloPurple,
        Icons.Default.FormatQuote to WarmAmber
    )

    Box(modifier = Modifier.size(240.dp)) {
        icons.forEachIndexed { index, (icon, color) ->
            val angle = Math.toRadians((rotation + index * 90).toDouble())
            val x = 100.dp * cos(angle).toFloat()
            val y = 100.dp * sin(angle).toFloat()
            
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = x, y = y)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.2f))
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
            }
        }
    }
}

@Composable
fun LoadingMessage() {
    val messages = listOf(
        "Loading Neural Pathways...",
        "Calibrating Art Models...",
        "Synchronizing Story Engine...",
        "Booting Professional Studio..."
    )
    var index by remember { mutableStateOf(0) }
    
    LaunchedEffect(Unit) {
        while (true) {
            delay(500)
            index = (index + 1) % messages.size
        }
    }

    Text(
        messages[index],
        style = ComicTypography.ComicCaption.copy(color = Color.White.copy(alpha = 0.6f))
    )
}
