package com.example.ui.generator

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import java.util.UUID

enum class ElementCategory(
    val title: String,
    val icon: ImageVector,
    val color: Color,
    val description: String,
    val placeholder: String,
    val aiType: String,
    val systemPrompt: String
) {
    PANEL_LAYOUTS(
        title = "Panel Layouts",
        icon = Icons.Default.GridOn,
        color = Color(0xFF8B5CF6),
        description = "Design sequential panel structures and camera angles.",
        placeholder = "Describe the scene action (e.g., A superhero punching a giant robot)...",
        aiType = "Comic Panel Layout",
        systemPrompt = "You are an expert comic book storyboard director and layout artist. Design a detailed sequential panel structure based on the prompt. Provide the layout grid specifications, camera angles (e.g., Dutch angle, extreme close-up), focus subject, and pacing instructions for each panel so that it creates high tension and visual flow."
    ),
    COMIC_SFX(
        title = "Sound Effects",
        icon = Icons.Default.Bolt,
        color = Color(0xFFF59E0B),
        description = "Generate comic-style visual sound effects (onomatopoeia).",
        placeholder = "Describe the sound or action (e.g., A futuristic laser gun firing)...",
        aiType = "Comic Sound Effects",
        systemPrompt = "You are a professional comic book letterer. Create 3 creative, punchy sound effect words (onomatopoeia) for the sound described. For each sound effect, describe exactly how it should be visually drawn: the letter styling (e.g., blocky, jagged, bubble, liquid), the primary colors and outline/shadow colors (including exact Hex color codes), the tilt/angle, and any background splash or burst shapes."
    ),
    PROPS_GEAR(
        title = "Props & Items",
        icon = Icons.Default.Category,
        color = Color(0xFF10B981),
        description = "Create lore and designs for key comic items and weapons.",
        placeholder = "Describe the prop or artifact (e.g., A magical pocket watch that rewinds 5 seconds)...",
        aiType = "Comic Prop Concept",
        systemPrompt = "You are a lead visual concept artist for comic books. Design a detailed blueprint profile for the prop or gear described. Include its Official Name, Origin, Visual appearance (shape, textures, light sources), Special Powers or Functions, and specific drawing notes on how to represent its energy/glow or mechanical workings in a panel."
    ),
    COLOR_PALETTES(
        title = "Color Palettes",
        icon = Icons.Default.ColorLens,
        color = Color(0xFFEC4899),
        description = "Generate color schemes with mood and color codes.",
        placeholder = "Describe the setting and atmosphere (e.g., Cyberpunk alleyway at midnight)...",
        aiType = "Comic Colorist Palette",
        systemPrompt = "You are an award-winning comic book colorist. Create a custom 5-color palette that captures the atmosphere described. Provide exactly 5 distinct Hex color codes (e.g. #FF00FF). For each color, provide a descriptive name (e.g., Toxic Neon, Obsidian Shadow), its primary role (e.g., Key highlight, Ambient background, Deep shadows), and the emotional tone it adds to the scene."
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ElementsGeneratorScreen(
    viewModel: GeneratorViewModel,
    onNavigateBack: () -> Unit = {},
    onProjectCreated: () -> Unit = {},
    showScaffold: Boolean = true
) {
    var selectedCategory by remember { mutableStateOf(ElementCategory.PANEL_LAYOUTS) }
    var promptText by remember { mutableStateOf("") }
    val uiState by viewModel.uiState.collectAsState()
    val clipboardManager = LocalClipboardManager.current
    val scrollState = rememberScrollState()

    val isDark = isSystemInDarkTheme()
    val accentColor = if (isDark) LightPurple else DeepPurple

    val quickPrompts = remember(selectedCategory) {
        when (selectedCategory) {
            ElementCategory.PANEL_LAYOUTS -> listOf(
                "A tense high-speed motorcycle chase through neon-lit streets.",
                "A dramatic rain-slicked rooftop confrontation between rivals.",
                "A character slowly opening a glowing, mysterious ancient vault."
            )
            ElementCategory.COMIC_SFX -> listOf(
                "An incredibly massive thunder strike splitting the sky.",
                "A sneaky cat-burglar slicing a high-security laser wire.",
                "A retro alien blaster charging up and firing a plasma orb."
            )
            ElementCategory.PROPS_GEAR -> listOf(
                "A cybernetic gauntlet infused with blue cosmic energy.",
                "An ancient Victorian key adorned with a beating Clockwork Heart.",
                "A plasma sniper rifle with holographic targeting reticles."
            )
            ElementCategory.COLOR_PALETTES -> listOf(
                "A retro-synthwave sunset over a futuristic coastal highway.",
                "A radioactive toxic swamp infested with bioluminescent spores.",
                "A royal fantasy throne room bathed in gold and deep velvet red."
            )
        }
    }

    val mainContent = @Composable { padding: PaddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(scrollState)
        ) {
            // Screen Intro
            Text(
                text = "Comic Craft Elements",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = ImmersiveText
            )
            Text(
                text = "Forge layouts, visual sound effects, custom props, and signature color stories with the power of AI.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
            )

            // Category Selectors
            Text(
                text = "SELECT CATEGORY",
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ElementCategory.values().forEach { category ->
                    val isSelected = category == selectedCategory
                    val cardBg = if (isSelected) category.color.copy(alpha = 0.15f) else SurfaceLight
                    val borderColor = if (isSelected) category.color else Color.Transparent

                    Surface(
                        onClick = {
                            selectedCategory = category
                            promptText = ""
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(84.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        border = BorderStroke(1.5.dp, borderColor)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(category.color.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = category.icon,
                                    contentDescription = null,
                                    tint = category.color,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = category.title,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) category.color else ImmersiveText,
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Selection Info Banner
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = SurfaceLight
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = selectedCategory.color,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = selectedCategory.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = ImmersiveText
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Main Input Field
            OutlinedTextField(
                value = promptText,
                onValueChange = { promptText = it },
                label = { Text("What element are we designing?") },
                placeholder = { Text(selectedCategory.placeholder) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = selectedCategory.color,
                    unfocusedBorderColor = OutlineVariant,
                    focusedLabelColor = selectedCategory.color
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Suggestion Chips
            Text(
                text = "INSPIRATION SPARK (TAP TO TRY)",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp),
                fontWeight = FontWeight.Bold,
                color = Color.Gray,
                modifier = Modifier.padding(bottom = 6.dp)
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickPrompts.forEach { item ->
                    Surface(
                        onClick = { promptText = item },
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceLight,
                        border = BorderStroke(1.dp, if (promptText == item) selectedCategory.color else Color.Transparent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lightbulb,
                                contentDescription = null,
                                tint = selectedCategory.color,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = item,
                                style = MaterialTheme.typography.labelMedium,
                                color = ImmersiveText
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Action Button
            Button(
                onClick = {
                    val finalPrompt = "System Concept Context: ${selectedCategory.systemPrompt}\nUser Design Idea: $promptText"
                    viewModel.generateBrainstorm(selectedCategory.aiType, finalPrompt)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = selectedCategory.color,
                    contentColor = Color.White
                ),
                enabled = uiState !is GeneratorUiState.Loading && promptText.isNotBlank()
            ) {
                if (uiState is GeneratorUiState.Loading) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                } else {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Generate Element Concept")
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Results Section
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize()
            ) {
                when (uiState) {
                    is GeneratorUiState.Success -> {
                        val elementData = (uiState as GeneratorUiState.Success).idea
                        ElementResultDisplay(
                            category = selectedCategory,
                            output = elementData,
                            onCopy = {
                                clipboardManager.setText(AnnotatedString(elementData))
                            },
                            onSave = {
                                viewModel.startProject(
                                    title = "${selectedCategory.title}: " + (if (promptText.length > 15) promptText.take(15) + "..." else promptText),
                                    description = elementData,
                                    onComplete = onProjectCreated
                                )
                            }
                        )
                    }
                    is GeneratorUiState.Loading -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = selectedCategory.color)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = when (selectedCategory) {
                                    ElementCategory.PANEL_LAYOUTS -> "Mapping storyboards and grids..."
                                    ElementCategory.COMIC_SFX -> "Polishing onomatopoeia letters..."
                                    ElementCategory.PROPS_GEAR -> "Forging blueprint components..."
                                    ElementCategory.COLOR_PALETTES -> "Mixing custom ink colors..."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    else -> {}
                }
            }
        }
    }

    if (showScaffold) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("AI Elements Generator", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = ImmersiveBackground,
                        titleContentColor = ImmersiveText
                    )
                )
            },
            containerColor = ImmersiveBackground
        ) { padding ->
            mainContent(padding)
        }
    } else {
        mainContent(PaddingValues(0.dp))
    }
}

@Composable
fun ElementResultDisplay(
    category: ElementCategory,
    output: String,
    onCopy: () -> Unit,
    onSave: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val extractedColors = remember(output) { extractHexColors(output) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = SurfaceLight,
        border = BorderStroke(1.5.dp, category.color.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(category.color.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(category.icon, contentDescription = null, tint = category.color)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "AI Generated ${category.title}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ImmersiveText
                    )
                    Text(
                        text = "Ready to add to your workspace",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Dynamic/Custom visualizer based on category
            when (category) {
                ElementCategory.COLOR_PALETTES -> {
                    if (extractedColors.isNotEmpty()) {
                        Text(
                            text = "Parsed Palette Swatches",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = category.color,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, OutlineVariant, RoundedCornerShape(12.dp))
                        ) {
                            extractedColors.forEach { color ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .background(color)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
                ElementCategory.COMIC_SFX -> {
                    // Pull out the first capitalized word as a possible comic word or make a fun placeholder
                    val sfxWord = remember(output) {
                        val word = Regex("[A-Z]{3,12}").find(output)?.value ?: "KABOOM"
                        word
                    }

                    Text(
                        text = "Onomatopoeia Preview",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = category.color,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(category.color.copy(alpha = 0.15f), Color.Transparent)
                                )
                            )
                            .border(1.dp, category.color.copy(alpha = 0.3f), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        // Comic bubble effect
                        Surface(
                            color = Color(0xFFFDE047), // Classic bright yellow comic burst
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(3.dp, Color.Black),
                            modifier = Modifier
                                .rotate(-4f)
                                .graphicsLayer {
                                    shadowElevation = 8f
                                }
                        ) {
                            Text(
                                text = sfxWord,
                                color = Color.Black,
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = FontWeight.Black,
                                    fontStyle = FontStyle.Italic,
                                    letterSpacing = 1.sp
                                ),
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
                ElementCategory.PANEL_LAYOUTS -> {
                    Text(
                        text = "Composition Strip",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = category.color,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Show a mock panel grid sequence
                        (1..3).forEach { index ->
                            Box(
                                modifier = Modifier
                                    .weight(if (index == 2) 1.5f else 1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(1.dp, category.color.copy(alpha = 0.4f), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CameraAlt, contentDescription = null, tint = category.color, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Panel $index", style = MaterialTheme.typography.labelSmall, color = ImmersiveText)
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
                else -> {}
            }

            // Raw Text Result Container
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = output,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ImmersiveText,
                        lineHeight = 22.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onCopy,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = category.color
                    ),
                    border = BorderStroke(1.dp, category.color)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy Code")
                }

                Button(
                    onClick = onSave,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = category.color,
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save to Library")
                }
            }
        }
    }
}

// Extract exact hex color codes (#AABBCC) from generated text
fun extractHexColors(text: String): List<Color> {
    val regex = Regex("#([A-Fa-f0-9]{6})")
    return regex.findAll(text).map { match ->
        try {
            Color(android.graphics.Color.parseColor(match.value))
        } catch (e: Exception) {
            Color.Transparent
        }
    }.filter { it != Color.Transparent }.take(6).toList()
}
