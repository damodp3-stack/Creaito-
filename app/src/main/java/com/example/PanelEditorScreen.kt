package com.example

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// --- Data Models moved to ComicModels.kt ---

enum class EditorTool {
    SELECT, BUBBLE, CROP, FILTER, ADJUST, GRID
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PanelEditorScreen(
    panelId: String,
    pageNumber: Int,
    isDarkTheme: Boolean,
    onThemeToggle: () -> Unit,
    onBackClick: () -> Unit,
    onEditDialogue: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    // --- State ---
    var panelTitle by remember { mutableStateOf("Panel #3 / 24") }
    var selectedTool by remember { mutableStateOf(EditorTool.SELECT) }
    var selectedBubbleId by remember { mutableStateOf<String?>(null) }
    
    // Canvas Transformation State
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    
    // Panel Content State
    var bubbles by remember {
        mutableStateOf(
            listOf(
                Bubble("b1", BubbleType.SPEECH, "Kenzo, watch out for the drones!", Offset(100f, 100f), Size(150f, 80f), characterId = "Kenzo"),
                Bubble("b2", BubbleType.NARRATION, "The neon rain hissed against the metal...", Offset(50f, 400f), Size(200f, 60f))
            )
        )
    }
    
    // Bottom Panel State
    val sheetState = rememberStandardBottomSheetState(
        initialValue = SheetValue.PartiallyExpanded,
        skipHiddenState = true
    )
    val scaffoldState = rememberBottomSheetScaffoldState(bottomSheetState = sheetState)
    
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Tools", "Bubbles", "Art", "Panel", "AI")

    // --- UI ---
    BottomSheetScaffold(
        scaffoldState = scaffoldState,
        sheetPeekHeight = 64.dp,
        sheetContainerColor = colors.surface,
        sheetContent = {
            Column(modifier = Modifier.fillMaxWidth().height(600.dp)) {
                // Tab Row
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent,
                    contentColor = colors.primary,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = Color.Red
                        )
                    }
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(title, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
                
                Box(modifier = Modifier.weight(1f).padding(16.dp)) {
                    when (selectedTab) {
                        0 -> EditorToolsTab(selectedTool) { selectedTool = it }
                        1 -> BubblePropertiesTab(
                            selectedBubble = bubbles.find { it.id == selectedBubbleId },
                            onUpdate = { updated ->
                                bubbles = bubbles.map { if (it.id == updated.id) updated else it }
                            },
                            onOpenAdvanced = { onEditDialogue(panelId) }
                        )
                        2 -> ArtAdjustmentsTab()
                        3 -> PanelSettingsTab()
                        4 -> AIAssistantTab()
                    }
                }
            }
        },
        topBar = {
            EditorTopBar(
                title = panelTitle,
                onBackClick = onBackClick,
                onSave = { /* Save logic */ }
            )
        },
        containerColor = colors.background
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(if (isDarkTheme) Color.Black else Color(0xFFF5F5F5))
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, pan, zoom, rotation ->
                        scale = (scale * zoom).coerceIn(0.5f, 3f)
                        offset += pan
                    }
                }
        ) {
            // Main Canvas Area
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Panel Border & Content
                Box(
                    modifier = Modifier
                        .size(300.dp, 400.dp) // Standard 3:4 aspect
                        .comicBorder(Color.Black, 3.dp, RoundedCornerShape(0.dp))
                        .background(Color.White)
                ) {
                    // Placeholder Art
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF0D1B2A), Color(0xFF1B263B))
                                )
                            )
                    ) {
                        // Drawing logic for art would go here
                    }
                    
                    // Render Bubbles
                    bubbles.forEach { bubble ->
                        BubbleView(
                            bubble = bubble,
                            isSelected = selectedBubbleId == bubble.id,
                            onSelect = { selectedBubbleId = it },
                            onMove = { id, delta ->
                                bubbles = bubbles.map { 
                                    if (it.id == id) it.copy(position = it.position + delta) else it 
                                }
                            }
                        )
                    }
                }
            }
            
            // Zoom Indicator
            Surface(
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).padding(bottom = 80.dp),
                shape = RoundedCornerShape(12.dp),
                color = Color.Black.copy(alpha = 0.6f)
            ) {
                Text(
                    "${(scale * 100).roundToInt()}%",
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

// --- Sub-components ---

@Composable
fun EditorTopBar(
    title: String,
    onBackClick: () -> Unit,
    onSave: () -> Unit
) {
    val colors = LocalComicColors.current
    Surface(
        modifier = Modifier.fillMaxWidth().statusBarsPadding(),
        color = colors.surface,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.primary)
            }
            
            Column(modifier = Modifier.weight(1f).clickable { /* Jump to panel dialog */ }) {
                Text(
                    title,
                    style = ComicTypography.ComicFont.copy(fontSize = 14.sp, color = colors.primary),
                )
            }
            
            // Center Navigation
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
                IconButton(onClick = {}, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.ChevronLeft, contentDescription = null) }
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = colors.primary.copy(alpha = 0.1f),
                    modifier = Modifier.padding(horizontal = 4.dp).clickable { /* Jump */ }
                ) {
                    Text("3", modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp), style = ComicTypography.ComicFont.copy(fontSize = 14.sp))
                }
                IconButton(onClick = {}, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.ChevronRight, contentDescription = null) }
            }
            
            Row {
                IconButton(onClick = {}) { Icon(Icons.Default.Undo, contentDescription = "Undo") }
                IconButton(onClick = {}) { Icon(Icons.Default.Redo, contentDescription = "Redo") }
                IconButton(onClick = onSave) { 
                    Icon(Icons.Default.Save, contentDescription = "Save", tint = Color(0xFF00E676)) 
                }
                IconButton(onClick = {}) { Icon(Icons.Default.MoreVert, contentDescription = "More") }
            }
        }
    }
}

@Composable
fun EditorToolsTab(selectedTool: EditorTool, onToolSelected: (EditorTool) -> Unit) {
    val tools = listOf(
        EditorTool.SELECT to Icons.Default.NearMe,
        EditorTool.BUBBLE to Icons.Default.ChatBubble,
        EditorTool.CROP to Icons.Default.Crop,
        EditorTool.FILTER to Icons.Default.FilterBAndW,
        EditorTool.ADJUST to Icons.Default.Tune,
        EditorTool.GRID to Icons.Default.GridOn
    )
    
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(tools) { (tool, icon) ->
            val isSelected = selectedTool == tool
            Surface(
                onClick = { onToolSelected(tool) },
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) Color.Red else Color.Transparent,
                border = BorderStroke(1.dp, if (isSelected) Color.Red else Color.Gray.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(icon, contentDescription = null, tint = if (isSelected) Color.White else Color.Gray)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        tool.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) Color.White else Color.Gray
                    )
                }
            }
        }
    }
}

@Composable
fun BubblePropertiesTab(selectedBubble: Bubble?, onUpdate: (Bubble) -> Unit, onOpenAdvanced: () -> Unit) {
    if (selectedBubble == null) {
        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("Select a bubble to edit properties", style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onOpenAdvanced) {
                Icon(Icons.Default.EditNote, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Open Advanced Dialogue Editor")
            }
        }
        return
    }
    
    LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            OutlinedButton(onClick = onOpenAdvanced, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.OpenInNew, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Open Advanced Dialogue Editor")
            }
        }
        
        item {
            Text("Edit Text", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = selectedBubble.text,
                onValueChange = { onUpdate(selectedBubble.copy(text = it)) },
                modifier = Modifier.fillMaxWidth()
            )
        }
        
        item {
            Text("Type", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(BubbleType.values()) { type ->
                    FilterChip(
                        selected = selectedBubble.type == type,
                        onClick = { onUpdate(selectedBubble.copy(type = type)) },
                        label = { Text(type.name, fontSize = 10.sp) }
                    )
                }
            }
        }
        
        item {
            Text("Font Size", style = MaterialTheme.typography.titleSmall)
            Slider(
                value = selectedBubble.fontSize,
                onValueChange = { onUpdate(selectedBubble.copy(fontSize = it)) },
                valueRange = 8f..32f
            )
        }
        
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Bubble Color", style = MaterialTheme.typography.titleSmall)
                    ColorPickerRow(selectedColor = selectedBubble.bubbleColor) {
                        onUpdate(selectedBubble.copy(bubbleColor = it))
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Text Color", style = MaterialTheme.typography.titleSmall)
                    ColorPickerRow(selectedColor = selectedBubble.textColor) {
                        onUpdate(selectedBubble.copy(textColor = it))
                    }
                }
            }
        }
    }
}

@Composable
fun ColorPickerRow(selectedColor: Color, onColorSelected: (Color) -> Unit) {
    val presetColors = listOf(Color.White, Color.Black, Color.Red, Color.Blue, Color.Green, Color.Yellow)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(presetColors) { color ->
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(color, CircleShape)
                    .border(
                        width = if (selectedColor == color) 2.dp else 1.dp,
                        color = if (selectedColor == color) Color.Red else Color.Gray,
                        shape = CircleShape
                    )
                    .clickable { onColorSelected(color) }
            )
        }
    }
}

@Composable
fun ArtAdjustmentsTab() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Panel Art Adjustments", style = MaterialTheme.typography.titleMedium)
        AdjustmentSlider("Brightness", 0f)
        AdjustmentSlider("Contrast", 0f)
        AdjustmentSlider("Saturation", 0f)
        
        Text("Filters", style = MaterialTheme.typography.titleSmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(listOf("Original", "Ink", "Halftone", "Vintage", "Dark", "Vivid")) { filter ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(modifier = Modifier.size(60.dp).background(Color.Gray, RoundedCornerShape(8.dp)))
                    Text(filter, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
fun AdjustmentSlider(label: String, value: Float) {
    var sliderValue by remember { mutableStateOf(value) }
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text("${sliderValue.roundToInt()}", style = MaterialTheme.typography.labelMedium)
        }
        Slider(
            value = sliderValue,
            onValueChange = { sliderValue = it },
            valueRange = -100f..100f
        )
    }
}

@Composable
fun PanelSettingsTab() {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Text("Scene Description", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = "Kenzo walks into the neon rain.",
                onValueChange = {},
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
        }
        
        item {
            Text("Camera Angle", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val angles = listOf("WIDE", "CLOSE-UP", "MEDIUM", "BIRD'S EYE", "WORM'S EYE")
                items(angles) { angle ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            modifier = Modifier.size(48.dp),
                            shape = CircleShape,
                            color = Color.Gray.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, Color.Gray)
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.padding(12.dp))
                        }
                        Text(angle, fontSize = 8.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun AIAssistantTab() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("AI Panel Assistant", style = MaterialTheme.typography.titleMedium)
        Button(onClick = {}, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Analyze Panel")
        }
        
        AISuggestionCard("Add more dramatic lighting to match the mood.", "Apply")
        AISuggestionCard("Consider a close-up for Kenzo's expression.", "Apply")
    }
}

@Composable
fun AISuggestionCard(text: String, action: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.05f),
        border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text, style = MaterialTheme.typography.bodySmall)
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {},
                modifier = Modifier.align(Alignment.End).height(32.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
            ) {
                Text(action, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
fun BubbleView(
    bubble: Bubble,
    isSelected: Boolean,
    onSelect: (String) -> Unit,
    onMove: (String, Offset) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    
    Box(
        modifier = Modifier
            .offset { IntOffset(bubble.position.x.roundToInt(), bubble.position.y.roundToInt()) }
            .size(bubble.size.width.dp, bubble.size.height.dp)
            .rotate(bubble.rotation)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { onSelect(bubble.id) },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onMove(bubble.id, dragAmount)
                    }
                )
            }
            .clickable { onSelect(bubble.id) }
            .comicBorder(
                if (isSelected) Color.Blue.copy(alpha = 0.5f) else Color.Transparent,
                2.dp,
                RoundedCornerShape(8.dp)
            )
    ) {
        // Bubble Shape
        val bubbleShape = remember(bubble.type) {
            GenericShape { size, _ ->
                when (bubble.type) {
                    BubbleType.SPEECH -> {
                        addRoundRect(RoundRect(Rect(0f, 0f, size.width, size.height * 0.8f), CornerRadius(20f, 20f)))
                        moveTo(size.width * 0.5f, size.height * 0.8f)
                        lineTo(size.width * 0.6f, size.height)
                        lineTo(size.width * 0.4f, size.height * 0.8f)
                    }
                    BubbleType.THOUGHT -> {
                        addOval(Rect(0f, 0f, size.width, size.height * 0.8f))
                        addOval(Rect(size.width * 0.45f, size.height * 0.85f, size.width * 0.55f, size.height * 0.95f))
                        addOval(Rect(size.width * 0.55f, size.height * 0.95f, size.width * 0.62f, size.height))
                    }
                    BubbleType.SHOUT -> {
                        val points = 12
                        val innerRadius = size.width * 0.35f
                        val outerRadius = size.width * 0.5f
                        val centerX = size.width / 2
                        val centerY = size.height / 2
                        for (i in 0 until points * 2) {
                            val r = if (i % 2 == 0) outerRadius else innerRadius
                            val angle = i * Math.PI / points
                            val x = centerX + r * Math.cos(angle).toFloat()
                            val y = centerY + r * Math.sin(angle).toFloat()
                            if (i == 0) moveTo(x, y) else lineTo(x, y)
                        }
                        close()
                    }
                    BubbleType.WHISPER -> {
                        addOval(Rect(0f, 0f, size.width, size.height))
                    }
                    BubbleType.CAPTION, BubbleType.NARRATION -> {
                        addRect(Rect(0f, 0f, size.width, size.height))
                    }
                    BubbleType.SOUND_FX -> {
                        // Sound FX is usually just text without background
                        addRect(Rect(0f, 0f, 0f, 0f))
                    }
                }
            }
        }
        
        Surface(
            shape = bubbleShape,
            color = if (bubble.type == BubbleType.SOUND_FX) Color.Transparent else if (bubble.type == BubbleType.NARRATION) Color(0xFFE3F2FD) else bubble.bubbleColor,
            border = if (bubble.type == BubbleType.SOUND_FX) null else BorderStroke(
                width = if (bubble.type == BubbleType.WHISPER) 1.dp else 2.dp,
                color = if (bubble.type == BubbleType.WHISPER) Color.Gray else Color.Black
            )
        ) {
            Box(modifier = Modifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = if (bubble.type == BubbleType.SOUND_FX) bubble.text.uppercase() else bubble.text,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = if (bubble.type == BubbleType.SOUND_FX) (bubble.fontSize * 1.5f).sp else bubble.fontSize.sp,
                        color = if (bubble.type == BubbleType.SOUND_FX) Color.Red else bubble.textColor,
                        fontWeight = if (bubble.isBold || bubble.type == BubbleType.SOUND_FX) FontWeight.Black else FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        fontStyle = if (bubble.isItalic) androidx.compose.ui.text.font.FontStyle.Italic else androidx.compose.ui.text.font.FontStyle.Normal
                    )
                )
            }
        }
        
        // Selection handles
        if (isSelected) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f))
                drawRect(Color.Blue, style = stroke)
                
                // Corner handles
                val handleSize = 8.dp.toPx()
                drawRect(Color.Blue, Offset(-handleSize/2, -handleSize/2), Size(handleSize, handleSize))
                drawRect(Color.Blue, Offset(size.width - handleSize/2, -handleSize/2), Size(handleSize, handleSize))
                drawRect(Color.Blue, Offset(-handleSize/2, size.height - handleSize/2), Size(handleSize, handleSize))
                drawRect(Color.Blue, Offset(size.width - handleSize/2, size.height - handleSize/2), Size(handleSize, handleSize))
                
                // Rotation handle
                drawCircle(Color.Blue, radius = handleSize/2, center = Offset(size.width/2, -handleSize * 2))
                drawLine(Color.Blue, Offset(size.width/2, -handleSize * 2), Offset(size.width/2, 0f))
            }
        }
    }
}
