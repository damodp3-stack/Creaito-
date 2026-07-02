package com.example

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.lerp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// --- Workflow Step Definition ---
enum class StepStatus {
    PENDING,
    ACTIVE,
    REVIEWING,
    COMPLETED
}

data class WorkflowStepData(
    val index: Int,
    val icon: String,
    val name: String,
    val durationSeconds: Int,
    val subSteps: List<String>
)

// --- Confetti Particle for Completion State ---
data class ConfettiParticle(
    var x: Float,
    var y: Float,
    val vx: Float,
    val vy: Float,
    val color: Color,
    val size: Float,
    var alpha: Float = 1.0f,
    var rotation: Float = 0f,
    val rotationSpeed: Float
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkflowProgressScreen(
    isDarkTheme: Boolean,
    onThemeToggle: () -> Unit,
    onBackClick: () -> Unit,
    onComplete: () -> Unit = {},
    ideaText: String,
    genreId: String,
    subGenre: String,
    styleId: String,
    totalPages: Int,
    panelsPerPage: Int,
    targetAudience: String,
    tone: Float,
    artDetail: String,
    includeNarration: Boolean,
    autoContinue: Boolean,
    language: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    // Determine comic title based on idea or default
    val comicTitle = remember(ideaText) {
        val lowercase = ideaText.lowercase()
        when {
            lowercase.contains("samurai") || lowercase.contains("kenzo") -> "The Crimson Ronin's Fate"
            lowercase.contains("shadow") || lowercase.contains("tiger") -> "The Shadow Tiger's Awakening"
            lowercase.contains("wizard") || lowercase.contains("bake") -> "Extreme Baking Spell"
            lowercase.contains("detective") || lowercase.contains("shadow") -> "The Case of Lost Shadows"
            ideaText.isNotBlank() && ideaText.length > 5 -> {
                val words = ideaText.trim().split("\\s+".toRegex())
                val prefix = if (words.size > 2) "${words[0].capitalize()} ${words[1].capitalize()}" else "The Legend of"
                "Chronicles of $prefix"
            }
            else -> "The Shadow Tiger's Awakening"
        }
    }

    // Workflow step static configurations
    val steps = remember {
        listOf(
            WorkflowStepData(0, "📝", "Story Generation", 10, listOf("Analyzing idea", "Building plot", "Creating acts")),
            WorkflowStepData(1, "👥", "Character Creation", 8, listOf("Naming characters", "Designing looks", "Writing personalities")),
            WorkflowStepData(2, "🎬", "Scene Planning", 6, listOf("Breaking into scenes", "Planning angles", "Setting moods")),
            WorkflowStepData(3, "🎨", "Art Generation", 15, listOf("Panel 1/24", "Panel 6/24", "Panel 12/24", "Panel 18/24", "Panel 24/24")),
            WorkflowStepData(4, "💬", "Dialogue Writing", 8, listOf("Writing script", "Adding captions", "Sound effects")),
            WorkflowStepData(5, "✨", "Final Assembly", 5, listOf("Adding bubbles", "Layout", "Quality check"))
        )
    }

    // ==========================================
    // 1. DYNAMIC SYSTEM STATES
    // ==========================================
    var activeStepIndex by remember { mutableIntStateOf(0) }
    var stepStatuses = remember { mutableStateListOf(*Array(6) { if (it == 0) StepStatus.ACTIVE else StepStatus.PENDING }) }
    var stepProgresses = remember { mutableStateListOf(*Array(6) { 0f }) }
    var subStepIndices = remember { mutableStateListOf(*Array(6) { 0 }) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }

    // Speed Control Modes: "Careful" (pause at every step), "Fast" (only pause for art), "Turbo" (skip review)
    var speedMode by remember { mutableStateOf(if (autoContinue) "Turbo" else "Careful") }

    // Human Review States
    var showReviewOverlay by remember { mutableStateOf(false) }
    var reviewingStepIndex by remember { mutableIntStateOf(0) }

    // Customization Panel states
    var showCustomizeSidePanel by remember { mutableStateOf(false) }
    
    // Live preview states
    var isLivePreviewExpanded by remember { mutableStateOf(false) }
    var livePreviewDragOffset by remember { mutableFloatStateOf(0f) }
    
    // Cancel & Save confirmation Dialog
    var showCancelDialog by remember { mutableStateOf(false) }
    var saveProgressOnCancel by remember { mutableStateOf(true) }

    // Completion / Confetti State
    var isCompleted by remember { mutableStateOf(false) }
    val confettiParticles = remember { mutableStateListOf<ConfettiParticle>() }

    // Customize side panel variables
    var editableTitle by remember { mutableStateOf(comicTitle) }
    var editableSynopsis by remember { mutableStateOf(ideaText.ifBlank { "A mysterious journey through an uncharted fantasy wonderland where clockwork trees bloom under double moons." }) }
    var themeChips = remember { mutableStateListOf("Adventure", "Cyberpunk", "Action", "Drama") }
    var editToneValue by remember { mutableFloatStateOf(tone) }

    // Character profiles for character review
    val characterProfiles = remember {
        mutableStateListOf(
            Pair("Kenzo", "A rugged veteran samurai with mechanical visors, seeking penance for his past actions."),
            Pair("V-37", "A quirky spherical hover-drone companion that emits soft neon humor and status reports."),
            Pair("The Shadow Warden", "The mysterious void warlord who can control shadows and harvest energy.")
        )
    }

    // Dialogues for dialogue review
    val dialogueLines = remember {
        mutableStateListOf(
            Triple("Kenzo", "The storms are closing in. We have no time left.", "Main Panel"),
            Triple("V-37", "Beep-boop! Thunderstorm voltage is over 9000%, boss!", "Bubble Left"),
            Triple("Shadow Warden", "Welcome to the end of your era, Ronin...", "Narration Box")
        )
    }

    // Art adjust styles
    var artContrastValue by remember { mutableFloatStateOf(0.5f) }
    var artBrightnessValue by remember { mutableFloatStateOf(0.6f) }
    var selectedArtStyleOverride by remember { mutableStateOf(styleId) }

    // ==========================================
    // 2. SIMULATOR LOGIC (LaunchedEffect Loop)
    // ==========================================
    // Master timer
    LaunchedEffect(isCompleted, showReviewOverlay, showCustomizeSidePanel) {
        while (!isCompleted && !showReviewOverlay && !showCustomizeSidePanel) {
            delay(1000L)
            elapsedSeconds++
        }
    }

    // Step Simulator Loop
    LaunchedEffect(activeStepIndex, showReviewOverlay, showCustomizeSidePanel, isCompleted, speedMode) {
        if (isCompleted || showReviewOverlay || showCustomizeSidePanel) return@LaunchedEffect

        val activeStep = steps.getOrNull(activeStepIndex) ?: return@LaunchedEffect
        val stepDuration = activeStep.durationSeconds
        val totalTicks = stepDuration * 10 // 10 ticks per second for smooth bar progress
        val tickDelay = 100L

        // Initialize or resume state
        stepStatuses[activeStepIndex] = StepStatus.ACTIVE

        var currentProgress = stepProgresses[activeStepIndex]
        val startTick = (currentProgress * totalTicks).toInt()

        for (tick in startTick..totalTicks) {
            if (showReviewOverlay || showCustomizeSidePanel) break

            delay(tickDelay)
            currentProgress = tick.toFloat() / totalTicks
            stepProgresses[activeStepIndex] = currentProgress

            // Calculate active sub-step index based on progress split
            val subStepCount = activeStep.subSteps.size
            val currentSubIndex = ((currentProgress * subStepCount).toInt()).coerceAtMost(subStepCount - 1)
            subStepIndices[activeStepIndex] = currentSubIndex

            // Art generation specific: increase panel count visually
            if (activeStepIndex == 3) {
                // Art step. Sub-steps has 5 increments
            }
        }

        // When step reaches 100% progress
        if (stepProgresses[activeStepIndex] >= 1.0f) {
            val shouldPause = when (speedMode) {
                "Careful" -> true
                "Fast" -> activeStepIndex == 3 // Only pause for Art (step 3)
                else -> false // Turbo (never pause)
            }

            if (shouldPause) {
                // Pause and show human review overlay
                stepStatuses[activeStepIndex] = StepStatus.REVIEWING
                reviewingStepIndex = activeStepIndex
                showReviewOverlay = true
            } else {
                // Auto-complete and proceed
                stepStatuses[activeStepIndex] = StepStatus.COMPLETED
                if (activeStepIndex < 5) {
                    activeStepIndex++
                    stepStatuses[activeStepIndex] = StepStatus.ACTIVE
                } else {
                    isCompleted = true
                }
            }
        }
    }

    // Confetti Engine loop
    LaunchedEffect(isCompleted) {
        if (isCompleted) {
            // Spawn 100 initial random confetti particles
            for (i in 0..120) {
                confettiParticles.add(
                    ConfettiParticle(
                        x = Random.nextFloat() * 1000f,
                        y = -Random.nextFloat() * 500f,
                        vx = Random.nextFloat() * 8f - 4f,
                        vy = Random.nextFloat() * 6f + 3f,
                        color = listOf(
                            Color(0xFFFF1744), Color(0xFF00E676), Color(0xFF2979FF),
                            Color(0xFFFFD600), Color(0xFFD500F9), Color(0xFF00E5FF)
                        ).random(),
                        size = Random.nextFloat() * 12f + 8f,
                        rotationSpeed = Random.nextFloat() * 5f - 2.5f
                    )
                )
            }

            // Loop animation
            while (true) {
                delay(16L) // ~60fps
                for (i in confettiParticles.indices) {
                    val p = confettiParticles[i]
                    p.x += p.vx
                    p.y += p.vy
                    p.rotation += p.rotationSpeed
                    // Recycle particles that hit bottom
                    if (p.y > 2000f) {
                        p.y = -50f
                        p.x = Random.nextFloat() * 1000f
                    }
                }
            }
        }
    }

    // ==========================================
    // 3. BACKGROUND gradient SHIFTING ANIMATION
    // ==========================================
    val infiniteTransition = rememberInfiniteTransition(label = "SlowGradientShift")
    val backgroundShiftProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bgShift"
    )

    // Interpolate colors dynamically
    val dynamicGradientBrush = remember(backgroundShiftProgress) {
        val color1 = lerp(Color(0xFF0D1B2A), Color(0xFF10132B), backgroundShiftProgress)
        val color2 = lerp(Color(0xFF1F1A3A), Color(0xFF29103F), backgroundShiftProgress)
        val color3 = lerp(Color(0xFF2E0814), Color(0xFF072124), backgroundShiftProgress)

        Brush.verticalGradient(
            colors = listOf(color1, color2, color3)
        )
    }

    // Brain pulsing icon animation
    val brainPulsingFactor by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "brainPulse"
    )

    // Circular progress rotators
    val dashedRingRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ringRotate"
    )

    // Calculate total layout progress across all steps
    val overallPercent = remember(stepProgresses) {
        val totalPrg = stepProgresses.sum()
        ((totalPrg / 6.0f) * 100f).toInt().coerceIn(0, 100)
    }

    // ==========================================
    // 4. DESIGN UI RENDERING
    // ==========================================
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(dynamicGradientBrush)
    ) {
        // Main Scroll Column with Header and Timeline
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Immersive Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ComicSpacing.md, vertical = ComicSpacing.sm),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Title or Info
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(Color(0xFF00E676), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(ComicSpacing.xs))
                    Text(
                        text = "AI PIPELINE GENERATING",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF00E676),
                            letterSpacing = 1.5.sp
                        )
                    )
                }

                // Close Cancel button top right
                IconButton(
                    onClick = { showCancelDialog = true },
                    modifier = Modifier
                        .size(36.dp)
                        .background(Color.White.copy(alpha = 0.12f), CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Stop Generation",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Primary scrolling layout containing top progress and timeline steps
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = ComicSpacing.md,
                    top = ComicSpacing.sm,
                    end = ComicSpacing.md,
                    bottom = if (isLivePreviewExpanded) 420.dp else 240.dp // Leave generous space for preview sheet at bottom
                ),
                verticalArrangement = Arrangement.spacedBy(ComicSpacing.md)
            ) {

                // ==========================================
                // HEADER SECTION (Progress Ring & Brain Pulse)
                // ==========================================
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = ComicSpacing.md),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // AI Pulsing Brain/Chip
                        Box(
                            modifier = Modifier
                                .scale(brainPulsingFactor)
                                .size(64.dp)
                                .background(
                                    brush = Brush.radialGradient(
                                        colors = listOf(Color(0xFFFF1744).copy(alpha = 0.4f), Color.Transparent),
                                        radius = 120f
                                    ),
                                    shape = CircleShape
                                )
                                .border(2.dp, Color(0xFFFF1744), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("🧠", fontSize = 28.sp)
                        }

                        Spacer(modifier = Modifier.height(ComicSpacing.sm))

                        // Large Bold Titles
                        Text(
                            text = "AI is Creating Your Comic",
                            style = ComicTypography.ComicFont.copy(
                                fontSize = 24.sp,
                                color = Color.White
                            ),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "“$comicTitle”",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontStyle = FontStyle.Italic,
                                color = Color.White.copy(alpha = 0.7f)
                            ),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(ComicSpacing.md))

                        // 120dp Diameter Overall Progress Ring
                        Box(
                            modifier = Modifier.size(140.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            // Rotating dashed outer ring for active futuristic feel
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .rotate(dashedRingRotation)
                            ) {
                                drawArc(
                                    color = Color.White.copy(alpha = 0.2f),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(
                                        width = 3.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f), 0f)
                                    )
                                )
                            }

                            // Solid progress background ring
                            Canvas(modifier = Modifier.size(120.dp)) {
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.1f),
                                    style = Stroke(width = 10.dp.toPx())
                                )
                            }

                            // Red progress arc
                            val progressSweep = (overallPercent / 100f) * 360f
                            Canvas(modifier = Modifier.size(120.dp)) {
                                drawArc(
                                    color = Color(0xFFFF1744),
                                    startAngle = -90f,
                                    sweepAngle = progressSweep,
                                    useCenter = false,
                                    style = Stroke(
                                        width = 10.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                )
                            }

                            // Center percentage text
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$overallPercent%",
                                    style = ComicTypography.ComicFont.copy(
                                        fontSize = 32.sp,
                                        color = Color.White
                                    )
                                )
                                Text(
                                    text = "total progress",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = Color.White.copy(alpha = 0.5f),
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(ComicSpacing.xs))

                        // Below ring: active step name
                        val activeStepName = remember(activeStepIndex) {
                            steps.getOrNull(activeStepIndex)?.name ?: "Completing assembly..."
                        }
                        Text(
                            text = activeStepName.uppercase(),
                            style = ComicTypography.ComicFont.copy(
                                fontSize = 14.sp,
                                color = Color(0xFFFF1744),
                                letterSpacing = 1.sp
                            )
                        )
                    }
                }

                // ==========================================
                // WORKFLOW STEPS TIMELINE
                // ==========================================
                item {
                    Text(
                        text = "WORKFLOW TIMELINE",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Black,
                            color = Color.White.copy(alpha = 0.6f),
                            letterSpacing = 1.sp
                        ),
                        modifier = Modifier.padding(bottom = ComicSpacing.xs)
                    )
                }

                itemsIndexed(steps) { idx, step ->
                    val status = stepStatuses[idx]
                    val progress = stepProgresses[idx]
                    val currentSubIndex = subStepIndices[idx]

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(),
                        horizontalArrangement = Arrangement.spacedBy(ComicSpacing.md)
                    ) {
                        // Left Timeline indicator with connector line
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(36.dp)
                        ) {
                            // Status icon/bubble
                            TimelineStatusIndicator(
                                status = status,
                                index = idx + 1,
                                colors = colors
                            )

                            // Connecting line below to next step
                            if (idx < 5) {
                                val connectorColor = when (status) {
                                    StepStatus.COMPLETED -> Color(0xFF00E676)
                                    StepStatus.ACTIVE, StepStatus.REVIEWING -> Color(0xFF2979FF)
                                    else -> Color.White.copy(alpha = 0.15f)
                                }
                                val connectorStroke = if (status == StepStatus.ACTIVE) {
                                    // Dashed line
                                    PathEffect.dashPathEffect(floatArrayOf(10f, 10f), dashedRingRotation)
                                } else null

                                Canvas(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .width(3.dp)
                                ) {
                                    drawLine(
                                        color = connectorColor,
                                        start = Offset(size.width / 2, 0f),
                                        end = Offset(size.width / 2, size.height),
                                        strokeWidth = 3.dp.toPx(),
                                        pathEffect = connectorStroke
                                    )
                                }
                            }
                        }

                        // Timeline Step Content Card
                        TimelineStepCard(
                            step = step,
                            status = status,
                            progress = progress,
                            currentSubIndex = currentSubIndex,
                            colors = colors,
                            onReviewClick = {
                                reviewingStepIndex = idx
                                showReviewOverlay = true
                            }
                        )
                    }
                }
            }
        }

        // ==========================================
        // SPEED CONTROL & LIVE PREVIEW MINI BAR (AT BOTTOM)
        // ==========================================
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color(0xFF090A15).copy(alpha = 0.95f), Color(0xFF090A15))
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(ComicSpacing.md),
                verticalArrangement = Arrangement.spacedBy(ComicSpacing.sm)
            ) {
                // Row 1: Bottom Action Controls (Cancel / Speed Control / Expand Preview)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Speed Control toggle
                    Column {
                        Text(
                            text = "⚡ SPEED CONTROLLER",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Black,
                                color = Color.White.copy(alpha = 0.5f)
                            )
                        )
                        Row(
                            modifier = Modifier
                                .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(ComicShapes.Small))
                                .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(ComicShapes.Small))
                                .padding(2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            listOf("Careful", "Fast", "Turbo").forEach { mode ->
                                val selected = speedMode == mode
                                val activeColor = when (mode) {
                                    "Careful" -> Color(0xFF00E676)
                                    "Fast" -> Color(0xFF2979FF)
                                    else -> Color(0xFFFF1744)
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (selected) activeColor else Color.Transparent)
                                        .clickable { speedMode = mode }
                                        .padding(horizontal = ComicSpacing.sm, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = mode,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Black,
                                            color = if (selected) Color.White else Color.White.copy(alpha = 0.6f)
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Elapsed duration
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "ELAPSED TIME",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Black,
                                color = Color.White.copy(alpha = 0.5f)
                            )
                        )
                        Text(
                            text = "${elapsedSeconds}s",
                            style = ComicTypography.ComicFont.copy(
                                fontSize = 16.sp,
                                color = Color.White
                            )
                        )
                    }
                }

                // Drag handle or toggle button for Live Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(ComicShapes.Medium))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(ComicShapes.Medium))
                        .clickable { isLivePreviewExpanded = !isLivePreviewExpanded }
                        .padding(ComicSpacing.sm)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("👁️", fontSize = 18.sp)
                            Spacer(modifier = Modifier.width(ComicSpacing.sm))
                            Text(
                                text = "Live Generation Preview (Click to Toggle)",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Black,
                                    color = Color.White
                                )
                            )
                        }
                        
                        Icon(
                            imageVector = if (isLivePreviewExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                            contentDescription = "Expand Preview",
                            tint = Color.White.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }

        // ==========================================
        // COLLAPSIBLE / DRAGGABLE LIVE PREVIEW DRAWER
        // ==========================================
        AnimatedVisibility(
            visible = isLivePreviewExpanded,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
            ) + fadeIn(),
            exit = slideOutVertically(
                targetOffsetY = { it }
            ) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .zIndex(10f)
        ) {
            LivePreviewPanelContent(
                activeStepIndex = activeStepIndex,
                stepProgress = stepProgresses[3], // Art progress
                comicTitle = editableTitle,
                genreId = genreId,
                onCloseClick = { isLivePreviewExpanded = false },
                characterProfiles = characterProfiles,
                editableSynopsis = editableSynopsis
            )
        }

        // ==========================================
        // HUMAN REVIEW OVERLAY (Slide Up Backdrop Dialog)
        // ==========================================
        if (showReviewOverlay) {
            ReviewOverlayContent(
                stepIndex = reviewingStepIndex,
                comicTitle = editableTitle,
                synopsis = editableSynopsis,
                characterProfiles = characterProfiles,
                dialogueLines = dialogueLines,
                stepProgress = stepProgresses[reviewingStepIndex],
                colors = colors,
                onAcceptClick = {
                    showReviewOverlay = false
                    stepStatuses[reviewingStepIndex] = StepStatus.COMPLETED
                    // Move to next step
                    if (reviewingStepIndex < 5) {
                        activeStepIndex = reviewingStepIndex + 1
                        stepStatuses[activeStepIndex] = StepStatus.ACTIVE
                    } else {
                        isCompleted = true
                    }
                },
                onRedoClick = {
                    showReviewOverlay = false
                    // Reset this step's progress and retry
                    stepProgresses[reviewingStepIndex] = 0f
                    stepStatuses[reviewingStepIndex] = StepStatus.ACTIVE
                    activeStepIndex = reviewingStepIndex
                },
                onCustomizeClick = {
                    showCustomizeSidePanel = true
                }
            )
        }

        // ==========================================
        // CUSTOMIZATION SIDE PANEL (Slides in from Right)
        // ==========================================
        AnimatedVisibility(
            visible = showCustomizeSidePanel,
            enter = slideInHorizontally(
                initialOffsetX = { it },
                animationSpec = spring(stiffness = Spring.StiffnessMedium)
            ) + fadeIn(),
            exit = slideOutHorizontally(
                targetOffsetX = { it }
            ) + fadeOut(),
            modifier = Modifier
                .fillMaxHeight()
                .width(LocalConfiguration.current.screenWidthDp.dp * 0.85f)
                .align(Alignment.CenterEnd)
                .zIndex(20f)
        ) {
            CustomizationSidePanelContent(
                stepIndex = reviewingStepIndex,
                title = editableTitle,
                onTitleChange = { editableTitle = it },
                synopsis = editableSynopsis,
                onSynopsisChange = { editableSynopsis = it },
                themeChips = themeChips,
                toneValue = editToneValue,
                onToneValueChange = { editToneValue = it },
                characterProfiles = characterProfiles,
                artBrightness = artBrightnessValue,
                artContrast = artContrastValue,
                onArtBrightnessChange = { artBrightnessValue = it },
                onArtContrastChange = { artContrastValue = it },
                selectedStyle = selectedArtStyleOverride,
                onStyleChange = { selectedArtStyleOverride = it },
                onCloseClick = { showCustomizeSidePanel = false },
                onSaveAndRegenerate = {
                    scope.launch {
                        showCustomizeSidePanel = false
                        // Simulate quick regenerating flash state
                        stepProgresses[reviewingStepIndex] = 0.2f
                        stepStatuses[reviewingStepIndex] = StepStatus.ACTIVE
                        delay(1200L)
                        stepProgresses[reviewingStepIndex] = 1.0f
                        stepStatuses[reviewingStepIndex] = StepStatus.REVIEWING
                    }
                }
            )
        }

        // Backdrop tint when customization panel is active
        if (showCustomizeSidePanel) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable { showCustomizeSidePanel = false }
                    .zIndex(15f)
            )
        }

        // ==========================================
        // CANCEL & SAVE DIALOG
        // ==========================================
        if (showCancelDialog) {
            Dialog(
                onDismissRequest = { showCancelDialog = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .clip(RoundedCornerShape(ComicShapes.CardCorner))
                        .background(colors.surface)
                        .border(3.dp, colors.panelBorder, RoundedCornerShape(ComicShapes.CardCorner))
                        .padding(ComicSpacing.md)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(ComicSpacing.sm)
                    ) {
                        Text(
                            text = "🛑 STOP GENERATION?",
                            style = ComicTypography.ComicFont.copy(fontSize = 20.sp, color = colors.primary)
                        )
                        
                        Text(
                            text = "You are currently generating a spectacular comic. Do you want to pause and save your progress, or completely stop?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.panelBorder.copy(alpha = 0.8f),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(ComicSpacing.xs))

                        // Toggle Save Progress So Far
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(ComicShapes.Medium))
                                .background(colors.surfaceVariant)
                                .clickable { saveProgressOnCancel = !saveProgressOnCancel }
                                .padding(ComicSpacing.md),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Save progress so far",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Switch(
                                checked = saveProgressOnCancel,
                                onCheckedChange = { saveProgressOnCancel = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = colors.primary)
                            )
                        }

                        Spacer(modifier = Modifier.height(ComicSpacing.sm))

                        // Action buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(ComicSpacing.sm)
                        ) {
                            OutlinedButton(
                                onClick = { showCancelDialog = false },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.panelBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Cancel")
                            }

                            Button(
                                onClick = {
                                    showCancelDialog = false
                                    onBackClick() // Go back to workshop screen
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                                modifier = Modifier.weight(1.2f)
                            ) {
                                Text(
                                    text = if (saveProgressOnCancel) "Stop & Save" else "Discard All",
                                    style = MaterialTheme.typography.labelLarge.copy(color = Color.White)
                                )
                            }
                        }
                    }
                }
            }
        }

        // ==========================================
        // COMPLETION FULLSCREEN OVERLAY STATE
        // ==========================================
        if (isCompleted) {
            // Confetti Burst Layer
            Canvas(modifier = Modifier.fillMaxSize()) {
                confettiParticles.forEach { p ->
                    drawContext.canvas.save()
                    drawContext.canvas.rotate(p.rotation, p.x, p.y)
                    drawRect(
                        color = p.color.copy(alpha = p.alpha),
                        topLeft = Offset(p.x, p.y),
                        size = Size(p.size, p.size * 0.6f)
                    )
                    drawContext.canvas.restore()
                }
            }

            // Beautiful success details card overlay
            Dialog(
                onDismissRequest = {}, // Force interact with completion buttons
                properties = DialogProperties(
                    dismissOnBackPress = false,
                    dismissOnClickOutside = false,
                    usePlatformDefaultWidth = false
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .clip(RoundedCornerShape(ComicShapes.CardCorner))
                        .background(colors.surface)
                        .border(4.dp, Color(0xFF00E676), RoundedCornerShape(ComicShapes.CardCorner))
                        .padding(ComicSpacing.lg)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(ComicSpacing.md)
                    ) {
                        // Large bouncing 🎉 Emoji
                        val scaleAnim = remember { Animatable(0.4f) }
                        LaunchedEffect(Unit) {
                            scaleAnim.animateTo(
                                targetValue = 1.2f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioHighBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                            scaleAnim.animateTo(
                                targetValue = 1.0f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                            )
                        }

                        Text(
                            text = "🎉",
                            fontSize = 80.sp,
                            modifier = Modifier.scale(scaleAnim.value)
                        )

                        Text(
                            text = "YOUR COMIC IS READY!",
                            style = ComicTypography.ComicFont.copy(
                                fontSize = 24.sp,
                                color = Color(0xFF00E676),
                                letterSpacing = 1.sp
                            ),
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = "“$editableTitle”",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontStyle = FontStyle.Italic,
                                color = colors.panelBorder
                            ),
                            textAlign = TextAlign.Center
                        )

                        // Stats Card
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(ComicShapes.Medium))
                                .background(colors.surfaceVariant)
                                .border(1.5.dp, colors.panelBorder.copy(alpha = 0.15f), RoundedCornerShape(ComicShapes.Medium))
                                .padding(ComicSpacing.md)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(ComicSpacing.sm),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF00E676))
                                    Text(
                                        text = "Pipeline Completed Successfully",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black)
                                    )
                                }
                                
                                Divider(
                                    color = colors.panelBorder.copy(alpha = 0.08f),
                                    modifier = Modifier.padding(vertical = ComicSpacing.xs)
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceAround
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("PANELS", style = MaterialTheme.typography.labelSmall, color = colors.panelBorder.copy(alpha = 0.5f))
                                        Text("${totalPages * panelsPerPage}", style = ComicTypography.ComicFont.copy(fontSize = 18.sp, color = colors.primary))
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("PAGES", style = MaterialTheme.typography.labelSmall, color = colors.panelBorder.copy(alpha = 0.5f))
                                        Text("$totalPages", style = ComicTypography.ComicFont.copy(fontSize = 18.sp, color = colors.primary))
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("SPEED", style = MaterialTheme.typography.labelSmall, color = colors.panelBorder.copy(alpha = 0.5f))
                                        Text(speedMode.uppercase(), style = ComicTypography.ComicFont.copy(fontSize = 14.sp, color = Color(0xFF2979FF)))
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("TIME", style = MaterialTheme.typography.labelSmall, color = colors.panelBorder.copy(alpha = 0.5f))
                                        Text("${elapsedSeconds}s", style = ComicTypography.ComicFont.copy(fontSize = 18.sp, color = Color(0xFF00E676)))
                                    }
                                }
                            }
                        }

                        // Action Buttons
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(ComicSpacing.xs)
                        ) {
                            Button(
                                onClick = {
                                    // Navigate to Storyboard/Preview
                                    onComplete()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .comicBorder(colors.panelBorder, 2.dp, RoundedCornerShape(ComicShapes.Medium))
                            ) {
                                Text(
                                    text = "Preview Comic",
                                    style = MaterialTheme.typography.labelLarge.copy(color = Color.White, fontWeight = FontWeight.Bold)
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    // Reset progress or go back to continue editing
                                    isCompleted = false
                                    activeStepIndex = 5
                                    stepProgresses[5] = 0.8f
                                    stepStatuses[5] = StepStatus.ACTIVE
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.panelBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text("Keep Editing / Adjust")
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// TIMELINE HELPER DRAW COMPOSABLES
// ==========================================

@Composable
fun TimelineStatusIndicator(
    status: StepStatus,
    index: Int,
    colors: ComicColors
) {
    val scale = remember { Animatable(1.0f) }
    val rotateCheck = remember { Animatable(0f) }
    
    LaunchedEffect(status) {
        if (status == StepStatus.COMPLETED) {
            launch {
                scale.animateTo(1.3f, animationSpec = spring(dampingRatio = Spring.DampingRatioHighBouncy))
                scale.animateTo(1.0f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy))
            }
            launch {
                rotateCheck.animateTo(360f, animationSpec = tween(500, easing = FastOutSlowInEasing))
            }
        }
    }

    Box(
        modifier = Modifier
            .scale(scale.value)
            .size(36.dp)
            .clip(CircleShape)
            .background(
                when (status) {
                    StepStatus.COMPLETED -> Color(0xFF00E676)
                    StepStatus.ACTIVE -> Color(0xFF2979FF)
                    StepStatus.REVIEWING -> Color(0xFFFFD600)
                    else -> Color.White.copy(alpha = 0.08f)
                }
            )
            .border(
                width = 2.dp,
                color = when (status) {
                    StepStatus.COMPLETED -> Color(0xFF00E676)
                    StepStatus.ACTIVE -> Color.White
                    StepStatus.REVIEWING -> colors.panelBorder
                    else -> Color.White.copy(alpha = 0.2f)
                },
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        when (status) {
            StepStatus.COMPLETED -> Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Completed",
                tint = Color.White,
                modifier = Modifier
                    .size(18.dp)
                    .rotate(rotateCheck.value)
            )
            StepStatus.REVIEWING -> Icon(Icons.Default.RateReview, contentDescription = "Reviewing", tint = Color.Black, modifier = Modifier.size(16.dp))
            else -> {
                Text(
                    text = "$index",
                    style = ComicTypography.ComicFont.copy(
                        fontSize = 12.sp,
                        color = if (status == StepStatus.ACTIVE) Color.White else Color.White.copy(alpha = 0.5f)
                    )
                )
            }
        }
    }
}

@Composable
fun RowScope.TimelineStepCard(
    step: WorkflowStepData,
    status: StepStatus,
    progress: Float,
    currentSubIndex: Int,
    colors: ComicColors,
    onReviewClick: () -> Unit
) {
    val isPending = status == StepStatus.PENDING
    val isCompleted = status == StepStatus.COMPLETED
    val isActive = status == StepStatus.ACTIVE || status == StepStatus.REVIEWING

    // Card background & borders
    val cardBg = when {
        isCompleted -> Color(0xFFE8F5E9).copy(alpha = 0.95f)
        isActive -> Color.White
        else -> Color.White.copy(alpha = 0.05f)
    }

    val cardBorderColor = when {
        isCompleted -> Color(0xFF00E676)
        isActive -> Color(0xFF2979FF)
        else -> Color.White.copy(alpha = 0.12f)
    }

    // Shimmer highlight effect for active card
    val infiniteTransition = rememberInfiniteTransition(label = "ShimmerTransition")
    val shimmerOffset by infiniteTransition.animateFloat(
        initialValue = -300f,
        targetValue = 600f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer"
    )

    Box(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(ComicShapes.CardCorner))
            .background(cardBg)
            .drawBehind {
                if (isActive) {
                    // Shimmer highlights
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFF2979FF).copy(alpha = 0.06f),
                                Color(0xFF2979FF).copy(alpha = 0.12f),
                                Color(0xFF2979FF).copy(alpha = 0.06f),
                                Color.Transparent
                            ),
                            start = Offset(shimmerOffset, 0f),
                            end = Offset(shimmerOffset + 150f, size.height)
                        )
                    )
                }

                // Left 4dp solid border color line as requested
                val leftBorderCol = when {
                    isCompleted -> Color(0xFF00E676)
                    isActive -> Color(0xFF2979FF)
                    else -> Color.Transparent
                }
                if (leftBorderCol != Color.Transparent) {
                    drawRect(
                        color = leftBorderCol,
                        topLeft = Offset(0f, 0f),
                        size = Size(4.dp.toPx(), size.height)
                    )
                }
            }
            .border(
                width = if (isActive) 2.5.dp else 1.dp,
                color = if (isActive || isCompleted) cardBorderColor.copy(alpha = 0.25f) else cardBorderColor,
                shape = RoundedCornerShape(ComicShapes.CardCorner)
            )
            .padding(ComicSpacing.md)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(ComicSpacing.xs)) {
            // Header Row: Emoji + Title + Status indicator / Lock
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = step.icon, fontSize = 20.sp)
                    Spacer(modifier = Modifier.width(ComicSpacing.sm))
                    Text(
                        text = step.name,
                        style = ComicTypography.ComicFont.copy(
                            fontSize = 16.sp,
                            color = if (isPending) Color.White.copy(alpha = 0.4f) else Color.Black
                        )
                    )
                }

                // Top right indicator (Lock or Review button or Elapsed indicator)
                when {
                    isPending -> {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Locked",
                            tint = Color.White.copy(alpha = 0.3f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    isCompleted -> {
                        Text(
                            text = "Completed in ${step.durationSeconds}s",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF2E7D32)
                            )
                        )
                    }
                    status == StepStatus.REVIEWING -> {
                        Button(
                            onClick = onReviewClick,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD600)),
                            contentPadding = PaddingValues(horizontal = ComicSpacing.sm, vertical = 2.dp),
                            modifier = Modifier
                                .height(28.dp)
                                .comicBorder(Color.Black, 1.dp, RoundedCornerShape(ComicShapes.Small))
                        ) {
                            Text("Review ✍️", style = MaterialTheme.typography.labelSmall.copy(color = Color.Black, fontWeight = FontWeight.Black))
                        }
                    }
                    else -> {
                        // Progress Percentage
                        Text(
                            text = "${(progress * 100).toInt()}%",
                            style = ComicTypography.ComicFont.copy(
                                fontSize = 14.sp,
                                color = Color(0xFF2979FF)
                            )
                        )
                    }
                }
            }

            // Sub-steps flow representation
            if (!isPending) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    step.subSteps.forEachIndexed { sIdx, subStep ->
                        val subActive = sIdx == currentSubIndex && status == StepStatus.ACTIVE
                        val subCompleted = sIdx < currentSubIndex || isCompleted
                        
                        val subColor = when {
                            subCompleted -> if (isCompleted) Color(0xFF2E7D32) else Color(0xFF2979FF)
                            subActive -> Color(0xFF2979FF)
                            else -> Color.Black.copy(alpha = 0.25f)
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .background(
                                    color = if (subActive) Color(0xFF2979FF).copy(alpha = 0.08f) else Color.Transparent,
                                    shape = RoundedCornerShape(ComicShapes.Small)
                                )
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            // Dot indicator
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(subColor, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = subStep,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (subActive) FontWeight.Black else FontWeight.Bold,
                                    fontSize = 8.sp,
                                    color = subColor
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Sub-progress Bar for Active step
                if (status == StepStatus.ACTIVE) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(top = ComicSpacing.xs)
                    ) {
                        LinearProgressIndicator(
                            progress = { progress },
                            color = Color(0xFF2979FF),
                            trackColor = Color.Black.copy(alpha = 0.08f),
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                        )

                        // Live Status Typing indicator
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val liveStatusText = step.subSteps[currentSubIndex]
                            Text(
                                text = "AI is $liveStatusText",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontStyle = FontStyle.Italic,
                                    color = Color.Black.copy(alpha = 0.5f),
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            
                            // 3 flashing dots typing indicator
                            AnimatedTypingDots(color = Color(0xFF2979FF))
                        }
                    }
                }
            } else {
                // Locked status text
                Text(
                    text = "Awaiting upstream dependencies...",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = Color.White.copy(alpha = 0.3f),
                        fontStyle = FontStyle.Italic
                    )
                )
            }
        }
    }
}

@Composable
fun AnimatedTypingDots(color: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "TypingDots")
    val dot1Alpha by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 1000
                0.2f at 0
                1.0f at 300
                0.2f at 600
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "dot1"
    )
    val dot2Alpha by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 1000
                0.2f at 150
                1.0f at 450
                0.2f at 750
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "dot2"
    )
    val dot3Alpha by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 1000
                0.2f at 300
                1.0f at 600
                0.2f at 900
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "dot3"
    )

    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        Box(modifier = Modifier.size(4.dp).background(color.copy(alpha = dot1Alpha), CircleShape))
        Box(modifier = Modifier.size(4.dp).background(color.copy(alpha = dot2Alpha), CircleShape))
        Box(modifier = Modifier.size(4.dp).background(color.copy(alpha = dot3Alpha), CircleShape))
    }
}

// ==========================================
// LIVE PREVIEW DRAWER DRAWS
// ==========================================

@Composable
fun LivePreviewPanelContent(
    activeStepIndex: Int,
    stepProgress: Float,
    comicTitle: String,
    genreId: String,
    onCloseClick: () -> Unit,
    characterProfiles: List<Pair<String, String>>,
    editableSynopsis: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(410.dp)
            .clip(RoundedCornerShape(topStart = ComicShapes.CardCorner, topEnd = ComicShapes.CardCorner))
            .background(Color(0xFF0D0E1D))
            .border(2.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(topStart = ComicShapes.CardCorner, topEnd = ComicShapes.CardCorner))
            .padding(ComicSpacing.md)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(ComicSpacing.sm),
            modifier = Modifier.fillMaxSize()
        ) {
            // Drag handle top center
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(42.dp)
                    .height(5.dp)
                    .background(Color.White.copy(alpha = 0.3f), CircleShape)
            )

            // Header line
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("👁️", fontSize = 20.sp)
                    Spacer(modifier = Modifier.width(ComicSpacing.sm))
                    Column {
                        Text(
                            text = "LIVE STORYBOARD STREAMS",
                            style = ComicTypography.ComicFont.copy(fontSize = 14.sp, color = Color.White)
                        )
                        Text(
                            text = "Syncing live rendering canvas...",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.5f))
                        )
                    }
                }

                IconButton(
                    onClick = onCloseClick,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                }
            }

            Divider(color = Color.White.copy(alpha = 0.08f))

            // Character Avatars / Cast listing (available from step 1 onwards)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "ACTIVE CAST PROFILES:",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, color = Color.White.copy(alpha = 0.6f))
                )

                if (activeStepIndex >= 1) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(ComicSpacing.sm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(characterProfiles) { profile ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(ComicShapes.Small))
                                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(ComicShapes.Small))
                                    .padding(horizontal = ComicSpacing.sm, vertical = 6.dp)
                            ) {
                                // Mini avatar circle
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .background(Color(0xFFFF1744), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = profile.first.first().toString().uppercase(),
                                        style = ComicTypography.ComicFont.copy(fontSize = 10.sp, color = Color.White)
                                    )
                                }
                                Spacer(modifier = Modifier.width(ComicSpacing.xs))
                                Column {
                                    Text(profile.first, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Black, color = Color.White))
                                    Text(
                                        text = profile.second,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.5f), fontSize = 8.sp),
                                        modifier = Modifier.widthIn(max = 120.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "🔒 Characters will generate in Step 2...",
                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic, color = Color.White.copy(alpha = 0.3f))
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Mini Comic Strip 3 Placeholder panel slots
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "GENERATED PANEL CELLS (PAGE 1):",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, color = Color.White.copy(alpha = 0.6f))
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ComicSpacing.sm)
                ) {
                    // Three panels side-by-side
                    for (panelIdx in 1..3) {
                        val isPanelActive = activeStepIndex == 3 && stepProgress >= (panelIdx - 1) / 3.0f
                        val isPanelCompleted = activeStepIndex > 3 || (activeStepIndex == 3 && stepProgress >= panelIdx / 3.0f)
                        
                        // Panel cell
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(120.dp)
                                .clip(RoundedCornerShape(ComicShapes.Medium))
                                .background(
                                    if (isPanelCompleted) Color.Transparent else Color.White.copy(alpha = 0.05f)
                                )
                                .border(
                                    width = if (isPanelActive) 2.dp else 1.dp,
                                    color = if (isPanelActive) Color(0xFF2979FF) else Color.White.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(ComicShapes.Medium)
                                )
                        ) {
                            if (isPanelCompleted || isPanelActive) {
                                // Blur reveal visual simulation
                                val blurRadius = if (isPanelCompleted) 0.dp else 12.dp
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .blur(blurRadius)
                                        .drawBehind {
                                            // Beautiful dramatic generated gradients to represent panels
                                            val gradColors = when (panelIdx) {
                                                1 -> listOf(Color(0xFFE53935), Color(0xFF311B92))
                                                2 -> listOf(Color(0xFF00E5FF), Color(0xFF0D47A1))
                                                else -> listOf(Color(0xFF8E24AA), Color(0xFF1A0F1A))
                                            }
                                            drawRect(
                                                brush = Brush.verticalGradient(gradColors)
                                            )
                                        }
                                ) {
                                    // Custom visual doodles to make panels look like comic pages
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(6.dp),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        // Dialogue caption bubble (available in dialogue writing step 4)
                                        if (activeStepIndex >= 4) {
                                            Box(
                                                modifier = Modifier
                                                    .background(Color.White, RoundedCornerShape(4.dp))
                                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                                    .align(Alignment.CenterHorizontally)
                                            ) {
                                                Text(
                                                    text = when (panelIdx) {
                                                        1 -> "\"Look there!\""
                                                        2 -> "\"N-no way!\""
                                                        else -> "\"Prepare...\""
                                                    },
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 6.sp,
                                                        color = Color.Black,
                                                        fontWeight = FontWeight.Black
                                                    )
                                                )
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.height(2.dp))
                                        }

                                        // Panel cell number badge
                                        Box(
                                            modifier = Modifier
                                                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(2.dp))
                                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                                .align(Alignment.Start)
                                        ) {
                                            Text(
                                                text = "PANEL $panelIdx",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                            )
                                        }
                                    }
                                }
                            } else {
                                // Locked placeholder cell
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("🔒", fontSize = 16.sp)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Awaiting Art...",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, color = Color.White.copy(alpha = 0.3f))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Story Text Preview
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "STORY SYNOPSIS PREVIEW STREAM:",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, color = Color.White.copy(alpha = 0.6f))
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(ComicShapes.Medium))
                        .background(Color.White.copy(alpha = 0.04f))
                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(ComicShapes.Medium))
                        .padding(ComicSpacing.sm)
                ) {
                    Text(
                        text = if (activeStepIndex >= 0) editableSynopsis else "Story synopsis will generate in Step 1...",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = if (activeStepIndex >= 0) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.3f),
                            fontStyle = if (activeStepIndex >= 0) FontStyle.Normal else FontStyle.Italic,
                            lineHeight = 14.sp
                        ),
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// ==========================================
// HUMAN REVIEW OVERLAY DIALOGS
// ==========================================

@Composable
fun ReviewOverlayContent(
    stepIndex: Int,
    comicTitle: String,
    synopsis: String,
    characterProfiles: List<Pair<String, String>>,
    dialogueLines: List<Triple<String, String, String>>,
    stepProgress: Float,
    colors: ComicColors,
    onAcceptClick: () -> Unit,
    onRedoClick: () -> Unit,
    onCustomizeClick: () -> Unit
) {
    val stepTitle = when (stepIndex) {
        0 -> "📝 Storyboard Script"
        1 -> "👥 Character Concept Cast"
        2 -> "🎬 Scene Shot Angles"
        3 -> "🎨 Generated Panel Art"
        4 -> "💬 Bubble Dialogue Texts"
        else -> "✨ Final Comic Assembler"
    }

    // Custom bounce animation for dialogue container entrance
    val animScale = remember { Animatable(0.9f) }
    LaunchedEffect(Unit) {
        animScale.animateTo(1.0f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    }

    Dialog(
        onDismissRequest = {}, // Force interaction
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.75f))
                .padding(ComicSpacing.md),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .scale(animScale.value)
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .clip(RoundedCornerShape(ComicShapes.CardCorner))
                    .background(colors.surface)
                    .border(3.dp, Color(0xFFFFD600), RoundedCornerShape(ComicShapes.CardCorner))
                    .padding(ComicSpacing.md)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(ComicSpacing.md),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header Title row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.RateReview, contentDescription = null, tint = Color(0xFFFFD600))
                            Spacer(modifier = Modifier.width(ComicSpacing.xs))
                            Text(
                                text = "HUMAN APPROVAL REQUIRED",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFFFFD600),
                                    letterSpacing = 1.sp
                                )
                            )
                        }

                        // Close/Skip option
                        Text(
                            text = "PAUSED",
                            style = ComicTypography.ComicFont.copy(fontSize = 12.sp, color = colors.primary)
                        )
                    }

                    Divider(color = colors.panelBorder.copy(alpha = 0.08f))

                    // Step header emoji & description
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stepTitle.uppercase(),
                            style = ComicTypography.ComicFont.copy(fontSize = 18.sp, color = colors.primary),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Review the generated outputs from this pipeline step before lock-in.",
                            style = MaterialTheme.typography.bodySmall.copy(color = colors.panelBorder.copy(alpha = 0.6f)),
                            textAlign = TextAlign.Center
                        )
                    }

                    // Content Area Varies By Step
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                            .clip(RoundedCornerShape(ComicShapes.Medium))
                            .background(colors.surfaceVariant)
                            .border(1.dp, colors.panelBorder.copy(alpha = 0.12f), RoundedCornerShape(ComicShapes.Medium))
                            .padding(ComicSpacing.md)
                    ) {
                        when (stepIndex) {
                            0 -> {
                                // STORY REVIEW content
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(ComicSpacing.sm)
                                ) {
                                    Text(
                                        text = "COMIC TITLE: \"$comicTitle\"",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black, color = colors.primary)
                                    )
                                    Text(
                                        text = "DETAILED OUTLINE SYNOPSIS:",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, color = colors.panelBorder.copy(alpha = 0.5f))
                                    )
                                    Text(
                                        text = synopsis,
                                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 18.sp)
                                    )
                                    Text(
                                        text = "Is this story direction correct? Review the characters next.",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, color = Color(0xFF00E676))
                                    )
                                }
                            }
                            1 -> {
                                // CHARACTER REVIEW content
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(ComicSpacing.sm)
                                ) {
                                    Text(
                                        text = "GENERATED CHARACTER CAST ROSTER:",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black)
                                    )

                                    characterProfiles.forEach { profile ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(colors.surface.copy(alpha = 0.5f), RoundedCornerShape(ComicShapes.Small))
                                                .padding(ComicSpacing.sm)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .background(colors.primary, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = profile.first.first().toString().uppercase(),
                                                    style = ComicTypography.ComicFont.copy(fontSize = 14.sp, color = Color.White)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(ComicSpacing.sm))
                                            Column {
                                                Text(profile.first, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black))
                                                Text(profile.second, style = MaterialTheme.typography.bodySmall.copy(color = colors.panelBorder.copy(alpha = 0.6f)))
                                            }
                                        }
                                    }
                                }
                            }
                            2 -> {
                                // SCENE PLANNING REVIEW content
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(ComicSpacing.xs)
                                ) {
                                    Text(
                                        text = "PLANNED CAMERA ANGLE SHOTS:",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black)
                                    )

                                    val scenes = listOf(
                                        "Scene 1: Wide landscape shot setting up the cybernetic lightning storm over Tokyo.",
                                        "Scene 2: Close-up on samurai Kenzo, focus on his glowing mechanical goggles.",
                                        "Scene 3: Asymmetrical panel showing drone helper V-37 descending in fear.",
                                        "Scene 4: Dynamic extreme low-angle action shot as the void creature materializes."
                                    )

                                    scenes.forEachIndexed { sIdx, scene ->
                                        Row(
                                            verticalAlignment = Alignment.Top,
                                            modifier = Modifier.padding(vertical = 4.dp)
                                        ) {
                                            Text(text = "${sIdx + 1}.", style = ComicTypography.ComicFont.copy(fontSize = 12.sp, color = colors.primary))
                                            Spacer(modifier = Modifier.width(ComicSpacing.xs))
                                            Text(text = scene, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                            3 -> {
                                // ART REVIEW content
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(ComicSpacing.sm)
                                ) {
                                    Text(
                                        text = "MINI ART BOARD STORYBOARD STORY:",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black)
                                    )

                                    // Three panel thumbnails
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(ComicSpacing.sm)
                                    ) {
                                        for (pIdx in 1..3) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(80.dp)
                                                    .clip(RoundedCornerShape(ComicShapes.Small))
                                                    .drawBehind {
                                                        val gradColors = when (pIdx) {
                                                            1 -> listOf(Color(0xFFE53935), Color(0xFF311B92))
                                                            2 -> listOf(Color(0xFF00E5FF), Color(0xFF0D47A1))
                                                            else -> listOf(Color(0xFF8E24AA), Color(0xFF1A0F1A))
                                                        }
                                                        drawRect(brush = Brush.verticalGradient(gradColors))
                                                    }
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomStart)
                                                        .background(Color.Black.copy(alpha = 0.6f))
                                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                                ) {
                                                    Text("PANEL $pIdx", style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.sp, color = Color.White))
                                                }
                                            }
                                        }
                                    }

                                    // Quality indicators
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("🎨 Style consistency index:", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                                        Text("98.6% (Perfect Match)", style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF00E676), fontWeight = FontWeight.Black))
                                    }
                                }
                            }
                            4 -> {
                                // DIALOGUE REVIEW content
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(ComicSpacing.xs)
                                ) {
                                    Text(
                                        text = "DIALOGUE BALLOON SPEECH COPIES:",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black)
                                    )

                                    dialogueLines.forEach { line ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(colors.surface.copy(alpha = 0.5f), RoundedCornerShape(ComicShapes.Small))
                                                .padding(ComicSpacing.xs)
                                        ) {
                                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                                Text(line.first.uppercase(), style = ComicTypography.ComicFont.copy(fontSize = 11.sp, color = colors.primary))
                                                Text(line.third, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, color = colors.panelBorder.copy(alpha = 0.4f)))
                                            }
                                            Text(
                                                text = line.second,
                                                style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic)
                                            )
                                        }
                                    }
                                }
                            }
                            else -> {
                                // FINAL ASSEMBLY REVIEW content
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(ComicSpacing.sm)
                                ) {
                                    Text("🎨 FINAL PAGE DESIGN READY", style = ComicTypography.ComicFont.copy(fontSize = 14.sp, color = colors.primary))
                                    Text(
                                        text = "The AI compiler has assembled all panels, captions, and bubbles successfully. No errors detected.",
                                        style = MaterialTheme.typography.bodySmall,
                                        textAlign = TextAlign.Center
                                    )
                                    Text("Ready to compile final high-res output!", style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF00E676), fontWeight = FontWeight.Black))
                                }
                            }
                        }
                    }

                    // Bottom Action Controls: Redo / Customize / Looks Great!
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ComicSpacing.sm)
                    ) {
                        // 1. Redo (regenerates this step)
                        OutlinedButton(
                            onClick = onRedoClick,
                            border = BorderStroke(1.5.dp, colors.panelBorder.copy(alpha = 0.4f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.panelBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Redo", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            }
                        }

                        // 2. Customize (opens customization drawer side panel)
                        OutlinedButton(
                            onClick = onCustomizeClick,
                            border = BorderStroke(1.5.dp, Color(0xFF2979FF)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF2979FF)),
                            modifier = Modifier
                                .weight(1.1f)
                                .height(46.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Customize", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            }
                        }

                        // 3. Looks Great! (Continues pipeline)
                        Button(
                            onClick = onAcceptClick,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676)),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(46.dp)
                                .comicBorder(colors.panelBorder, 1.5.dp, RoundedCornerShape(ComicShapes.Medium))
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Looks Great!", style = MaterialTheme.typography.labelMedium.copy(color = Color.White, fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// CUSTOMIZATION SIDE PANEL CONTENT COMPOSABLE
// ==========================================

@Composable
fun CustomizationSidePanelContent(
    stepIndex: Int,
    title: String,
    onTitleChange: (String) -> Unit,
    synopsis: String,
    onSynopsisChange: (String) -> Unit,
    themeChips: List<String>,
    toneValue: Float,
    onToneValueChange: (Float) -> Unit,
    characterProfiles: List<Pair<String, String>>,
    artBrightness: Float,
    artContrast: Float,
    onArtBrightnessChange: (Float) -> Unit,
    onArtContrastChange: (Float) -> Unit,
    selectedStyle: String,
    onStyleChange: (String) -> Unit,
    onCloseClick: () -> Unit,
    onSaveAndRegenerate: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .border(2.dp, Color.Black, RoundedCornerShape(topStart = ComicShapes.CardCorner, bottomStart = ComicShapes.CardCorner))
            .padding(ComicSpacing.md)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.EditNote, contentDescription = null, tint = Color(0xFF2979FF))
                        Spacer(modifier = Modifier.width(ComicSpacing.xs))
                        Text(
                            text = "EDIT PIPELINE",
                            style = ComicTypography.ComicFont.copy(fontSize = 18.sp, color = Color(0xFF2979FF))
                        )
                    }

                    IconButton(onClick = onCloseClick, modifier = Modifier.size(28.dp)) {
                        Icon(imageVector = Icons.Default.ArrowForward, contentDescription = "Close", tint = Color.Black)
                    }
                }

                Divider(color = Color.Black.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = ComicSpacing.xs))

                // Step-based custom settings
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(ComicSpacing.md)
                ) {
                    when (stepIndex) {
                        0 -> {
                            // STORY ADJUSTMENTS
                            Text("STORY DESIGN PARAMS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, color = Color.Gray))
                            
                            // Edit Title field
                            OutlinedTextField(
                                value = title,
                                onValueChange = onTitleChange,
                                label = { Text("Comic Episode Title") },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 1
                            )

                            // Edit Synopsis multiline
                            OutlinedTextField(
                                value = synopsis,
                                onValueChange = onSynopsisChange,
                                label = { Text("Outline / Detailed Idea") },
                                textStyle = MaterialTheme.typography.bodySmall,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(130.dp),
                                maxLines = 6
                            )

                            // Theme chips
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Active Themes:", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(ComicSpacing.xs)
                                ) {
                                    themeChips.forEach { chip ->
                                        Box(
                                            modifier = Modifier
                                                .background(Color(0xFF2979FF).copy(alpha = 0.12f), RoundedCornerShape(ComicShapes.Full))
                                                .border(1.dp, Color(0xFF2979FF), RoundedCornerShape(ComicShapes.Full))
                                                .padding(horizontal = ComicSpacing.sm, vertical = 4.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(chip, style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF2979FF), fontWeight = FontWeight.Bold))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("✕", style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF2979FF)), modifier = Modifier.clickable { })
                                            }
                                        }
                                    }
                                    
                                    // Add chip
                                    Box(
                                        modifier = Modifier
                                            .background(Color.LightGray.copy(alpha = 0.3f), RoundedCornerShape(ComicShapes.Full))
                                            .padding(horizontal = ComicSpacing.sm, vertical = 4.dp)
                                            .clickable { }
                                    ) {
                                        Text("+ Add Theme", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = Color.Black))
                                    }
                                }
                            }

                            // Tone slider
                            Column {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Overall Story Tone:", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                                    Text(if (toneValue < 0.4f) "Light/Comedy" else if (toneValue < 0.7f) "Neutral/Action" else "Dark/Cosmic", style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF2979FF), fontWeight = FontWeight.Bold))
                                }
                                Slider(
                                    value = toneValue,
                                    onValueChange = onToneValueChange,
                                    colors = SliderDefaults.colors(thumbColor = Color(0xFF2979FF), activeTrackColor = Color(0xFF2979FF))
                                )
                            }
                        }
                        1 -> {
                            // CHARACTER CAST ADJUSTMENTS
                            Text("CHARACTER DESIGN ADJUSTMENTS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, color = Color.Gray))

                            characterProfiles.forEachIndexed { pIdx, char ->
                                var charName by remember { mutableStateOf(char.first) }
                                var charDesc by remember { mutableStateOf(char.second) }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color.Gray.copy(alpha = 0.05f), RoundedCornerShape(ComicShapes.Medium))
                                        .border(1.dp, Color.LightGray, RoundedCornerShape(ComicShapes.Medium))
                                        .padding(ComicSpacing.sm),
                                    verticalArrangement = Arrangement.spacedBy(ComicSpacing.xs)
                                ) {
                                    OutlinedTextField(
                                        value = charName,
                                        onValueChange = { charName = it },
                                        label = { Text("Character Name") },
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    OutlinedTextField(
                                        value = charDesc,
                                        onValueChange = { charDesc = it },
                                        label = { Text("Visual Style & Description") },
                                        textStyle = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Role: MAIN HERO", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black))
                                        
                                        Button(
                                            onClick = {
                                                // Quick refresh
                                                charDesc = "Updated descriptive prompt visual styling details."
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color.Black),
                                            contentPadding = PaddingValues(horizontal = ComicSpacing.sm),
                                            modifier = Modifier.height(28.dp)
                                        ) {
                                            Text("Regenerate Hero", style = MaterialTheme.typography.labelSmall.copy(color = Color.White))
                                        }
                                    }
                                }
                            }
                        }
                        3 -> {
                            // ART PREVIEW ADJUSTMENTS
                            Text("PANEL ART STYLE ADJUSTMENTS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, color = Color.Gray))

                            // Art contrast
                            Column {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Contrast Offset:", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                                    Text("${(artContrast * 100).toInt()}%", style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF2979FF), fontWeight = FontWeight.Bold))
                                }
                                Slider(value = artContrast, onValueChange = onArtContrastChange)
                            }

                            // Art brightness
                            Column {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Brightness Lumens:", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                                    Text("${(artBrightness * 100).toInt()}%", style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF2979FF), fontWeight = FontWeight.Bold))
                                }
                                Slider(value = artBrightness, onValueChange = onArtBrightnessChange)
                            }

                            // Style selector dropdown simulation
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Art Style Rendering Model:", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color.Gray.copy(alpha = 0.1f), RoundedCornerShape(ComicShapes.Small))
                                        .border(1.dp, Color.Black, RoundedCornerShape(ComicShapes.Small))
                                        .clickable { }
                                        .padding(ComicSpacing.md),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (selectedStyle == "manga_style") "Retro Vintage Manga" else "American Pulp Pop-Art",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null)
                                }
                            }

                            // Additional art prompt field
                            OutlinedTextField(
                                value = "",
                                onValueChange = {},
                                label = { Text("Extra Art Visual Directives") },
                                placeholder = { Text("e.g. dramatic purple rain, volumetric smoke") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        else -> {
                            // Default or other edits
                            Column(verticalArrangement = Arrangement.spacedBy(ComicSpacing.sm)) {
                                Text("MISC SETTINGS", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black))
                                OutlinedTextField(
                                    value = "Page Layout Type: Grid Asymmetrical",
                                    onValueChange = {},
                                    label = { Text("Layout Preference") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = "English (US)",
                                    onValueChange = {},
                                    label = { Text("Target Output Language") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            // Save footer button
            Button(
                onClick = onSaveAndRegenerate,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2979FF)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .comicBorder(Color.Black, 2.dp, RoundedCornerShape(ComicShapes.Medium))
            ) {
                Text(
                    text = "Regenerate with Changes ⚡",
                    style = MaterialTheme.typography.labelLarge.copy(color = Color.White, fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}
