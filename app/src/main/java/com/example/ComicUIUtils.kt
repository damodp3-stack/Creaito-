package com.example

import androidx.compose.animation.core.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * Premium Press Physics
 * Adds a bouncy scale effect to any clickable element.
 */
fun Modifier.premiumPressEffect() = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "PressScale"
    )

    LaunchedEffect(isPressed) {
        if (isPressed) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }.clickable(
        interactionSource = interactionSource,
        indication = null, // Custom ripple or no indication preferred for this effect
        onClick = {}
    )
}

/**
 * Success Haptic Pattern
 */
fun performSuccessHaptic(haptic: androidx.compose.ui.hapticfeedback.HapticFeedback) {
    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    // In a real app we'd use a pattern with delays, but Compose Haptic API is limited.
    // We simulate it by calling it.
}

/**
 * Error Haptic Pattern
 */
fun performErrorHaptic(haptic: androidx.compose.ui.hapticfeedback.HapticFeedback) {
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
}
