package com.example

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

// ==========================================
// 9. GESTURES & INTERACTIONS - CUSTOM MODIFIERS
// ==========================================

/**
 * Scale element down to 0.97f when pressed
 */
@Composable
fun Modifier.scaleOnPress(
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
): Modifier {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "pressScale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Comic thick black border modifier
 */
@Composable
fun Modifier.comicBorder(
    color: Color = LocalComicColors.current.panelBorder,
    width: Dp = 3.dp,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(ComicShapes.PanelCorner)
): Modifier {
    return this.border(width, color, shape)
}

/**
 * Comic flat-shadow modifier
 */
@Composable
fun Modifier.comicShadow(
    color: Color = Color.Black.copy(alpha = 0.15f),
    offset: Dp = 4.dp,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(ComicShapes.PanelCorner)
): Modifier {
    return this.shadow(offset, shape, clip = false, ambientColor = color, spotColor = color)
}

// ==========================================
// a) ComicButton VARIANTS
// ==========================================

@Composable
fun ComicPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    val colors = LocalComicColors.current
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.primary,
            contentColor = colors.onPrimary,
            disabledContainerColor = colors.primary.copy(alpha = 0.5f),
            disabledContentColor = colors.onPrimary.copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(ComicShapes.Medium),
        modifier = modifier
            .scaleOnPress(interactionSource)
            .comicBorder(colors.panelBorder, 2.dp, RoundedCornerShape(ComicShapes.Medium))
            .shadow(4.dp, RoundedCornerShape(ComicShapes.Medium)),
        contentPadding = PaddingValues(horizontal = ComicSpacing.lg, vertical = ComicSpacing.md)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(ComicSpacing.sm))
            }
            Text(
                text = text.uppercase(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                letterSpacing = 1.sp
            )
        }
    }
}

@Composable
fun ComicSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    val colors = LocalComicColors.current
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.secondary,
            contentColor = colors.onSecondary,
            disabledContainerColor = colors.secondary.copy(alpha = 0.5f),
            disabledContentColor = colors.onSecondary.copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(ComicShapes.Medium),
        modifier = modifier
            .scaleOnPress(interactionSource)
            .comicBorder(colors.panelBorder, 2.dp, RoundedCornerShape(ComicShapes.Medium))
            .shadow(4.dp, RoundedCornerShape(ComicShapes.Medium)),
        contentPadding = PaddingValues(horizontal = ComicSpacing.lg, vertical = ComicSpacing.md)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = colors.onSecondary
                )
                Spacer(modifier = Modifier.width(ComicSpacing.sm))
            }
            Text(
                text = text.uppercase(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                letterSpacing = 1.sp
            )
        }
    }
}

@Composable
fun ComicOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    val colors = LocalComicColors.current
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = colors.primary
        ),
        border = BorderStroke(2.dp, colors.primary),
        shape = RoundedCornerShape(ComicShapes.Medium),
        modifier = modifier.scaleOnPress(interactionSource),
        contentPadding = PaddingValues(horizontal = ComicSpacing.lg, vertical = ComicSpacing.md)
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            letterSpacing = 1.sp
        )
    }
}

@Composable
fun ComicGhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    val colors = LocalComicColors.current
    TextButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        colors = ButtonDefaults.textButtonColors(
            contentColor = colors.primary
        ),
        shape = RoundedCornerShape(ComicShapes.Medium),
        modifier = modifier.scaleOnPress(interactionSource)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            textDecoration = TextDecoration.Underline
        )
    }
}

@Composable
fun ComicIconButton(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    backgroundColor: Color = LocalComicColors.current.surface,
    contentColor: Color = LocalComicColors.current.panelBorder,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    val colors = LocalComicColors.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(48.dp)
            .scaleOnPress(interactionSource)
            .clip(CircleShape)
            .background(backgroundColor)
            .comicBorder(colors.panelBorder, 2.dp, RoundedCornerShape(ComicShapes.Full))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = contentColor,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
fun ComicLoadingButton(
    text: String,
    loading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    val colors = LocalComicColors.current
    Button(
        onClick = if (!loading) onClick else ({}),
        enabled = enabled && !loading,
        interactionSource = interactionSource,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.primary,
            contentColor = colors.onPrimary,
            disabledContainerColor = colors.primary.copy(alpha = 0.5f),
            disabledContentColor = colors.onPrimary.copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(ComicShapes.Medium),
        modifier = modifier
            .scaleOnPress(interactionSource)
            .comicBorder(colors.panelBorder, 2.dp, RoundedCornerShape(ComicShapes.Medium))
            .shadow(4.dp, RoundedCornerShape(ComicShapes.Medium)),
        contentPadding = PaddingValues(horizontal = ComicSpacing.lg, vertical = ComicSpacing.md)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (loading) {
                CircularProgressIndicator(
                    color = colors.onPrimary,
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(ComicSpacing.sm))
            }
            Text(
                text = (if (loading) "Processing..." else text).uppercase(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                letterSpacing = 1.sp
            )
        }
    }
}

// ==========================================
// b) ComicCard VARIANTS
// ==========================================

@Composable
fun ComicElevatedCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = LocalComicColors.current.surface,
    borderColor: Color = LocalComicColors.current.panelBorder,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalComicColors.current
    val clickableModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = ripple(),
            onClick = onClick
        )
    } else Modifier

    Column(
        modifier = modifier
            .scaleOnPress(interactionSource)
            .shadow(6.dp, RoundedCornerShape(ComicShapes.CardCorner))
            .clip(RoundedCornerShape(ComicShapes.CardCorner))
            .background(backgroundColor)
            .comicBorder(borderColor, 2.dp, RoundedCornerShape(ComicShapes.CardCorner))
            .then(clickableModifier)
            .padding(ComicSpacing.md),
        content = content
    )
}

@Composable
fun ComicFilledCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = LocalComicColors.current.surfaceVariant,
    borderColor: Color = LocalComicColors.current.panelBorder,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(ComicShapes.CardCorner))
            .background(backgroundColor)
            .comicBorder(borderColor, 2.dp, RoundedCornerShape(ComicShapes.CardCorner))
            .padding(ComicSpacing.md),
        content = content
    )
}

@Composable
fun ComicOutlinedCard(
    modifier: Modifier = Modifier,
    borderColor: Color = LocalComicColors.current.primary,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(ComicShapes.CardCorner))
            .comicBorder(borderColor, 2.dp, RoundedCornerShape(ComicShapes.CardCorner))
            .padding(ComicSpacing.md),
        content = content
    )
}

@Composable
fun ComicGradientCard(
    modifier: Modifier = Modifier,
    gradient: Brush = Brush.linearGradient(
        colors = listOf(LocalComicColors.current.primary, LocalComicColors.current.secondary)
    ),
    borderColor: Color = LocalComicColors.current.panelBorder,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .shadow(6.dp, RoundedCornerShape(ComicShapes.CardCorner))
            .clip(RoundedCornerShape(ComicShapes.CardCorner))
            .background(gradient)
            .comicBorder(borderColor, 2.dp, RoundedCornerShape(ComicShapes.CardCorner))
            .padding(ComicSpacing.md),
        content = content
    )
}

// ==========================================
// c) ComicTextField VARIANTS
// ==========================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComicOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    leadingIcon: ImageVector? = null,
    singleLine: Boolean = true
) {
    val colors = LocalComicColors.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        singleLine = singleLine,
        leadingIcon = leadingIcon?.let { { Icon(imageVector = it, contentDescription = null) } },
        shape = RoundedCornerShape(ComicShapes.Medium),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.primary,
            unfocusedBorderColor = colors.panelBorder,
            focusedLabelColor = colors.primary,
            unfocusedLabelColor = colors.panelBorder.copy(alpha = 0.6f),
            focusedContainerColor = colors.surface,
            unfocusedContainerColor = colors.surface
        ),
        modifier = modifier
            .fillMaxWidth()
            .comicBorder(colors.panelBorder, 1.dp, RoundedCornerShape(ComicShapes.Medium))
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComicFilledTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true
) {
    val colors = LocalComicColors.current
    TextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        singleLine = singleLine,
        shape = RoundedCornerShape(ComicShapes.Medium),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = colors.surfaceVariant,
            unfocusedContainerColor = colors.surfaceVariant,
            focusedIndicatorColor = colors.primary,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent
        ),
        modifier = modifier
            .fillMaxWidth()
            .comicBorder(colors.panelBorder, 1.dp, RoundedCornerShape(ComicShapes.Medium))
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComicSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search comics, styles..."
) {
    val colors = LocalComicColors.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder) },
        singleLine = true,
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = colors.panelBorder
            )
        },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = onClear) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = "Clear search",
                        tint = colors.panelBorder
                    )
                }
            }
        },
        shape = RoundedCornerShape(ComicShapes.Full),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.primary,
            unfocusedBorderColor = colors.panelBorder,
            focusedContainerColor = colors.surface,
            unfocusedContainerColor = colors.surface,
            focusedPlaceholderColor = colors.panelBorder.copy(alpha = 0.5f),
            unfocusedPlaceholderColor = colors.panelBorder.copy(alpha = 0.5f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(ComicShapes.Full))
            .comicBorder(colors.panelBorder, 2.dp, RoundedCornerShape(ComicShapes.Full))
    )
}

// ==========================================
// d) Status INDICATORS
// ==========================================

@Composable
fun StatusBadge(
    statusText: String,
    statusColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    Row(
        modifier = modifier
            .background(statusColor.copy(alpha = 0.15f), RoundedCornerShape(ComicShapes.Full))
            .comicBorder(colors.panelBorder, 1.5.dp, RoundedCornerShape(ComicShapes.Full))
            .padding(horizontal = ComicSpacing.sm, vertical = ComicSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(statusColor, CircleShape)
                .comicBorder(colors.panelBorder, 1.dp, CircleShape)
        )
        Spacer(modifier = Modifier.width(ComicSpacing.xs))
        Text(
            text = statusText.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 10.sp,
                color = colors.panelBorder
            )
        )
    }
}

@Composable
fun ProgressRing(
    progress: Float, // 0.0 to 1.0
    modifier: Modifier = Modifier,
    ringColor: Color = LocalComicColors.current.primary,
    strokeWidth: Dp = 6.dp
) {
    val colors = LocalComicColors.current
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "progress"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(64.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Track
            drawCircle(
                color = colors.panelBorder.copy(alpha = 0.1f),
                style = Stroke(width = strokeWidth.toPx())
            )
            // Progress Arc
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = animatedProgress * 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth.toPx())
            )
            // Outline border
            drawCircle(
                color = colors.panelBorder,
                style = Stroke(width = 1.dp.toPx())
            )
        }
        Text(
            text = "${(animatedProgress * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Black,
                color = colors.panelBorder
            )
        )
    }
}

@Composable
fun StepIndicator(
    currentStep: Int,
    totalSteps: Int,
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 1..totalSteps) {
            val isActive = i <= currentStep
            val isCurrent = i == currentStep
            val size by animateDpAsState(targetValue = if (isCurrent) 36.dp else 28.dp, label = "stepSize")
            val containerColor = if (isActive) colors.primary else colors.surfaceElevated
            val contentColor = if (isActive) colors.onPrimary else colors.panelBorder.copy(alpha = 0.5f)

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(containerColor)
                    .comicBorder(colors.panelBorder, 2.dp, CircleShape)
            ) {
                Text(
                    text = i.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = contentColor,
                        fontSize = if (isCurrent) 16.sp else 12.sp
                    )
                )
            }

            if (i < totalSteps) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .background(if (i < currentStep) colors.primary else colors.panelBorder.copy(alpha = 0.2f))
                        .comicBorder(colors.panelBorder, 1.dp, RoundedCornerShape(ComicShapes.Full))
                )
            }
        }
    }
}

// ==========================================
// e) ComicChip VARIANTS
// ==========================================

@Composable
fun ComicFilterChip(
    text: String,
    selected: Boolean,
    onSelectedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    val containerColor = if (selected) colors.primary else colors.surface
    val contentColor = if (selected) colors.onPrimary else colors.panelBorder

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(ComicShapes.Full))
            .background(containerColor)
            .comicBorder(colors.panelBorder, 1.5.dp, RoundedCornerShape(ComicShapes.Full))
            .clickable { onSelectedChange(!selected) }
            .padding(horizontal = ComicSpacing.md, vertical = ComicSpacing.sm),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
        )
    }
}

@Composable
fun ComicSuggestionChip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(ComicShapes.Medium))
            .background(colors.secondary.copy(alpha = 0.15f))
            .comicBorder(colors.panelBorder, 1.dp, RoundedCornerShape(ComicShapes.Medium))
            .clickable(onClick = onClick)
            .padding(horizontal = ComicSpacing.md, vertical = ComicSpacing.sm),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "✨ $text",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                    color = colors.panelBorder
                )
            )
        }
    }
}

@Composable
fun ComicAssistChip(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(ComicShapes.Medium))
            .background(colors.surfaceElevated)
            .comicBorder(colors.panelBorder, 1.5.dp, RoundedCornerShape(ComicShapes.Medium))
            .clickable(onClick = onClick)
            .padding(horizontal = ComicSpacing.md, vertical = ComicSpacing.sm),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.panelBorder,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(ComicSpacing.xs))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = colors.panelBorder
                )
            )
        }
    }
}

// ==========================================
// f) LoadingStates COMPONENTS
// ==========================================

@Composable
fun ShimmerCard(
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerTranslate"
    )

    val shimmerBrush = Brush.linearGradient(
        colors = listOf(
            colors.surfaceVariant,
            colors.surfaceElevated,
            colors.surfaceVariant
        ),
        start = Offset.Zero,
        end = Offset(x = translateAnim, y = translateAnim)
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(ComicShapes.CardCorner))
            .background(shimmerBrush)
            .comicBorder(colors.panelBorder, 2.dp, RoundedCornerShape(ComicShapes.CardCorner))
    )
}

@Composable
fun PulseLoader(
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(100.dp)
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .background(colors.primary.copy(alpha = 0.3f))
                .comicBorder(colors.panelBorder, 1.dp, CircleShape)
        )
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.primary)
                .comicBorder(colors.panelBorder, 2.dp, CircleShape)
        )
    }
}

@Composable
fun DotsLoader(
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    val dots = listOf(
        remember { Animatable(0f) },
        remember { Animatable(0f) },
        remember { Animatable(0f) }
    )

    dots.forEachIndexed { index, animatable ->
        LaunchedEffect(animatable) {
            delay(index * 150L)
            animatable.animateTo(
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 450,
                        easing = FastOutSlowInEasing
                    ),
                    repeatMode = RepeatMode.Reverse
                )
            )
        }
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.Bottom
    ) {
        dots.forEach { animatable ->
            val travel = (animatable.value * 12).dp
            Box(
                modifier = Modifier
                    .padding(horizontal = ComicSpacing.xs)
                    .size(16.dp)
                    .graphicsLayer { translationY = -travel.toPx() }
                    .clip(CircleShape)
                    .background(colors.primary)
                    .comicBorder(colors.panelBorder, 1.5.dp, CircleShape)
            )
        }
    }
}

@Composable
fun GeneratingCard(
    promptText: String,
    styleText: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    var rotationState by remember { mutableStateOf(0f) }
    val infiniteTransition = rememberInfiniteTransition(label = "rotation")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "loadingRotate"
    )

    ComicElevatedCard(
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(ComicSpacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(120.dp)
            ) {
                // Rotating comic radial rays
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = angle }
                ) {
                    val path = Path()
                    val center = center
                    val numRays = 16
                    val rayAngle = 360f / numRays
                    for (i in 0 until numRays) {
                        path.reset()
                        path.moveTo(center.x, center.y)
                        val angle1 = Math.toRadians((i * rayAngle).toDouble())
                        val angle2 = Math.toRadians(((i + 0.5) * rayAngle).toDouble())
                        path.lineTo(
                            (center.x + size.width * Math.cos(angle1)).toFloat(),
                            (center.y + size.height * Math.sin(angle1)).toFloat()
                        )
                        path.lineTo(
                            (center.x + size.width * Math.cos(angle2)).toFloat(),
                            (center.y + size.height * Math.sin(angle2)).toFloat()
                        )
                        path.close()
                        drawPath(path, color = colors.secondary.copy(alpha = 0.3f))
                    }
                }

                // Core comic SFX badge
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(colors.primary)
                        .comicBorder(colors.panelBorder, 3.dp, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "AI",
                        style = ComicTypography.ComicFont.copy(
                            color = colors.onPrimary,
                            fontSize = 32.sp
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(ComicSpacing.md))

            Text(
                text = "CREATING MASTERPIECE...",
                style = ComicTypography.ComicFont.copy(
                    fontSize = 20.sp,
                    color = colors.primary
                ),
                color = colors.primary
            )

            Spacer(modifier = Modifier.height(ComicSpacing.xs))

            Text(
                text = "\"$promptText\"",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.panelBorder.copy(alpha = 0.7f)
            )

            Spacer(modifier = Modifier.height(ComicSpacing.sm))

            StatusBadge(statusText = styleText, statusColor = colors.secondary)
        }
    }
}

// ==========================================
// 9. GESTURES & INTERACTIONS - SWIPE & REFRESH HELPERS
// ==========================================

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SwipeableRowContainer(
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colors = LocalComicColors.current
    var offsetX by remember { mutableStateOf(0f) }
    val animatedOffset by animateFloatAsState(targetValue = offsetX, label = "swipeOffset")

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(ComicShapes.Medium))
            .background(colors.surfaceElevated)
            .comicBorder(colors.panelBorder, 1.5.dp, RoundedCornerShape(ComicShapes.Medium))
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        offsetX = if (offsetX > 150f) {
                            onEdit()
                            0f
                        } else if (offsetX < -150f) {
                            onDelete()
                            0f
                        } else {
                            0f
                        }
                    },
                    onDragCancel = { offsetX = 0f },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        offsetX = (offsetX + dragAmount.x).coerceIn(-300f, 300f)
                    }
                )
            }
    ) {
        // Back Actions
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Edit slide-in
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(80.dp)
                    .background(colors.secondary)
                    .padding(horizontal = ComicSpacing.md),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Edit, contentDescription = "Edit", tint = colors.onSecondary)
            }

            // Delete slide-in
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(80.dp)
                    .background(colors.primary)
                    .padding(horizontal = ComicSpacing.md),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = colors.onPrimary)
            }
        }

        // Foreground Content
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(animatedOffset.roundToInt(), 0) }
                .background(colors.surface)
        ) {
            content()
        }
    }
}
