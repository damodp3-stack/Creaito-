package com.example

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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

enum class IdeaPhase(val label: String, val icon: ImageVector) {
    SEED("SEED", Icons.Default.Lightbulb),
    EXPAND("EXPAND", Icons.Default.AutoAwesome),
    SHAPE("SHAPE", Icons.Default.Timeline),
    CAST("CAST", Icons.Default.Groups),
    LAUNCH("LAUNCH", Icons.Default.RocketLaunch)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IdeaEngineScreen(
    isDarkTheme: Boolean,
    onThemeToggle: () -> Unit,
    onBackClick: () -> Unit,
    onLaunchClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    var currentPhase by remember { mutableStateOf(IdeaPhase.SEED) }
    val completedPhases = remember { mutableStateListOf<IdeaPhase>() }

    Scaffold(
        topBar = {
            IdeaEngineTopBar(
                currentPhase = currentPhase,
                completedPhases = completedPhases,
                onPhaseSelect = { if (completedPhases.contains(it) || it.ordinal <= completedPhases.size) currentPhase = it },
                onBackClick = onBackClick
            )
        },
        containerColor = colors.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                AnimatedContent(
                    targetState = currentPhase,
                    transitionSpec = {
                        if (targetState.ordinal > initialState.ordinal) {
                            slideInHorizontally { it } + fadeIn() togetherWith slideOutHorizontally { -it } + fadeOut()
                        } else {
                            slideInHorizontally { -it } + fadeIn() togetherWith slideOutHorizontally { it } + fadeOut()
                        }
                    }
                ) { phase ->
                    when (phase) {
                        IdeaPhase.SEED -> PhaseSeedContent(onNext = { 
                            if (!completedPhases.contains(IdeaPhase.SEED)) completedPhases.add(IdeaPhase.SEED)
                            currentPhase = IdeaPhase.EXPAND 
                        })
                        IdeaPhase.EXPAND -> PhaseExpandContent(onNext = { 
                            if (!completedPhases.contains(IdeaPhase.EXPAND)) completedPhases.add(IdeaPhase.EXPAND)
                            currentPhase = IdeaPhase.SHAPE 
                        })
                        IdeaPhase.SHAPE -> PhaseShapeContent(onNext = { 
                            if (!completedPhases.contains(IdeaPhase.SHAPE)) completedPhases.add(IdeaPhase.SHAPE)
                            currentPhase = IdeaPhase.CAST 
                        })
                        IdeaPhase.CAST -> PhaseCastContent(onNext = { 
                            if (!completedPhases.contains(IdeaPhase.CAST)) completedPhases.add(IdeaPhase.CAST)
                            currentPhase = IdeaPhase.LAUNCH 
                        })
                        IdeaPhase.LAUNCH -> PhaseLaunchContent(onLaunch = onLaunchClick)
                    }
                }
            }
        }
    }
}

@Composable
fun IdeaEngineTopBar(
    currentPhase: IdeaPhase,
    completedPhases: List<IdeaPhase>,
    onPhaseSelect: (IdeaPhase) -> Unit,
    onBackClick: () -> Unit
) {
    val colors = LocalComicColors.current
    Surface(
        color = colors.surface,
        modifier = Modifier.fillMaxWidth().shadow(4.dp),
        border = BorderStroke(1.dp, colors.panelBorder.copy(alpha = 0.1f))
    ) {
        Column(modifier = Modifier.padding(top = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick) {
                    Icon(Icons.Default.Close, contentDescription = null, tint = colors.panelBorder)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "ULTIMATE IDEA ENGINE",
                    style = ComicTypography.ComicFont.copy(fontSize = 18.sp, color = colors.primary)
                )
            }
            
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IdeaPhase.values().forEach { phase ->
                    PhaseTabItem(
                        phase = phase,
                        isActive = currentPhase == phase,
                        isCompleted = completedPhases.contains(phase),
                        isLocked = phase.ordinal > completedPhases.size,
                        onClick = { onPhaseSelect(phase) }
                    )
                }
            }
        }
    }
}

@Composable
fun PhaseTabItem(
    phase: IdeaPhase,
    isActive: Boolean,
    isCompleted: Boolean,
    isLocked: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalComicColors.current
    val color = when {
        isActive -> colors.primary
        isCompleted -> NeonGreen
        isLocked -> colors.panelBorder.copy(alpha = 0.3f)
        else -> colors.panelBorder
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(enabled = !isLocked) { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (isActive) color.copy(alpha = 0.1f) else Color.Transparent)
                .border(1.5.dp, color, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (isCompleted && !isActive) {
                Icon(Icons.Default.Check, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(20.dp))
            } else {
                Icon(
                    imageVector = if (isLocked) Icons.Default.Lock else phase.icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            phase.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                color = color
            )
        )
    }
}

// --- PHASE 1: SEED ---

@Composable
fun PhaseSeedContent(onNext: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item {
            Text(
                "PHASE 1: THE CORE SEED",
                style = ComicTypography.ComicCaption.copy(color = WarmAmber)
            )
            Text(
                "How do you want to start your story?",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.6f)
            )
        }

        item {
            InputMethodSelection()
        }

        item {
            GenreToneMatrix()
        }

        item {
            StyleDNAPicker()
        }

        item {
            InspirationBoard()
        }

        item {
            Button(
                onClick = onNext,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
            ) {
                Text("CONTINUE TO EXPAND →", fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
fun InputMethodSelection() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        var selectedMethod by remember { mutableStateOf("WRITE") }
        
        InputMethodCard(
            title = "✍️ Write Your Idea",
            desc = "Describe your concept in detail",
            isSelected = selectedMethod == "WRITE",
            onClick = { selectedMethod = "WRITE" }
        ) {
            IdeaRichTextArea()
        }

        InputMethodCard(
            title = "🎙️ Voice Your Idea",
            desc = "AI transcribes & enhances your speech",
            isSelected = selectedMethod == "VOICE",
            onClick = { selectedMethod = "VOICE" }
        ) {
            VoiceInputSection()
        }

        InputMethodCard(
            title = "🖼️ Show an Image",
            desc = "AI builds a world from your visual reference",
            isSelected = selectedMethod == "IMAGE",
            onClick = { selectedMethod = "IMAGE" }
        ) {
            ImageInputSection()
        }
    }
}

@Composable
fun InputMethodCard(
    title: String,
    desc: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = LocalComicColors.current
    Surface(
        onClick = onClick,
        color = if (isSelected) Surface2 else Surface1,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) ElectricBlue else colors.panelBorder.copy(alpha = 0.1f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Black)
                    Text(desc, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f))
                }
                RadioButton(selected = isSelected, onClick = onClick, colors = RadioButtonDefaults.colors(selectedColor = ElectricBlue))
            }
            
            AnimatedVisibility(visible = isSelected) {
                Column {
                    Spacer(modifier = Modifier.height(16.dp))
                    content()
                }
            }
        }
    }
}

@Composable
fun IdeaRichTextArea() {
    var text by remember { mutableStateOf("") }
    val placeholderList = listOf(
        "A detective who can hear the thoughts of ghosts...",
        "Two rival robots fall in love in a scrapyard...",
        "The last librarian in a world that banned books..."
    )
    var placeholderIndex by remember { mutableStateOf(0) }
    
    LaunchedEffect(Unit) {
        while(true) {
            delay(3000)
            placeholderIndex = (placeholderIndex + 1) % placeholderList.size
        }
    }

    Column {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            placeholder = { 
                AnimatedContent(targetState = placeholderList[placeholderIndex]) { p ->
                    Text(p, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.3f))
                }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ElectricBlue,
                unfocusedBorderColor = Color.White.copy(alpha = 0.1f)
            )
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        
        // AI Analysis Badges
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            AnalysisBadge("🦸 HERO DETECTED", text.contains("detective", true) || text.contains("librarian", true))
            AnalysisBadge("🌍 SETTING FOUND", text.contains("world", true) || text.contains("scrapyard", true))
            AnalysisBadge("⚔️ CONFLICT IDENTIFIED", text.contains("rival", true) || text.contains("banned", true))
        }
    }
}

@Composable
fun AnalysisBadge(label: String, isActive: Boolean) {
    Surface(
        color = if (isActive) NeonGreen.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f),
        shape = CircleShape,
        border = BorderStroke(1.dp, if (isActive) NeonGreen else Color.White.copy(alpha = 0.1f))
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (isActive) NeonGreen else Color.White.copy(alpha = 0.3f)
            )
        )
    }
}

@Composable
fun VoiceInputSection() {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(ComicRed.copy(alpha = 0.2f))
                .border(2.dp, ComicRed, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Mic, contentDescription = null, tint = ComicRed, modifier = Modifier.size(32.dp))
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text("Tap and speak your comic idea", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f))
    }
}

@Composable
fun ImageInputSection() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = ElectricBlue)
            Text("Upload Reference Image", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
        }
    }
}

@Composable
fun GenreToneMatrix() {
    var matrixPos by remember { mutableStateOf(Offset(0.5f, 0.5f)) }
    
    Column {
        Text("GENRE & TONE MATRIX", style = ComicTypography.ComicCaption.copy(color = HoloPurple))
        Spacer(modifier = Modifier.height(12.dp))
        
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(Surface1)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        matrixPos = Offset(offset.x / size.width, offset.y / size.height)
                    }
                }
        ) {
            // Matrix Background Gradients
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Quadrants
                drawRect(Brush.horizontalGradient(listOf(Color.Yellow.copy(0.1f), Color.Transparent)), size = size.copy(width = size.width/2))
                drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.Black.copy(0.3f))), topLeft = Offset(size.width/2, 0f), size = size.copy(width = size.width/2))
            }
            
            // Labels
            Text("LIGHT", modifier = Modifier.align(Alignment.CenterStart).padding(8.dp).rotate(-90f), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.5f))
            Text("DARK", modifier = Modifier.align(Alignment.CenterEnd).padding(8.dp).rotate(90f), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.5f))
            Text("SLOW", modifier = Modifier.align(Alignment.TopCenter).padding(8.dp), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.5f))
            Text("FAST", modifier = Modifier.align(Alignment.BottomCenter).padding(8.dp), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.5f))

            // Selector Dot
            val density = LocalDensity.current
            val matrixSize = 280.dp
            val matrixSizePx = with(density) { matrixSize.toPx() }
            
            Box(
                modifier = Modifier
                    .offset(
                        x = (matrixPos.x * 280).dp,
                        y = (matrixPos.y * 280).dp
                    )
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(ElectricBlue)
                    .border(2.dp, Color.White, CircleShape)
                    .shadow(8.dp, CircleShape)
            )
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        val currentGenre = when {
            matrixPos.x < 0.5f && matrixPos.y < 0.5f -> "Slice of Life / Romance"
            matrixPos.x < 0.5f && matrixPos.y >= 0.5f -> "Comedy Action / Adventure"
            matrixPos.x >= 0.5f && matrixPos.y < 0.5f -> "Drama / Noir"
            else -> "Thriller / Dark Action"
        }
        Text("Selected Profile: $currentGenre", style = MaterialTheme.typography.labelMedium, color = ElectricBlue, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun StyleDNAPicker() {
    Column {
        Text("STYLE DNA PICKER", style = ComicTypography.ComicCaption.copy(color = ComicRed))
        Spacer(modifier = Modifier.height(12.dp))
        
        StyleSlider("Manga Influence", 0.6f)
        StyleSlider("Western Comics", 0.3f)
        StyleSlider("Painterly", 0.1f)
        StyleSlider("Realistic", 0.0f)
        
        Spacer(modifier = Modifier.height(12.dp))
        Surface(color = Surface2, shape = RoundedCornerShape(8.dp)) {
            Text(
                "Style = 60% Manga + 30% American + 10% Painterly",
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
fun StyleSlider(label: String, value: Float) {
    var sliderValue by remember { mutableStateOf(value) }
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f))
            Text("${(sliderValue * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = Color.White)
        }
        Slider(
            value = sliderValue,
            onValueChange = { sliderValue = it },
            colors = SliderDefaults.colors(thumbColor = ComicRed, activeTrackColor = ComicRed)
        )
    }
}

@Composable
fun InspirationBoard() {
    Column {
        Text("INSPIRATION BOARD", style = ComicTypography.ComicCaption.copy(color = DeepGold))
        Spacer(modifier = Modifier.height(12.dp))
        
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.height(120.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(6) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = Color.White.copy(alpha = 0.2f))
                }
            }
        }
    }
}

// --- PHASE 2: EXPAND ---

@Composable
fun PhaseExpandContent(onNext: () -> Unit) {
    val coroutineScope = rememberCoroutineScope()
    var expansionProgress by remember { mutableStateOf(0) }
    val elements = listOf("WORLD", "CONFLICT", "HOOK", "TWIST", "CLIMAX", "RESOLUTION")

    LaunchedEffect(Unit) {
        for (i in 1..6) {
            delay(2000)
            expansionProgress = i
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("PHASE 2: AI STORY EXPANSION", style = ComicTypography.ComicCaption.copy(color = ElectricBlue))
        }

        item {
            Row(modifier = Modifier.fillMaxWidth().height(400.dp)) {
                // Left: Original
                Surface(
                    modifier = Modifier.weight(0.4f).fillMaxHeight(),
                    color = Surface1,
                    shape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("ORIGINAL SEED", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.4f))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("A detective who can hear the thoughts of ghosts...", style = MaterialTheme.typography.bodySmall, color = Color.White)
                    }
                }
                
                // Right: AI Expansion
                Surface(
                    modifier = Modifier.weight(0.6f).fillMaxHeight(),
                    color = Surface2,
                    shape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp),
                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.2f))
                ) {
                    LazyColumn(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item { Text("AI EXPANSION", style = MaterialTheme.typography.labelSmall, color = ElectricBlue, fontWeight = FontWeight.Black) }
                        items(expansionProgress) { i ->
                            ExpansionElementCard(elements[i])
                        }
                    }
                }
            }
        }

        item {
            StoryDepthControls()
        }

        item {
            Button(
                onClick = onNext,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = HoloPurple)
            ) {
                Text("CONTINUE TO SHAPE →", fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
fun ExpansionElementCard(label: String) {
    var isAccepted by remember { mutableStateOf(false) }
    Surface(
        color = if (isAccepted) NeonGreen.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.05f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (isAccepted) NeonGreen else Color.White.copy(alpha = 0.1f))
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = ElectricBlue, fontWeight = FontWeight.Black)
                Spacer(modifier = Modifier.weight(1f))
                if (!isAccepted) {
                    IconButton(onClick = { isAccepted = true }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = NeonGreen)
                    }
                    IconButton(onClick = { }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.White.copy(alpha = 0.4f))
                    }
                } else {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(16.dp))
                }
            }
            Text("Sample generated content for $label goes here with typewriter effect simulation...", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
        }
    }
}

@Composable
fun StoryDepthControls() {
    Column {
        Text("STORY DEPTH CONTROLS", style = ComicTypography.ComicCaption.copy(color = WarmAmber))
        Spacer(modifier = Modifier.height(12.dp))
        DepthSlider("Complexity", 0.7f)
        DepthSlider("Character Depth", 0.5f)
        DepthSlider("Twist Frequency", 0.8f)
    }
}

@Composable
fun DepthSlider(label: String, value: Float) {
    var sliderValue by remember { mutableStateOf(value) }
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f))
        Slider(value = sliderValue, onValueChange = { sliderValue = it }, colors = SliderDefaults.colors(thumbColor = WarmAmber, activeTrackColor = WarmAmber))
    }
}

// --- PHASE 3: SHAPE ---

@Composable
fun PhaseShapeContent(onNext: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item {
            Text("PHASE 3: STORY ARCHITECTURE", style = ComicTypography.ComicCaption.copy(color = HoloPurple))
        }

        item {
            StoryArcVisualizer()
        }

        item {
            PagePanelPlanner()
        }

        item {
            Button(
                onClick = onNext,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DeepGold)
            ) {
                Text("CONTINUE TO CAST →", fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
fun StoryArcVisualizer() {
    Column {
        Text("VISUAL STORY ARCHITECT", style = MaterialTheme.typography.titleSmall, color = Color.White)
        Spacer(modifier = Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Surface1)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val path = Path()
                path.moveTo(0f, size.height * 0.8f)
                path.cubicTo(
                    size.width * 0.3f, size.height * 0.8f,
                    size.width * 0.4f, size.height * 0.2f,
                    size.width * 0.8f, size.height * 0.1f
                )
                path.lineTo(size.width, size.height * 0.6f)
                drawPath(path, Brush.horizontalGradient(listOf(HoloPurple, ElectricBlue)), style = Stroke(4.dp.toPx()))
                
                // Beat Markers
                drawCircle(Color.White, radius = 6.dp.toPx(), center = Offset(size.width * 0.4f, size.height * 0.4f))
                drawCircle(Color.White, radius = 6.dp.toPx(), center = Offset(size.width * 0.8f, size.height * 0.1f))
            }
            
            Text("Climax", modifier = Modifier.offset(x = 240.dp, y = 10.dp), style = MaterialTheme.typography.labelSmall, color = Color.White)
            Text("Inciting Incident", modifier = Modifier.offset(x = 100.dp, y = 100.dp), style = MaterialTheme.typography.labelSmall, color = Color.White)
        }
    }
}

@Composable
fun PagePanelPlanner() {
    Column {
        Text("PAGE & PANEL PLANNER", style = MaterialTheme.typography.titleSmall, color = Color.White)
        Spacer(modifier = Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(12) { i ->
                Surface(
                    modifier = Modifier.size(80.dp, 110.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = Surface2,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Page ${i+1}", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f))
                        // Mini panel layout mock
                        Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                            val halfHeight = size.height / 2f
                            val spacing = 4.dp.toPx()
                            drawRect(Color.White.copy(0.1f), size = size.copy(height = halfHeight - spacing))
                            drawRect(Color.White.copy(0.1f), topLeft = Offset(0f, halfHeight + spacing), size = size.copy(height = halfHeight - spacing))
                        }
                    }
                }
            }
        }
    }
}

// --- PHASE 4: CAST ---

@Composable
fun PhaseCastContent(onNext: () -> Unit) {
    var selectedTab by remember { mutableStateOf("IDENTITY") }
    val tabs = listOf("IDENTITY", "VISUAL", "PERSONALITY", "ARC", "RELATIONSHIPS")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item {
            Text("PHASE 4: CHARACTER FORGE", style = ComicTypography.ComicCaption.copy(color = DeepGold))
        }

        item {
            ScrollableTabRow(
                selectedTabIndex = tabs.indexOf(selectedTab),
                containerColor = Color.Transparent,
                edgePadding = 0.dp,
                divider = {},
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[tabs.indexOf(selectedTab)]),
                        color = DeepGold
                    )
                }
            ) {
                tabs.forEach { tab ->
                    Tab(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        text = { Text(tab, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black) }
                    )
                }
            }
        }

        item {
            CharacterProfileContent(selectedTab)
        }

        item {
            Button(
                onClick = onNext,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ComicRed)
            ) {
                Text("CONTINUE TO LAUNCH →", fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
fun CharacterProfileContent(tab: String) {
    when (tab) {
        "IDENTITY" -> CharacterIdentityTab()
        "VISUAL" -> CharacterVisualTab()
        else -> Box(modifier = Modifier.height(200.dp), contentAlignment = Alignment.Center) {
            Text("Section for $tab content", color = Color.White.copy(alpha = 0.4f))
        }
    }
}

@Composable
fun CharacterIdentityTab() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TextField(
            value = "Kenzo",
            onValueChange = {},
            label = { Text("Character Name") },
            modifier = Modifier.fillMaxWidth(),
            colors = TextFieldDefaults.colors(unfocusedContainerColor = Surface1)
        )
        TextField(
            value = "Ronin Samurai in Neo-Tokyo",
            onValueChange = {},
            label = { Text("Role") },
            modifier = Modifier.fillMaxWidth(),
            colors = TextFieldDefaults.colors(unfocusedContainerColor = Surface1)
        )
    }
}

@Composable
fun CharacterVisualTab() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Build Type", style = MaterialTheme.typography.labelSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(4) { Box(modifier = Modifier.size(60.dp).clip(RoundedCornerShape(8.dp)).background(Surface1).border(1.dp, Color.White.copy(0.1f))) }
        }
        Text("Hair Style", style = MaterialTheme.typography.labelSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(4) { Box(modifier = Modifier.size(60.dp).clip(RoundedCornerShape(8.dp)).background(Surface1).border(1.dp, Color.White.copy(0.1f))) }
        }
    }
}

// --- PHASE 5: LAUNCH ---

@Composable
fun PhaseLaunchContent(onLaunch: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item {
            Text("PHASE 5: PRE-LAUNCH DASHBOARD", style = ComicTypography.ComicCaption.copy(color = ComicRed))
        }

        item {
            ComicBlueprintCard()
        }

        item {
            GenerationPlanList()
        }

        item {
            QualitySpeedSelector()
        }

        item {
            LaunchButton(onLaunch)
        }
    }
}

@Composable
fun ComicBlueprintCard() {
    Surface(
        color = Surface1,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("COMIC BLUEPRINT", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Black)
            Spacer(modifier = Modifier.height(12.dp))
            BlueprintRow("Title", "Neon Samurai: Ghost Kitten")
            BlueprintRow("Genre", "Sci-Fi / Cyberpunk")
            BlueprintRow("Style", "Cyber Noir")
            BlueprintRow("Length", "24 Panels / 4 Pages")
        }
    }
}

@Composable
fun BlueprintRow(label: String, value: String) {
    Row(modifier = Modifier.padding(vertical = 4.dp)) {
        Text("$label: ", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.4f))
        Text(value, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun GenerationPlanList() {
    val plan = listOf(
        "Generate 24 panel descriptions (GPT-4)" to "8s",
        "Design character reference sheets (SDXL)" to "45s",
        "Generate 24 panel artworks (SDXL)" to "8min",
        "Write 89 dialogue lines (GPT-4)" to "15s"
    )
    Column {
        Text("GENERATION PLAN", style = MaterialTheme.typography.titleSmall, color = Color.White)
        Spacer(modifier = Modifier.height(12.dp))
        plan.forEach { (step, time) ->
            Row(modifier = Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(ElectricBlue))
                Spacer(modifier = Modifier.width(12.dp))
                Text(step, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f), modifier = Modifier.weight(1f))
                Text(time, style = MaterialTheme.typography.labelSmall, color = ElectricBlue, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun QualitySpeedSelector() {
    var selected by remember { mutableStateOf("PROFESSIONAL") }
    val options = listOf(
        "DRAFT" to "~2 min",
        "STANDARD" to "~5 min",
        "PROFESSIONAL" to "~10 min",
        "MASTERWORK" to "~25 min"
    )
    
    Column {
        Text("QUALITY vs SPEED", style = MaterialTheme.typography.titleSmall, color = Color.White)
        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { (label, time) ->
                Surface(
                    onClick = { selected = label },
                    modifier = Modifier.weight(1f).height(60.dp),
                    color = if (selected == label) ElectricBlue.copy(alpha = 0.2f) else Surface1,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (selected == label) ElectricBlue else Color.White.copy(0.05f))
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text(label, style = MaterialTheme.typography.labelSmall, color = if (selected == label) ElectricBlue else Color.White, fontWeight = FontWeight.Black)
                        Text(time, fontSize = 8.sp, color = Color.White.copy(alpha = 0.4f))
                    }
                }
            }
        }
    }
}

@Composable
fun LaunchButton(onLaunch: () -> Unit) {
    Button(
        onClick = onLaunch,
        modifier = Modifier.fillMaxWidth().height(80.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = ComicRed)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("⚡ BEGIN AI COMIC CREATION", style = ComicTypography.ComicTitle.copy(fontSize = 20.sp))
            Text("Est: 10 mins • 450 tokens • 12 images", fontSize = 10.sp, color = Color.White.copy(alpha = 0.6f))
        }
    }
}
