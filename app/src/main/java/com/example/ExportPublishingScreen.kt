package com.example

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// --- Models ---

data class ExportProfile(
    val id: String,
    val title: String,
    val icon: ImageVector,
    val format: String,
    val resolution: String,
    val color: String,
    val fileSize: String,
    val description: String,
    val colorAccent: Color
)

enum class ExportStepStatus {
    WAITING, PROCESSING, COMPLETED
}

data class ExportStep(
    val id: String,
    val label: String,
    var status: ExportStepStatus = ExportStepStatus.WAITING
)

// --- Screen ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportPublishingScreen(
    comicId: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    var isExporting by remember { mutableStateOf(false) }
    var isExportComplete by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableFloatStateOf(0f) }
    var currentStepIndex by remember { mutableIntStateOf(0) }
    
    val exportSteps = remember {
        mutableStateListOf(
            ExportStep("1", "Preparing assets..."),
            ExportStep("2", "Upscaling images (4/24)..."),
            ExportStep("3", "Compositing panels..."),
            ExportStep("4", "Generating PDF..."),
            ExportStep("5", "Finalizing file...")
        )
    }

    val profiles = remember {
        listOf(
            ExportProfile(
                "digital", "DIGITAL READING", Icons.Default.Smartphone,
                "CBZ + PDF", "1024px", "RGB", "~8MB",
                "Perfect for reading apps, sharing", ElectricBlue
            ),
            ExportProfile(
                "print", "PROFESSIONAL PRINT", Icons.Default.Print,
                "PDF (Print-Ready)", "300 DPI", "CMYK", "~45MB",
                "Send to print shop or home printer", ComicRed
            ),
            ExportProfile(
                "social", "SOCIAL MEDIA PACK", Icons.Default.Share,
                "Individual PNGs", "1080px", "RGB", "~12MB",
                "Post your comic online", NeonGreen
            ),
            ExportProfile(
                "webtoon", "WEBTOON PUBLISH", Icons.Default.ViewStream,
                "Long Strip PNG", "800px Width", "RGB", "~15MB",
                "Ready for Webtoon, Tapas, LINE Manga", HoloPurple
            )
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0A0A0F))) {
        if (!isExporting && !isExportComplete) {
            Column(modifier = Modifier.fillMaxSize()) {
                // TOP BAR
                ExportTopBar(onBackClick)

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(24.dp),
                    verticalArrangement = Arrangement.spacedBy(32.dp)
                ) {
                    // 1. HEADER / PREVIEW
                    item { ExportHeaderSection() }

                    // 2. AI ENHANCEMENT CARD
                    item { AIEnhancementCard() }

                    // 3. EXPORT PROFILES
                    item {
                        Text("QUICK EXPORT PROFILES", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.4f))
                        Spacer(modifier = Modifier.height(16.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            profiles.forEach { profile ->
                                ExportProfileCard(profile) {
                                    isExporting = true
                                }
                            }
                        }
                    }

                    // 4. CUSTOM EXPORT BUILDER
                    item { CustomExportBuilder() }
                    
                    // 5. PUBLISHING INTEGRATIONS
                    item { PublishingIntegrations() }
                    
                    // 6. EXPORT HISTORY
                    item { ExportHistorySection() }
                }
            }
        } else if (isExporting) {
            // EXPORT PROCESS VIEW
            ExportProcessView(
                steps = exportSteps,
                progress = exportProgress,
                currentStep = currentStepIndex,
                onCancel = { isExporting = false }
            )
            
            // Simulation
            LaunchedEffect(Unit) {
                for (i in 0 until exportSteps.size) {
                    currentStepIndex = i
                    exportSteps[i] = exportSteps[i].copy(status = ExportStepStatus.PROCESSING)
                    for (p in 0..20) {
                        exportProgress = (i.toFloat() / exportSteps.size) + (p / 20f * (1f / exportSteps.size))
                        delay(100)
                    }
                    exportSteps[i] = exportSteps[i].copy(status = ExportStepStatus.COMPLETED)
                }
                isExporting = false
                isExportComplete = true
            }
        } else {
            // SUCCESS SCREEN
            ExportSuccessScreen(
                onBack = { isExportComplete = false },
                onClose = onBackClick
            )
        }
    }
}

@Composable
fun ExportTopBar(onBackClick: () -> Unit) {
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
            Text("EXPORT STUDIO", style = MaterialTheme.typography.labelSmall, color = ElectricBlue, fontWeight = FontWeight.Black)
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = {}) { Icon(Icons.Default.HelpOutline, contentDescription = null, tint = Color.White.copy(0.4f)) }
        }
    }
}

@Composable
fun ExportHeaderSection() {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        // Comic Preview Card
        Surface(
            modifier = Modifier.size(100.dp, 130.dp),
            color = Color.White.copy(0.05f),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, Color.White.copy(0.1f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Image, contentDescription = null, tint = Color.White.copy(0.1f), modifier = Modifier.size(48.dp))
                // Animated glow
                Box(modifier = Modifier.fillMaxSize().background(Brush.radialGradient(listOf(ElectricBlue.copy(0.1f), Color.Transparent))))
            }
        }
        
        Spacer(modifier = Modifier.width(24.dp))
        
        Column(modifier = Modifier.weight(1f)) {
            Text("THE SHADOW TIGER", style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Black)
            Text("Issue #1 • 5 Pages • 20 Panels", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(0.4f))
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(progress = { 0.94f }, color = NeonGreen, strokeWidth = 4.dp, trackColor = Color.White.copy(0.05f))
                    Text("94%", fontSize = 10.sp, fontWeight = FontWeight.Black, color = Color.White)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text("PRODUCTION READY", style = MaterialTheme.typography.labelSmall, color = NeonGreen)
            }
        }
    }
}

@Composable
fun AIEnhancementCard() {
    Surface(
        color = HoloPurple.copy(0.1f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, HoloPurple.copy(0.3f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = HoloPurple, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text("PRE-EXPORT AI ENHANCEMENT", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Black)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text("AI can perform final quality improvements before export:", fontSize = 12.sp, color = Color.White.copy(0.6f))
            Spacer(modifier = Modifier.height(8.dp))
            val improvements = listOf("Upscale all art to 2x resolution", "Auto-fix detected issues", "Enhance dialogue readability", "Apply final color correction")
            improvements.forEach { imp ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(imp, fontSize = 11.sp, color = Color.White.copy(0.8f))
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = HoloPurple),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("RUN ENHANCEMENT (~3 MINS)", fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
fun ExportProfileCard(profile: ExportProfile, onSelect: () -> Unit) {
    Surface(
        onClick = onSelect,
        color = Color.White.copy(0.03f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color.White.copy(0.05f))
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)).background(profile.colorAccent.copy(0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(profile.icon, contentDescription = null, tint = profile.colorAccent)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(profile.title, style = MaterialTheme.typography.labelSmall, color = profile.colorAccent, fontWeight = FontWeight.Black)
                Text(profile.description, fontSize = 11.sp, color = Color.White.copy(0.4f))
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DetailChip(profile.format)
                    DetailChip(profile.resolution)
                    DetailChip(profile.fileSize)
                }
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color.White.copy(0.2f))
        }
    }
}

@Composable
fun DetailChip(label: String) {
    Surface(color = Color.White.copy(0.05f), shape = RoundedCornerShape(4.dp)) {
        Text(label, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 8.sp, color = Color.White.copy(0.6f))
    }
}

@Composable
fun CustomExportBuilder() {
    var isExpanded by remember { mutableStateOf(false) }
    Surface(
        color = Color.White.copy(0.03f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color.White.copy(0.05f))
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { isExpanded = !isExpanded }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Settings, contentDescription = null, tint = Color.White.copy(0.4f))
                Spacer(modifier = Modifier.width(16.dp))
                Text("CUSTOM EXPORT BUILDER", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Black)
                Spacer(modifier = Modifier.weight(1f))
                Icon(if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null, tint = Color.White.copy(0.2f))
            }
            
            if (isExpanded) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    CustomField("FORMAT", listOf("PDF", "CBZ", "PNG", "JPG", "MP4"))
                    CustomField("RESOLUTION", listOf("72 DPI", "150 DPI", "300 DPI", "600 DPI"))
                    CustomField("COLOR MODE", listOf("RGB", "CMYK", "Grayscale"))
                    CustomField("PAGE SIZE", listOf("A4", "US Letter", "Digest", "Custom"))
                    
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = true, onCheckedChange = {})
                        Text("Include Cover", fontSize = 12.sp, color = Color.White)
                        Spacer(modifier = Modifier.width(24.dp))
                        Checkbox(checked = false, onCheckedChange = {})
                        Text("Crop Marks", fontSize = 12.sp, color = Color.White)
                    }
                    
                    Button(
                        onClick = {},
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                    ) {
                        Text("EXPORT CUSTOM", fontWeight = FontWeight.Black)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
fun CustomField(label: String, options: List<String>) {
    Column {
        Text(label, fontSize = 9.sp, color = Color.White.copy(0.4f))
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(options) { opt ->
                Surface(
                    color = if (opt == options.first()) ElectricBlue.copy(0.1f) else Color.White.copy(0.05f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, if (opt == options.first()) ElectricBlue else Color.Transparent)
                ) {
                    Text(opt, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), fontSize = 11.sp, color = if (opt == options.first()) ElectricBlue else Color.White)
                }
            }
        }
    }
}

@Composable
fun PublishingIntegrations() {
    Column {
        Text("PUBLISH ONLINE", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.4f))
        Spacer(modifier = Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PublishButton("WEBTOON", HoloPurple, Icons.Default.ViewStream)
            PublishButton("TAPAS", WarmAmber, Icons.Default.AutoStories)
            PublishButton("AMAZON", ElectricBlue, Icons.Default.ShoppingCart)
        }
    }
}

@Composable
fun RowScope.PublishButton(label: String, color: Color, icon: ImageVector) {
    Surface(
        modifier = Modifier.weight(1f).height(60.dp),
        color = color.copy(0.1f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, color.copy(0.2f))
    ) {
        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(label, fontSize = 9.sp, fontWeight = FontWeight.Black, color = color)
        }
    }
}

@Composable
fun ExportHistorySection() {
    Column {
        Text("PREVIOUS EXPORTS", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.4f))
        Spacer(modifier = Modifier.height(12.dp))
        repeat(2) { i ->
            Row(modifier = Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Description, contentDescription = null, tint = Color.White.copy(0.2f))
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("ShadowTiger_Digital_V${2-i}.cbz", fontSize = 12.sp, color = Color.White)
                    Text("July 02 • 8.4 MB", fontSize = 10.sp, color = Color.White.copy(0.4f))
                }
                IconButton(onClick = {}) { Icon(Icons.Default.Share, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(18.dp)) }
            }
        }
    }
}

@Composable
fun ExportProcessView(steps: List<ExportStep>, progress: Float, currentStep: Int, onCancel: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(modifier = Modifier.fillMaxWidth(0.8f), horizontalAlignment = Alignment.CenterHorizontally) {
            // Processing Icon
            Box(contentAlignment = Alignment.Center) {
                val infiniteTransition = rememberInfiniteTransition()
                val rotation by infiniteTransition.animateFloat(0f, 360f, infiniteRepeatable(tween(2000, easing = LinearEasing)))
                Icon(Icons.Default.Refresh, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(80.dp).rotate(rotation).alpha(0.3f))
                Icon(Icons.Default.FileUpload, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(40.dp))
            }
            
            Spacer(modifier = Modifier.height(32.dp))
            Text("EXPORTING COMIC", style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Black)
            Text("Processing page ${currentStep + 1}/5...", fontSize = 14.sp, color = Color.White.copy(0.4f))
            
            Spacer(modifier = Modifier.height(48.dp))
            
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = ElectricBlue,
                trackColor = Color.White.copy(0.05f)
            )
            
            Spacer(modifier = Modifier.height(48.dp))
            
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                steps.forEachIndexed { index, step ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.alpha(if (index <= currentStep) 1f else 0.3f)) {
                        Icon(
                            imageVector = when(step.status) {
                                ExportStepStatus.COMPLETED -> Icons.Default.CheckCircle
                                ExportStepStatus.PROCESSING -> Icons.Default.Sync
                                else -> Icons.Default.Circle
                            },
                            contentDescription = null,
                            tint = if (step.status == ExportStepStatus.COMPLETED) NeonGreen else ElectricBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(step.label, fontSize = 13.sp, color = Color.White)
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(64.dp))
            TextButton(onClick = onCancel) {
                Text("CANCEL EXPORT", color = ComicRed)
            }
        }
    }
}

@Composable
fun ExportSuccessScreen(onBack: () -> Unit, onClose: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(modifier = Modifier.fillMaxWidth(0.8f), horizontalAlignment = Alignment.CenterHorizontally) {
            // Success Icon
            Surface(
                modifier = Modifier.size(100.dp),
                shape = CircleShape,
                color = NeonGreen.copy(0.1f),
                border = BorderStroke(2.dp, NeonGreen)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(60.dp))
                }
            }
            
            Spacer(modifier = Modifier.height(32.dp))
            Text("EXPORT COMPLETE!", style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Black)
            Text("Your comic is ready for the world.", fontSize = 14.sp, color = Color.White.copy(0.4f))
            
            Spacer(modifier = Modifier.height(48.dp))
            
            // File Detail Card
            Surface(
                color = Color.White.copy(0.05f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color.White.copy(0.1f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Description, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(32.dp))
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text("ShadowTiger_Print.pdf", fontWeight = FontWeight.Bold, color = Color.White)
                        Text("45.2 MB • 300 DPI • CMYK", fontSize = 11.sp, color = Color.White.copy(0.4f))
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(32.dp))
            
            Button(
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text("OPEN FILE", fontWeight = FontWeight.Black)
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            OutlinedButton(
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, Color.White.copy(0.2f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text("SHARE", color = Color.White)
            }
            
            Spacer(modifier = Modifier.height(48.dp))
            
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                SocialIcon(Icons.Default.Chat, "WhatsApp")
                SocialIcon(Icons.Default.CameraAlt, "Instagram")
                SocialIcon(Icons.Default.Email, "Email")
                SocialIcon(Icons.Default.Link, "Copy Link")
            }
            
            Spacer(modifier = Modifier.height(64.dp))
            
            TextButton(onClick = onClose) {
                Text("BACK TO HOME", color = Color.White.copy(0.4f))
            }
        }
    }
}

@Composable
fun SocialIcon(icon: ImageVector, label: String) {
    Surface(
        onClick = {},
        color = Color.White.copy(0.05f),
        shape = CircleShape,
        modifier = Modifier.size(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(20.dp))
        }
    }
}
