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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class CharacterViewMode {
    CARDS, LIST, TREE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterUniverseScreen(
    isDarkTheme: Boolean,
    onThemeToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    var viewMode by remember { mutableStateOf(CharacterViewMode.CARDS) }
    var selectedCharacter by remember { mutableStateOf<Character?>(null) }
    var showCreateScreen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    // Mock Data
    val characters = remember {
        listOf(
            Character("1", "Alex", "👦", CharacterRole.HERO, listOf("Brave", "Impulsive"), motivation = "To find the Shadow Tiger", appearances = listOf("1", "3", "4"), panelCount = 120, relationships = listOf(CharacterRelationship("2", "Friend"), CharacterRelationship("3", "Rival"))),
            Character("2", "Maya", "👩", CharacterRole.SUPPORT, listOf("Wise", "Patient"), motivation = "Protecting the forest", appearances = listOf("3", "4"), panelCount = 85),
            Character("3", "Shadow Tiger", "🐯", CharacterRole.VILLAIN, listOf("Cunning", "Ruthless"), motivation = "Dominating the night", appearances = listOf("1"), panelCount = 45),
            Character("4", "C-89", "🤖", CharacterRole.NEUTRAL, listOf("Loyal", "Funny"), motivation = "Serving coffee in space", appearances = listOf("2", "5"), panelCount = 210),
            Character("5", "Dr. Neon", "👨‍🔬", CharacterRole.VILLAIN, listOf("Arrogant", "Brilliant"), motivation = "Creating the ultimate saga", appearances = listOf("2"), panelCount = 60),
        )
    }

    Scaffold(
        topBar = {
            CharacterUniverseHeader(
                viewMode = viewMode,
                onViewModeChange = { viewMode = it },
                onCreateClick = { showCreateScreen = true }
            )
        },
        containerColor = colors.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            UniverseOverview(characters)
            
            SearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                modifier = Modifier.padding(16.dp)
            )

            val filteredCharacters by remember(characters, searchQuery) {
                derivedStateOf {
                    characters.filter {
                        it.name.contains(searchQuery, ignoreCase = true) || 
                        it.personality.any { p -> p.contains(searchQuery, ignoreCase = true) }
                    }
                }
            }

            when (viewMode) {
                CharacterViewMode.CARDS -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(filteredCharacters) { char ->
                            CharacterGridCard(
                                character = char,
                                onClick = { selectedCharacter = char }
                            )
                        }
                    }
                }
                CharacterViewMode.LIST -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(filteredCharacters) { char ->
                            CharacterListCard(char, onClick = { selectedCharacter = char })
                        }
                    }
                }
                CharacterViewMode.TREE -> {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("Family Tree View (Coming Soon)", style = ComicTypography.ComicFont)
                    }
                }
            }
        }

        if (selectedCharacter != null) {
            CharacterDetailSheet(
                character = selectedCharacter!!,
                allCharacters = characters,
                onDismiss = { selectedCharacter = null }
            )
        }

        if (showCreateScreen) {
            CreateCharacterScreen(
                onDismiss = { showCreateScreen = false },
                onSave = { showCreateScreen = false }
            )
        }
    }
}

@Composable
fun CharacterUniverseHeader(
    viewMode: CharacterViewMode,
    onViewModeChange: (CharacterViewMode) -> Unit,
    onCreateClick: () -> Unit
) {
    val colors = LocalComicColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background)
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        Text(
            "👥 CHARACTER UNIVERSE",
            style = ComicTypography.ComicFont.copy(fontSize = 24.sp, color = colors.primary)
        )
        Text(
            "12 characters across 5 comics",
            style = MaterialTheme.typography.bodySmall,
            color = colors.panelBorder.copy(alpha = 0.6f)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onCreateClick,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
                ) {
                    Text("Create Character")
                }
                OutlinedButton(onClick = {}) {
                    Text("Import Character")
                }
            }
            
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.surfaceVariant.copy(alpha = 0.5f))
                    .padding(2.dp)
            ) {
                ViewToggleIconButton(Icons.Default.GridView, viewMode == CharacterViewMode.CARDS) { onViewModeChange(CharacterViewMode.CARDS) }
                ViewToggleIconButton(Icons.Default.List, viewMode == CharacterViewMode.LIST) { onViewModeChange(CharacterViewMode.LIST) }
                ViewToggleIconButton(Icons.Default.AccountTree, viewMode == CharacterViewMode.TREE) { onViewModeChange(CharacterViewMode.TREE) }
            }
        }
    }
}

@Composable
fun ViewToggleIconButton(icon: ImageVector, isSelected: Boolean, onClick: () -> Unit) {
    val colors = LocalComicColors.current
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (isSelected) colors.primary else Color.Transparent)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = if (isSelected) Color.White else colors.panelBorder.copy(alpha = 0.5f)
        )
    }
}

@Composable
fun UniverseOverview(characters: List<Character>) {
    val colors = LocalComicColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceVariant.copy(alpha = 0.2f),
        border = BorderStroke(1.dp, colors.panelBorder.copy(alpha = 0.1f))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val scaleState = remember { mutableStateOf(1f) }
            val offsetState = remember { mutableStateOf(IntOffset.Zero) }

            Canvas(modifier = Modifier.fillMaxSize()) {
                // Draw lines for relationships
                characters.forEachIndexed { i, char ->
                    char.relationships.forEach { rel ->
                        val otherIndex = characters.indexOfFirst { it.id == rel.otherCharacterId }
                        if (otherIndex != -1) {
                            val startX = (i * 120 + 80).dp.toPx()
                            val startY = (if (i % 2 == 0) 50 else 120).dp.toPx() + 30.dp.toPx()
                            val endX = (otherIndex * 120 + 80).dp.toPx()
                            val endY = (if (otherIndex % 2 == 0) 50 else 120).dp.toPx() + 30.dp.toPx()
                            
                            drawLine(
                                color = colors.primary.copy(alpha = 0.3f),
                                start = androidx.compose.ui.geometry.Offset(startX, startY),
                                end = androidx.compose.ui.geometry.Offset(endX, endY),
                                strokeWidth = 2.dp.toPx()
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scaleState.value,
                        scaleY = scaleState.value,
                        translationX = offsetState.value.x.toFloat(),
                        translationY = offsetState.value.y.toFloat()
                    )
            ) {
                characters.forEachIndexed { index, char ->
                    val x = (index * 120 + 50)
                    val y = if (index % 2 == 0) 50 else 120
                    
                    CharacterNode(
                        character = char,
                        modifier = Modifier.offset(x.dp, y.dp)
                    )
                }
            }
            
            Text(
                "Universe Map (Pinch to zoom, drag to explore)",
                modifier = Modifier.align(Alignment.BottomCenter).padding(8.dp),
                style = MaterialTheme.typography.labelSmall,
                color = colors.panelBorder.copy(alpha = 0.4f)
            )
        }
    }
}

@Composable
fun CharacterNode(character: Character, modifier: Modifier = Modifier) {
    val colors = LocalComicColors.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(colors.background)
                .border(2.dp, getRoleColor(character.role), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(character.avatar, fontSize = 32.sp)
        }
        Text(character.name, style = MaterialTheme.typography.labelMedium)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CharacterGridCard(character: Character, onClick: () -> Unit) {
    val colors = LocalComicColors.current
    val roleColor = getRoleColor(character.role)
    val roleIcon = getRoleIcon(character.role)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(240.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, colors.panelBorder.copy(alpha = 0.1f))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .weight(0.6f)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(roleColor.copy(alpha = 0.4f), roleColor.copy(alpha = 0.8f))
                        )
                    )
            ) {
                Icon(
                    roleIcon,
                    contentDescription = null,
                    modifier = Modifier.padding(8.dp).size(20.dp),
                    tint = Color.White
                )
                
                Text(
                    character.avatar,
                    fontSize = 64.sp,
                    modifier = Modifier.align(Alignment.Center)
                )
                
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                ) {
                    Text(
                        character.name,
                        style = ComicTypography.ComicFont.copy(fontSize = 20.sp, color = Color.White)
                    )
                    Text(
                        character.role.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(0.4f)
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                Text(
                    "Appears in ${character.appearances.size} comics",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.panelBorder.copy(alpha = 0.6f)
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(character.appearances) {
                        Surface(
                            modifier = Modifier.size(30.dp, 40.dp),
                            shape = RoundedCornerShape(4.dp),
                            color = colors.primary.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.2f))
                        ) {
                            Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.padding(4.dp), tint = colors.primary.copy(alpha = 0.4f))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    character.personality.take(2).forEach { trait ->
                        Surface(
                            color = roleColor.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                trait,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = roleColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CharacterListCard(character: Character, onClick: () -> Unit) {
    val colors = LocalComicColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, colors.panelBorder.copy(alpha = 0.1f))
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(getRoleColor(character.role).copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Text(character.avatar, fontSize = 28.sp)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(character.name, style = ComicTypography.ComicFont.copy(fontSize = 16.sp))
                Text(character.role.name, style = MaterialTheme.typography.labelSmall, color = getRoleColor(character.role))
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("${character.appearances.size} Comics", style = MaterialTheme.typography.labelSmall)
                Text("${character.panelCount} Panels", style = MaterialTheme.typography.labelSmall, color = colors.panelBorder.copy(alpha = 0.5f))
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = colors.panelBorder.copy(alpha = 0.2f))
        }
    }
}

@Composable
fun SearchBar(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalComicColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceVariant.copy(alpha = 0.3f),
        border = BorderStroke(1.dp, colors.panelBorder.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Search, contentDescription = null, tint = colors.panelBorder.copy(alpha = 0.4f))
            Spacer(modifier = Modifier.width(8.dp))
            TextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search by name, trait...") },
                modifier = Modifier.weight(1f),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                singleLine = true
            )
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Default.Close, contentDescription = null)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterDetailSheet(
    character: Character,
    allCharacters: List<Character>,
    onDismiss: () -> Unit
) {
    val colors = LocalComicColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Identity
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(getRoleColor(character.role).copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(character.avatar, fontSize = 48.sp)
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(character.name, style = ComicTypography.ComicFont.copy(fontSize = 24.sp))
                    StatusChip(text = character.role.name, color = getRoleColor(character.role))
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Appearance
            SectionHeader("APPEARANCE")
            Text(character.visualDescription.ifEmpty { "No description provided." }, style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                character.colorPalette.forEach { color ->
                    Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(color))
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Personality
            SectionHeader("PERSONALITY")
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                mainAxisSpacing = 8.dp,
                crossAxisSpacing = 8.dp
            ) {
                character.personality.forEach { trait ->
                    SuggestionChip(onClick = {}, label = { Text(trait) })
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text("Motivation", style = MaterialTheme.typography.labelLarge)
            Text(character.motivation, style = MaterialTheme.typography.bodyMedium)

            Spacer(modifier = Modifier.height(24.dp))
            
            // Relationships
            SectionHeader("RELATIONSHIPS")
            character.relationships.forEach { rel ->
                val other = allCharacters.find { it.id == rel.otherCharacterId }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(character.name, fontWeight = FontWeight.Bold)
                    Text("─── ${rel.type} ───", color = colors.panelBorder.copy(alpha = 0.5f), fontSize = 12.sp)
                    Text(other?.name ?: "Unknown", fontWeight = FontWeight.Bold)
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Voice & Dialogue
            SectionHeader("VOICE & DIALOGUE")
            Text("Speech Patterns", style = MaterialTheme.typography.labelLarge)
            Text(character.speechPatterns.ifEmpty { "Standard speech." }, style = MaterialTheme.typography.bodyMedium)
            
            Spacer(modifier = Modifier.height(32.dp))
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("CLOSE")
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun SectionHeader(title: String) {
    val colors = LocalComicColors.current
    Text(
        title,
        style = ComicTypography.ComicFont.copy(fontSize = 14.sp, color = colors.primary),
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

@Composable
fun StatusChip(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.1f),
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.3f))
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun CreateCharacterScreen(onDismiss: () -> Unit, onSave: () -> Unit) {
    val colors = LocalComicColors.current
    var step by remember { mutableStateOf(1) }
    
    Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = null) }
                Text("CREATE CHARACTER", style = ComicTypography.ComicFont.copy(fontSize = 20.sp))
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Step indicator
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(5) { i ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(if (i + 1 <= step) colors.primary else colors.surfaceVariant)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(32.dp))
            
            Box(modifier = Modifier.weight(1f)) {
                when (step) {
                    1 -> CreateStepBasic()
                    2 -> CreateStepAppearance()
                    3 -> CreateStepPersonality()
                    4 -> CreateStepVoice()
                    5 -> CreateStepReview()
                }
            }
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { if (step > 1) step-- else onDismiss() }) {
                    Text("BACK")
                }
                Button(onClick = { if (step < 5) step++ else onSave() }) {
                    Text(if (step == 5) "SAVE CHARACTER" else "NEXT")
                }
            }
        }
    }
}

@Composable
fun CreateStepBasic() {
    Column {
        Text("Basic Info", style = ComicTypography.ComicFont)
        OutlinedTextField(
            value = "", onValueChange = {},
            label = { Text("Character Name") },
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
        )
        Text("Role", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
            CharacterRole.values().forEach { role ->
                FilterChip(selected = false, onClick = {}, label = { Text(role.name) })
            }
        }
    }
}

@Composable
fun CreateStepAppearance() {
    Column {
        Text("Appearance", style = ComicTypography.ComicFont)
        OutlinedTextField(
            value = "", onValueChange = {},
            label = { Text("Visual Description") },
            modifier = Modifier.fillMaxWidth().height(120.dp).padding(vertical = 16.dp)
        )
        Button(onClick = {}, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.AutoFixHigh, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("AI Generate Portrait")
        }
    }
}

@Composable
fun CreateStepPersonality() {
    Column {
        Text("Personality", style = ComicTypography.ComicFont)
        Text("Select Traits", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 16.dp))
        FlowRow(mainAxisSpacing = 8.dp, crossAxisSpacing = 8.dp, modifier = Modifier.padding(vertical = 8.dp)) {
            listOf("Brave", "Cunning", "Loyal", "Ruthless", "Funny", "Wise").forEach { trait ->
                FilterChip(selected = false, onClick = {}, label = { Text(trait) })
            }
        }
    }
}

@Composable
fun CreateStepVoice() {
    Column {
        Text("Voice & Dialogue", style = ComicTypography.ComicFont)
        OutlinedTextField(
            value = "", onValueChange = {},
            label = { Text("Speech Patterns") },
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
        )
        Button(onClick = {}, modifier = Modifier.fillMaxWidth()) {
            Text("AI Generate Sample Dialogue")
        }
    }
}

@Composable
fun CreateStepReview() {
    Column {
        Text("Review", style = ComicTypography.ComicFont)
        Spacer(modifier = Modifier.height(16.dp))
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("New Character", style = ComicTypography.ComicFont)
                Text("Role: HERO", style = MaterialTheme.typography.bodySmall)
                Text("Traits: Brave, Loyal", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun getRoleColor(role: CharacterRole): Color = when(role) {
    CharacterRole.HERO -> Color(0xFFFF5722)
    CharacterRole.VILLAIN -> Color(0xFF212121)
    CharacterRole.SUPPORT -> Color(0xFF009688)
    CharacterRole.NEUTRAL -> Color(0xFF9E9E9E)
}

@Composable
fun getRoleIcon(role: CharacterRole): ImageVector = when(role) {
    CharacterRole.HERO -> Icons.Default.Bolt
    CharacterRole.VILLAIN -> Icons.Default.PublicOff
    CharacterRole.SUPPORT -> Icons.Default.Star
    CharacterRole.NEUTRAL -> Icons.Default.RadioButtonUnchecked
}

@Composable
fun FlowRow(
    modifier: Modifier = Modifier,
    mainAxisSpacing: androidx.compose.ui.unit.Dp = 0.dp,
    crossAxisSpacing: androidx.compose.ui.unit.Dp = 0.dp,
    content: @Composable () -> Unit
) {
    androidx.compose.ui.layout.Layout(
        modifier = modifier,
        content = content
    ) { measurables, constraints ->
        val placeholders = measurables.map { it.measure(constraints.copy(minWidth = 0)) }
        val lines = mutableListOf<List<androidx.compose.ui.layout.Placeable>>()
        var currentLine = mutableListOf<androidx.compose.ui.layout.Placeable>()
        var currentLineWidth = 0
        
        placeholders.forEach { placeable ->
            if (currentLineWidth + placeable.width > constraints.maxWidth && currentLine.isNotEmpty()) {
                lines.add(currentLine)
                currentLine = mutableListOf()
                currentLineWidth = 0
            }
            currentLine.add(placeable)
            currentLineWidth += placeable.width + mainAxisSpacing.roundToPx()
        }
        if (currentLine.isNotEmpty()) lines.add(currentLine)
        
        val height = lines.sumOf { line -> line.maxOf { it.height } } + (lines.size - 1) * crossAxisSpacing.roundToPx()
        
        layout(constraints.maxWidth, height) {
            var y = 0
            lines.forEach { line ->
                var x = 0
                val lineHeight = line.maxOf { it.height }
                line.forEach { placeable ->
                    placeable.place(x, y)
                    x += placeable.width + mainAxisSpacing.roundToPx()
                }
                y += lineHeight + crossAxisSpacing.roundToPx()
            }
        }
    }
}
