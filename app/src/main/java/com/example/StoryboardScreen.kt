package com.example

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

// --- Data Models ---

data class StoryboardPanel(
    val id: String,
    val number: Int,
    val description: String,
    val cameraAngle: String,
    val characterDots: List<Color>,
    val dialogueCount: Int = 0,
    val isGenerating: Boolean = false,
    val progress: Float = 0f,
    val artUrl: String? = null,
    val moodColor: Color = Color.Gray
)

data class StoryboardPage(
    val id: String,
    val number: Int,
    val panels: List<StoryboardPanel>,
    val layoutName: String = "Grid 2x3"
)

data class AISuggestion(
    val id: String,
    val text: String,
    val actionText: String,
    val icon: String
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun StoryboardScreen(
    comicTitle: String,
    isDarkTheme: Boolean,
    onThemeToggle: () -> Unit,
    onBackClick: () -> Unit,
    onPanelClick: (String, Int) -> Unit = { _, _ -> },
    onPreviewClick: (String) -> Unit = {},
    onExportClick: (String) -> Unit = {},
    onOpenScriptClick: (String) -> Unit = {},
    onOpenIntelligenceClick: (String) -> Unit = {},
    onOpenLabClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    // --- State ---
    var currentTitle by remember { mutableStateOf(comicTitle) }
    var isEditingTitle by remember { mutableStateOf(false) }
    
    var pages by remember {
        mutableStateOf(
            listOf(
                StoryboardPage(
                    "p1", 1, listOf(
                        StoryboardPanel("p1_1", 1, "Kenzo walks into the neon rain.", "WIDE", listOf(Color.Red, Color.Blue), 2, moodColor = Color(0xFF1A237E)),
                        StoryboardPanel("p1_2", 2, "Close up on Kenzo's eyes.", "CLOSE-UP", listOf(Color.Red), 1, moodColor = Color(0xFF4A148C)),
                        StoryboardPanel("p1_3", 3, "A drone follows him from above.", "BIRD'S EYE", listOf(Color.Yellow), 3, isGenerating = true, progress = 0.45f, moodColor = Color(0xFF004D40)),
                        StoryboardPanel("p1_4", 4, "The city skyline glows ominously.", "ESTABLISHING", listOf(), 0, artUrl = "generated_art", moodColor = Color(0xFF212121)),
                        StoryboardPanel("p1_5", 5, "Kenzo stops at a hidden terminal.", "MEDIUM", listOf(Color.Red), 4, moodColor = Color(0xFF3E2723)),
                        StoryboardPanel("p1_6", 6, "Digital code reflects on his face.", "DETAIL", listOf(Color.Cyan), 1, moodColor = Color(0xFF0D47A1)),
                    )
                ),
                StoryboardPage("p2", 2, emptyList()),
                StoryboardPage("p3", 3, emptyList())
            )
        )
    }
    
    var selectedPageIndex by remember { mutableIntStateOf(0) }
    val currentPage = pages[selectedPageIndex]
    
    var gridColumnCount by remember { mutableIntStateOf(2) }
    var isTimelineView by remember { mutableStateOf(false) }
    var selectedPanels by remember { mutableStateOf(setOf<String>()) }
    var isAISuggestionsExpanded by remember { mutableStateOf(false) }
    
    // Onboarding State
    var onboardingStep by remember { mutableIntStateOf(0) }
    val showOnboarding = remember { mutableStateOf(true) }

    // Bottom Sheets
    var showPageSettings by remember { mutableStateOf(false) }
    var showLayoutPicker by remember { mutableStateOf(false) }
    var longPressedPanel by remember { mutableStateOf<StoryboardPanel?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = {
            Column(modifier = Modifier.statusBarsPadding()) {
                // Row 1: Navigation & Title
                StoryboardTopBar(
                    title = currentTitle,
                    onBackClick = onBackClick,
                    onTitleChange = { currentTitle = it },
                    onOverflowClick = { /* Show menu */ }
                )
                
                // Row 2: Tools
                StoryboardToolsRow(
                    onAddPanel = { 
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        /* Logic */ 
                    },
                    onAddPage = { 
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        /* Logic */ 
                    },
                    onLayoutsClick = { 
                        gridColumnCount = when(gridColumnCount) {
                            1 -> 2
                            2 -> 3
                            else -> 1
                        }
                    },
                    onAllPagesClick = { isTimelineView = !isTimelineView },
                    onAISuggestClick = { isAISuggestionsExpanded = !isAISuggestionsExpanded },
                    onStyleClick = { /* Open style editor */ },
                    onScriptClick = { onOpenScriptClick(currentTitle) },
                    onIntelligenceClick = { onOpenIntelligenceClick("mock-id") },
                    onReaderClick = { onPreviewClick("mock-id") },
                    onExportClick = { onExportClick("mock-id") },
                    onLabClick = { onOpenLabClick() }
                )
                
                // Page Strip
                StoryboardPageStrip(
                    pages = pages,
                    selectedIndex = selectedPageIndex,
                    onPageSelected = { selectedPageIndex = it },
                    onAddPage = { /* Logic */ }
                )
            }
        },
        bottomBar = {
            Box {
                // Multi-select bar
                AnimatedVisibility(
                    visible = selectedPanels.isNotEmpty(),
                    enter = slideInVertically { it },
                    exit = slideOutVertically { it }
                ) {
                    MultiSelectActionBar(
                        selectedCount = selectedPanels.size,
                        onDeselectAll = { selectedPanels = emptySet() },
                        onDelete = { /* Logic */ }
                    )
                }
                
                // Floating Bottom Nav
                StoryboardFloatingBottomBar(onPreviewClick = { onPreviewClick("untitled_comic") })
            }
        }
    ) { paddingValues ->
        Box(modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)) {
            
            if (isTimelineView) {
                TimelineView(panels = currentPage.panels)
            } else if (currentPage.panels.isEmpty()) {
                StoryboardEmptyState()
            } else {
                // Main Grid
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridColumnCount),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(currentPage.panels, key = { it.id }, contentType = { "panel" }) { panel ->
                        val isSelected = selectedPanels.contains(panel.id)
                        PanelCard(
                            panel = panel,
                            isSelected = isSelected,
                            isMultiSelectActive = selectedPanels.isNotEmpty(),
                            onToggleSelect = {
                                if (selectedPanels.contains(panel.id)) {
                                    selectedPanels -= panel.id
                                } else {
                                    selectedPanels += panel.id
                                }
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onLongClick = {
                                longPressedPanel = panel
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onClick = {
                                if (selectedPanels.isNotEmpty()) {
                                    if (selectedPanels.contains(panel.id)) {
                                        selectedPanels -= panel.id
                                    } else {
                                        selectedPanels += panel.id
                                    }
                                } else {
                                    onPanelClick(panel.id, currentPage.number)
                                }
                            }
                        )
                    }
                }
            }

            // Onboarding Overlay
            if (showOnboarding.value) {
                OnboardingOverlay(
                    step = onboardingStep,
                    onNext = { onboardingStep++ },
                    onSkip = { showOnboarding.value = false }
                )
            }

            // AI Suggestions Card
            AISuggestionsOverlay(
                isExpanded = isAISuggestionsExpanded,
                onToggle = { isAISuggestionsExpanded = !isAISuggestionsExpanded },
                modifier = Modifier.align(Alignment.TopEnd)
            )
        }
    }

    // Overlays
    if (showLayoutPicker) {
        LayoutPickerOverlay(
            currentLayout = currentPage.layoutName,
            onDismiss = { showLayoutPicker = false },
            onLayoutSelected = { /* Logic */ }
        )
    }
    
    if (longPressedPanel != null) {
        PanelQuickActionsMenu(
            panel = longPressedPanel!!,
            onDismiss = { longPressedPanel = null }
        )
    }
}

// --- Components ---

@Composable
fun StoryboardTopBar(
    title: String,
    onBackClick: () -> Unit,
    onTitleChange: (String) -> Unit,
    onOverflowClick: () -> Unit
) {
    val colors = LocalComicColors.current
    var isEditing by remember { mutableStateOf(false) }
    var tempTitle by remember { mutableStateOf(title) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBackClick) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.primary)
        }
        
        Box(modifier = Modifier.weight(1f)) {
            if (isEditing) {
                TextField(
                    value = tempTitle,
                    onValueChange = { tempTitle = it },
                    textStyle = ComicTypography.ComicFont.copy(fontSize = 18.sp, color = colors.primary),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = colors.primary
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                IconButton(
                    onClick = { onTitleChange(tempTitle); isEditing = false },
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    Icon(Icons.Default.Check, contentDescription = "Save", tint = Color(0xFF00E676))
                }
            } else {
                Text(
                    text = title.uppercase(),
                    style = ComicTypography.ComicFont.copy(fontSize = 18.sp, color = colors.primary),
                    modifier = Modifier
                        .clickable { isEditing = true }
                        .padding(horizontal = 8.dp)
                )
            }
        }
        
        Row {
            IconButton(onClick = { /* Undo */ }) {
                Icon(Icons.Default.Undo, contentDescription = "Undo", tint = colors.panelBorder)
            }
            IconButton(onClick = { /* Redo */ }) {
                Icon(Icons.Default.Redo, contentDescription = "Redo", tint = colors.panelBorder)
            }
            IconButton(onClick = onOverflowClick) {
                Icon(Icons.Default.MoreVert, contentDescription = "More", tint = colors.panelBorder)
            }
        }
    }
}

@Composable
fun StoryboardToolsRow(
    onAddPanel: () -> Unit,
    onAddPage: () -> Unit,
    onLayoutsClick: () -> Unit,
    onAllPagesClick: () -> Unit,
    onAISuggestClick: () -> Unit,
    onStyleClick: () -> Unit,
    onScriptClick: () -> Unit,
    onIntelligenceClick: () -> Unit,
    onReaderClick: () -> Unit,
    onExportClick: () -> Unit,
    onLabClick: () -> Unit
) {
    val colors = LocalComicColors.current
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item { ToolChip("Add Panel +", Icons.Default.Add, colors.primary) { onAddPanel() } }
        item { ToolChip("Add Page +", Icons.Default.NoteAdd, colors.primary) { onAddPage() } }
        item { ToolChip("Layouts ⊞", Icons.Default.Dashboard, colors.primary) { onLayoutsClick() } }
        item { ToolChip("Script ✍️", Icons.Default.EditNote, colors.primary) { onScriptClick() } }
        item { ToolChip("Intelligence 🧠", Icons.Default.Psychology, colors.primary) { onIntelligenceClick() } }
        item { ToolChip("Reader 📖", Icons.Default.AutoStories, colors.primary) { onReaderClick() } }
        item { ToolChip("Export ⬇️", Icons.Default.FileUpload, colors.primary) { onExportClick() } }
        item { ToolChip("Lab 🧪", Icons.Default.Science, colors.primary) { onLabClick() } }
        item { ToolChip("All Pages ☰", Icons.Default.ViewCarousel, colors.panelBorder) { onAllPagesClick() } }
        item { ToolChip("AI Suggest 🤖", Icons.Default.SmartToy, Color(0xFF2979FF)) { onAISuggestClick() } }
        item { ToolChip("Style 🎨", Icons.Default.Palette, Color(0xFFFFD600)) { onStyleClick() } }
    }
}

@Composable
fun ToolChip(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color, onClick: () -> Unit) {
    val colors = LocalComicColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, colors.panelBorder.copy(alpha = 0.1f)),
        modifier = Modifier.premiumPressEffect()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.panelBorder
            )
        }
    }
}

@Composable
fun StoryboardPageStrip(
    pages: List<StoryboardPage>,
    selectedIndex: Int,
    onPageSelected: (Int) -> Unit,
    onAddPage: () -> Unit
) {
    val colors = LocalComicColors.current
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .background(colors.surface.copy(alpha = 0.3f)),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        itemsIndexed(pages) { index, page ->
            val isSelected = index == selectedIndex
            val scale by animateFloatAsState(if (isSelected) 1.1f else 1.0f)
            
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(60.dp)
                    .scale(scale)
                    .clickable { onPageSelected(index) }
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp, 80.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(colors.surfaceVariant)
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) Color.Red else colors.panelBorder.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(4.dp)
                        )
                ) {
                    // Mini thumbnails preview
                    Column(modifier = Modifier.padding(2.dp)) {
                        repeat(3) {
                            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                                Box(modifier = Modifier.weight(1f).fillMaxHeight().background(colors.panelBorder.copy(alpha = 0.1f)))
                                Box(modifier = Modifier.weight(1f).fillMaxHeight().background(colors.panelBorder.copy(alpha = 0.1f)))
                            }
                        }
                    }
                }
                Text(
                    text = "Page ${page.number}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isSelected) colors.primary else colors.panelBorder.copy(alpha = 0.5f)
                )
            }
        }
        
        item {
            IconButton(
                onClick = onAddPage,
                modifier = Modifier
                    .size(60.dp, 80.dp)
                    .background(colors.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                    .comicBorder(colors.panelBorder.copy(alpha = 0.2f), 1.dp, RoundedCornerShape(4.dp))
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Page", tint = colors.panelBorder.copy(alpha = 0.5f))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PanelCard(
    panel: StoryboardPanel,
    isSelected: Boolean,
    isMultiSelectActive: Boolean,
    onToggleSelect: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = LocalComicColors.current
    val scale by animateFloatAsState(if (isSelected) 1.02f else 1.0f)
    
    Box(
        modifier = Modifier
            .aspectRatio(3f / 4f)
            .scale(scale)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .clip(RoundedCornerShape(8.dp))
            .background(colors.surface)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) Color.Red else colors.panelBorder.copy(alpha = 0.15f),
                shape = RoundedCornerShape(8.dp)
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Thumbnail Area (80%)
            Box(modifier = Modifier
                .weight(0.8f)
                .fillMaxWidth()
                .background(panel.moodColor.copy(alpha = 0.2f))) {
                
                if (panel.artUrl != null) {
                    // Ink Spread Reveal for loaded art
                    InkSpreadReveal(visible = true) {
                        Box(modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f)))))
                    }
                } else if (panel.isGenerating) {
                    // Neural Thinking + Shimmer
                    Box(modifier = Modifier.fillMaxSize()) {
                        NeuralThinkingAnimation(modifier = Modifier.fillMaxSize().alpha(0.3f))
                        GeneratingPlaceholder(panel.progress)
                    }
                } else {
                    // Mood gradient placeholder
                    Box(modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            drawRect(Brush.radialGradient(listOf(panel.moodColor.copy(alpha = 0.4f), Color.Transparent)))
                        })
                }
                
                // Camera Angle Badge
                Surface(
                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
                    shape = RoundedCornerShape(4.dp),
                    color = Color.Black.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = panel.cameraAngle,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 8.sp),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
                
                // Character dots
                Row(
                    modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    panel.characterDots.forEach { dotColor ->
                        Box(modifier = Modifier.size(6.dp).background(dotColor, CircleShape))
                    }
                }
                
                // Scene Description Overlay
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(30.dp)
                        .background(Color.Black.copy(alpha = 0.4f))
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = panel.description,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            
            // Info Bar (20%)
            Row(
                modifier = Modifier
                    .weight(0.2f)
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("#${panel.number}", style = ComicTypography.ComicFont.copy(fontSize = 12.sp, color = colors.primary))
                
                if (panel.dialogueCount > 0) {
                    Text("${panel.dialogueCount} 💬", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }
                
                Icon(Icons.Default.MoreVert, contentDescription = null, modifier = Modifier.size(14.dp), tint = colors.panelBorder)
            }
        }
        
        // Multi-select checkbox
        if (isMultiSelectActive) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onToggleSelect() },
                modifier = Modifier.align(Alignment.TopStart).padding(4.dp),
                colors = CheckboxDefaults.colors(checkedColor = Color.Red)
            )
        }
        
        // Selection corner brackets
        if (isSelected && !isMultiSelectActive) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val s = 12.dp.toPx()
                val t = 3.dp.toPx()
                // Top Left
                drawLine(Color.Red, Offset(0f, 0f), Offset(s, 0f), t)
                drawLine(Color.Red, Offset(0f, 0f), Offset(0f, s), t)
                // Top Right
                drawLine(Color.Red, Offset(size.width, 0f), Offset(size.width - s, 0f), t)
                drawLine(Color.Red, Offset(size.width, 0f), Offset(size.width, s), t)
                // Bottom Left
                drawLine(Color.Red, Offset(0f, size.height), Offset(s, size.height), t)
                drawLine(Color.Red, Offset(0f, size.height), Offset(0f, size.height - s), t)
                // Bottom Right
                drawLine(Color.Red, Offset(size.width, size.height), Offset(size.width - s, size.height), t)
                drawLine(Color.Red, Offset(size.width, size.height), Offset(size.width, size.height - s), t)
            }
        }
    }
}

@Composable
fun GeneratingPlaceholder(progress: Float) {
    val infiniteTransition = rememberInfiniteTransition(label = "Shimmer")
    val shimmerAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(tween(1000), RepeatMode.Reverse),
        label = "alpha"
    )
    
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White.copy(alpha = shimmerAlpha), modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text("Generating...", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = shimmerAlpha))
        }
        
        // Progress bar at bottom
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(4.dp)
                .background(Color.White.copy(alpha = 0.2f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progress)
                    .background(Color(0xFF2979FF))
            )
        }
    }
}

@Composable
fun StoryboardEmptyState() {
    val colors = LocalComicColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "PencilAnim")
    val pencilProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Restart),
        label = "pencil"
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(modifier = Modifier.size(150.dp)) {
            val path = Path().apply {
                moveTo(20f, 20f)
                lineTo(130f, 20f)
                lineTo(130f, 130f)
                lineTo(20f, 130f)
                close()
            }
            drawPath(
                path = path,
                color = colors.primary.copy(alpha = 0.3f),
                style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), pencilProgress * 20f))
            )
            
            // Draw pencil tip
            val tipX = if (pencilProgress < 0.25f) 20f + (110f * (pencilProgress / 0.25f))
            else if (pencilProgress < 0.5f) 130f
            else if (pencilProgress < 0.75f) 130f - (110f * ((pencilProgress - 0.5f) / 0.25f))
            else 20f
            
            val tipY = if (pencilProgress < 0.25f) 20f
            else if (pencilProgress < 0.5f) 20f + (110f * ((pencilProgress - 0.25f) / 0.25f))
            else if (pencilProgress < 0.75f) 130f
            else 130f - (110f * ((pencilProgress - 0.75f) / 0.25f))
            
            drawCircle(colors.primary, 4f, Offset(tipX, tipY))
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Your storyboard is empty",
            style = ComicTypography.ComicFont.copy(fontSize = 20.sp, color = colors.primary)
        )
        Text(
            text = "Add panels or let AI plan it",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.panelBorder.copy(alpha = 0.6f)
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ComicSecondaryButton(text = "Add Manually", onClick = {})
            Button(
                onClick = {},
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2979FF))
            ) {
                Text("🤖 AI Plan All")
            }
        }
    }
}

@Composable
fun StoryboardFloatingBottomBar(onPreviewClick: () -> Unit) {
    val colors = LocalComicColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(16.dp),
        shape = RoundedCornerShape(24.dp),
        color = colors.surface.copy(alpha = 0.95f),
        tonalElevation = 8.dp,
        border = BorderStroke(1.dp, colors.panelBorder.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = {}) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Characters")
            }
            
            Surface(
                modifier = Modifier.size(56.dp),
                shape = CircleShape,
                color = colors.primary,
                onClick = onPreviewClick
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Visibility, contentDescription = "Preview", tint = Color.White)
                }
            }
            
            TextButton(onClick = {}) {
                Text("Export")
                Spacer(modifier = Modifier.width(4.dp))
                Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun AISuggestionsOverlay(
    isExpanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    val width by animateDpAsState(if (isExpanded) 280.dp else 48.dp)
    
    Box(
        modifier = modifier
            .fillMaxHeight()
            .padding(end = 16.dp, top = 20.dp, bottom = 100.dp)
    ) {
        Surface(
            modifier = Modifier
                .width(width)
                .fillMaxHeight(),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF1E1E2C),
            border = BorderStroke(1.dp, Color(0xFF2979FF).copy(alpha = 0.3f)),
            onClick = onToggle
        ) {
            if (isExpanded) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🤖", fontSize = 24.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("AI SUGGESTIONS", style = ComicTypography.ComicFont.copy(fontSize = 14.sp, color = Color.White))
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    SuggestionItem("Swap panels 2 and 4 for better flow", "Apply")
                    SuggestionItem("Add establishing shot before panel 3", "Add")
                    SuggestionItem("This page needs more dialogue", "Fix")
                }
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("🤖", fontSize = 24.sp)
                }
            }
        }
    }
}

@Composable
fun SuggestionItem(text: String, action: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(8.dp))
            .padding(8.dp)
    ) {
        Text(text, style = MaterialTheme.typography.bodySmall, color = Color.White)
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = {},
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2979FF)),
            modifier = Modifier.height(30.dp).align(Alignment.End),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
        ) {
            Text(action, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black))
        }
    }
}

@Composable
fun MultiSelectActionBar(
    selectedCount: Int,
    onDeselectAll: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 80.dp), // Positioned above floating bar
        shape = RoundedCornerShape(16.dp),
        color = Color.Red,
        tonalElevation = 8.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("$selectedCount panels selected", color = Color.White, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                Spacer(modifier = Modifier.width(16.dp))
                Text("Deselect", color = Color.White, modifier = Modifier.clickable { onDeselectAll() }, style = MaterialTheme.typography.labelLarge)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, contentDescription = null, tint = Color.White) }
                IconButton(onClick = {}) { Icon(Icons.Default.ContentCopy, contentDescription = null, tint = Color.White) }
                IconButton(onClick = {}) { Icon(Icons.Default.DriveFileMove, contentDescription = null, tint = Color.White) }
            }
        }
    }
}

@Composable
fun TimelineView(panels: List<StoryboardPanel>) {
    LazyRow(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(panels) { panel ->
            Column(modifier = Modifier.width(200.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(panel.moodColor.copy(alpha = 0.2f))
                        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                ) {
                   // Placeholder visual
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Transcript:",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black)
                )
                Text(
                    text = panel.description,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun LayoutPickerOverlay(
    currentLayout: String,
    onDismiss: () -> Unit,
    onLayoutSelected: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose Page Layout", style = ComicTypography.ComicFont) },
        text = {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.height(300.dp)
            ) {
                val layouts = listOf(
                    "Grid 2x3" to Icons.Default.GridView,
                    "Feature Top" to Icons.Default.VerticalAlignTop,
                    "Splash Page" to Icons.Default.Fullscreen,
                    "Strip" to Icons.Default.ViewStream,
                    "Manga" to Icons.Default.AutoAwesomeMosaic
                )
                items(layouts) { (name, icon) ->
                    Surface(
                        onClick = { onLayoutSelected(name); onDismiss() },
                        shape = RoundedCornerShape(8.dp),
                        color = if (currentLayout == name) Color.Red.copy(alpha = 0.1f) else Color.Transparent,
                        border = BorderStroke(1.dp, if (currentLayout == name) Color.Red else Color.Gray.copy(alpha = 0.3f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(32.dp))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(name, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun PanelQuickActionsMenu(
    panel: StoryboardPanel,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.width(300.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Panel #${panel.number} Actions", style = ComicTypography.ComicFont, color = Color.Red)
                Spacer(modifier = Modifier.height(16.dp))
                
                QuickActionItem("🎨 Regenerate Art", Icons.Default.Refresh)
                QuickActionItem("✏️ Edit Panel", Icons.Default.Edit)
                QuickActionItem("💬 Edit Dialogue", Icons.Default.ChatBubbleOutline)
                QuickActionItem("📋 Duplicate Panel", Icons.Default.ContentCopy)
                QuickActionItem("↕️ Move to Page...", Icons.Default.DriveFileMove)
                QuickActionItem("🗑️ Delete Panel", Icons.Default.Delete, Color.Red)
            }
        }
    }
}

@Composable
fun OnboardingOverlay(
    step: Int,
    onNext: () -> Unit,
    onSkip: () -> Unit
) {
    val steps = listOf(
        "Welcome! Tap 'AI Suggest' to start your first story idea.",
        "Pick a genre that matches your vision.",
        "Watch the AI magically build your world!",
        "Here's your first panel. Tap it to tweak the art.",
        "Edit the dialogue bubble to bring Alex to life!",
        "Perfect! Now you're ready to create the ultimate comic."
    )
    
    if (step >= steps.size) return

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.7f))
            .clickable(onClick = onNext),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.widthIn(max = 400.dp)
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text("TUTORIAL", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(steps[step], style = MaterialTheme.typography.titleMedium, color = Color.Black)
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = onSkip) { Text("SKIP", color = Color.Gray) }
                        Button(onClick = onNext) { Text("NEXT") }
                    }
                }
            }
        }
    }
}
