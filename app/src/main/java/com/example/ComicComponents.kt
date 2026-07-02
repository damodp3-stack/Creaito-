package com.example

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun NeuralLoader(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition()
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing))
    )
    
    Box(modifier = modifier.size(100.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = AIGradient,
                radius = size.minDimension / 2,
                style = Stroke(width = 4.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(20f, 10f), rotation))
            )
        }
        Text("🧠", fontSize = 32.sp)
    }
}

@Composable
fun AIBadge(label: String = "AI POWERED") {
    Surface(
        color = HoloPurple.copy(alpha = 0.1f),
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(1.dp, HoloPurple.copy(alpha = 0.4f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = HoloPurple, modifier = Modifier.size(12.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = HoloPurple, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ComicPanelFrame(
    modifier: Modifier = Modifier,
    borderWidth: Dp = 2.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalComicColors.current
    Surface(
        modifier = modifier.shadow(8.dp, RoundedCornerShape(4.dp)),
        color = colors.surface,
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(borderWidth, colors.panelBorder)
    ) {
        Box(content = content)
    }
}

@Composable
fun HolographicCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition()
    val offset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(tween(5000, easing = LinearEasing))
    )
    
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Surface1,
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(HoloPurple, ElectricBlue, NeonGreen, HoloPurple),
                start = Offset(offset, 0f),
                end = Offset(offset + 300f, 300f)
            )
        )
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun AIThinkingIndicator() {
    val infiniteTransition = rememberInfiniteTransition()
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse)
    )
    
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(3) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(HoloPurple).alpha(alpha))
        }
    }
}

@Composable
fun ComicActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = ComicRed
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(56.dp).comicBorder(Color.Black, 2.dp, RoundedCornerShape(12.dp)),
        colors = ButtonDefaults.buttonColors(containerColor = containerColor),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(text.uppercase(), style = ComicTypography.ComicHeadline.copy(fontSize = 18.sp, color = Color.White))
    }
}

@Composable
fun ProgressRingWithIcon(
    progress: Float,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.size(64.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxSize(),
            color = ElectricBlue,
            strokeWidth = 4.dp,
            trackColor = Color.White.copy(alpha = 0.1f)
        )
        Icon(icon, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(24.dp))
    }
}

@Composable
fun QuickActionItem(text: String, icon: ImageVector, color: Color = Color.Unspecified) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(text, color = color)
    }
}

@Composable
fun AnimatedStaggerSection(
    visible: Boolean,
    delayMillis: Int,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            initialOffsetY = { 40 },
            animationSpec = tween(600, delayMillis = delayMillis, easing = EaseOutBack)
        ) + fadeIn(animationSpec = tween(600, delayMillis = delayMillis))
    ) {
        content()
    }
}
