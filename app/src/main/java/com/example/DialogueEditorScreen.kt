package com.example

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// --- Data Models ---

data class DialogueEntry(
    val id: String,
    val characterId: String,
    val text: String,
    val type: BubbleType,
    val emotion: String = "Neutral",
    val characterCount: Int = 0
)

data class DialogueCharacter(
    val id: String,
    val name: String,
    val color: Color,
    val isSpecial: Boolean = false
)

// Local Emotion Analyzer
fun analyzeEmotion(text: String): String {
    val lower = text.lowercase()
    return when {
        lower.contains("!") && (lower.contains("won't") || lower.contains("stop")) -> "Angry"
        lower.contains("happy") || lower.contains("yes") || lower.contains("!") -> "Happy"
        lower.contains("fear") || lower.contains("scared") || lower.contains("help") -> "Scared"
        lower.contains("sad") || lower.contains("sorry") || lower.contains("...") -> "Sad"
        else -> "Neutral"
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun DialogueEditorScreen(
    panelId: String,
    isDarkTheme: Boolean,
    onThemeToggle: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    // --- State ---
    var splitRatio by remember { mutableStateOf(0.4f) }
    var dialogues by remember {
        mutableStateOf(
            listOf(
                DialogueEntry("d1", "KENZO", "I won't let you win, Shadow!", BubbleType.SPEECH, "Angry", 28),
                DialogueEntry("d2", "NARRATOR", "The rain hammered the pavement...", BubbleType.NARRATION, "Neutral", 35),
                DialogueEntry("d3", "MAYA", "Watch your six!", BubbleType.WHISPER, "Scared", 15)
            )
        )
    }
    
    var selectedDialogueId by remember { mutableStateOf<String?>(null) }
    var isScriptView by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearchActive by remember { mutableStateOf(false) }
    var isTemplatesSheetOpen by remember { mutableStateOf(false) }
    var editingDialogue by remember { mutableStateOf<DialogueEntry?>(null) }

    val characters = listOf(
        DialogueCharacter("KENZO", "KENZO", Color.Red),
        DialogueCharacter("MAYA", "MAYA", Color.Cyan),
        DialogueCharacter("SHADOW", "DR. SHADOW", Color.Magenta),
        DialogueCharacter("NARRATOR", "NARRATOR", Color.Gray, true),
        DialogueCharacter("CAPTION", "CAPTION", Color.Yellow, true),
        DialogueCharacter("SOUND_FX", "SOUND FX", Color(0xFFFFA500), true)
    )

    if (isTemplatesSheetOpen) {
        ModalBottomSheet(
            onDismissRequest = { isTemplatesSheetOpen = false },
            sheetState = rememberModalBottomSheetState()
        ) {
            DialogueTemplatesContent { template ->
                // Apply template logic
                isTemplatesSheetOpen = false
            }
        }
    }

    if (editingDialogue != null) {
        SmartTextEditorOverlay(
            entry = editingDialogue!!,
            onDismiss = { editingDialogue = null },
            onSave = { updated ->
                dialogues = dialogues.map { if (it.id == updated.id) updated else it }
                editingDialogue = null
            }
        )
    }

    Scaffold(
        topBar = {
            DialogueEditorTopBar(
                panelTitle = "Dialogue Editor: Panel #3",
                onBackClick = onBackClick,
                isSearchActive = isSearchActive,
                searchQuery = searchQuery,
                onSearchToggle = { isSearchActive = !isSearchActive },
                onSearchQueryChange = { searchQuery = it },
                onScriptViewToggle = { isScriptView = !isScriptView }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { isTemplatesSheetOpen = true },
                containerColor = Color.Red,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Templates")
            }
        },
        containerColor = colors.background
    ) { paddingValues ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            val maxHeight = maxHeight
            
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Half: Panel Preview (Resizable)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(splitRatio)
                        .background(Color.Black.copy(alpha = 0.1f))
                ) {
                    PanelDialoguePreview(
                        dialogues = dialogues,
                        selectedId = selectedDialogueId,
                        onBubbleClick = { selectedDialogueId = it }
                    )
                }

                // Draggable Divider
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val delta = dragAmount.y / with(density) { maxHeight.toPx() }
                                splitRatio = (splitRatio + delta).coerceIn(0.2f, 0.8f)
                            }
                        }
                        .background(colors.panelBorder.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(modifier = Modifier.size(40.dp, 4.dp).background(colors.panelBorder.copy(alpha = 0.3f), CircleShape))
                }

                // Bottom Half: Script Editor
                Box(modifier = Modifier.weight(1f)) {
                    if (isScriptView) {
                        FullScriptView(dialogues, characters)
                    } else {
                        Column {
                            CharacterQuickSelect(characters, dialogues.firstOrNull()?.characterId ?: "") { /* Set current character */ }
                            
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(dialogues, key = { it.id }) { entry ->
                                    val char = characters.find { it.id == entry.characterId } ?: characters[0]
                                    DialogueScriptItem(
                                        entry = entry,
                                        character = char,
                                        isSelected = selectedDialogueId == entry.id,
                                        onSelect = { selectedDialogueId = entry.id },
                                        onDelete = { dialogues = dialogues.filter { it.id != entry.id } },
                                        onTextChange = { newText ->
                                            dialogues = dialogues.map { 
                                                if (it.id == entry.id) {
                                                    val emotion = analyzeEmotion(newText)
                                                    it.copy(text = newText, characterCount = newText.length, emotion = emotion)
                                                } else it 
                                            }
                                        },
                                        onEditClick = { editingDialogue = entry }
                                    )
                                }
                                
                                item {
                                    Spacer(modifier = Modifier.height(80.dp))
                                }
                            }
                        }
                    }
                }
            }
            
            // Bottom Controls
            Column(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                DialogueAnalysisCard(dialogues)
                
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    tonalElevation = 8.dp,
                    color = colors.surface
                ) {
                    Button(
                        onClick = { /* Save logic */ },
                        modifier = Modifier.fillMaxWidth().padding(16.dp).height(56.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("SAVE ALL DIALOGUE", style = ComicTypography.ComicFont)
                    }
                }
            }
        }
    }
}

@Composable
fun DialogueEditorTopBar(
    panelTitle: String,
    onBackClick: () -> Unit,
    isSearchActive: Boolean,
    searchQuery: String,
    onSearchToggle: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onScriptViewToggle: () -> Unit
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
            
            if (isSearchActive) {
                TextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search dialogue...") },
                    modifier = Modifier.weight(1f),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    ),
                    singleLine = true
                )
            } else {
                Text(
                    panelTitle.uppercase(),
                    style = ComicTypography.ComicFont.copy(fontSize = 16.sp, color = colors.primary),
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                )
            }
            
            IconButton(onClick = onSearchToggle) {
                Icon(if (isSearchActive) Icons.Default.Close else Icons.Default.Search, contentDescription = "Search")
            }
            IconButton(onClick = onScriptViewToggle) {
                Icon(Icons.Default.Description, contentDescription = "Script View")
            }
        }
    }
}

@Composable
fun PanelDialoguePreview(
    dialogues: List<DialogueEntry>,
    selectedId: String?,
    onBubbleClick: (String) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // Mock Panel Image
        Box(
            modifier = Modifier
                .fillMaxHeight(0.9f)
                .aspectRatio(3f / 4f)
                .background(Color.White)
                .border(2.dp, Color.Black)
        ) {
            // Placeholder background
            Box(modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0xFF0D1B2A), Color(0xFF1B263B)))
            ))
            
            // Render Bubbles (Positioned randomly for mock)
            val bubblePositions = listOf(
                Offset(20f, 20f),
                Offset(100f, 150f),
                Offset(30f, 280f)
            )
            
            dialogues.forEachIndexed { index, entry ->
                val pos = bubblePositions.getOrElse(index) { Offset(50f, 50f) }
                DialogueBubblePreview(
                    entry = entry,
                    isSelected = entry.id == selectedId,
                    position = pos,
                    onClick = { onBubbleClick(entry.id) }
                )
            }
        }
    }
}

@Composable
fun DialogueBubblePreview(
    entry: DialogueEntry,
    isSelected: Boolean,
    position: Offset,
    onClick: () -> Unit
) {
    val tint = when (entry.emotion) {
        "Angry" -> Color(0xFFFFEBEE)
        "Happy" -> Color(0xFFFFF9C4)
        "Scared" -> Color(0xFFF3E5F5)
        else -> Color.White
    }

    Box(
        modifier = Modifier
            .offset(position.x.dp, position.y.dp)
            .widthIn(max = 150.dp)
            .clickable { onClick() }
            .border(
                width = if (isSelected) 2.dp else 0.dp,
                color = if (isSelected) Color.Red else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
    ) {
        // Reusing custom bubble shapes logic
        val bubbleShape = remember(entry.type) {
            GenericShape { size, _ ->
                when (entry.type) {
                    BubbleType.SPEECH -> {
                        addRoundRect(RoundRect(Rect(0f, 0f, size.width, size.height * 0.8f), CornerRadius(20f, 20f)))
                        moveTo(size.width * 0.4f, size.height * 0.8f)
                        lineTo(size.width * 0.5f, size.height)
                        lineTo(size.width * 0.6f, size.height * 0.8f)
                    }
                    BubbleType.THOUGHT -> addOval(Rect(0f, 0f, size.width, size.height * 0.8f))
                    BubbleType.SHOUT -> {
                         val points = 10
                         for (i in 0 until points * 2) {
                             val r = if (i % 2 == 0) size.width/2 else size.width/3
                             val angle = i * Math.PI / points
                             val x = (size.width/2 + r * Math.cos(angle)).toFloat()
                             val y = (size.height/2 + r * Math.sin(angle)).toFloat()
                             if (i == 0) moveTo(x, y) else lineTo(x, y)
                         }
                         close()
                    }
                    else -> addRect(Rect(0f, 0f, size.width, size.height))
                }
            }
        }

        Surface(
            shape = bubbleShape,
            color = tint,
            border = BorderStroke(1.5.dp, Color.Black)
        ) {
            Text(
                entry.text,
                modifier = Modifier.padding(8.dp),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun CharacterQuickSelect(
    characters: List<DialogueCharacter>,
    selectedId: String,
    onSelect: (String) -> Unit
) {
    val colors = LocalComicColors.current
    LazyRow(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(characters) { char ->
            val isSelected = char.id == selectedId
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(char.id) },
                label = { Text(char.name, fontSize = 10.sp) },
                leadingIcon = {
                    Box(modifier = Modifier.size(16.dp).background(char.color, CircleShape))
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Color.Red.copy(alpha = 0.1f),
                    selectedLabelColor = Color.Red
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = colors.panelBorder.copy(alpha = 0.3f),
                    selectedBorderColor = Color.Red,
                    borderWidth = 1.dp,
                    selectedBorderWidth = 2.dp
                )
            )
        }
    }
}

@Composable
fun DialogueScriptItem(
    entry: DialogueEntry,
    character: DialogueCharacter,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
    onTextChange: (String) -> Unit,
    onEditClick: () -> Unit
) {
    val colors = LocalComicColors.current
    val tint = when (entry.emotion) {
        "Angry" -> Color(0xFFFFEBEE)
        "Happy" -> Color(0xFFFFF9C4)
        "Scared" -> Color(0xFFF3E5F5)
        else -> colors.surfaceVariant
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() },
        shape = RoundedCornerShape(12.dp),
        color = tint,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) Color.Red else colors.panelBorder.copy(alpha = 0.1f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(32.dp).background(character.color, CircleShape))
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(character.name, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    Text(entry.type.name, style = MaterialTheme.typography.labelSmall, color = colors.primary.copy(alpha = 0.6f))
                }
                
                if (entry.emotion != "Neutral") {
                    Surface(
                        color = Color.Black.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "Tone: ${entry.emotion}",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
                
                IconButton(onClick = onEditClick) { Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(20.dp)) }
                IconButton(onClick = onDelete) { Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(20.dp)) }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = "\"${entry.text}\"",
                style = MaterialTheme.typography.bodyLarge.copy(color = colors.primary),
                modifier = Modifier.fillMaxWidth().clickable { onEditClick() }
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                LinearProgressIndicator(
                    progress = (entry.characterCount / 100f).coerceIn(0f, 1f),
                    modifier = Modifier.weight(1f).height(4.dp).clip(CircleShape),
                    color = if (entry.characterCount > 100) Color.Red else Color.Green
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("${entry.characterCount} chars", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
fun DialogueAnalysisCard(dialogues: List<DialogueEntry>) {
    val colors = LocalComicColors.current
    Surface(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, colors.panelBorder.copy(alpha = 0.1f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("📊 DIALOGUE ANALYSIS", style = ComicTypography.ComicFont.copy(fontSize = 12.sp))
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                AnalysisStat("Total", "${dialogues.size}")
                AnalysisStat("Read Time", "${(dialogues.sumOf { it.text.length } / 15 + 2).coerceAtLeast(1)}s")
                AnalysisStat("Density", if (dialogues.size > 5) "High" else "Good", if (dialogues.size > 5) Color.Red else Color.Green)
            }
            
            if (dialogues.isEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = Color.Red, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("⚠️ Panel 3 has no dialogue - lonely panel!", style = MaterialTheme.typography.labelSmall, color = Color.Red)
                }
            } else if (dialogues.size > 0 && dialogues.all { it.characterId == dialogues[0].characterId } && dialogues.size > 2) {
                Spacer(modifier = Modifier.height(8.dp))
                Text("⚠️ ${dialogues[0].characterId} speaks too much - consider balancing", style = MaterialTheme.typography.labelSmall, color = Color.Red)
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                Text("✅ Great dialogue balance!", style = MaterialTheme.typography.labelSmall, color = Color.Green)
            }
        }
    }
}

@Composable
fun SmartTextEditorOverlay(
    entry: DialogueEntry,
    onDismiss: () -> Unit,
    onSave: (DialogueEntry) -> Unit
) {
    var text by remember { mutableStateOf(entry.text) }
    var selectedType by remember { mutableStateOf(entry.type) }
    val colors = LocalComicColors.current
    
    Surface(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        color = colors.background
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = null) }
                Text("EDIT DIALOGUE", style = ComicTypography.ComicFont, modifier = Modifier.weight(1f))
                Button(onClick = { 
                    val emotion = analyzeEmotion(text)
                    onSave(entry.copy(text = text, emotion = emotion, characterCount = text.length, type = selectedType)) 
                }) { Text("USE") }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Formatting Bar
            Row(
                modifier = Modifier.fillMaxWidth().background(colors.surfaceVariant, RoundedCornerShape(8.dp)).padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(onClick = {}) { Icon(Icons.Default.FormatBold, contentDescription = null) }
                IconButton(onClick = {}) { Icon(Icons.Default.FormatItalic, contentDescription = null) }
                IconButton(onClick = {}) { Icon(Icons.Default.FormatSize, contentDescription = null) }
                IconButton(onClick = {}) { Icon(Icons.Default.FormatAlignCenter, contentDescription = null) }
                IconButton(onClick = {}) { Icon(Icons.Default.EmojiEmotions, contentDescription = null) }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            DialogueTypeSelector(selectedType = selectedType) { selectedType = it }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth().weight(1f),
                textStyle = MaterialTheme.typography.headlineSmall,
                placeholder = { Text("Type dialogue here...") }
            )
            
            // AI Assistance Panel
            Surface(
                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                color = Color.Red.copy(alpha = 0.05f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color.Red.copy(alpha = 0.1f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.Red, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("AI WRITING ASSISTANCE", style = ComicTypography.ComicFont.copy(fontSize = 12.sp, color = Color.Red))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Scene: Alex confronts Shadow on rooftop", style = MaterialTheme.typography.labelSmall)
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("😐", "😊", "😠", "😱", "😢", "😄").forEach { emoji ->
                            Surface(
                                modifier = Modifier.size(36.dp).clickable { },
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.05f)
                            ) {
                                Box(contentAlignment = Alignment.Center) { Text(emoji) }
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Button(
                        onClick = { /* Generate logic */ },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                    ) {
                        Text("GENERATE LINE")
                    }
                }
            }
        }
    }
}

@Composable
fun DialogueTemplatesContent(onTemplateSelect: (String) -> Unit) {
    val categories = listOf("Action", "Drama", "Comedy", "Romance", "Horror")
    var selectedCategory by remember { mutableStateOf("Action") }
    
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Text("💬 DIALOGUE TEMPLATES", style = ComicTypography.ComicFont.copy(fontSize = 18.sp))
        Spacer(modifier = Modifier.height(16.dp))
        
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categories) { category ->
                FilterChip(
                    selected = selectedCategory == category,
                    onClick = { selectedCategory = category },
                    label = { Text(category) }
                )
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        val templates = when(selectedCategory) {
            "Action" -> listOf("Hero reveals power", "Villain monologue", "Mid-fight taunt")
            "Drama" -> listOf("Betrayal revelation", "Heartfelt goodbye", "The truth comes out")
            else -> listOf("Generic template 1", "Generic template 2")
        }
        
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(templates) { template ->
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable { onTemplateSelect(template) },
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.05f)
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(template, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun AnalysisStat(label: String, value: String, color: Color = Color.Unspecified) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall)
        Text(value, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = color)
    }
}

@Composable
fun FullScriptView(dialogues: List<DialogueEntry>, characters: List<DialogueCharacter>) {
    val colors = LocalComicColors.current
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        item {
            Text("PAGE 1, PANEL 3", style = ComicTypography.ComicFont.copy(color = Color.Red))
            Spacer(modifier = Modifier.height(16.dp))
        }
        items(dialogues) { entry ->
            Row(modifier = Modifier.padding(vertical = 4.dp)) {
                Text(
                    text = "${entry.characterId} (${entry.type.name}): ",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(text = "\"${entry.text}\"", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
fun DialogueTypeSelector(selectedType: BubbleType, onTypeSelect: (BubbleType) -> Unit) {
    val colors = LocalComicColors.current
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(horizontal = 4.dp)
    ) {
        items(BubbleType.values()) { type ->
            val isSelected = selectedType == type
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(60.dp)
                    .clickable { onTypeSelect(type) }
                    .padding(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(if (isSelected) Color.Red.copy(alpha = 0.1f) else Color.Transparent, RoundedCornerShape(8.dp))
                        .border(1.dp, if (isSelected) Color.Red else colors.panelBorder.copy(alpha = 0.2f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(32.dp)) {
                        val stroke = 1.5.dp.toPx()
                        when (type) {
                            BubbleType.SPEECH -> {
                                drawRoundRect(Color.Black, size = Size(size.width, size.height * 0.7f), cornerRadius = CornerRadius(4.dp.toPx()), style = Stroke(stroke))
                                val path = Path().apply {
                                    moveTo(size.width * 0.4f, size.height * 0.7f)
                                    lineTo(size.width * 0.5f, size.height)
                                    lineTo(size.width * 0.6f, size.height * 0.7f)
                                }
                                drawPath(path, Color.Black, style = Stroke(stroke))
                            }
                            BubbleType.THOUGHT -> {
                                drawOval(Color.Black, size = Size(size.width, size.height * 0.7f), style = Stroke(stroke))
                                drawCircle(Color.Black, radius = 2.dp.toPx(), center = Offset(size.width * 0.5f, size.height * 0.85f), style = Stroke(stroke))
                                drawCircle(Color.Black, radius = 1.5.dp.toPx(), center = Offset(size.width * 0.6f, size.height * 0.95f), style = Stroke(stroke))
                            }
                            BubbleType.SHOUT -> {
                                val path = Path()
                                val points = 8
                                for (i in 0 until points * 2) {
                                    val r = if (i % 2 == 0) size.width/2 else size.width/3
                                    val angle = i * Math.PI / points
                                    val x = (size.width/2 + r * Math.cos(angle)).toFloat()
                                    val y = (size.height/2 + r * Math.sin(angle)).toFloat()
                                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                }
                                path.close()
                                drawPath(path, Color.Black, style = Stroke(stroke))
                            }
                            BubbleType.WHISPER -> {
                                drawOval(Color.Black, style = Stroke(stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)))
                            }
                            BubbleType.CAPTION, BubbleType.NARRATION -> {
                                drawRect(Color.Black, style = Stroke(stroke))
                            }
                            BubbleType.SOUND_FX -> {
                                // Text icon
                                drawRect(Color.Black, style = Stroke(stroke), alpha = 0.3f)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    type.name.replace("_", " "),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
