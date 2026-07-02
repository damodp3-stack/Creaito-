package com.example
 
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.delay
import kotlin.random.Random

object HapticManager {
    @Composable
    fun provide(): (HapticType) -> Unit {
        val view = LocalView.current
        return { type ->
            when (type) {
                HapticType.LIGHT -> view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                HapticType.MEDIUM -> view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                HapticType.HEAVY -> view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                HapticType.SUCCESS -> {
                    view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                    // Simplified success pattern
                }
            }
        }
    }
}

enum class HapticType {
    LIGHT, MEDIUM, HEAVY, SUCCESS
}

@Composable
fun ShimmerBox(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition()
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    val shimmerColors = listOf(
        Color.LightGray.copy(alpha = 0.3f),
        Color.LightGray.copy(alpha = 0.5f),
        Color.LightGray.copy(alpha = 0.3f),
    )

    val brush = Brush.linearGradient(
        colors = shimmerColors,
        start = Offset(translateAnim - 500f, translateAnim - 500f),
        end = Offset(translateAnim, translateAnim)
    )

    Box(modifier = modifier.background(brush))
}

fun Modifier.premiumClickable(
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = HapticManager.provide()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = 600f)
    )

    this
        .graphicsLayer(scaleX = scale, scaleY = scale)
        .clickable(
            interactionSource = interactionSource,
            indication = null, // Handled by scale
            enabled = enabled
        ) {
            haptic(HapticType.LIGHT)
            onClick()
        }
}

data class UXParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val color: Color,
    val size: Float,
    var rotation: Float = 0f,
    val rotationSpeed: Float = Random.nextFloat() * 5f
)

@Composable
fun ConfettiSystem(trigger: Boolean) {
    if (!trigger) return
    
    val particles = remember {
        List(50) {
            UXParticle(
                x = 500f, // Center-ish
                y = 1000f, // Bottom-ish
                vx = (Random.nextFloat() - 0.5f) * 20f,
                vy = -Random.nextFloat() * 30f,
                color = listOf(Color.Red, Color.Yellow, Color.Blue, Color.Green, Color.Magenta).random(),
                size = Random.nextFloat() * 20f + 10f
            )
        }
    }

    var frame by remember { mutableStateOf(0) }
    LaunchedEffect(trigger) {
        while (true) {
            delay(16L)
            frame++
        }
    }

    Canvas(Modifier.fillMaxSize()) {
        particles.forEachIndexed { index, p ->
            val time = frame.toFloat()
            val x = p.x + p.vx * time
            val y = p.y + p.vy * time + 0.5f * 0.5f * time * time // Gravity
            val particleRotation = p.rotation + (p.rotationSpeed * time)

            rotate(particleRotation, Offset(x, y)) {
                drawRect(
                    color = p.color,
                    topLeft = Offset(x, y),
                    size = androidx.compose.ui.geometry.Size(p.size, p.size / 2)
                )
            }
        }
    }
}
