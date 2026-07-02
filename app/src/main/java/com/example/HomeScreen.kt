package com.example

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

// --- Custom Torn Paper Shape ---
val TornPaperShape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(0f, 0f)
    lineTo(w, 0f)
    lineTo(w, h - 24.dp.value)
    val segments = 16
    val segmentWidth = w / segments
    for (i in segments - 1 downTo 0) {
        val currentX = i * segmentWidth
        val offset = if (i % 2 == 0) 10.dp.value else (-6).dp.value
        val controlY = h - 16.dp.value + offset
        lineTo(currentX, controlY)
    }
    lineTo(0f, h - 24.dp.value)
    close()
}

@Composable
fun HomeScreen(
    isDarkTheme: Boolean,
    onThemeToggle: () -> Unit,
    onCreateComicClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    var listLoaded by remember { mutableStateOf(false) }
    
    LaunchedEffect(Unit) {
        delay(300)
        listLoaded = true
    }

    Scaffold(
        topBar = {
            NeuralTopBar(onThemeToggle, isDarkTheme)
        },
        containerColor = colors.background,
        modifier = modifier.fillMaxSize()
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(bottom = 120.dp)
        ) {
            item { 
                AnimatedStaggerSection(visible = listLoaded, delayMillis = 0) {
                    NeuralHeroSection(onCreateComicClick) 
                }
            }
            item { 
                AnimatedStaggerSection(visible = listLoaded, delayMillis = 100) {
                    ActiveProjectsSection() 
                }
            }
            item { 
                AnimatedStaggerSection(visible = listLoaded, delayMillis = 200) {
                    AIBrainStatusCard() 
                }
            }
            item { 
                AnimatedStaggerSection(visible = listLoaded, delayMillis = 300) {
                    InspirationEngine(onCreateComicClick) 
                }
            }
            item { 
                AnimatedStaggerSection(visible = listLoaded, delayMillis = 400) {
                    SkillShortcutsGrid() 
                }
            }
            item { 
                AnimatedStaggerSection(visible = listLoaded, delayMillis = 500) {
                    StyleInspirationSection() 
                }
            }
            item { 
                AnimatedStaggerSection(visible = listLoaded, delayMillis = 600) {
                    AchievementStrip() 
                }
            }
        }
    }
}

@Composable
fun NeuralTopBar(onThemeToggle: () -> Unit, isDarkTheme: Boolean) {
    val colors = LocalComicColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(HexagonShape)
                    .background(HoloPurple)
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                "COMIC PRO",
                style = ComicTypography.ComicHeadline.copy(fontSize = 18.sp, color = colors.panelBorder)
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                color = Surface2.copy(alpha = 0.5f),
                shape = CircleShape,
                border = BorderStroke(1.dp, colors.panelBorder.copy(alpha = 0.1f))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text("🤖 CO-PILOT", style = MaterialTheme.typography.labelSmall, color = ElectricBlue, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Credits: 847", style = MaterialTheme.typography.labelSmall, color = WarmAmber, fontWeight = FontWeight.Bold)
                }
            }
            IconButton(onClick = onThemeToggle) {
                Icon(if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode, contentDescription = null, tint = colors.panelBorder)
            }
        }
    }
}

@Composable
fun NeuralHeroSection(onCreateComicClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        ParticleBackground()
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text("GOOD MORNING, CREATOR", style = ComicTypography.ComicCaption.copy(color = WarmAmber, letterSpacing = 2.sp))
            Spacer(modifier = Modifier.height(8.dp))
            Text("What will you create today?", style = ComicTypography.ComicTitle.copy(fontSize = 32.sp, color = Color.White))
            Box(modifier = Modifier.width(120.dp).height(4.dp).clip(CircleShape).background(ComicRed))
            Spacer(modifier = Modifier.height(24.dp))
            Surface(
                color = Color.White.copy(alpha = 0.1f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "🧠 AI Status: Ready | Mode: Co-Pilot | Projects: 3 Active",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
        }
        Column(
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HeroActionButton(Icons.Default.PlayArrow, ComicRed, true, onCreateComicClick)
            HeroActionButton(Icons.Default.FlashOn, ElectricBlue, false, {})
            HeroActionButton(Icons.Default.Casino, HoloPurple, false, {})
        }
    }
}

@Composable
fun HeroActionButton(icon: ImageVector, color: Color, isPulsing: Boolean, onClick: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition()
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isPulsing) 1.15f else 1f,
        animationSpec = infiniteRepeatable(tween(1000), RepeatMode.Reverse)
    )
    Surface(
        onClick = onClick,
        modifier = Modifier.size(48.dp).scale(if (isPulsing) scale else 1f),
        shape = HexagonShape,
        color = color,
        border = BorderStroke(2.dp, Color.Black.copy(alpha = 0.3f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
fun ParticleBackground() {
    val particles = remember { List(40) { ParticleState() } }
    val infiniteTransition = rememberInfiniteTransition()
    val time by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5000, easing = LinearEasing))
    )
    Canvas(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp))) {
        drawRect(HeroGradient)
        particles.forEach { p ->
            val x = (p.x + p.vx * time) % 1f
            val y = (p.y + p.vy * time) % 1f
            drawCircle(color = p.color.copy(alpha = 0.3f), radius = p.radius.dp.toPx(), center = Offset(x * size.width, y * size.height))
        }
    }
}

class ParticleState {
    val x = Math.random().toFloat()
    val y = Math.random().toFloat()
    val vx = (Math.random().toFloat() - 0.5f) * 0.1f
    val vy = (Math.random().toFloat() - 0.5f) * 0.1f
    val radius = Math.random().toFloat() * 4f + 2f
    val color = if (Math.random() > 0.5) HoloPurple else ElectricBlue
}

@Composable
fun ActiveProjectsSection() {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
        Text("IN PROGRESS", style = ComicTypography.ComicCaption.copy(color = ComicRed), modifier = Modifier.padding(horizontal = 16.dp))
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            items(3) { i -> ProjectCard(i) }
        }
    }
}

@Composable
fun ProjectCard(index: Int) {
    val colors = LocalComicColors.current
    Surface(
        modifier = Modifier.size(180.dp, 240.dp),
        shape = RoundedCornerShape(16.dp),
        color = Surface1,
        border = BorderStroke(1.dp, colors.panelBorder.copy(alpha = 0.1f))
    ) {
        Column {
            Box(modifier = Modifier.weight(0.6f).fillMaxWidth().background(ComicGradient, alpha = 0.2f)) {
                Surface(modifier = Modifier.align(Alignment.TopEnd).padding(8.dp), color = Color.Black.copy(alpha = 0.5f), shape = CircleShape) {
                    Text("67%", modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), color = Color.White, fontSize = 10.sp)
                }
            }
            Column(modifier = Modifier.weight(0.4f).fillMaxWidth().background(DarkGlassGradient).padding(12.dp)) {
                Text("Cosmic Saga Vol. $index", style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("Last edited: 2 hours ago", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🤖", fontSize = 12.sp)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Art generating...", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                }
            }
        }
    }
}

@Composable
fun AIBrainStatusCard() {
    val colors = LocalComicColors.current
    val infiniteTransition = rememberInfiniteTransition()
    val borderColor by infiniteTransition.animateColor(HoloPurple, ElectricBlue, infiniteRepeatable(tween(2000), RepeatMode.Reverse))
    Surface(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        shape = RoundedCornerShape(16.dp),
        color = Surface1,
        border = BorderStroke(2.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(48.dp).clip(CircleShape).background(HoloPurple.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                    Text("🧠", fontSize = 24.sp)
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("AI Neural Engine", style = ComicTypography.ComicHeadline.copy(fontSize = 16.sp, color = Color.White))
                    Text("ONLINE - All systems ready", style = MaterialTheme.typography.labelSmall, color = NeonGreen)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                StatusDot("GPT-4", NeonGreen)
                StatusDot("Art Gen", NeonGreen)
                StatusDot("Voice", NeonGreen)
            }
        }
    }
}

@Composable
fun StatusDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
    }
}

@Composable
fun InspirationEngine(onCreateComicClick: () -> Unit) {
    val colors = LocalComicColors.current
    Surface(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        shape = RoundedCornerShape(16.dp),
        color = Surface1,
        border = BorderStroke(1.dp, colors.panelBorder.copy(alpha = 0.1f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("⚡ INSPIRATION SPARK", style = ComicTypography.ComicCaption.copy(color = ElectricBlue))
            Spacer(modifier = Modifier.height(12.dp))
            Text("A blind painter in 2157 Tokyo discovers their AI assistant has been secretly making their masterworks.", style = ComicTypography.ComicBody.copy(color = Color.White))
            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onCreateComicClick, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = ComicRed)) { Text("Create This") }
                OutlinedButton(onClick = {}, modifier = Modifier.weight(1f)) { Text("Evolve Idea") }
            }
        }
    }
}

@Composable
fun SkillShortcutsGrid() {
    Column(modifier = Modifier.padding(16.dp)) {
        Text("QUICK TOOLS", style = ComicTypography.ComicCaption.copy(color = ComicRed))
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SkillCard("Gen Art", "🎨", Modifier.weight(1f))
            SkillCard("Dialogue", "💬", Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SkillCard("Character", "👤", Modifier.weight(1f))
            SkillCard("Story", "📝", Modifier.weight(1f))
        }
    }
}

@Composable
fun SkillCard(label: String, emoji: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier.height(60.dp), shape = RoundedCornerShape(12.dp), color = Surface1, border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp)) {
            Text(emoji, fontSize = 20.sp)
            Spacer(modifier = Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White)
        }
    }
}

@Composable
fun StyleInspirationSection() {
    Column(modifier = Modifier.padding(top = 16.dp)) {
        Text("TRENDING STYLES", style = ComicTypography.ComicCaption.copy(color = ElectricBlue), modifier = Modifier.padding(horizontal = 16.dp))
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(5) {
                Surface(modifier = Modifier.size(140.dp, 100.dp), shape = RoundedCornerShape(12.dp), color = Surface2) {
                    Box(modifier = Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color.Blue, Color.Magenta))))
                }
            }
        }
    }
}

@Composable
fun AchievementStrip() {
    Column(modifier = Modifier.padding(top = 16.dp)) {
        Text("🏆 ACHIEVEMENTS", style = ComicTypography.ComicCaption.copy(color = DeepGold), modifier = Modifier.padding(horizontal = 16.dp))
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            item { AchievementBadge("First Comic", "⭐", true) }
            item { AchievementBadge("100 Panels", "⚡", true) }
        }
    }
}

@Composable
fun AchievementBadge(label: String, icon: String, isUnlocked: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(modifier = Modifier.size(56.dp).clip(CircleShape).background(if (isUnlocked) Surface2 else Surface1).border(2.dp, if (isUnlocked) DeepGold else Color.Transparent, CircleShape), contentAlignment = Alignment.Center) {
            Text(icon, fontSize = 24.sp, modifier = Modifier.alpha(if (isUnlocked) 1f else 0.3f))
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = if (isUnlocked) Color.White else Color.White.copy(alpha = 0.3f))
    }
}
