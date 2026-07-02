package com.example

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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

enum class StudioReadingMode {
    TRADITIONAL, WEBTOON, PANEL_FOCUS, CINEMATIC, MAGAZINE
}

enum class PaperType {
    DIGITAL, NEWSPRINT, GLOSSY, MATTE, AGED, NIGHT
}

data class ComicQualityReport(
    val readiness: Int = 87,
    val scores: Map<String, Int> = mapOf(
        "Art Consistency" to 92,
        "Dialogue Quality" to 88,
        "Pacing" to 79,
        "Composition" to 91
    ),
    val issues: List<ComicIssue> = listOf(
        ComicIssue("1", "Panel 7: Hands distorted", "CRITICAL", 7),
        ComicIssue("2", "Pages 2-3: Rushed pacing", "MODERATE", 2),
        ComicIssue("3", "Panel 18: Bubble overlap", "MINOR", 18)
    )
)

data class ComicIssue(
    val id: String,
    val message: String,
    val severity: String,
    val panelIndex: Int
)

data class RenderSettings(
    val paperType: PaperType = PaperType.DIGITAL,
    val borderWeight: Float = 2f,
    val gutterWidth: Float = 8f,
    val showHalftone: Boolean = false,
    val showBleed: Boolean = false
)

// --- Screen ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComicReaderStudioScreen(
    comicId: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    var currentMode by remember { mutableStateOf(StudioReadingMode.TRADITIONAL) }
    var renderSettings by remember { mutableStateOf(RenderSettings()) }
    var showQCPanel by remember { mutableStateOf(false) }
    var showAnnotationTools by remember { mutableStateOf(false) }
    var showStatsSheet by remember { mutableStateOf(false) }
    var showShareSheet by remember { mutableStateOf(false) }
    var showCoverCreator by remember { mutableStateOf(false) }
    
    val qualityReport = remember { ComicQualityReport() }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0F0F14))) {
        Column(modifier = Modifier.fillMaxSize()) {
            // TOP BAR
            ReaderTopBar(currentMode, { currentMode = it }, onBackClick)

            Row(modifier = Modifier.weight(1f)) {
                // LEFT TOOLBAR
                ReaderLeftToolbar(
                    onSettingsClick = { /* Toggle Render Settings Modal */ },
                    onQCPanelClick = { showQCPanel = !showQCPanel },
                    onAnnotateClick = { showAnnotationTools = !showAnnotationTools },
                    onCompareClick = { /* Toggle Compare Mode */ },
                    onPrintPreviewClick = { /* Toggle Print Mode */ },
                    onCoverClick = { showCoverCreator = true }
                )

                // MAIN VIEWER
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    ReaderMainContent(currentMode, renderSettings)
                    
                    if (showAnnotationTools) {
                        AnnotationCanvasOverlay()
                    }
                }

                // QC PANEL (Right)
                AnimatedVisibility(
                    visible = showQCPanel,
                    enter = slideInHorizontally(initialOffsetX = { it }),
                    exit = slideOutHorizontally(targetOffsetX = { it })
                ) {
                    QualityControlPanel(qualityReport) { showQCPanel = false }
                }
            }

            // BOTTOM BAR
            ReaderBottomBar(
                onStatsClick = { showStatsSheet = true },
                onShareClick = { showShareSheet = true }
            )
        }
        
        // MODALS & SHEETS
        if (showStatsSheet) {
            ComicStatsBottomSheet { showStatsSheet = false }
        }
        
        if (showShareSheet) {
            SharePublishBottomSheet { showShareSheet = false }
        }
        
        if (showCoverCreator) {
            CoverCreatorOverlay { showCoverCreator = false }
        }
    }
}

@Composable
fun ReaderTopBar(mode: StudioReadingMode, onModeChange: (StudioReadingMode) -> Unit, onBackClick: () -> Unit) {
    Surface(
        color = Color(0xFF16161E),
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
                Text("THE SHADOW TIGER", style = MaterialTheme.typography.labelSmall, color = ElectricBlue, fontWeight = FontWeight.Black)
                Text("STUDIO PREVIEW • PUBLISH READY", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.4f))
            }
            Spacer(modifier = Modifier.weight(1f))
            
            // Mode Toggles
            Surface(
                color = Color.Black.copy(alpha = 0.3f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
            ) {
                Row(modifier = Modifier.padding(2.dp)) {
                    ReadingModeButton("TRADITIONAL", mode == StudioReadingMode.TRADITIONAL) { onModeChange(StudioReadingMode.TRADITIONAL) }
                    ReadingModeButton("WEBTOON", mode == StudioReadingMode.WEBTOON) { onModeChange(StudioReadingMode.WEBTOON) }
                    ReadingModeButton("PANEL", mode == StudioReadingMode.PANEL_FOCUS) { onModeChange(StudioReadingMode.PANEL_FOCUS) }
                    ReadingModeButton("CINEMATIC", mode == StudioReadingMode.CINEMATIC) { onModeChange(StudioReadingMode.CINEMATIC) }
                }
            }
            
            Spacer(modifier = Modifier.width(24.dp))
            
            Button(
                onClick = {},
                colors = ButtonDefaults.buttonColors(containerColor = ComicRed),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("PUBLISH", fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
fun ReadingModeButton(label: String, isSelected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = if (isSelected) ElectricBlue else Color.Transparent,
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier.height(32.dp).padding(horizontal = 4.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
            Text(label, fontSize = 9.sp, fontWeight = if (isSelected) FontWeight.Black else FontWeight.Normal, color = if (isSelected) Color.Black else Color.White.copy(alpha = 0.6f))
        }
    }
}

@Composable
fun ReaderLeftToolbar(
    onSettingsClick: () -> Unit,
    onQCPanelClick: () -> Unit,
    onAnnotateClick: () -> Unit,
    onCompareClick: () -> Unit,
    onPrintPreviewClick: () -> Unit,
    onCoverClick: () -> Unit
) {
    Surface(
        color = Color(0xFF16161E),
        modifier = Modifier.fillMaxHeight().width(64.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(modifier = Modifier.height(16.dp))
            ToolbarIcon(Icons.Default.Tune, "Render Settings", onSettingsClick)
            ToolbarIcon(Icons.Default.CheckCircle, "Quality Control", onQCPanelClick)
            ToolbarIcon(Icons.Default.Edit, "Annotate", onAnnotateClick)
            ToolbarIcon(Icons.Default.Compare, "Compare", onCompareClick)
            ToolbarIcon(Icons.Default.Print, "Print Preview", onPrintPreviewClick)
            Divider(modifier = Modifier.padding(vertical = 12.dp, horizontal = 16.dp), color = Color.White.copy(alpha = 0.1f))
            ToolbarIcon(Icons.Default.Collections, "Cover Creator", onCoverClick)
            ToolbarIcon(Icons.Default.History, "Revisions", {})
        }
    }
}

@Composable
fun ToolbarIcon(icon: ImageVector, label: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp).padding(4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = Color.White.copy(alpha = 0.6f))
    }
}

@Composable
fun ReaderMainContent(mode: StudioReadingMode, settings: RenderSettings) {
    val pagerState = rememberPagerState(pageCount = { 5 })
    
    val paperColor = when(settings.paperType) {
        PaperType.DIGITAL -> Color.White
        PaperType.NEWSPRINT -> Color(0xFFF5F5DC)
        PaperType.GLOSSY -> Color(0xFFFFFFFF)
        PaperType.MATTE -> Color(0xFFFAFAFA)
        PaperType.AGED -> Color(0xFFFDF5E6)
        PaperType.NIGHT -> Color(0xFF1A1A1A)
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black).padding(32.dp)) {
        when (mode) {
            StudioReadingMode.TRADITIONAL -> {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    pageSpacing = 16.dp
                ) { page ->
                    ComicPageSurface(page, paperColor, settings)
                }
            }
            StudioReadingMode.WEBTOON -> {
                LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    items(10) { i ->
                        ComicPanelSurface(i, paperColor, settings)
                    }
                }
            }
            StudioReadingMode.PANEL_FOCUS -> {
                HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        ComicPanelSurface(page, paperColor, settings, modifier = Modifier.fillMaxSize(0.9f))
                    }
                }
            }
            StudioReadingMode.CINEMATIC -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("CINEMATIC MODE ACTIVE", color = ElectricBlue, fontWeight = FontWeight.Bold)
                }
            }
            StudioReadingMode.MAGAZINE -> {
                 Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    ComicPageSurface(0, paperColor, settings)
                }
            }
        }
    }
}

@Composable
fun ComicPageSurface(pageNum: Int, paperColor: Color, settings: RenderSettings) {
    Surface(
        modifier = Modifier.fillMaxSize().aspectRatio(3f/4f).shadow(16.dp),
        color = paperColor,
        shape = RoundedCornerShape(2.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp)) {
            // Mock Panels
            Column(verticalArrangement = Arrangement.spacedBy(settings.gutterWidth.dp)) {
                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(settings.gutterWidth.dp)) {
                    Box(modifier = Modifier.weight(2f).fillMaxHeight().border(settings.borderWeight.dp, Color.Black).background(Color.LightGray.copy(0.1f)))
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().border(settings.borderWeight.dp, Color.Black).background(Color.LightGray.copy(0.1f)))
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth().border(settings.borderWeight.dp, Color.Black).background(Color.LightGray.copy(0.1f)))
                Row(modifier = Modifier.weight(1.5f), horizontalArrangement = Arrangement.spacedBy(settings.gutterWidth.dp)) {
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().border(settings.borderWeight.dp, Color.Black).background(Color.LightGray.copy(0.1f)))
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().border(settings.borderWeight.dp, Color.Black).background(Color.LightGray.copy(0.1f)))
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().border(settings.borderWeight.dp, Color.Black).background(Color.LightGray.copy(0.1f)))
                }
            }
            
            Text("PAGE ${pageNum + 1}", modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp), fontSize = 10.sp, color = Color.Gray)
        }
    }
}

@Composable
fun ComicPanelSurface(index: Int, paperColor: Color, settings: RenderSettings, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth().aspectRatio(16f/9f),
        color = paperColor,
        border = BorderStroke(settings.borderWeight.dp, Color.Black)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text("PANEL $index ART", color = Color.Gray.copy(alpha = 0.3f), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun AnnotationCanvasOverlay() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        // Simplified annotation drawing
    }
}

@Composable
fun QualityControlPanel(report: ComicQualityReport, onClose: () -> Unit) {
    Surface(
        color = Color(0xFF16161E),
        modifier = Modifier.fillMaxHeight().width(320.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("QUALITY CONTROL", style = MaterialTheme.typography.labelSmall, color = ElectricBlue, fontWeight = FontWeight.Black)
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onClose, modifier = Modifier.size(24.dp)) { Icon(Icons.Default.Close, contentDescription = null, tint = Color.White) }
            }
            
            Divider(color = Color.White.copy(alpha = 0.05f))
            
            LazyColumn(modifier = Modifier.weight(1f).padding(16.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                item {
                    Text("OVERALL READINESS", fontSize = 11.sp, color = Color.White.copy(0.4f))
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { report.readiness / 100f },
                            modifier = Modifier.size(100.dp),
                            color = NeonGreen,
                            strokeWidth = 8.dp,
                            trackColor = Color.White.copy(0.05f)
                        )
                        Text("${report.readiness}%", fontWeight = FontWeight.Black, fontSize = 20.sp, color = Color.White)
                    }
                }
                
                item {
                    Text("QUALITY SCORES", fontSize = 11.sp, color = Color.White.copy(0.4f))
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        report.scores.forEach { (label, score) ->
                            QCScoreItem(label, score)
                        }
                    }
                }
                
                item {
                    Text("ISSUES DETECTED", fontSize = 11.sp, color = Color.White.copy(0.4f))
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        report.issues.forEach { issue ->
                            QCIssueCard(issue)
                        }
                    }
                }
                
                item {
                    Button(
                        onClick = {},
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = ComicRed)
                    ) {
                        Text("FIX ALL CRITICAL", fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}

@Composable
fun QCScoreItem(label: String, score: Int) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 11.sp, color = Color.White)
            Text("$score%", fontSize = 11.sp, color = Color.White.copy(0.6f))
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { score / 100f },
            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
            color = if (score > 80) NeonGreen else WarmAmber,
            trackColor = Color.White.copy(0.05f)
        )
    }
}

@Composable
fun QCIssueCard(issue: ComicIssue) {
    Surface(
        color = Color.White.copy(alpha = 0.05f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = when(issue.severity) {
                        "CRITICAL" -> ComicRed
                        "MODERATE" -> WarmAmber
                        else -> ElectricBlue
                    },
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(issue.severity, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 8.sp, fontWeight = FontWeight.Black, color = Color.Black)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text("Panel ${issue.panelIndex}", fontSize = 10.sp, color = Color.White.copy(0.4f))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(issue.message, fontSize = 11.sp, color = Color.White)
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("JUMP", fontSize = 10.sp, color = ElectricBlue, fontWeight = FontWeight.Bold, modifier = Modifier.clickable {  })
                Text("AUTO-FIX", fontSize = 10.sp, color = NeonGreen, fontWeight = FontWeight.Bold, modifier = Modifier.clickable {  })
            }
        }
    }
}

@Composable
fun ReaderBottomBar(onStatsClick: () -> Unit, onShareClick: () -> Unit) {
    Surface(
        color = Color(0xFF0A0A0F),
        modifier = Modifier.fillMaxWidth().height(48.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onStatsClick) { Icon(Icons.Default.BarChart, contentDescription = null, tint = Color.White.copy(0.6f)) }
            Text("24 Panels • 4 Pages • ~4m Read", fontSize = 11.sp, color = Color.White.copy(0.4f))
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onShareClick) { Icon(Icons.Default.Share, contentDescription = null, tint = ElectricBlue) }
            Text("SHARE STUDIO", fontSize = 11.sp, color = ElectricBlue, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ComicStatsBottomSheet(onDismiss: () -> Unit) {
    // Simplified bottom sheet
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("CLOSE") } },
        title = { Text("COMIC METRICS") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                StatRow("Total Words", "412")
                StatRow("Avg Words/Panel", "17")
                StatRow("Dialogue Density", "Moderate")
                Divider(color = Color.White.copy(0.1f))
                Text("CHARACTER SCREEN TIME", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                StatRow("Alex", "14 Panels (58%)")
                StatRow("Dr. Shadow", "8 Panels (33%)")
            }
        },
        containerColor = Color(0xFF16161E),
        titleContentColor = Color.White,
        textContentColor = Color.White.copy(0.7f)
    )
}

@Composable
fun StatRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 12.sp)
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ElectricBlue)
    }
}

@Composable
fun SharePublishBottomSheet(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("CLOSE") } },
        title = { Text("SHARE & PUBLISH") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item { ShareOptionItem(Icons.Default.PictureAsPdf, "Share as PDF") }
                item { ShareOptionItem(Icons.Default.VideoFile, "Share Cinematic Video") }
                item { ShareOptionItem(Icons.Default.Image, "Share Teaser Panels") }
                item { Divider(modifier = Modifier.padding(vertical = 8.dp), color = Color.White.copy(0.1f)) }
                item { ShareOptionItem(Icons.Default.CloudUpload, "Publish to AI Comic Hub") }
            }
        },
        containerColor = Color(0xFF16161E),
        titleContentColor = Color.White
    )
}

@Composable
fun ShareOptionItem(icon: ImageVector, label: String) {
    Surface(
        onClick = {},
        color = Color.White.copy(alpha = 0.05f),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(label, fontSize = 14.sp, color = Color.White)
            Spacer(modifier = Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color.White.copy(0.3f))
        }
    }
}

@Composable
fun CoverCreatorOverlay(onClose: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(0.9f)).clickable(enabled = false) {}) {
        Column(modifier = Modifier.fillMaxSize().padding(32.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("COVER CREATOR", style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Black)
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onClose) { Icon(Icons.Default.Close, contentDescription = null, tint = Color.White) }
            }
            
            Spacer(modifier = Modifier.height(32.dp))
            
            Row(modifier = Modifier.weight(1f)) {
                // Cover Preview
                Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    Surface(
                        modifier = Modifier.fillMaxHeight().aspectRatio(3f/4f),
                        color = Color.White,
                        shadowElevation = 24.dp
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            // Mock Cover Art
                            Box(modifier = Modifier.fillMaxSize().background(
                                Brush.verticalGradient(listOf(ComicRed, Color.Black))
                            ))
                            
                            Column(modifier = Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("THE SHADOW TIGER", fontSize = 28.sp, fontWeight = FontWeight.Black, color = Color.White, textAlign = TextAlign.Center)
                                Text("AWAKENING", fontSize = 16.sp, color = ElectricBlue, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.weight(1f))
                                Text("STORY & AI BY DAMO", fontSize = 12.sp, color = Color.White.copy(0.6f))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("#1 • VOL 1", fontSize = 10.sp, color = Color.White.copy(0.4f))
                            }
                        }
                    }
                }
                
                // Controls
                Column(modifier = Modifier.width(300.dp).fillMaxHeight().padding(start = 32.dp)) {
                    Text("LAYOUT", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("Classic", "Modern", "Vintage", "Manga")) { style ->
                            Surface(color = Color.White.copy(0.1f), shape = RoundedCornerShape(8.dp)) {
                                Text(style, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), fontSize = 11.sp, color = Color.White)
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    Text("ELEMENTS", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                    Spacer(modifier = Modifier.height(8.dp))
                    CoverElementItem("Title", "THE SHADOW TIGER")
                    CoverElementItem("Tagline", "One more fight.")
                    CoverElementItem("Author", "DAMO")
                    
                    Spacer(modifier = Modifier.weight(1f))
                    
                    Button(
                        onClick = {},
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                    ) {
                        Text("SAVE COVER", fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}

@Composable
fun CoverElementItem(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Text(label, fontSize = 9.sp, color = Color.White.copy(0.4f))
        Surface(color = Color.White.copy(0.05f), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
            Text(value, modifier = Modifier.padding(12.dp), fontSize = 13.sp, color = Color.White)
        }
    }
}
