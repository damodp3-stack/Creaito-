package com.example

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.forEachGesture
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun StudioHomeScreen(
    isDarkTheme: Boolean,
    onThemeToggle: () -> Unit,
    onCreateComicClick: () -> Unit,
    onOpenScriptClick: (String) -> Unit = {},
    onOpenIntelligenceClick: (String) -> Unit = {},
    onOpenReaderClick: (String) -> Unit = {},
    onOpenExportClick: (String) -> Unit = {},
    onOpenLabClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    val soundManager = rememberComicSoundManager()
    var listLoaded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(300)
        listLoaded = true
    }

    Scaffold(
        containerColor = colors.background,
        modifier = modifier.fillMaxSize()
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(bottom = 120.dp)
        ) {
            // 1. CINEMATIC HEADER
            item(key = "header") {
                AnimatedStaggerSection(visible = listLoaded, delayMillis = 0) {
                    CinematicStudioHeader(
                        onCreateComicClick = {
                            soundManager.playTap()
                            onCreateComicClick()
                        },
                        onThemeToggle = onThemeToggle,
                        isDarkTheme = isDarkTheme
                    )
                }
            }

            // 2. AI BRAIN STATUS PANEL
            item(key = "status") {
                AnimatedStaggerSection(visible = listLoaded, delayMillis = 100) {
                    AIBrainStatusPanel()
                }
            }

            // 3. CREATIVE MOMENTUM SECTION
            item(key = "momentum") {
                AnimatedStaggerSection(visible = listLoaded, delayMillis = 200) {
                    CreativeMomentumSection()
                }
            }

            // 4. ACTIVE PROJECTS
            item(key = "projects") {
                AnimatedStaggerSection(visible = listLoaded, delayMillis = 300) {
                    ActiveProjectsStudioSection(onOpenScriptClick, onOpenIntelligenceClick, onOpenReaderClick, onOpenExportClick)
                }
            }

            // 5. AI CREATIVE SUGGESTIONS
            item(key = "suggestions") {
                AnimatedStaggerSection(visible = listLoaded, delayMillis = 400) {
                    AICreativeSuggestions()
                }
            }

            // 6. STYLE WORKSHOP PREVIEW
            item {
                AnimatedStaggerSection(visible = listLoaded, delayMillis = 500) {
                    StyleWorkshopPreview()
                }
            }

            // 7. COMIC UNIVERSE GLIMPSE
            item {
                AnimatedStaggerSection(visible = listLoaded, delayMillis = 600) {
                    ComicUniverseGlimpse()
                }
            }

            // 8. TUTORIAL / TIPS SYSTEM
            item {
                AnimatedStaggerSection(visible = listLoaded, delayMillis = 700) {
                    TutorialTipsSystem()
                }
            }

            // 9. QUICK TOOLS STRIP
            item {
                AnimatedStaggerSection(visible = listLoaded, delayMillis = 800) {
                    QuickToolsStrip(onOpenScriptClick, onOpenIntelligenceClick, onOpenReaderClick, onOpenExportClick, onOpenLabClick)
                }
            }

            // 10. RECENTLY USED AI TOOLS
            item {
                AnimatedStaggerSection(visible = listLoaded, delayMillis = 900) {
                    RecentlyUsedAITools(onOpenScriptClick, onOpenIntelligenceClick, onOpenReaderClick, onOpenExportClick, onOpenLabClick)
                }
            }
        }
    }
}

@Composable
fun CinematicStudioHeader(
    onCreateComicClick: () -> Unit,
    onThemeToggle: () -> Unit,
    isDarkTheme: Boolean
) {
    val colors = LocalComicColors.current
    var touchPos by remember { mutableStateOf(Offset(-2000f, -2000f)) }

    var isUniverseRevealed by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(320.dp)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitFirstDown()
                        touchPos = event.position
                        val startTime = System.currentTimeMillis()
                        while (true) {
                            val event2 = awaitPointerEvent()
                            val anyPressed = event2.changes.any { it.pressed }
                            if (anyPressed) {
                                touchPos = event2.changes.first().position
                                if (System.currentTimeMillis() - startTime > 500) {
                                    isUniverseRevealed = true
                                }
                            } else {
                                isUniverseRevealed = false
                                break
                            }
                        }
                    }
                }
            }
    ) {
        // Layer 1: Animated Panels Background
        ScrollingPanelsBackground()

        // Layer 2: Blur & Color Grade Overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .blur(if (isUniverseRevealed) 20.dp else 8.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            colors.background.copy(alpha = 0.4f),
                            colors.background.copy(alpha = 0.9f)
                        )
                    )
                )
        )

        // Floating Characters Overlay
        AnimatedVisibility(
            visible = isUniverseRevealed,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("YOUR UNIVERSE RISING...", style = ComicTypography.ComicTitle.copy(color = DeepGold))
            }
        }

        // Layer 3: Interactive Halftone Overlay
        HalftoneOverlay(touchPos)

        // Layer 4: Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Time-aware greeting
                Column {
                    Text(
                        text = "GOOD MORNING, CREATOR",
                        style = ComicTypography.ComicCaption.copy(
                            color = WarmAmber,
                            letterSpacing = 2.sp,
                            fontWeight = FontWeight.Black
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Your Universe Awaits",
                        style = ComicTypography.ComicTitle.copy(
                            fontSize = 28.sp,
                            color = Color.White
                        )
                    )
                }

                // AI Status Chip
                Surface(
                    color = HoloPurple.copy(alpha = 0.2f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, HoloPurple.copy(alpha = 0.6f)),
                    modifier = Modifier.shadow(8.dp, CircleShape, spotColor = HoloPurple)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(NeonGreen)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "🤖 AI READY",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Subtitle rotation
            RotatingInspirationText()

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Today: 3 panels generated • 2 scenes written",
                style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.7f))
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Bottom Glass Action Bar
            Surface(
                color = Color.White.copy(alpha = 0.1f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeaderActionButton(
                        icon = Icons.Default.Edit,
                        label = "New Comic",
                        color = ComicRed,
                        onClick = onCreateComicClick,
                        modifier = Modifier.weight(1f)
                    )
                    HeaderActionButton(
                        icon = Icons.Default.PlayArrow,
                        label = "Continue",
                        color = ElectricBlue,
                        onClick = {},
                        modifier = Modifier.weight(1f)
                    )
                    HeaderActionButton(
                        icon = Icons.Default.Casino,
                        label = "Random",
                        color = HoloPurple,
                        onClick = {},
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Ink Drip Effect at bottom
        InkDripEdge(modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
fun ScrollingPanelsBackground() {
    val infiniteTransition = rememberInfiniteTransition()
    val scrollOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(tween(20000, easing = LinearEasing))
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val panelWidth = 200.dp.toPx()
        val panelHeight = 150.dp.toPx()
        val spacing = 16.dp.toPx()

        for (i in -2..5) {
            for (j in 0..2) {
                val x = (i * (panelWidth + spacing) - (scrollOffset % (panelWidth + spacing)))
                val y = j * (panelHeight + spacing)
                
                drawRoundRect(
                    color = Color.DarkGray.copy(alpha = 0.2f),
                    topLeft = Offset(x, y),
                    size = androidx.compose.ui.geometry.Size(panelWidth, panelHeight),
                    cornerRadius = CornerRadius(8.dp.toPx())
                )
                
                // Mock drawing inner lines
                drawLine(
                    color = Color.Gray.copy(alpha = 0.1f),
                    start = Offset(x + 20f, y + 20f),
                    end = Offset(x + panelWidth - 20f, y + panelHeight - 20f),
                    strokeWidth = 2f
                )
            }
        }
    }
}

@Composable
fun HalftoneOverlay(touchPos: Offset) {
    val infiniteTransition = rememberInfiniteTransition()
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(tween(2000), RepeatMode.Reverse)
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val dotSpacing = 16.dp.toPx()
        val baseRadius = 2.dp.toPx()

        for (x in 0..size.width.toInt() step dotSpacing.toInt()) {
            for (y in 0..size.height.toInt() step dotSpacing.toInt()) {
                val dist = Offset(x.toFloat(), y.toFloat()).minus(touchPos).getDistance()
                val factor = (1f - (dist / 500f).coerceIn(0f, 1f)) * 3f + 1f
                
                drawCircle(
                    color = Color.White.copy(alpha = 0.05f),
                    radius = baseRadius * factor * pulse,
                    center = Offset(x.toFloat(), y.toFloat())
                )
            }
        }
    }
}

@Composable
fun RotatingInspirationText() {
    val messages = listOf(
        "Your story deserves to be seen.",
        "24 panels away from your masterpiece.",
        "The AI is ready. Are you?"
    )
    var index by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(4000)
            index = (index + 1) % messages.size
        }
    }

    AnimatedContent(
        targetState = messages[index],
        transitionSpec = {
            fadeIn() + slideInVertically { it } togetherWith fadeOut() + slideOutVertically { -it }
        }
    ) { text ->
        Text(
            text = text,
            style = ComicTypography.ComicHeadline.copy(
                fontSize = 18.sp,
                color = Color.White.copy(alpha = 0.9f)
            )
        )
    }
}

@Composable
fun HeaderActionButton(
    icon: ImageVector,
    label: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = color.copy(alpha = 0.2f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
        modifier = modifier.height(48.dp).premiumPressEffect()
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            )
        }
    }
}

@Composable
fun InkDripEdge(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition()
    val dripAnim by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3000), RepeatMode.Reverse)
    )

    Canvas(modifier = modifier.fillMaxWidth().height(24.dp)) {
        val w = size.width
        val h = size.height
        val path = Path()
        path.moveTo(0f, 0f)
        
        val drips = 12
        val dripWidth = w / drips
        for (i in 0 until drips) {
            val cx = i * dripWidth + dripWidth / 2
            val seed = ((i + 1) * 0.73f) % 1f
            val dripHeight = (h * 0.4f) + (seed * h * 0.4f) + (dripAnim * 6.dp.toPx() * seed)
            path.cubicTo(
                i * dripWidth + dripWidth * 0.25f, 0f,
                i * dripWidth + dripWidth * 0.25f, dripHeight,
                cx, dripHeight
            )
            path.cubicTo(
                i * dripWidth + dripWidth * 0.75f, dripHeight,
                i * dripWidth + dripWidth * 0.75f, 0f,
                (i + 1) * dripWidth, 0f
            )
        }
        path.lineTo(w, 0f)
        path.close()
        drawPath(path, InkBlack)
    }
}

@Composable
fun AIBrainStatusPanel() {
    val colors = LocalComicColors.current
    val infiniteTransition = rememberInfiniteTransition()
    val borderOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing))
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(20.dp),
        color = Surface1,
        border = BorderStroke(
            2.dp,
            Brush.linearGradient(
                listOf(HoloPurple, ElectricBlue, HoloPurple),
                start = Offset(borderOffset, 0f),
                end = Offset(borderOffset + 400f, 400f)
            )
        )
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🧠 AI Creative Brain", style = ComicTypography.ComicHeadline.copy(color = Color.White))
                Spacer(modifier = Modifier.weight(1f))
                AIBadge("ULTIMATE")
            }
            
            Spacer(modifier = Modifier.height(20.dp))
            
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                EngineStatusItem(
                    label = "GPT-4 Story Engine",
                    desc = "Story & Dialogue AI",
                    badge = "GPT-4 Turbo",
                    progress = 0.82f,
                    progressText = "8,247 / 10,000",
                    color = NeonGreen
                )
                EngineStatusItem(
                    label = "Vision AI",
                    desc = "Reference Image AI",
                    badge = "GPT-4 Vision",
                    progress = 1.0f,
                    progressText = "Ready",
                    color = ElectricBlue
                )
                EngineStatusItem(
                    label = "Art Generation Engine",
                    desc = "Panel Art AI",
                    badge = "SDXL 1.0",
                    progress = 0.57f,
                    progressText = "577 / 1000",
                    color = ComicRed
                )
                EngineStatusItem(
                    label = "Style Transfer Engine",
                    desc = "Style & Effects AI",
                    badge = "NeuralStyle v2",
                    progress = 1.0f,
                    progressText = "Online",
                    color = HoloPurple
                )
            }

            Divider(modifier = Modifier.padding(vertical = 16.dp), color = Color.White.copy(alpha = 0.1f))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("All systems operational", style = MaterialTheme.typography.labelSmall, color = NeonGreen)
                    Text("AI Quality Score: 94/100", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.6f))
                }
                Spacer(modifier = Modifier.weight(1f))
                Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { 0.94f },
                        modifier = Modifier.fillMaxSize(),
                        color = NeonGreen,
                        trackColor = Color.White.copy(alpha = 0.1f)
                    )
                    Text("94", fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color.White)
                }
            }
        }
    }
}

@Composable
fun EngineStatusItem(
    label: String,
    desc: String,
    badge: String,
    progress: Float,
    progressText: String,
    color: Color
) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .offset(y = 6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(8.dp))
                Surface(color = color.copy(alpha = 0.1f), shape = RoundedCornerShape(4.dp)) {
                    Text(
                        badge,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = color,
                        fontSize = 8.sp
                    )
                }
            }
            Text(desc, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                color = color,
                trackColor = Color.White.copy(alpha = 0.05f)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(progressText, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f), modifier = Modifier.offset(y = 2.dp))
    }
}

@Composable
fun CreativeMomentumSection() {
    Column(modifier = Modifier.padding(16.dp)) {
        Text("📊 YOUR CREATIVE MOMENTUM", style = ComicTypography.ComicCaption.copy(color = ComicRed))
        Spacer(modifier = Modifier.height(12.dp))
        
        Surface(
            color = Surface1,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Contribution Grid
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(7) { day ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            repeat(4) { week ->
                                val intensity = (0..3).random()
                                val color = when(intensity) {
                                    0 -> Color.DarkGray.copy(alpha = 0.2f)
                                    1 -> ComicRed.copy(alpha = 0.3f)
                                    2 -> ComicRed.copy(alpha = 0.6f)
                                    else -> ComicRed
                                }
                                Box(modifier = Modifier.size(12.dp).clip(RoundedCornerShape(2.dp)).background(color))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(verticalArrangement = Arrangement.Center, modifier = Modifier.fillMaxHeight()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("🔥 5 Day Streak!", style = ComicTypography.ComicHeadline.copy(fontSize = 16.sp, color = WarmAmber))
                        }
                        Text("Best: 12 panels in one day", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f))
                        Text("This week: 34 panels", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f))
                    }
                }
            }
        }
    }
}

@Composable
fun ActiveProjectsStudioSection(
    onOpenScriptClick: (String) -> Unit,
    onOpenIntelligenceClick: (String) -> Unit,
    onOpenReaderClick: (String) -> Unit,
    onOpenExportClick: (String) -> Unit
) {
    Column(modifier = Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column {
                Text("🎬 ACTIVE PROJECTS", style = ComicTypography.ComicCaption.copy(color = ElectricBlue))
                Text("Continue where you left off", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.5f))
            }
            Spacer(modifier = Modifier.weight(1f))
            Text("See All →", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
        }
        
        Spacer(modifier = Modifier.height(12.dp))

        // Featured Project Card
        Surface(
            modifier = Modifier.fillMaxWidth().height(220.dp),
            shape = RoundedCornerShape(20.dp),
            color = Surface1,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
        ) {
            Box {
                // Background scrolling strips
                Column(modifier = Modifier.fillMaxSize().alpha(0.2f)) {
                    repeat(3) { row ->
                        val infiniteTransition = rememberInfiniteTransition()
                        val offset by infiniteTransition.animateFloat(
                            initialValue = 0f,
                            targetValue = if (row % 2 == 0) 1000f else -1000f,
                            animationSpec = infiniteRepeatable(tween(30000, easing = LinearEasing))
                        )
                        Row(modifier = Modifier.offset(x = offset.dp)) {
                            repeat(10) {
                                Box(modifier = Modifier.size(100.dp, 70.dp).padding(4.dp).clip(RoundedCornerShape(4.dp)).background(Color.Gray))
                            }
                        }
                    }
                }
                
                // Gradient Overlay
                Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f)))))

                // Content
                Column(modifier = Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.Bottom) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("SHADOW TIGER", style = ComicTypography.ComicTitle.copy(fontSize = 24.sp, color = Color.White))
                            Text("Last edited: 2 hours ago", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f))
                        }
                        ProgressRingWithIcon(0.67f, Icons.Default.Edit, modifier = Modifier.size(48.dp))
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🎨 Art Gen Complete - Needs Dialogue", style = MaterialTheme.typography.labelSmall, color = NeonGreen)
                        Spacer(modifier = Modifier.weight(1f))
                        Button(
                        onClick = { onOpenScriptClick("SHADOW TIGER") },
                        colors = ButtonDefaults.buttonColors(containerColor = ComicRed),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.premiumPressEffect()
                    ) {
                        Text("→ SCRIPT", fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onOpenReaderClick("SHADOW TIGER") },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.premiumPressEffect()
                    ) {
                        Text("→ READER", fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onOpenExportClick("SHADOW TIGER") },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.premiumPressEffect()
                    ) {
                        Text("→ EXPORT", fontSize = 10.sp, fontWeight = FontWeight.Black, color = Color.Black)
                    }
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        // Small grid
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SmallProjectCard("Neon Nights", 0.45f, Modifier.weight(1f))
            SmallProjectCard("Space Cat", 0.90f, Modifier.weight(1f))
        }
    }
}

@Composable
fun SmallProjectCard(title: String, progress: Float, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.height(100.dp),
        shape = RoundedCornerShape(12.dp),
        color = Surface2,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.weight(1f).height(4.dp).clip(CircleShape),
                    color = ElectricBlue,
                    trackColor = Color.White.copy(alpha = 0.1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f))
            }
        }
    }
}

@Composable
fun AICreativeSuggestions() {
    val options = listOf(
        Triple("Continue & Expand", "Your Shadow Tiger comic needs an Act 3 twist. AI has 3 plot twists ready for you.", "See Twists →"),
        Triple("New Idea Spark", "Based on your style, AI suggests: 'A chef who discovers their recipes predict the future'", "Start This Comic →"),
        Triple("Skill Builder", "Your dialogue is great! Try: Panel composition challenge. AI will analyze your panel layouts.", "Take Challenge →")
    )
    var index by remember { mutableStateOf(0) }

    Column(modifier = Modifier.padding(16.dp)) {
        Text("💡 AI CREATIVE LAB", style = ComicTypography.ComicCaption.copy(color = HoloPurple))
        Spacer(modifier = Modifier.height(12.dp))
        
        HolographicCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(options[index].first, style = ComicTypography.ComicHeadline.copy(color = Color.White, fontSize = 18.sp))
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = { index = (index + 1) % options.size }) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = ElectricBlue)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(options[index].second, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.8f))
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = HoloPurple)
            ) {
                Text(options[index].third)
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                repeat(options.size) { i ->
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (i == index) HoloPurple else Color.White.copy(alpha = 0.2f))
                            .padding(horizontal = 4.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
            }
        }
    }
}

@Composable
fun StyleWorkshopPreview() {
    val styles = listOf("Ink Wash", "80s Neon", "Woodcut", "Digital Manga", "Vintage Print")
    Column(modifier = Modifier.padding(top = 16.dp)) {
        Text("🎨 STYLE WORKSHOP", style = ComicTypography.ComicCaption.copy(color = ElectricBlue), modifier = Modifier.padding(horizontal = 16.dp))
        Spacer(modifier = Modifier.height(12.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(styles) { style ->
                Surface(
                    modifier = Modifier.size(160.dp, 120.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = Surface2,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
                ) {
                    Box {
                        // Mock art pattern
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(Brush.linearGradient(listOf(Color.DarkGray, Color.Black)))
                        }
                        Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.Bottom) {
                            Text(style, style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Black)
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                onClick = {},
                                color = ElectricBlue,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text("TRY THIS", modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 8.sp, fontWeight = FontWeight.Black, color = Color.Black)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ComicUniverseGlimpse() {
    val characters = listOf("Tiger", "Nova", "Rex", "Ghost", "Luna")
    Column(modifier = Modifier.padding(top = 24.dp)) {
        Text("🌍 YOUR COMIC UNIVERSE", style = ComicTypography.ComicCaption.copy(color = DeepGold), modifier = Modifier.padding(horizontal = 16.dp))
        Spacer(modifier = Modifier.height(12.dp))
        
        Surface(modifier = Modifier.fillMaxWidth().height(100.dp), color = Surface1) {
            val infiniteTransition = rememberInfiniteTransition()
            val offset by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1000f,
                animationSpec = infiniteRepeatable(tween(20000, easing = LinearEasing))
            )
            
            Row(modifier = Modifier.fillMaxSize().offset(x = -offset.dp), verticalAlignment = Alignment.CenterVertically) {
                repeat(20) { i ->
                    val char = characters[i % characters.size]
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 16.dp)) {
                        Box(modifier = Modifier.size(48.dp).clip(CircleShape).background(Color.Gray))
                        Text(char, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f))
                    }
                }
            }
        }
        
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("3 heroes • 2 villains • 8 stories", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.4f))
            Text("Open Universe →", style = MaterialTheme.typography.labelSmall, color = DeepGold, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun TutorialTipsSystem() {
    Column(modifier = Modifier.padding(16.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = Surface2,
            border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.2f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Lightbulb, contentDescription = null, tint = WarmAmber, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("PRO TIP: DYNAMIC PANELS", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Black)
                    Spacer(modifier = Modifier.weight(1f))
                    Text("3 of 8", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.3f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Try using diagonal gutters between panels to increase the sense of action in your fight scenes. AI can automatically adjust layouts for this.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    Text("Don't show again", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.3f), modifier = Modifier.clickable {  })
                }
            }
        }
    }
}

@Composable
fun QuickToolsStrip(onOpenScriptClick: (String) -> Unit, onOpenIntelligenceClick: (String) -> Unit, onOpenReaderClick: (String) -> Unit, onOpenExportClick: (String) -> Unit, onOpenLabClick: () -> Unit) {
    val tools = listOf(
        "Style Transfer" to Icons.Default.Palette,
        "Dialogue Enhancer" to Icons.Default.Chat,
        "Layout Gen" to Icons.Default.AutoAwesome,
        "Art Regen" to Icons.Default.Refresh,
        "Script Writer" to Icons.Default.Description,
        "Storyboard AI" to Icons.Default.Psychology,
        "Reader Studio" to Icons.Default.AutoStories,
        "Export Studio" to Icons.Default.FileUpload,
        "AI Lab" to Icons.Default.Science,
        "Comic Analyzer" to Icons.Default.Assessment
    )
    
    Column(modifier = Modifier.padding(top = 16.dp)) {
        Text("⚡ QUICK TOOLS", style = ComicTypography.ComicCaption.copy(color = ComicRed), modifier = Modifier.padding(horizontal = 16.dp))
        Spacer(modifier = Modifier.height(12.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(tools) { (label, icon) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        modifier = Modifier.size(64.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = Surface1,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)),
                        onClick = { 
                            if (label == "Script Writer") onOpenScriptClick("Active Comic") 
                            if (label == "Storyboard AI") onOpenIntelligenceClick("mock-id")
                            if (label == "Reader Studio") onOpenReaderClick("mock-id")
                            if (label == "Export Studio") onOpenExportClick("mock-id")
                            if (label == "AI Lab") onOpenLabClick()
                        }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(icon, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(28.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White, fontSize = 9.sp, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
fun RecentlyUsedAITools(onOpenScriptClick: (String) -> Unit, onOpenIntelligenceClick: (String) -> Unit, onOpenReaderClick: (String) -> Unit, onOpenExportClick: (String) -> Unit, onOpenLabClick: () -> Unit) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text("RECENT AI TOOLS", style = ComicTypography.ComicCaption.copy(color = Color.White.copy(alpha = 0.4f)))
        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RecentToolCard("Lab", NeonGreen, { onOpenLabClick() }, Modifier.weight(1f))
            RecentToolCard("Export", ElectricBlue, { onOpenExportClick("mock-id") }, Modifier.weight(1f))
            RecentToolCard("Script", ComicRed, { onOpenScriptClick("Active Comic") }, Modifier.weight(1f))
        }
    }
}

@Composable
fun RecentToolCard(label: String, color: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.height(50.dp).clickable { onClick() },
        shape = RoundedCornerShape(8.dp),
        color = Surface2,
        border = BorderStroke(1.dp, color.copy(alpha = 0.1f))
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp)) {
            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
            Spacer(modifier = Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}
