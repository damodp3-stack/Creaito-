package com.example

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// --- Models ---

enum class ScriptLineType {
    PAGE, PANEL, DESCRIPTION, CHARACTER, DIALOGUE, CAPTION, SFX, TRANSITION
}

data class ScriptLine(
    val id: String,
    val type: ScriptLineType,
    val text: String,
    val characterName: String? = null,
    val subtext: String? = null,
    val performanceNote: String? = null,
    val emotionScore: Float = 0.5f // 0 to 1
)

enum class ScriptMode {
    SCRIPT, PANEL, SPLIT
}

data class CharacterVoiceProfile(
    val name: String,
    val vocabulary: String,
    val sentenceLength: String,
    val commonPhrases: List<String>,
    val sample: String,
    val consistency: Int = 90
)

data class ScriptRevision(
    val version: String,
    val date: String,
    val notes: String
)

// --- Screen ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScriptWriterScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    var currentMode by remember { mutableStateOf(ScriptMode.SCRIPT) }
    var scriptLines by remember {
        mutableStateOf(
            listOf(
                ScriptLine("1", ScriptLineType.PAGE, "PAGE ONE (6 PANELS)"),
                ScriptLine("2", ScriptLineType.PANEL, "PANEL 1:"),
                ScriptLine("3", ScriptLineType.DESCRIPTION, "Wide establishing shot of Neo-Tokyo at night. Rain falls across neon-lit streets. A figure stands on a rooftop overlooking the city."),
                ScriptLine("4", ScriptLineType.CAPTION, "The city never sleeps. Neither do I."),
                ScriptLine("5", ScriptLineType.PANEL, "PANEL 2:"),
                ScriptLine("6", ScriptLineType.DESCRIPTION, "Close-up on ALEX's face, wet with rain, determined."),
                ScriptLine("7", ScriptLineType.CHARACTER, "ALEX"),
                ScriptLine("8", ScriptLineType.DIALOGUE, "One more night. One more fight.", performanceNote = "determined"),
                ScriptLine("9", ScriptLineType.SFX, "FWOOSH"),
                ScriptLine("10", ScriptLineType.DESCRIPTION, "His jacket whips in the wind as he leaps from the ledge.")
            )
        )
    }

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf("AI PARTNER", "VOICE", "ANALYSIS", "SMART")

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0F0F14))) {
        Column(modifier = Modifier.fillMaxSize()) {
            // TOP BAR
            ScriptTopBar(currentMode, { currentMode = it }, onBackClick)

            Row(modifier = Modifier.weight(1f)) {
                // LEFT NAV (Outline)
                ScriptOutlineSidebar()

                // MAIN EDITOR
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentMode) {
                        ScriptMode.SCRIPT -> FullScriptEditor(scriptLines)
                        ScriptMode.PANEL -> SplitViewEditor(scriptLines, showPanelsOnly = true)
                        ScriptMode.SPLIT -> SplitViewEditor(scriptLines, showPanelsOnly = false)
                    }
                }

                // RIGHT TOOLS PANEL
                ScriptRightPanel(tabs, selectedTabIndex, { selectedTabIndex = it }, scriptLines)
            }
            
            // BOTTOM STATUS
            ScriptBottomStatus(scriptLines)
        }
    }
}

@Composable
fun ScriptTopBar(mode: ScriptMode, onModeChange: (ScriptMode) -> Unit, onBackClick: () -> Unit) {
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
                Text("THE SHADOW TIGER'S AWAKENING", style = MaterialTheme.typography.labelSmall, color = ElectricBlue, fontWeight = FontWeight.Black)
                Text("v2.1 Revised • Alex Assisted", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.4f))
            }
            
            Spacer(modifier = Modifier.weight(1f))
            
            // Mode Toggles
            Surface(
                color = Color.Black.copy(alpha = 0.3f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
            ) {
                Row(modifier = Modifier.padding(2.dp)) {
                    ScriptModeButton("SCRIPT", mode == ScriptMode.SCRIPT) { onModeChange(ScriptMode.SCRIPT) }
                    ScriptModeButton("PANEL", mode == ScriptMode.PANEL) { onModeChange(ScriptMode.PANEL) }
                    ScriptModeButton("SPLIT", mode == ScriptMode.SPLIT) { onModeChange(ScriptMode.SPLIT) }
                }
            }
            
            Spacer(modifier = Modifier.width(24.dp))
            
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = {}) { Icon(Icons.Default.History, contentDescription = null, tint = Color.White) }
                IconButton(onClick = {}) { Icon(Icons.Default.FileDownload, contentDescription = null, tint = Color.White) }
                Button(
                    onClick = {},
                    colors = ButtonDefaults.buttonColors(containerColor = ComicRed),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.IosShare, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("EXPORT", fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
fun ScriptModeButton(label: String, isSelected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = if (isSelected) ElectricBlue else Color.Transparent,
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier.height(32.dp).width(80.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isSelected) Color.Black else Color.White.copy(alpha = 0.6f),
                fontWeight = if (isSelected) FontWeight.Black else FontWeight.Normal
            )
        }
    }
}

@Composable
fun ScriptOutlineSidebar() {
    Surface(
        color = Color(0xFF16161E),
        modifier = Modifier.fillMaxHeight().width(64.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(modifier = Modifier.height(16.dp))
            OutlineIcon(Icons.Default.MenuBook, true)
            OutlineIcon(Icons.Default.Person, false)
            OutlineIcon(Icons.Default.LocationOn, false)
            OutlineIcon(Icons.Default.AutoAwesome, false)
            Divider(modifier = Modifier.padding(vertical = 12.dp, horizontal = 16.dp), color = Color.White.copy(alpha = 0.1f))
            OutlineIcon(Icons.Default.Bookmark, false)
            OutlineIcon(Icons.Default.Settings, false)
        }
    }
}

@Composable
fun OutlineIcon(icon: ImageVector, isSelected: Boolean) {
    IconButton(
        onClick = {},
        modifier = Modifier
            .size(48.dp)
            .padding(4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) ElectricBlue.copy(alpha = 0.1f) else Color.Transparent)
    ) {
        Icon(icon, contentDescription = null, tint = if (isSelected) ElectricBlue else Color.White.copy(alpha = 0.4f), modifier = Modifier.size(24.dp))
    }
}

@Composable
fun FullScriptEditor(lines: List<ScriptLine>) {
    val scrollState = rememberLazyListState()
    
    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 24.dp)) {
        Surface(
            color = Color.White,
            modifier = Modifier.fillMaxSize().shadow(16.dp),
            shape = RoundedCornerShape(4.dp)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 64.dp, vertical = 48.dp),
                state = scrollState,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item {
                    Text(
                        "THE SHADOW TIGER'S AWAKENING",
                        style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        "Written by: DAMO • AI Assisted",
                        style = TextStyle(fontSize = 12.sp, fontFamily = FontFamily.Monospace),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp),
                        textAlign = TextAlign.Center
                    )
                }
                
                items(lines) { line ->
                    ScriptLineItem(line)
                }
                
                item {
                    Spacer(modifier = Modifier.height(200.dp))
                }
            }
        }
    }
}

@Composable
fun ScriptLineItem(line: ScriptLine) {
    val style = when (line.type) {
        ScriptLineType.PAGE -> TextStyle(fontWeight = FontWeight.Black, fontSize = 16.sp, textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline)
        ScriptLineType.PANEL -> TextStyle(fontWeight = FontWeight.Bold, fontSize = 14.sp)
        ScriptLineType.DESCRIPTION -> TextStyle(fontStyle = FontStyle.Normal, color = Color.Gray)
        ScriptLineType.CHARACTER -> TextStyle(fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        ScriptLineType.DIALOGUE -> TextStyle(textAlign = TextAlign.Center)
        ScriptLineType.CAPTION -> TextStyle(background = Color(0xFFFFF9C4), fontWeight = FontWeight.Bold)
        ScriptLineType.SFX -> TextStyle(fontWeight = FontWeight.Bold, color = Color.Red, fontStyle = FontStyle.Italic)
        ScriptLineType.TRANSITION -> TextStyle(textAlign = TextAlign.End, fontWeight = FontWeight.Bold)
    }

    val alignment = if (line.type == ScriptLineType.CHARACTER || line.type == ScriptLineType.DIALOGUE) Alignment.CenterHorizontally else Alignment.Start
    val paddingStart = when (line.type) {
        ScriptLineType.DESCRIPTION -> 0.dp
        ScriptLineType.CHARACTER, ScriptLineType.DIALOGUE -> 100.dp
        else -> 0.dp
    }
    val paddingEnd = when (line.type) {
        ScriptLineType.CHARACTER, ScriptLineType.DIALOGUE -> 100.dp
        else -> 0.dp
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalAlignment = alignment
    ) {
        Box(modifier = Modifier.padding(start = paddingStart, end = paddingEnd)) {
            val annotatedText = buildAnnotatedString {
                if (line.type == ScriptLineType.DIALOGUE && line.performanceNote != null) {
                    withStyle(style = SpanStyle(fontStyle = FontStyle.Italic, fontSize = 10.sp)) {
                        append("(${line.performanceNote})\n")
                    }
                }
                append(line.text)
            }
            
            Text(
                text = if (line.type == ScriptLineType.DIALOGUE) annotatedText else buildAnnotatedString { append(line.text) },
                style = style.copy(fontFamily = FontFamily.Monospace, fontSize = 13.sp),
                color = if (line.type == ScriptLineType.DIALOGUE) Color.Black else style.color,
                textAlign = style.textAlign
            )
        }
    }
}

@Composable
fun SplitViewEditor(lines: List<ScriptLine>, showPanelsOnly: Boolean) {
    Row(modifier = Modifier.fillMaxSize()) {
        if (!showPanelsOnly) {
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                FullScriptEditor(lines)
            }
        }
        
        Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color.Black)) {
            PanelPreviewStack(lines)
        }
    }
}

@Composable
fun PanelPreviewStack(lines: List<ScriptLine>) {
    val panels = lines.filter { it.type == ScriptLineType.PANEL }
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        items(panels) { panel ->
            Surface(
                modifier = Modifier.fillMaxWidth().aspectRatio(4f/3f),
                color = Color.White,
                shape = RoundedCornerShape(8.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(panel.text, color = Color.Gray)
                    // In a real app, this would show the generated panel image or a storyboard sketch
                    Box(modifier = Modifier.fillMaxSize().background(
                        Brush.linearGradient(listOf(Color.LightGray.copy(0.1f), Color.Transparent))
                    ))
                }
            }
        }
    }
}

@Composable
fun ScriptRightPanel(
    tabs: List<String>,
    selectedIndex: Int,
    onTabSelect: (Int) -> Unit,
    lines: List<ScriptLine>
) {
    Surface(
        color = Color(0xFF16161E),
        modifier = Modifier.fillMaxHeight().width(320.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TabRow(
                selectedTabIndex = selectedIndex,
                containerColor = Color.Transparent,
                contentColor = ElectricBlue,
                divider = {},
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedIndex]),
                        color = ElectricBlue
                    )
                }
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedIndex == index,
                        onClick = { onTabSelect(index) },
                        text = { Text(title, fontSize = 9.sp, fontWeight = FontWeight.Bold) }
                    )
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when (selectedIndex) {
                    0 -> AIPartnerTab()
                    1 -> VoiceProfileTab()
                    2 -> AnalysisTab(lines)
                    3 -> SmartDialogueTab()
                }
            }
        }
    }
}

@Composable
fun AIPartnerTab() {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Surface(
                color = Color.White.copy(alpha = 0.05f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("CURRENT CONTEXT", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Scene 1: Rooftop, Alex is determined but feels the weight of the city. Rain is a metaphor for his isolation.", fontSize = 11.sp, color = Color.White.copy(alpha = 0.6f))
                }
            }
        }
        
        item {
            Text("NEXT LINE SUGGESTION", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.4f))
            Surface(
                color = ElectricBlue.copy(alpha = 0.1f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("ALEX: \"The darkness is coming for everyone. I just happen to be the one standing in its way.\"", fontStyle = FontStyle.Italic, fontSize = 12.sp, color = Color.White)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {}, colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue), shape = RoundedCornerShape(6.dp), modifier = Modifier.height(32.dp)) {
                            Text("ACCEPT (TAB)", fontSize = 10.sp, color = Color.Black)
                        }
                        OutlinedButton(onClick = {}, shape = RoundedCornerShape(6.dp), modifier = Modifier.height(32.dp)) {
                            Text("REFINE", fontSize = 10.sp)
                        }
                    }
                }
            }
        }
        
        item {
            Text("ALTERNATIVES", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.4f))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AIAlternativeItem("More Terse", "ALEX: \"I'm the shield. Nothing more.\"")
                AIAlternativeItem("More Dramatic", "ALEX: \"Let the abyss stare back. I won't blink.\"")
            }
        }
        
        item {
            Surface(
                color = NeonGreen.copy(alpha = 0.05f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("PACING CHECK", style = MaterialTheme.typography.labelSmall, color = NeonGreen)
                        Text("Reading time ~45s. Good balance.", fontSize = 10.sp, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun AIAlternativeItem(label: String, text: String) {
    Surface(
        color = Color.White.copy(alpha = 0.03f),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text(label, fontSize = 9.sp, color = ElectricBlue, fontWeight = FontWeight.Bold)
            Text(text, fontSize = 11.sp, color = Color.White.copy(alpha = 0.8f))
        }
    }
}

@Composable
fun VoiceProfileTab() {
    val profiles = listOf(
        CharacterVoiceProfile("ALEX CHEN", "Simple, direct", "Short", listOf("My responsibility", "Can't stop"), "I'll handle it."),
        CharacterVoiceProfile("DR. SHADOW", "Theatrical, menacing", "Long", listOf("As I knew", "Predictable"), "Did you believe you could stop me?")
    )
    
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Text("CHARACTER VOICE PROFILES", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.4f)) }
        
        items(profiles) { profile ->
            VoiceProfileCard(profile)
        }
        
        item {
            Button(onClick = {}, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.05f))) {
                Text("ADD CHARACTER")
            }
        }
    }
}

@Composable
fun VoiceProfileCard(profile: CharacterVoiceProfile) {
    Surface(
        color = Color.White.copy(alpha = 0.05f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(profile.name, fontWeight = FontWeight.Black, color = ElectricBlue, fontSize = 14.sp)
                Spacer(modifier = Modifier.weight(1f))
                Text("${profile.consistency}% Match", fontSize = 10.sp, color = NeonGreen)
            }
            Spacer(modifier = Modifier.height(8.dp))
            VoiceTag("Vocab", profile.vocabulary)
            VoiceTag("Length", profile.sentenceLength)
            
            Spacer(modifier = Modifier.height(8.dp))
            Text("Common Phrases:", fontSize = 9.sp, color = Color.White.copy(alpha = 0.4f))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                profile.commonPhrases.forEach { phrase ->
                    Surface(color = Color.Black.copy(0.2f), shape = RoundedCornerShape(4.dp)) {
                        Text(phrase, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp), fontSize = 8.sp)
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            Text("Sample:", fontSize = 9.sp, color = Color.White.copy(alpha = 0.4f))
            Text("\"${profile.sample}\"", fontSize = 11.sp, fontStyle = FontStyle.Italic)
        }
    }
}

@Composable
fun VoiceTag(label: String, value: String) {
    Row(modifier = Modifier.padding(vertical = 2.dp)) {
        Text("$label: ", fontSize = 10.sp, color = Color.White.copy(alpha = 0.5f))
        Text(value, fontSize = 10.sp, color = Color.White)
    }
}

@Composable
fun AnalysisTab(lines: List<ScriptLine>) {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        item {
            Text("CHARACTER BALANCE", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.4f))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BalanceBar("ALEX", 0.65f, Color.Red)
                BalanceBar("SHADOW", 0.25f, Color.Magenta)
                BalanceBar("MAYA", 0.10f, Color.Cyan)
            }
        }
        
        item {
            Text("EMOTION MAP", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.4f))
            Box(modifier = Modifier.fillMaxWidth().height(100.dp).background(Color.Black.copy(0.2f), RoundedCornerShape(8.dp))) {
                // Mock emotion heatmap
                Row(modifier = Modifier.fillMaxSize()) {
                    repeat(10) { i ->
                        Box(modifier = Modifier.weight(1f).fillMaxHeight().background(
                            if (i % 3 == 0) ComicRed.copy(0.3f) else if (i % 2 == 0) ElectricBlue.copy(0.3f) else Color.Transparent
                        ))
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Page 1", fontSize = 8.sp, color = Color.White.copy(0.3f))
                Text("Drama Peak", fontSize = 8.sp, color = ComicRed)
                Text("Page 10", fontSize = 8.sp, color = Color.White.copy(0.3f))
            }
        }
        
        item {
            Text("QUALITY SCORES", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.4f))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                QualityItem("Originality", 87)
                QualityItem("Voice Consistency", 94)
                QualityItem("Pacing", 78)
            }
        }
    }
}

@Composable
fun BalanceBar(name: String, percentage: Float, color: Color) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(name, fontSize = 10.sp, color = Color.White)
            Text("${(percentage * 100).toInt()}%", fontSize = 10.sp, color = Color.White.copy(0.6f))
        }
        LinearProgressIndicator(
            progress = percentage,
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = Color.White.copy(0.05f)
        )
    }
}

@Composable
fun QualityItem(label: String, score: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 11.sp, color = Color.White, modifier = Modifier.weight(1f))
        Text("$score", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (score > 80) NeonGreen else WarmAmber)
        Spacer(modifier = Modifier.width(8.dp))
        Box(modifier = Modifier.size(24.dp).drawBehind {
            drawArc(
                color = if (score > 80) NeonGreen else WarmAmber,
                startAngle = -90f,
                sweepAngle = (score / 100f) * 360f,
                useCenter = false,
                style = androidx.compose.ui.graphics.drawscope.Stroke(4.dp.toPx())
            )
        })
    }
}

@Composable
fun SmartDialogueTab() {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("SUBTEXT LAYER", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                Spacer(modifier = Modifier.weight(1f))
                Switch(checked = true, onCheckedChange = {}, modifier = Modifier.scale(0.7f))
            }
            Surface(color = Color.White.copy(0.05f), shape = RoundedCornerShape(8.dp)) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Text("ALEX says: \"I'm fine.\"", fontSize = 10.sp, color = Color.White.copy(0.6f))
                    Text("MEANS: He's terrified but hiding it to protect Maya.", fontSize = 11.sp, color = WarmAmber)
                }
            }
        }
        
        item {
            Text("CONTINUITY TRACKER", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.4f))
            Surface(
                color = WarmAmber.copy(alpha = 0.1f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, WarmAmber.copy(0.2f))
            ) {
                Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = WarmAmber, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Alex shouldn't know about the virus yet. Reveal is on Page 3.", fontSize = 10.sp, color = Color.White)
                }
            }
        }
        
        item {
            Text("TRANSLATION HELPER", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.4f))
            OutlinedButton(onClick = {}, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp)) {
                Icon(Icons.Default.Translate, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Translate to Japanese (JP)")
            }
        }
    }
}

@Composable
fun ScriptBottomStatus(lines: List<ScriptLine>) {
    Surface(
        color = Color(0xFF0A0A0F),
        modifier = Modifier.fillMaxWidth().height(32.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            StatusItem("WORDS", "${lines.sumOf { it.text.split(" ").size }}")
            StatusItem("PANELS", "${lines.count { it.type == ScriptLineType.PANEL }}")
            StatusItem("CHARS", "${lines.count { it.type == ScriptLineType.CHARACTER }}")
            Spacer(modifier = Modifier.weight(1f))
            Text("AUTO-SAVED 2m ago", fontSize = 9.sp, color = NeonGreen.copy(0.6f))
            Icon(Icons.Default.CloudDone, contentDescription = null, tint = NeonGreen.copy(0.6f), modifier = Modifier.size(12.dp))
        }
    }
}

@Composable
fun StatusItem(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 9.sp, color = Color.White.copy(0.4f))
        Spacer(modifier = Modifier.width(4.dp))
        Text(value, fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Modifier.tabIndicatorOffset(currentTabPosition: TabPosition): Modifier = fillMaxWidth()
    .wrapContentSize(Alignment.BottomStart)
    .offset(x = currentTabPosition.left, y = 0.dp)
    .width(currentTabPosition.width)
