package com.example

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Ink Spread Reveal Animation
 * Spreads organically from a point to reveal content.
 */
@Composable
fun InkSpreadReveal(
    visible: Boolean,
    onComplete: () -> Unit = {},
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var animProgress by remember { mutableStateOf(0f) }
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(800, easing = CubicBezierEasing(0.4f, 0.0f, 0.2f, 1.0f)),
        label = "InkSpread",
        finishedListener = { if (it == 1f) onComplete() }
    )

    Box(modifier = modifier) {
        content()
        
        if (progress < 1f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = size.minDimension * 1.5f * (1f - progress)
                if (radius > 0) {
                    drawRect(color = Color.Black)
                    drawCircle(
                        color = Color.Transparent,
                        radius = size.maxDimension * progress,
                        center = center,
                        blendMode = BlendMode.Clear
                    )
                }
            }
        }
    }
}

/**
 * Neural Thinking Animation
 * Network of dots and lines pulsing.
 */
@Composable
fun NeuralThinkingAnimation(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "Neural")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Pulse"
    )

    val dots = remember {
        List(15) {
            Offset(Random.nextFloat(), Random.nextFloat())
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        dots.forEachIndexed { i, dot ->
            val pos = Offset(dot.x * w, dot.y * h)
            
            // Draw lines to nearby dots
            dots.forEachIndexed { j, other ->
                if (i != j) {
                    val otherPos = Offset(other.x * w, other.y * h)
                    val dist = (pos - otherPos).getDistance()
                    if (dist < w * 0.4f) {
                        drawLine(
                            color = ElectricBlue.copy(alpha = (1f - dist / (w * 0.4f)) * 0.3f * pulse),
                            start = pos,
                            end = otherPos,
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                }
            }
            
            drawCircle(
                color = ElectricBlue.copy(alpha = 0.6f * pulse),
                radius = 3.dp.toPx(),
                center = pos
            )
        }
    }
}

/**
 * Comic SFX Burst
 * Particles celebrating an action.
 */
@Composable
fun ComicSFXBurst(
    trigger: Boolean,
    modifier: Modifier = Modifier
) {
    if (!trigger) return

    val particles = remember {
        List(40) {
            val angle = Random.nextFloat() * 2 * Math.PI
            val speed = Random.nextFloat() * 10f + 5f
            ComicParticle(
                x = 0.5f,
                y = 0.5f,
                vx = cos(angle).toFloat() * speed,
                vy = sin(angle).toFloat() * speed,
                color = listOf(ComicRed, ElectricBlue, NeonGreen, WarmAmber).random(),
                size = Random.nextFloat() * 10f + 5f,
                rotation = Random.nextFloat() * 360f,
                type = listOf("star", "dot", "bang").random()
            )
        }
    }

    var frame by remember { mutableIntStateOf(0) }
    LaunchedEffect(trigger) {
        val startTime = System.currentTimeMillis()
        while (System.currentTimeMillis() - startTime < 2000) {
            delay(16)
            frame++
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        
        particles.forEach { p ->
            val life = frame / 120f // approx life over 2 seconds
            if (life < 1f) {
                val curX = (p.x * w + p.vx * frame)
                val curY = (p.y * h + p.vy * frame + 0.5f * 0.2f * frame * frame) // simple gravity
                
                withTransform({
                    translate(curX, curY)
                    rotate(p.rotation + frame * 5f)
                    scale(1f - life, 1f - life)
                }) {
                    when (p.type) {
                        "star" -> drawStar(p.color, p.size.dp.toPx())
                        "dot" -> drawCircle(p.color, (p.size / 2).dp.toPx())
                        "bang" -> drawBang(p.color, p.size.dp.toPx())
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawStar(color: Color, size: Float) {
    val path = Path().apply {
        val innerRadius = size / 2.5f
        val outerRadius = size
        for (i in 0..10) {
            val radius = if (i % 2 == 0) outerRadius else innerRadius
            val angle = i * Math.PI / 5
            val x = cos(angle).toFloat() * radius
            val y = sin(angle).toFloat() * radius
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawBang(color: Color, size: Float) {
    val path = Path().apply {
        for (i in 0..12) {
            val radius = if (i % 2 == 0) size else size / 2
            val angle = i * Math.PI / 6
            val x = cos(angle).toFloat() * radius
            val y = sin(angle).toFloat() * radius
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    drawPath(path, color)
}

data class ComicParticle(
    val x: Float, val y: Float,
    val vx: Float, val vy: Float,
    val color: Color,
    val size: Float,
    val rotation: Float,
    val type: String
)
