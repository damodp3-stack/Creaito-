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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// --- Models ---

enum class LabCategory(val label: String, val icon: ImageVector) {
    STORY("STORY", Icons.Default.AutoStories),
    ART("ART", Icons.Default.Brush),
    STYLE("STYLE", Icons.Default.Palette),
    ANALYZE("ANALYZE", Icons.Default.Assessment),
    ENHANCE("ENHANCE", Icons.Default.AutoAwesome),
    EXPERIMENT("EXPERIMENT", Icons.Default.Science)
}

data class LabTool(
    val id: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val color: Color,
    val category: LabCategory
)

// --- Screen ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AILabScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    var selectedCategory by remember { mutableStateOf(LabCategory.STORY) }
    val scope = rememberCoroutineScope()
    
    val tools = remember {
        listOf(
            // STORY
            LabTool("dna", "Story DNA Decoder", "Analyze genre, archetypes, and theme DNA.", Icons.Default.Fingerprint, ElectricBlue, LabCategory.STORY),
            LabTool("trans", "Story Transformer", "Rewrite story into completely different genres.", Icons.Default.Transform, ElectricBlue, LabCategory.STORY),
            LabTool("world", "World Builder", "Generate locations, customs, and visual style guides.", Icons.Default.Public, ElectricBlue, LabCategory.STORY),
            LabTool("twist", "Plot Twist Generator", "Generate 10 possible twists ranked by impact.", Icons.Default.Casino, ElectricBlue, LabCategory.STORY),
            
            // ART
            LabTool("style_lab", "Style Laboratory", "Experiment with art styles on test panels.", Icons.Default.BlurOn, HoloPurple, LabCategory.ART),
            LabTool("forge", "Panel Forge", "Maximum control over character poses and lighting.", Icons.Default.Construction, HoloPurple, LabCategory.ART),
            LabTool("upscale", "AI Upscaler Pro", "Enhance art to 8K resolution specialized for comics.", Icons.Default.HighQuality, HoloPurple, LabCategory.ART),
             LabTool("pose", "Character Pose Library", "Browse and apply action/emotional poses.", Icons.Default.AccessibilityNew, HoloPurple, LabCategory.ART),
            
            // STYLE
            LabTool("designer", "Comic Style Designer", "Design custom line weights and shading styles.", Icons.Default.DesignServices, NeonGreen, LabCategory.STYLE),
            LabTool("palette", "Color Palette Master", "Generate and apply color grades from descriptions.", Icons.Default.ColorLens, NeonGreen, LabCategory.STYLE),
            
            // ANALYZE
            LabTool("quality", "Quality Analyzer", "Runs 20+ checks on story and visual consistency.", Icons.Default.Troubleshoot, WarmAmber, LabCategory.ANALYZE),
            LabTool("eye", "Eye-Tracking Predictor", "Heatmap of where readers will focus on your pages.", Icons.Default.RemoveRedEye, WarmAmber, LabCategory.ANALYZE),
            LabTool("audience", "Target Audience Matcher", "Predict age ratings and comparable works.", Icons.Default.TrackChanges, WarmAmber, LabCategory.ANALYZE),
            
            // ENHANCE
            LabTool("polish", "One-Click Polish", "Full pipeline: Art, Dialogue, and Consistency fix.", Icons.Default.FlashOn, ComicRed, LabCategory.ENHANCE),
            LabTool("dialogue", "Dialogue Enhancer Pro", "Rewrite dialogue for impact or literary flair.", Icons.Default.QuestionAnswer, ComicRed, LabCategory.ENHANCE),
            LabTool("cinematic", "Cinematic Upgrade", "Add wide-angle effects and cinematic grading.", Icons.Default.Movie, ComicRed, LabCategory.ENHANCE),
            
            // EXPERIMENT
            LabTool("random", "Random Comic Gen", "Full autonomous comic generation from scratch.", Icons.Default.Psychology, Color.White, LabCategory.EXPERIMENT),
            LabTool("remix", "Comic Remixer", "Tone flips, gender flips, and time period shifts.", Icons.Default.Loop, Color.White, LabCategory.EXPERIMENT),
            LabTool("collab", "AI Collab Mode", "Alternate panel drawing with a mimicking AI.", Icons.Default.People, Color.White, LabCategory.EXPERIMENT)
        )
    }

    val filteredTools = tools.filter { it.category == selectedCategory }

    Scaffold(
        topBar = {
            LabTopBar(onBackClick)
        },
        containerColor = Color(0xFF08080C)
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            // Service Status Bar
            LabStatusBar()
            
            // Category Tabs
            ScrollableTabRow(
                selectedTabIndex = selectedCategory.ordinal,
                containerColor = Color.Transparent,
                contentColor = Color.White,
                edgePadding = 16.dp,
                divider = {},
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedCategory.ordinal]),
                        color = when(selectedCategory) {
                            LabCategory.STORY -> ElectricBlue
                            LabCategory.ART -> HoloPurple
                            LabCategory.STYLE -> NeonGreen
                            LabCategory.ANALYZE -> WarmAmber
                            LabCategory.ENHANCE -> ComicRed
                            LabCategory.EXPERIMENT -> Color.White
                        }
                    )
                }
            ) {
                LabCategory.values().forEach { category ->
                    Tab(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        text = {
                            Text(
                                category.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selectedCategory == category) FontWeight.Black else FontWeight.Normal
                            )
                        },
                        icon = { Icon(category.icon, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                }
            }
            
            // Content
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // Background Glow
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        when(selectedCategory) {
                                            LabCategory.STORY -> ElectricBlue.copy(0.05f)
                                            LabCategory.ART -> HoloPurple.copy(0.05f)
                                            LabCategory.STYLE -> NeonGreen.copy(0.05f)
                                            LabCategory.ANALYZE -> WarmAmber.copy(0.05f)
                                            LabCategory.ENHANCE -> ComicRed.copy(0.05f)
                                            LabCategory.EXPERIMENT -> Color.White.copy(0.05f)
                                        },
                                        Color.Transparent
                                    )
                                ),
                                radius = size.width,
                                center = Offset(size.width, size.height / 2)
                            )
                        }
                )

                LazyVerticalGrid(
                    columns = GridCells.Fixed(1),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Column {
                            Text(
                                selectedCategory.label + " TOOLS",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                "Select an advanced module to begin experimentation.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(0.4f)
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                        }
                    }
                    
                    items(filteredTools) { tool ->
                        LabToolCard(tool)
                    }
                }
            }
        }
    }
}

@Composable
fun LabTopBar(onBackClick: () -> Unit) {
    Surface(
        color = Color(0xFF0F0F16),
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
                Text("🧪 AI LABORATORY", style = MaterialTheme.typography.labelSmall, color = NeonGreen, fontWeight = FontWeight.Black)
                Text("ADVANCED CREATOR TOOLS", fontSize = 10.sp, color = Color.White.copy(0.4f))
            }
            Spacer(modifier = Modifier.weight(1f))
            Surface(
                color = Color.White.copy(0.05f),
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, Color.White.copy(0.1f))
            ) {
                Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(NeonGreen))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("SERVICES ONLINE", fontSize = 9.sp, color = NeonGreen, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun LabStatusBar() {
    Surface(
        color = Color.Black.copy(0.3f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            StatusItem("LLM-4", "ACTIVE", NeonGreen)
            StatusItem("SDXL-v3", "ACTIVE", NeonGreen)
            StatusItem("USAGE", "14%", ElectricBlue)
            StatusItem("TEMP", "24°C", Color.White.copy(0.4f))
        }
    }
}

@Composable
fun StatusItem(label: String, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 9.sp, color = Color.White.copy(0.4f))
        Spacer(modifier = Modifier.width(4.dp))
        Text(value, fontSize = 9.sp, color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun LabToolCard(tool: LabTool) {
    Surface(
        onClick = {},
        color = Color.White.copy(0.03f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color.White.copy(0.05f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(tool.color.copy(0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(tool.icon, contentDescription = null, tint = tool.color, modifier = Modifier.size(28.dp))
                // Corner accent
                Box(modifier = Modifier.fillMaxSize()) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val path = Path().apply {
                            moveTo(size.width, 0f)
                            lineTo(size.width, 10.dp.toPx())
                            moveTo(size.width, 0f)
                            lineTo(size.width - 10.dp.toPx(), 0f)
                        }
                        drawPath(path, tool.color, style = Stroke(width = 2.dp.toPx()))
                    }
                }
            }
            
            Spacer(modifier = Modifier.width(20.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    tool.title.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    tool.description,
                    fontSize = 12.sp,
                    color = Color.White.copy(0.4f),
                    lineHeight = 16.sp
                )
            }
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = Color.White.copy(0.1f)
            )
        }
    }
}

@Composable
fun StoryDNADecoderView() {
    // This would be a detailed tool view
}

@Composable
fun QualityAnalyzerReport() {
    // This would show the radar chart and consistency checks
}
