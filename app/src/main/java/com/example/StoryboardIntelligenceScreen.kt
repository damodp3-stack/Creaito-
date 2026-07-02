package com.example

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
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
import kotlin.math.sin

// --- Models ---

enum class StoryboardMode {
    DIRECTOR, PRODUCTION, FLOW
}

enum class StoryboardOverlayMode {
    NONE, QUALITY, BEAT, FLOW_ARROWS
}

data class IntelligentPanel(
    val id: String,
    val pageNum: Int,
    val index: Int,
    val moodColor: Color = Color.Gray,
    val qualityScore: Int = 85,
    val storyBeat: String = "Rising Action",
    val characters: List<String> = listOf("Alex"),
    val dialogueCount: Int = 2,
    val issueDetected: Boolean = false,
    val compositionScore: Int = 78
)

data class LayoutIssue(
    val id: String,
    val message: String,
    val severity: IssueSeverity,
    val pageNum: Int? = null
)

enum class IssueSeverity {
    WARNING, ERROR, SUCCESS
}

// --- Screen ---

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StoryboardIntelligenceScreen(
    comicId: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    var currentMode by remember { mutableStateOf(StoryboardMode.DIRECTOR) }
    var overlayMode by remember { mutableStateOf(StoryboardOverlayMode.NONE) }
    var selectedPanelId by remember { mutableStateOf<String?>(null) }
    var isRightSidebarExpanded by remember { mutableStateOf(true) }
    
    val panels = remember {
        mutableStateListOf<IntelligentPanel>().apply {
            repeat(20) { i ->
                add(IntelligentPanel(
                    id = "$i",
                    pageNum = (i / 4) + 1,
                    index = i,
                    moodColor = when(i % 5) {
                        0 -> Color.Blue
                        1 -> Color.Red
                        2 -> Color.Green
                        3 -> Color.Yellow
                        else -> Color.Magenta
                    },
                    qualityScore = (60..95).random(),
                    storyBeat = when(i) {
                        in 0..3 -> "Setup"
                        in 4..8 -> "Rising Action"
                        in 9..12 -> "Midpoint"
                        in 13..17 -> "Falling Action"
                        else -> "Resolution"
                    },
                    issueDetected = i % 7 == 0
                ))
            }
        }
    }

    val issues = remember {
        listOf(
            LayoutIssue("1", "Pages 2-3 use same layout - add variety", IssueSeverity.WARNING, 2),
            LayoutIssue("2", "No establishing shot for Neo-Tokyo (page 3)", IssueSeverity.WARNING, 3),
            LayoutIssue("3", "Panel 14 flow is confusing", IssueSeverity.ERROR),
            LayoutIssue("4", "Act 1 pacing is excellent", IssueSeverity.SUCCESS)
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0A0A0F))) {
        Column(modifier = Modifier.fillMaxSize()) {
            // TOP BAR
            IntelligenceTopBar(currentMode, { currentMode = it }, onBackClick)

            // LAYOUT INTELLIGENCE BAR
            LayoutIntelligenceBar(issues)

            Row(modifier = Modifier.weight(1f)) {
                // LEFT SIDEBAR (Reference / Bible)
                StoryboardLeftSidebar()

                // MAIN CONTENT
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentMode) {
                        StoryboardMode.DIRECTOR -> DirectorView(panels, overlayMode, selectedPanelId) { selectedPanelId = it }
                        StoryboardMode.PRODUCTION -> ProductionView(panels, overlayMode, selectedPanelId) { selectedPanelId = it }
                        StoryboardMode.FLOW -> FlowView(panels)
                    }
                    
                    // Floating Overlays Toggles
                    Box(modifier = Modifier.align(Alignment.BottomStart).padding(24.dp)) {
                        OverlayToggles(overlayMode) { overlayMode = it }
                    }
                }

                // RIGHT SIDEBAR (Tools & Analysis)
                IntelligenceRightSidebar(isRightSidebarExpanded, { isRightSidebarExpanded = !isRightSidebarExpanded }, selectedPanelId?.let { id -> panels.find { it.id == id } })
            }

            // PACING TIMELINE
            PacingTimeline(panels)
        }
    }
}

@Composable
fun IntelligenceTopBar(mode: StoryboardMode, onModeChange: (StoryboardMode) -> Unit, onBackClick: () -> Unit) {
    Surface(
        color = Color(0xFF12121A),
        modifier = Modifier.fillMaxWidth().height(64.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text("STORYBOARD INTELLIGENCE", style = MaterialTheme.typography.labelSmall, color = ElectricBlue, fontWeight = FontWeight.Black)
                Text("THE SHADOW TIGER • 5 Pages • 20 Panels", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.4f))
            }
            Spacer(modifier = Modifier.weight(1f))
            
            // Mode Selector
            Surface(
                color = Color.Black.copy(alpha = 0.3f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
            ) {
                Row(modifier = Modifier.padding(2.dp)) {
                    ModeButton("DIRECTOR", mode == StoryboardMode.DIRECTOR) { onModeChange(StoryboardMode.DIRECTOR) }
                    ModeButton("PRODUCTION", mode == StoryboardMode.PRODUCTION) { onModeChange(StoryboardMode.PRODUCTION) }
                    ModeButton("FLOW", mode == StoryboardMode.FLOW) { onModeChange(StoryboardMode.FLOW) }
                }
            }
            
            Spacer(modifier = Modifier.width(24.dp))
            
            Button(
                onClick = {},
                colors = ButtonDefaults.buttonColors(containerColor = HoloPurple),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("AI LAYOUT", fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
fun ModeButton(label: String, isSelected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = if (isSelected) ElectricBlue else Color.Transparent,
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier.height(32.dp).padding(horizontal = 4.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
            Text(label, fontSize = 10.sp, fontWeight = if (isSelected) FontWeight.Black else FontWeight.Normal, color = if (isSelected) Color.Black else Color.White.copy(alpha = 0.6f))
        }
    }
}

@Composable
fun LayoutIntelligenceBar(issues: List<LayoutIssue>) {
    Surface(
        color = Color(0xFF1A1A24),
        modifier = Modifier.fillMaxWidth().height(48.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Analytics, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text("LAYOUT INTELLIGENCE:", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f))
            Spacer(modifier = Modifier.width(16.dp))
            
            LazyRow(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                items(issues) { issue ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = when(issue.severity) {
                                IssueSeverity.WARNING -> Icons.Default.Warning
                                IssueSeverity.ERROR -> Icons.Default.Error
                                IssueSeverity.SUCCESS -> Icons.Default.CheckCircle
                            },
                            contentDescription = null,
                            tint = when(issue.severity) {
                                IssueSeverity.WARNING -> WarmAmber
                                IssueSeverity.ERROR -> ComicRed
                                IssueSeverity.SUCCESS -> NeonGreen
                            },
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(issue.message, fontSize = 11.sp, color = Color.White)
                        if (issue.severity != IssueSeverity.SUCCESS) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("FIX", fontSize = 10.sp, color = ElectricBlue, fontWeight = FontWeight.Bold, modifier = Modifier.clickable {  })
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            Text("FLOW SCORE: 92/100", style = MaterialTheme.typography.labelSmall, color = NeonGreen, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
fun StoryboardLeftSidebar() {
    Surface(
        color = Color(0xFF12121A),
        modifier = Modifier.fillMaxHeight().width(64.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(modifier = Modifier.height(16.dp))
            SidebarIcon(Icons.Default.MenuBook, "Story Bible", true)
            SidebarIcon(Icons.Default.Person, "Characters", false)
            SidebarIcon(Icons.Default.Map, "Locations", false)
            SidebarIcon(Icons.Default.AutoAwesome, "AI Suggestions", false)
            Divider(modifier = Modifier.padding(vertical = 12.dp, horizontal = 16.dp), color = Color.White.copy(alpha = 0.1f))
            SidebarIcon(Icons.Default.StickyNote2, "Notes", false)
            SidebarIcon(Icons.Default.IosShare, "Export", false)
        }
    }
}

@Composable
fun SidebarIcon(icon: ImageVector, label: String, isSelected: Boolean) {
    IconButton(
        onClick = {},
        modifier = Modifier.size(48.dp).padding(4.dp).clip(RoundedCornerShape(8.dp)).background(if (isSelected) ElectricBlue.copy(alpha = 0.1f) else Color.Transparent)
    ) {
        Icon(icon, contentDescription = label, tint = if (isSelected) ElectricBlue else Color.White.copy(alpha = 0.4f))
    }
}

@Composable
fun OverlayToggles(current: StoryboardOverlayMode, onSelect: (StoryboardOverlayMode) -> Unit) {
    Surface(
        color = Color.Black.copy(alpha = 0.8f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
    ) {
        Row(modifier = Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OverlayButton(Icons.Default.Layers, "None", current == StoryboardOverlayMode.NONE) { onSelect(StoryboardOverlayMode.NONE) }
            OverlayButton(Icons.Default.Speed, "Quality", current == StoryboardOverlayMode.QUALITY) { onSelect(StoryboardOverlayMode.QUALITY) }
            OverlayButton(Icons.Default.Timeline, "Beat", current == StoryboardOverlayMode.BEAT) { onSelect(StoryboardOverlayMode.BEAT) }
            OverlayButton(Icons.Default.TrendingFlat, "Flow", current == StoryboardOverlayMode.FLOW_ARROWS) { onSelect(StoryboardOverlayMode.FLOW_ARROWS) }
        }
    }
}

@Composable
fun OverlayButton(icon: ImageVector, label: String, isSelected: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onClick() }) {
        Box(
            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).background(if (isSelected) ElectricBlue else Color.White.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = if (isSelected) Color.Black else Color.White, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, fontSize = 8.sp, color = if (isSelected) ElectricBlue else Color.White.copy(alpha = 0.4f))
    }
}

@Composable
fun DirectorView(panels: List<IntelligentPanel>, overlayMode: StoryboardOverlayMode, selectedId: String?, onSelect: (String) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalArrangement = Arrangement.spacedBy(32.dp)
    ) {
        items(panels) { panel ->
            PanelCard(panel, overlayMode, panel.id == selectedId, onSelect)
        }
    }
}

@Composable
fun ProductionView(panels: List<IntelligentPanel>, overlayMode: StoryboardOverlayMode, selectedId: String?, onSelect: (String) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 100.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val pages = panels.groupBy { it.pageNum }
        pages.forEach { (pageNum, pagePanels) ->
            item {
                Text("PAGE $pageNum", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.3f))
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    color = Color.White.copy(alpha = 0.02f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)),
                    modifier = Modifier.fillMaxWidth().aspectRatio(3f/4f)
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        // Simulating a complex page layout
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(pagePanels) { panel ->
                                PanelCard(panel, overlayMode, panel.id == selectedId, onSelect)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FlowView(panels: List<IntelligentPanel>) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        LazyRow(
            modifier = Modifier.fillMaxWidth().height(300.dp),
            contentPadding = PaddingValues(horizontal = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(panels) { panel ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    PanelCard(panel, StoryboardOverlayMode.NONE, false, {})
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(modifier = Modifier.size(60.dp, 4.dp).background(panel.moodColor, RoundedCornerShape(2.dp)))
                }
            }
        }
        
        // Pacing flow line overlay
        Canvas(modifier = Modifier.fillMaxWidth().height(200.dp).align(Alignment.BottomCenter)) {
            val path = Path()
            path.moveTo(0f, size.height * 0.5f)
            for (i in 0..10) {
                val x = (i / 10f) * size.width
                val y = size.height * 0.5f + (sin(i.toFloat()) * 50f)
                path.lineTo(x, y)
            }
            drawPath(path, color = ElectricBlue.copy(alpha = 0.3f), style = Stroke(2.dp.toPx()))
        }
    }
}

@Composable
fun PanelCard(panel: IntelligentPanel, overlayMode: StoryboardOverlayMode, isSelected: Boolean, onSelect: (String) -> Unit) {
    var isHovered by remember { mutableStateOf(false) }
    
    val borderColor = when {
        isSelected -> ElectricBlue
        overlayMode == StoryboardOverlayMode.QUALITY -> {
            if (panel.qualityScore > 85) NeonGreen else if (panel.qualityScore > 70) WarmAmber else ComicRed
        }
        overlayMode == StoryboardOverlayMode.BEAT -> panel.moodColor
        else -> Color.White.copy(alpha = 0.1f)
    }

    Column(
        modifier = Modifier
            .width(180.dp)
            .clickable { onSelect(panel.id) }
            .pointerInput(Unit) {
                // Simplified hover for this example
            }
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().aspectRatio(4f/3f),
            color = Color(0xFF1E1E2A),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Mock Art
                Image(
                    painter = androidx.compose.ui.graphics.painter.ColorPainter(Color(0xFF252535)),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                
                // Overlays
                when (overlayMode) {
                    StoryboardOverlayMode.QUALITY -> {
                        Box(modifier = Modifier.fillMaxSize().background(borderColor.copy(alpha = 0.1f)))
                        Text(
                            "${panel.qualityScore}",
                            modifier = Modifier.align(Alignment.Center),
                            color = borderColor,
                            fontWeight = FontWeight.Black,
                            fontSize = 32.sp
                        )
                    }
                    StoryboardOverlayMode.BEAT -> {
                        Surface(
                            color = panel.moodColor,
                            modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(panel.storyBeat.uppercase(), modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 8.sp, fontWeight = FontWeight.Black, color = Color.White)
                        }
                    }
                    StoryboardOverlayMode.FLOW_ARROWS -> {
                        Icon(Icons.AutoMirrored.Filled.TrendingFlat, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(48.dp).align(Alignment.Center).alpha(0.6f))
                    }
                    else -> {}
                }
                
                // Indicators
                Row(modifier = Modifier.align(Alignment.BottomStart).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    panel.characters.forEach { _ ->
                        Box(modifier = Modifier.size(6.dp).background(ElectricBlue, CircleShape))
                    }
                    if (panel.issueDetected) {
                        Box(modifier = Modifier.size(6.dp).background(ComicRed, CircleShape))
                    }
                }
                
                if (panel.dialogueCount > 0) {
                    Surface(
                        color = Color.Black.copy(0.6f),
                        shape = CircleShape,
                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(20.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("${panel.dialogueCount}", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${panel.index + 1}", fontSize = 10.sp, color = Color.White.copy(alpha = 0.4f), fontWeight = FontWeight.Black)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Panel Title Placeholder", fontSize = 11.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun IntelligenceRightSidebar(isExpanded: Boolean, onToggle: () -> Unit, selectedPanel: IntelligentPanel?) {
    Surface(
        color = Color(0xFF12121A),
        modifier = Modifier.fillMaxHeight().width(if (isExpanded) 280.dp else 40.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        if (!isExpanded) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(onClick = onToggle) { Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = Color.White) }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("INTELLIGENCE PANEL", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(onClick = onToggle, modifier = Modifier.size(24.dp)) { Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.White) }
                }
                
                Divider(color = Color.White.copy(alpha = 0.05f))
                
                LazyColumn(modifier = Modifier.weight(1f).padding(16.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                    if (selectedPanel != null) {
                        item {
                            Text("SELECTED PANEL: ${selectedPanel.index + 1}", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                            Spacer(modifier = Modifier.height(16.dp))
                            CompositionAnalysisCard(selectedPanel)
                        }
                        
                        item {
                            ContinuityCheckSection()
                        }
                        
                        item {
                            PacingAnalysisCard()
                        }
                    } else {
                        item {
                            EmptyIntelligenceState()
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CompositionAnalysisCard(panel: IntelligentPanel) {
    Surface(
        color = Color.White.copy(alpha = 0.05f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Architecture, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("COMPOSITION", style = MaterialTheme.typography.labelSmall, color = Color.White)
                Spacer(modifier = Modifier.weight(1f))
                Text("${panel.compositionScore}/100", color = NeonGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text("AI ADVICE:", fontSize = 9.sp, color = Color.White.copy(0.4f))
            Text("Move character slightly left for stronger composition (Rule of Thirds violation).", fontSize = 11.sp, color = Color.White.copy(0.8f))
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = {},
                modifier = Modifier.fillMaxWidth().height(32.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue.copy(0.2f), contentColor = ElectricBlue),
                shape = RoundedCornerShape(6.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                Text("AI OPTIMIZE", fontSize = 10.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
fun ContinuityCheckSection() {
    Column {
        Text("CONTINUITY CHECK", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.5f))
        Spacer(modifier = Modifier.height(12.dp))
        ContinuityItem("CHARACTER", "Alex's hair length differs from Panel 3", ComicRed)
        ContinuityItem("SETTING", "Time of day matches environment", NeonGreen)
        ContinuityItem("PROPS", "Sword is missing in current panel", WarmAmber)
    }
}

@Composable
fun ContinuityItem(label: String, msg: String, color: Color) {
    Row(modifier = Modifier.padding(vertical = 6.dp)) {
        Box(modifier = Modifier.size(4.dp, 24.dp).background(color, RoundedCornerShape(2.dp)))
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(label, fontSize = 9.sp, color = color, fontWeight = FontWeight.Bold)
            Text(msg, fontSize = 10.sp, color = Color.White.copy(0.7f))
        }
    }
}

@Composable
fun PacingAnalysisCard() {
    Surface(
        color = Color.White.copy(alpha = 0.05f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("PACING ANALYSIS", style = MaterialTheme.typography.labelSmall, color = Color.White)
            Spacer(modifier = Modifier.height(12.dp))
            Text("Current scene tension is high. Reader focus is on character Alex. Consider a wider panel next for a breather.", fontSize = 11.sp, color = Color.White.copy(0.7f))
        }
    }
}

@Composable
fun EmptyIntelligenceState() {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(top = 100.dp)) {
        Icon(Icons.Default.SmartToy, contentDescription = null, tint = Color.White.copy(0.1f), modifier = Modifier.size(64.dp))
        Spacer(modifier = Modifier.height(16.dp))
        Text("Select a panel to run\nIntelligent Analysis", textAlign = TextAlign.Center, color = Color.White.copy(0.2f), fontSize = 14.sp)
    }
}

@Composable
fun PacingTimeline(panels: List<IntelligentPanel>) {
    Surface(
        color = Color(0xFF0A0A0F),
        modifier = Modifier.fillMaxWidth().height(80.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("PACING TIMELINE", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.3f))
                Text("STORY TENSION", fontSize = 9.sp, color = ElectricBlue)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Box(modifier = Modifier.fillMaxSize()) {
                // Tension Line
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val path = Path()
                    path.moveTo(0f, size.height * 0.8f)
                    panels.forEachIndexed { i, panel ->
                        val x = (i.toFloat() / panels.size) * size.width
                        val y = size.height * (1f - (panel.qualityScore / 100f)) // Simulating tension
                        path.lineTo(x, y)
                    }
                    drawPath(path, color = ElectricBlue, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                }
                
                // Panel Markers
                Row(modifier = Modifier.fillMaxSize()) {
                    panels.forEach { panel ->
                        Box(modifier = Modifier.weight(1f).fillMaxHeight().padding(horizontal = 1.dp).background(Color.White.copy(0.02f)))
                    }
                }
            }
        }
    }
}
