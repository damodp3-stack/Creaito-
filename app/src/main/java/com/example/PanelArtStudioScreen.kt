package com.example

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.ui.graphics.painter.ColorPainter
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// --- Models ---

enum class StudioTool {
    SELECT, PENCIL, PEN, BRUSH, MARKER, AIRBRUSH, ERASER, BLUR, SMUDGE, LASSO, RECT_SELECT, MAGIC_WAND, SMART_SELECT, FILL, GRADIENT, TEXT
}

data class ComicLayer(
    val id: String,
    val name: String,
    val isVisible: Boolean = true,
    val isLocked: Boolean = false,
    val opacity: Float = 1f,
    val blendMode: BlendMode = BlendMode.SrcOver
)

enum class StudioTab {
    PROPERTIES, LAYERS, AI, COLOR, EFFECTS, BUBBLES, SFX, REFERENCE, METADATA
}

// --- Screen ---

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PanelArtStudioScreen(
    panelId: String,
    pageNumber: Int,
    isDarkTheme: Boolean,
    onThemeToggle: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    var isLeftSidebarExpanded by remember { mutableStateOf(true) }
    var isRightPanelExpanded by remember { mutableStateOf(true) }
    var selectedTool by remember { mutableStateOf(StudioTool.PEN) }
    var selectedTab by remember { mutableStateOf(StudioTab.PROPERTIES) }
    
    val layers = remember {
        mutableStateListOf(
            ComicLayer("10", "Panel Border"),
            ComicLayer("9", "Captions"),
            ComicLayer("8", "Speech Bubbles"),
            ComicLayer("7", "Atmosphere"),
            ComicLayer("6", "Effects"),
            ComicLayer("5", "Character Front"),
            ComicLayer("4", "Foreground"),
            ComicLayer("3", "Character Back"),
            ComicLayer("2", "Midground"),
            ComicLayer("1", "Background")
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0A0A0F))) {
        Column(modifier = Modifier.fillMaxSize()) {
            // TOP BAR
            StudioTopBar(panelId, onBackClick)

            Row(modifier = Modifier.weight(1f)) {
                // LEFT SIDEBAR
                StudioLeftSidebar(
                    isExpanded = isLeftSidebarExpanded,
                    onToggle = { isLeftSidebarExpanded = !isLeftSidebarExpanded },
                    selectedTool = selectedTool,
                    onToolSelect = { selectedTool = it }
                )

                // CENTER CANVAS
                Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    StudioCanvas()
                    
                    // Floating Tools
                    Box(modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)) {
                        StudioFloatingShortcuts()
                    }
                }

                // RIGHT PANEL
                StudioRightPanel(
                    isExpanded = isRightPanelExpanded,
                    onToggle = { isRightPanelExpanded = !isRightPanelExpanded },
                    selectedTab = selectedTab,
                    onTabSelect = { selectedTab = it },
                    layers = layers
                )
            }
        }
    }
}

@Composable
fun StudioTopBar(panelId: String, onBackClick: () -> Unit) {
    val colors = LocalComicColors.current
    Surface(
        color = Color(0xFF12121A),
        modifier = Modifier.fillMaxWidth().height(56.dp).shadow(8.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text("PANEL ART STUDIO", style = MaterialTheme.typography.labelSmall, color = ElectricBlue, fontWeight = FontWeight.Black)
                Text("Panel #$panelId • Page 2", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.6f))
            }
            Spacer(modifier = Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = {}) { Icon(Icons.Default.Undo, contentDescription = null, tint = Color.White) }
                IconButton(onClick = {}) { Icon(Icons.Default.Redo, contentDescription = null, tint = Color.White) }
                VerticalDivider(modifier = Modifier.height(24.dp).align(Alignment.CenterVertically), color = Color.White.copy(alpha = 0.1f))
                IconButton(onClick = {}) { Icon(Icons.Default.Share, contentDescription = null, tint = Color.White) }
                Button(
                    onClick = {},
                    colors = ButtonDefaults.buttonColors(containerColor = ComicRed),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp)
                ) {
                    Text("FINALIZE", fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
fun StudioLeftSidebar(
    isExpanded: Boolean,
    onToggle: () -> Unit,
    selectedTool: StudioTool,
    onToolSelect: (StudioTool) -> Unit
) {
    val width = if (isExpanded) 64.dp else 40.dp
    Surface(
        color = Color(0xFF12121A),
        modifier = Modifier.fillMaxHeight().width(width),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(modifier = Modifier.height(8.dp))
            SidebarIconButton(Icons.Default.Layers, "Layers")
            Divider(modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp), color = Color.White.copy(alpha = 0.05f))
            
            LazyColumn(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(StudioTool.values()) { tool ->
                    ToolIcon(
                        tool = tool,
                        isSelected = selectedTool == tool,
                        onClick = { onToolSelect(tool) }
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            SidebarIconButton(Icons.Default.History, "History")
            SidebarIconButton(Icons.Default.Settings, "Settings")
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun SidebarIconButton(icon: ImageVector, label: String) {
    IconButton(onClick = {}, modifier = Modifier.size(48.dp)) {
        Icon(icon, contentDescription = label, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(24.dp))
    }
}

@Composable
fun ToolIcon(tool: StudioTool, isSelected: Boolean, onClick: () -> Unit) {
    val icon = when (tool) {
        StudioTool.SELECT -> Icons.Default.NearMe
        StudioTool.PENCIL -> Icons.Default.Edit
        StudioTool.PEN -> Icons.Default.Create
        StudioTool.BRUSH -> Icons.Default.Brush
        StudioTool.MARKER -> Icons.Default.BorderColor
        StudioTool.AIRBRUSH -> Icons.Default.Texture
        StudioTool.ERASER -> Icons.Default.AutoFixNormal
        StudioTool.BLUR -> Icons.Default.LensBlur
        StudioTool.SMUDGE -> Icons.Default.Fingerprint
        StudioTool.LASSO -> Icons.Default.Gesture
        StudioTool.RECT_SELECT -> Icons.Default.CropFree
        StudioTool.MAGIC_WAND -> Icons.Default.AutoAwesome
        StudioTool.SMART_SELECT -> Icons.Default.TrackChanges
        StudioTool.FILL -> Icons.Default.FormatColorFill
        StudioTool.GRADIENT -> Icons.Default.Gradient
        StudioTool.TEXT -> Icons.Default.TextFields
    }
    
    Box(
        modifier = Modifier
            .size(48.dp)
            .padding(4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) ElectricBlue.copy(alpha = 0.2f) else Color.Transparent)
            .clickable { onClick() }
            .border(1.dp, if (isSelected) ElectricBlue else Color.Transparent, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = if (isSelected) ElectricBlue else Color.White.copy(alpha = 0.6f), modifier = Modifier.size(24.dp))
    }
}

@Composable
fun StudioCanvas() {
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale *= zoom
                    offset += pan
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .size(400.dp, 533.dp) // 3:4 aspect
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y
                )
                .shadow(16.dp),
            color = Color.White
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Layer stack simulation
                Image(
                    painter = ColorPainter(Color(0xFFE0E0E0)),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                
                // Demo art content
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Sketch lines
                    drawCircle(Color.Black.copy(0.1f), radius = 50.dp.toPx(), center = Offset(size.width/2, size.height/3))
                }
                
                // Speech Bubble Simulation
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.TopStart) {
                    BubbleOverlayPreview()
                }
            }
        }
        
        // Zoom percentage indicator
        Surface(
            modifier = Modifier.align(Alignment.TopEnd).padding(16.dp),
            color = Color.Black.copy(0.6f),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                "${(scale * 100).toInt()}%",
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                color = Color.White,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
fun BubbleOverlayPreview() {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(2.dp, Color.Black),
        modifier = Modifier.width(150.dp)
    ) {
        Text(
            "I will find you, Dr. Shadow!",
            modifier = Modifier.padding(12.dp),
            style = ComicTypography.ComicFont.copy(fontSize = 12.sp, color = Color.Black),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun StudioFloatingShortcuts() {
    Surface(
        color = Color.Black.copy(alpha = 0.8f),
        shape = CircleShape,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
        modifier = Modifier.blur(0.dp)
    ) {
        Row(modifier = Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ShortcutIcon(Icons.Default.Palette)
            ShortcutIcon(Icons.Default.ZoomIn)
            ShortcutIcon(Icons.Default.ZoomOut)
            ShortcutIcon(Icons.Default.Grid4x4)
            ShortcutIcon(Icons.Default.FitScreen)
        }
    }
}

@Composable
fun ShortcutIcon(icon: ImageVector) {
    IconButton(onClick = {}, modifier = Modifier.size(32.dp).background(Color.White.copy(alpha = 0.1f), CircleShape)) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
    }
}

@Composable
fun StudioRightPanel(
    isExpanded: Boolean,
    onToggle: () -> Unit,
    selectedTab: StudioTab,
    onTabSelect: (StudioTab) -> Unit,
    layers: List<ComicLayer>
) {
    Surface(
        color = Color(0xFF12121A),
        modifier = Modifier.fillMaxHeight().width(240.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Tabs Strip
            ScrollableTabRow(
                selectedTabIndex = selectedTab.ordinal,
                containerColor = Color.Transparent,
                edgePadding = 0.dp,
                divider = {},
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTab.ordinal]),
                        color = ElectricBlue
                    )
                }
            ) {
                StudioTab.values().forEach { tab ->
                    Tab(
                        selected = selectedTab == tab,
                        onClick = { onTabSelect(tab) },
                        icon = {
                            val icon = when (tab) {
                                StudioTab.PROPERTIES -> Icons.Default.Tune
                                StudioTab.LAYERS -> Icons.Default.Layers
                                StudioTab.AI -> Icons.Default.AutoAwesome
                                StudioTab.COLOR -> Icons.Default.Palette
                                StudioTab.EFFECTS -> Icons.Default.AutoAwesome
                                StudioTab.BUBBLES -> Icons.Default.ChatBubble
                                StudioTab.SFX -> Icons.Default.Bolt
                                StudioTab.REFERENCE -> Icons.Default.PersonSearch
                                StudioTab.METADATA -> Icons.Default.Info
                            }
                            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    )
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when (selectedTab) {
                    StudioTab.PROPERTIES -> PropertiesContent()
                    StudioTab.LAYERS -> LayersContent(layers)
                    StudioTab.AI -> AIStudioContent()
                    StudioTab.COLOR -> ColorStudioContent()
                    StudioTab.EFFECTS -> EffectsStudioContent()
                    StudioTab.BUBBLES -> BubbleStudioContent()
                    StudioTab.SFX -> SFXStudioContent()
                    StudioTab.REFERENCE -> ReferenceStudioContent()
                    StudioTab.METADATA -> MetadataStudioContent()
                }
            }
        }
    }
}

@Composable
fun PropertiesContent() {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Text("TOOL PROPERTIES", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f)) }
        item { PropertySlider("Size", 12f, 1f, 100f) }
        item { PropertySlider("Opacity", 100f, 0f, 100f) }
        item { PropertySlider("Hardness", 50f, 0f, 100f) }
        item { PropertySlider("Smoothing", 30f, 0f, 100f) }
        
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Pressure Sensitivity", style = MaterialTheme.typography.bodySmall, color = Color.White)
                Spacer(modifier = Modifier.weight(1f))
                Switch(checked = true, onCheckedChange = {}, colors = SwitchDefaults.colors(checkedThumbColor = ElectricBlue))
            }
        }
    }
}

@Composable
fun PropertySlider(label: String, value: Float, min: Float, max: Float) {
    var current by remember { mutableStateOf(value) }
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
            Text("${current.toInt()}", style = MaterialTheme.typography.bodySmall, color = Color.White, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = current,
            onValueChange = { current = it },
            valueRange = min..max,
            colors = SliderDefaults.colors(thumbColor = ElectricBlue, activeTrackColor = ElectricBlue)
        )
    }
}

@Composable
fun LayersContent(layers: List<ComicLayer>) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("LAYERS", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = {}) { Icon(Icons.Default.Add, contentDescription = null, tint = Color.White) }
        }
        
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(layers) { layer ->
                LayerItem(layer)
            }
        }
    }
}

@Composable
fun LayerItem(layer: ComicLayer) {
    Surface(
        color = Color.White.copy(alpha = 0.05f),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(32.dp).background(Color.Black, RoundedCornerShape(4.dp)).border(1.dp, Color.White.copy(0.1f), RoundedCornerShape(4.dp)))
            Spacer(modifier = Modifier.width(12.dp))
            Text(layer.name, style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.weight(1f))
            IconButton(onClick = {}, modifier = Modifier.size(24.dp)) {
                Icon(if (layer.isVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff, contentDescription = null, tint = Color.White.copy(0.4f))
            }
            IconButton(onClick = {}, modifier = Modifier.size(24.dp)) {
                Icon(if (layer.isLocked) Icons.Default.Lock else Icons.Default.LockOpen, contentDescription = null, tint = Color.White.copy(0.4f))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AIStudioContent() {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Text("AI ART GENERATION", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f)) }
        
        item {
            OutlinedTextField(
                value = "Alex fights Dr. Shadow on rooftop, stormy night, dramatic manga style",
                onValueChange = {},
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.bodySmall,
                label = { Text("Prompt", fontSize = 10.sp) },
                colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Color.White.copy(0.1f))
            )
        }
        
        item {
            Text("STYLE MODIFIERS", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.4f))
            FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("Dramatic", "Rain", "Speed Lines", "Blur", "High Contrast").forEach { tag ->
                    SuggestionChip(
                        onClick = {},
                        label = { Text(tag, fontSize = 9.sp) },
                        colors = SuggestionChipDefaults.suggestionChipColors(labelColor = ElectricBlue)
                    )
                }
            }
        }
        
        item {
            Button(
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = HoloPurple)
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("REGENERATE FULL")
            }
        }
        
        item { Divider(color = Color.White.copy(0.05f)) }
        
        item {
            Text("AI EDITING", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.5f))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AIActionButton("INPAINT SELECTION", Icons.Default.Gesture)
                AIActionButton("OUTPAINT CANVAS", Icons.Default.OpenInFull)
                AIActionButton("STYLE TRANSFER", Icons.Default.Style)
                AIActionButton("AI TOUCH-UP", Icons.Default.AutoAwesome)
            }
        }
    }
}

@Composable
fun AIActionButton(label: String, icon: ImageVector) {
    OutlinedButton(
        onClick = {},
        modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(1.dp, Color.White.copy(0.1f))
    ) {
        Icon(icon, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
    }
}

@Composable
fun ColorStudioContent() {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("COLOR STUDIO", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f))
        Spacer(modifier = Modifier.height(16.dp))
        
        // HSV Wheel Simulation
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(CircleShape)
                .background(Brush.sweepGradient(listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)))
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        Text("PALETTES", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.4f))
        
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { PaletteRow("KENZO PALETTE", listOf(Color(0xFF2C3E50), Color(0xFFE74C3C), Color(0xFFECF0F1), Color(0xFF34495E))) }
            item { PaletteRow("MANGA NOIR", listOf(Color.Black, Color.DarkGray, Color.Gray, Color.White)) }
            item { PaletteRow("NEON NIGHT", listOf(Color(0xFF00B8D4), Color(0xFF6200EA), Color(0xFFD500F9), Color(0xFF00C853))) }
        }
    }
}

@Composable
fun PaletteRow(label: String, colors: List<Color>) {
    Column {
        Text(label, fontSize = 9.sp, color = Color.White.copy(0.6f))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            colors.forEach { color ->
                Box(modifier = Modifier.size(36.dp).background(color, RoundedCornerShape(4.dp)))
            }
        }
    }
}

@Composable
fun EffectsStudioContent() {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Text("EFFECTS & FILTERS", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f)) }
        
        val effects = listOf(
            "Halftone" to Icons.Default.BlurOn,
            "Cross-hatch" to Icons.Default.GridOn,
            "Noir Filter" to Icons.Default.FilterBAndW,
            "Speed Lines" to Icons.Default.TrendingUp,
            "Atmosphere" to Icons.Default.Cloud,
            "God Rays" to Icons.Default.LightMode
        )
        
        items(effects) { (name, icon) ->
            EffectItem(name, icon)
        }
    }
}

@Composable
fun EffectItem(name: String, icon: ImageVector) {
    Surface(
        onClick = {},
        color = Color.White.copy(0.05f),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(name, style = MaterialTheme.typography.bodySmall, color = Color.White)
            Spacer(modifier = Modifier.weight(1f))
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.White.copy(0.3f))
        }
    }
}

@Composable
fun BubbleStudioContent() {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Text("BUBBLE CREATOR", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f)) }
        
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Icons.Default.ChatBubble, Icons.Default.Cloud, Icons.Default.Warning).forEach { icon ->
                    Surface(
                        onClick = {},
                        modifier = Modifier.size(50.dp),
                        color = Color.White.copy(0.1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(icon, contentDescription = null, tint = Color.White)
                        }
                    }
                }
            }
        }
        
        item {
            OutlinedTextField(
                value = "Kenzo, watch out for the drones!",
                onValueChange = {},
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.bodySmall,
                colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Color.White.copy(0.1f))
            )
        }
        
        item { PropertySlider("Tail Width", 10f, 1f, 50f) }
        item { PropertySlider("Border Weight", 2f, 1f, 10f) }
        
        item {
            Button(
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
            ) {
                Text("PLACE ON CANVAS")
            }
        }
    }
}

@Composable
fun SFXStudioContent() {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Text("SFX TYPOGRAPHY", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f)) }
        
        item {
            OutlinedTextField(
                value = "BOOM!",
                onValueChange = {},
                modifier = Modifier.fillMaxWidth(),
                textStyle = ComicTypography.ComicTitle.copy(fontSize = 24.sp, color = ComicRed),
                colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Color.White.copy(0.1f))
            )
        }
        
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("BlockBuster", "Explode", "Zap", "Digital")) { style ->
                    SuggestionChip(onClick = {}, label = { Text(style) })
                }
            }
        }
        
        item { PropertySlider("3D Depth", 5f, 0f, 20f) }
        item { PropertySlider("Perspective X", 0f, -45f, 45f) }
        item { PropertySlider("Perspective Y", 0f, -45f, 45f) }
    }
}

@Composable
fun ReferenceStudioContent() {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Text("REFERENCES", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f)) }
        
        item {
            Text("CHARACTER: KENZO", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) {
                    Box(modifier = Modifier.size(60.dp).background(Color.White.copy(0.05f), RoundedCornerShape(8.dp)).border(1.dp, Color.White.copy(0.1f), RoundedCornerShape(8.dp)))
                }
            }
        }
        
        item {
            Text("PREVIOUS PANEL", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.4f))
            Box(modifier = Modifier.fillMaxWidth().height(120.dp).background(Color.Black, RoundedCornerShape(8.dp)).border(1.dp, Color.White.copy(0.1f), RoundedCornerShape(8.dp)))
        }
        
        item {
            Button(
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen.copy(alpha = 0.2f), contentColor = NeonGreen)
            ) {
                Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("CONTINUITY CHECK")
            }
        }
    }
}

@Composable
fun MetadataStudioContent() {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Text("PANEL METADATA", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f)) }
        
        item {
            MetadataItem("Camera Angle", "Close-up", Icons.Default.CameraAlt)
            MetadataItem("Time of Day", "Night", Icons.Default.NightsStay)
            MetadataItem("Weather", "Stormy", Icons.Default.Thunderstorm)
            MetadataItem("Story Beat", "Climax Phase 1", Icons.Default.Timeline)
        }
        
        item {
            OutlinedTextField(
                value = "Ensure Alex's fear is visible in his eyes.",
                onValueChange = {},
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Director's Note", fontSize = 10.sp) },
                colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Color.White.copy(0.1f))
            )
        }
    }
}

@Composable
fun MetadataItem(label: String, value: String, icon: ImageVector) {
    Row(modifier = Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = Color.White.copy(0.4f), modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(label, fontSize = 9.sp, color = Color.White.copy(0.4f))
            Text(value, style = MaterialTheme.typography.bodySmall, color = Color.White)
        }
        Spacer(modifier = Modifier.weight(1f))
        Icon(Icons.Default.Edit, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(14.dp))
    }
}
