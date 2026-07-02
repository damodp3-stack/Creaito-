package com.example

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

// --- Data Models for Creation ---
data class GenreOption(
    val id: String,
    val name: String,
    val emoji: String,
    val colors: List<Color>,
    val subGenres: List<String>
)

data class ArtStyleOption(
    val id: String,
    val name: String,
    val description: String,
    val colors: List<Color>,
    val isPopular: Boolean,
    val detailedExample: String,
    val bestFor: List<String>,
    val complexityStars: Int
)

data class TemplateItem(
    val id: String,
    val title: String,
    val ideaText: String,
    val genreId: String,
    val subGenre: String,
    val styleId: String,
    val durationText: String,
    val colors: List<Color>
)

data class IdeaHistoryItem(
    val ideaText: String,
    val dateText: String,
    val genre: String,
    val style: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IdeaInputScreen(
    isDarkTheme: Boolean,
    onThemeToggle: () -> Unit,
    onBackClick: () -> Unit,
    onGenerateClick: (
        ideaText: String,
        genreId: String,
        subGenre: String,
        styleId: String,
        totalPages: Int,
        panelsPerPage: Int,
        targetAudience: String,
        tone: Float,
        artDetail: String,
        includeNarration: Boolean,
        autoContinue: Boolean,
        language: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    val coroutineScope = rememberCoroutineScope()

    // ==========================================
    // 1. STATE DECLARATIONS
    // ==========================================
    var ideaText by remember { mutableStateOf("") }
    var isTextFieldFocused by remember { mutableStateOf(false) }

    // Writing quality assessment based on simple analysis
    val wordCount = remember(ideaText) {
        if (ideaText.isBlank()) 0 else ideaText.trim().split("\\s+".toRegex()).size
    }
    
    val qualityLevel = remember(ideaText, wordCount) {
        val lowercase = ideaText.lowercase()
        val hasCharacter = lowercase.contains("character") || lowercase.contains("hero") || lowercase.contains("samurai") || lowercase.contains("detective") || lowercase.contains("librarian") || lowercase.contains("she") || lowercase.contains("he") || lowercase.contains("name")
        val hasSetting = lowercase.contains("world") || lowercase.contains("tokyo") || lowercase.contains("city") || lowercase.contains("forest") || lowercase.contains("castle") || lowercase.contains("space") || lowercase.contains("midnight")
        val hasConflict = lowercase.contains("discover") || lowercase.contains("fight") || lowercase.contains("struggle") || lowercase.contains("danger") || lowercase.contains("must") || lowercase.contains("lost") || lowercase.contains("secret")

        var score = 0
        if (wordCount > 5) score++
        if (wordCount > 15) score++
        if (hasCharacter) score++
        if (hasSetting) score++
        if (hasConflict) score++

        when {
            ideaText.isBlank() -> "None"
            score <= 1 -> "Basic"
            score <= 3 -> "Good"
            score == 4 -> "Detailed"
            else -> "Perfect!"
        }
    }

    val qualityColor = when (qualityLevel) {
        "Basic" -> Color(0xFFF57C00) // Orange
        "Good" -> Color(0xFF1976D2)  // Blue
        "Detailed" -> Color(0xFF7B1FA2) // Purple
        "Perfect!" -> Color(0xFF388E3C) // Green
        else -> colors.panelBorder.copy(alpha = 0.4f)
    }

    // Smart suggestion triggers
    var showCharacterAdd by remember { mutableStateOf(false) }
    var showSettingAdd by remember { mutableStateOf(false) }
    var showConflictAdd by remember { mutableStateOf(false) }

    // Typewriter Header Cycling
    val typewriterPhrases = listOf(
        "What's your story?",
        "Describe your hero...",
        "Paint your world...",
        "Begin your adventure..."
    )
    var currentPhraseIndex by remember { mutableStateOf(0) }
    var currentTextToShow by remember { mutableStateOf("") }

    LaunchedEffect(currentPhraseIndex) {
        val targetText = typewriterPhrases[currentPhraseIndex]
        currentTextToShow = ""
        for (i in 1..targetText.length) {
            currentTextToShow = targetText.substring(0, i)
            delay(80L)
        }
        delay(2500L) // Stay visible
        // Erase
        for (i in targetText.length downTo 0) {
            currentTextToShow = targetText.substring(0, i)
            delay(40L)
        }
        delay(300L)
        currentPhraseIndex = (currentPhraseIndex + 1) % typewriterPhrases.size
    }

    // AI Idea Assistant Panel Expand State
    var isAssistantExpanded by remember { mutableStateOf(false) }
    var isExpandingIdeaProgress by remember { mutableStateOf(false) }
    var aiExpandedResultBefore by remember { mutableStateOf("") }
    var aiExpandedResultAfter by remember { mutableStateOf("") }
    var showBeforeAfterComparison by remember { mutableStateOf(false) }

    // Genre state
    val genres = remember {
        listOf(
            GenreOption("manga", "Manga", "🇯🇵", listOf(Color(0xFF212121), Color(0xFF424242)), listOf("Shonen", "Shojo", "Seinen", "Isekai")),
            GenreOption("superhero", "Superhero", "⚡", listOf(Color(0xFFE53935), Color(0xFF1E88E5)), listOf("Origin Story", "Superhero Team", "Villain Focus", "Cosmic Saga")),
            GenreOption("fantasy", "Fantasy", "🦄", listOf(Color(0xFF8E24AA), Color(0xFFD81B60)), listOf("High Fantasy", "Urban Fantasy", "Fairy Tale", "Mythology")),
            GenreOption("scifi", "Sci-Fi", "🚀", listOf(Color(0xFF0D47A1), Color(0xFF00E5FF)), listOf("Cyberpunk", "Space Opera", "Time Travel", "Post-Apocalyptic")),
            GenreOption("horror", "Horror", "🧟", listOf(Color(0xFF1A0F1A), Color(0xFF4A148C)), listOf("Gothic", "Slasher", "Psychological Thriller", "Cosmic Horror")),
            GenreOption("comedy", "Comedy", "🎭", listOf(Color(0xFFFFB300), Color(0xFFF57C00)), listOf("Slapstick", "Satire", "Romantic Comedy", "Parody")),
            GenreOption("mystery", "Mystery", "🔍", listOf(Color(0xFF37474F), Color(0xFF90A4AE)), listOf("Noir Detective", "Whodunit", "Supernatural Mystery", "Escape Room")),
            GenreOption("romance", "Romance", "💖", listOf(Color(0xFFEC407A), Color(0xFFF48FB1)), listOf("High School", "Enemies to Lovers", "Fantasy Romance", "Drama")),
            GenreOption("historical", "History", "🏛️", listOf(Color(0xFF5D4037), Color(0xFF8D6E63)), listOf("Samurai Era", "Medieval", "Ancient Rome", "Steampunk 1800s"))
        )
    }
    var selectedGenreId by remember { mutableStateOf("manga") }
    var selectedSubGenre by remember { mutableStateOf("Shonen") }

    // Auto-update subgenre list when genre changes
    LaunchedEffect(selectedGenreId) {
        val currentGenre = genres.firstOrNull { it.id == selectedGenreId }
        selectedSubGenre = currentGenre?.subGenres?.firstOrNull() ?: ""
    }

    // Art Style state
    val artStyles = remember {
        listOf(
            ArtStyleOption(
                id = "manga_style",
                name = "Retro Manga",
                description = "Classic hand-drawn black & white halftone lines.",
                colors = listOf(Color(0xFF1A1A1A), Color(0xFF757575)),
                isPopular = true,
                detailedExample = "Hand-drawn crosshatching, heavy speed lines, deep ink fills, classic vintage shonen framing.",
                bestFor = listOf("Manga", "Sci-Fi", "Historical"),
                complexityStars = 5
            ),
            ArtStyleOption(
                id = "american_pulp",
                name = "American Pulp",
                description = "Bold outline ink brushes with vibrant dynamic CMYK dot colors.",
                colors = listOf(Color(0xFFE53935), Color(0xFFFFD600)),
                isPopular = true,
                detailedExample = "Thick graphic borders, distressed retro paper texture, bright flat primary fills, 1960s pop art layout.",
                bestFor = listOf("Superhero", "Mystery", "Comedy"),
                complexityStars = 4
            ),
            ArtStyleOption(
                id = "digital_webtoon",
                name = "Webtoon Glow",
                description = "Sleek, modern digital illustrations with glowing ambient highlights.",
                colors = listOf(Color(0xFF1976D2), Color(0xFF00E5FF)),
                isPopular = false,
                detailedExample = "Clean lines, digital airbrush shading, vibrant magic or tech lighting glows, high-resolution aesthetic.",
                bestFor = listOf("Romance", "Fantasy", "Sci-Fi"),
                complexityStars = 4
            ),
            ArtStyleOption(
                id = "cyber_noir",
                name = "Cyber Noir",
                description = "Dramatic chiaroscuro shadow contrasts with harsh neon glows.",
                colors = listOf(Color(0xFF311B92), Color(0xFF00E5FF)),
                isPopular = false,
                detailedExample = "High contrast pitch-dark environments, rain puddles reflecting bright cyan/magenta neon, melancholic cybernetic atmosphere.",
                bestFor = listOf("Mystery", "Sci-Fi", "Horror"),
                complexityStars = 5
            )
        )
    }
    var selectedStyleId by remember { mutableStateOf("manga_style") }
    var isStyleDetailsExpanded by remember { mutableStateOf(false) }

    val activeStyle = remember(selectedStyleId) {
        artStyles.first { it.id == selectedStyleId }
    }

    // Advanced settings panel
    var isAdvancedExpanded by remember { mutableStateOf(false) }
    var totalPagesSetting by remember { mutableIntStateOf(4) }
    var panelsPerPageSetting by remember { mutableIntStateOf(6) }
    var targetAudienceSetting by remember { mutableStateOf("Teen") } // Kids, Teen, Adult
    var toneSliderValue by remember { mutableFloatStateOf(0.5f) } // 0.0 (Light/Comedy) to 1.0 (Dark/Grave)
    var artDetailSetting by remember { mutableStateOf("Standard") } // Low, Standard, High, Ultra
    var includeNarrationSetting by remember { mutableStateOf(true) }
    var autoContinueSetting by remember { mutableStateOf(false) }
    var selectedLanguage by remember { mutableStateOf("English") }
    var showLanguageDropdown by remember { mutableStateOf(false) }

    val isGenerateEnabled by remember(ideaText, selectedGenreId) {
        derivedStateOf {
            ideaText.length > 5 && selectedGenreId.isNotBlank()
        }
    }

    val languages = listOf("English", "Spanish", "Japanese", "French", "German", "Korean", "Portuguese")

    // Reference Images state
    val characterReferenceImages = remember { mutableStateListOf<Color>() }
    val styleReferenceImages = remember { mutableStateListOf<Color>() }

    // Idea History state
    val recentIdeas = remember {
        mutableStateListOf(
            IdeaHistoryItem(
                ideaText = "A cosmic delivery boy who accidentally drops a package containing a miniature universe.",
                dateText = "July 1, 3:15 PM",
                genre = "Sci-Fi",
                style = "Webtoon Glow"
            ),
            IdeaHistoryItem(
                ideaText = "A gothic detective investigating why all shadows in a Victorian mansion have gone missing.",
                dateText = "June 30, 11:20 AM",
                genre = "Mystery",
                style = "Cyber Noir"
            ),
            IdeaHistoryItem(
                ideaText = "Two wizards who settle a historical dispute with an extreme baking competition.",
                dateText = "June 28, 6:40 PM",
                genre = "Comedy",
                style = "American Pulp"
            )
        )
    }
    var isHistoryExpanded by remember { mutableStateOf(false) }

    // Generate Button Status and state
    var generationState by remember { mutableStateOf("EMPTY") } // EMPTY, SHORT, READY, LOADING
    LaunchedEffect(ideaText, wordCount) {
        generationState = when {
            ideaText.isBlank() -> "EMPTY"
            wordCount < 10 -> "SHORT"
            else -> "READY"
        }
    }

    // Tooltip status
    var showGenreTooltip by remember { mutableStateOf(false) }

    // Template Bottom Sheet State
    var showTemplateSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val templates = remember {
        listOf(
            TemplateItem(
                id = "t1",
                title = "The Neon Samurai",
                ideaText = "A retro cyberpunk samurai wanders the glowing streets of Neo-Chiba looking for a lost cybernetic kitten that holds the key to saving the city's power grid.",
                genreId = "scifi",
                subGenre = "Cyberpunk",
                styleId = "cyber_noir",
                durationText = "5 min read",
                colors = listOf(Color(0xFF00E5FF), Color(0xFF311B92))
            ),
            TemplateItem(
                id = "t2",
                title = "Librarian's Midnight",
                ideaText = "What if an introverted librarian discovered that every book they finish reading comes to life inside the library walls at exactly midnight?",
                genreId = "fantasy",
                subGenre = "Urban Fantasy",
                styleId = "manga_style",
                durationText = "4 min read",
                colors = listOf(Color(0xFF8E24AA), Color(0xFF1A1A1A))
            ),
            TemplateItem(
                id = "t3",
                title = "Dad Joke Paladin",
                ideaText = "A heavy-armored holy paladin accidentally crafts an enchanted broadsword that yells terrible dad jokes every time it strikes an enemy shield in battle.",
                genreId = "comedy",
                subGenre = "Satire",
                styleId = "american_pulp",
                durationText = "6 min read",
                colors = listOf(Color(0xFFFFB300), Color(0xFFE53935))
            ),
            TemplateItem(
                id = "t4",
                title = "Crimson Vigilante",
                ideaText = "A mysterious high-society detective takes on the identity of the Crimson Crow to clear his family's name and fight crime in a corrupt 1920s metropolis.",
                genreId = "superhero",
                subGenre = "Origin Story",
                styleId = "american_pulp",
                durationText = "5 min read",
                colors = listOf(Color(0xFFE53935), Color(0xFF212121))
            ),
            TemplateItem(
                id = "t5",
                title = "Shadow Thief",
                ideaText = "A gifted thief gets cursed by a witch and has to survive with a shadow that has a mind of its own and constantly tries to steal shiny jewelry behind her back.",
                genreId = "fantasy",
                subGenre = "High Fantasy",
                styleId = "digital_webtoon",
                durationText = "3 min read",
                colors = listOf(Color(0xFFEC407A), Color(0xFF00E5FF))
            ),
            TemplateItem(
                id = "t6",
                title = "The Creeping Fog",
                ideaText = "A coastal fishing village is suddenly cut off from the rest of the world as a near-black, whispering fog roll in from the ocean, containing ancient cosmic creatures.",
                genreId = "horror",
                subGenre = "Cosmic Horror",
                styleId = "cyber_noir",
                durationText = "7 min read",
                colors = listOf(Color(0xFF1A0F1A), Color(0xFF757575))
            )
        )
    }
    var selectedTemplateCategory by remember { mutableStateOf("All") }

    // ==========================================
    // 2. MAIN LAYOUT
    // ==========================================
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Immersive Top App Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .drawBehind {
                        // Underline border
                        val strokeWidth = 2.dp.toPx()
                        drawLine(
                            color = colors.panelBorder,
                            start = Offset(0f, size.height - strokeWidth / 2f),
                            end = Offset(size.width, size.height - strokeWidth / 2f),
                            strokeWidth = strokeWidth
                        )
                    }
                    .statusBarsPadding()
                    .padding(horizontal = ComicSpacing.md, vertical = ComicSpacing.sm)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier
                                .comicBorder(colors.panelBorder, 2.dp, CircleShape)
                                .size(36.dp)
                                .background(colors.background, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Go Back",
                                tint = colors.panelBorder,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        
                        Spacer(modifier = Modifier.width(ComicSpacing.md))
                        
                        Text(
                            text = "CREATE WORKSHOP",
                            style = ComicTypography.ComicFont.copy(
                                fontSize = 22.sp,
                                color = colors.primary
                            )
                        )
                    }

                    // Top Bar Toggle & Tools
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onThemeToggle) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = "Toggle Theme",
                                tint = colors.panelBorder
                            )
                        }

                        IconButton(onClick = {
                            coroutineScope.launch {
                                showTemplateSheet = true
                            }
                        }) {
                            Icon(
                                imageVector = Icons.Default.Dashboard,
                                contentDescription = "Templates List",
                                tint = colors.primary
                            )
                        }
                    }
                }
            }

            // Scrollable Content Columns
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 120.dp, top = ComicSpacing.md, start = ComicSpacing.md, end = ComicSpacing.md),
                verticalArrangement = Arrangement.spacedBy(ComicSpacing.md)
            ) {
                
                // ==========================================
                // SECTION 1: SMART IDEA INPUT (WORKSHOP)
                // ==========================================
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(ComicSpacing.xs)
                    ) {
                        // Animated typewriter header
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "✍️",
                                fontSize = 24.sp,
                                modifier = Modifier.padding(end = ComicSpacing.xs)
                            )
                            Column {
                                Text(
                                    text = "IDEA WORKSHOP",
                                    style = ComicTypography.ComicFont.copy(fontSize = 18.sp, color = colors.primary)
                                )
                                Text(
                                    text = currentTextToShow,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = colors.panelBorder.copy(alpha = 0.6f)
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(ComicSpacing.xs))

                        // Large custom outlined text field with focused red border
                        val focusBorderTransition = animateColorAsState(
                            targetValue = if (isTextFieldFocused) colors.primary else colors.panelBorder,
                            animationSpec = tween(300),
                            label = "focusBorder"
                        )
                        val focusScaleTransition = animateFloatAsState(
                            targetValue = if (isTextFieldFocused) 1.01f else 1.0f,
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                            label = "focusScale"
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .scale(focusScaleTransition.value)
                                .clip(RoundedCornerShape(ComicShapes.CardCorner))
                                .background(colors.surface)
                                .border(
                                    width = if (isTextFieldFocused) 3.dp else 2.dp,
                                    color = focusBorderTransition.value,
                                    shape = RoundedCornerShape(ComicShapes.CardCorner)
                                )
                                .padding(ComicSpacing.md)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(ComicSpacing.sm)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Your Comic Idea",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Black,
                                            color = if (isTextFieldFocused) colors.primary else colors.panelBorder.copy(alpha = 0.5f)
                                        )
                                    )

                                    // Word count & quality row
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(ComicSpacing.xs),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Word count badge
                                        Box(
                                            modifier = Modifier
                                                .background(
                                                    color = if (wordCount >= 10) Color(0xFFE8F5E9) else colors.surfaceVariant,
                                                    shape = RoundedCornerShape(ComicShapes.Full)
                                                )
                                                .border(
                                                    width = 1.dp,
                                                    color = if (wordCount >= 10) Color(0xFF2E7D32) else colors.panelBorder.copy(alpha = 0.2f),
                                                    shape = RoundedCornerShape(ComicShapes.Full)
                                                )
                                                .padding(horizontal = ComicSpacing.sm, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "$wordCount words",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (wordCount >= 10) Color(0xFF2E7D32) else colors.panelBorder
                                                )
                                            )
                                        }

                                        // Quality Meter Box
                                        if (ideaText.isNotBlank()) {
                                            Box(
                                                modifier = Modifier
                                                    .background(qualityColor.copy(alpha = 0.15f), RoundedCornerShape(ComicShapes.Full))
                                                    .border(1.5.dp, qualityColor, RoundedCornerShape(ComicShapes.Full))
                                                    .padding(horizontal = ComicSpacing.sm, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = qualityLevel,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Black,
                                                        color = qualityColor
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }

                                // Native Custom Input Area
                                OutlinedTextField(
                                    value = ideaText,
                                    onValueChange = { ideaText = it },
                                    placeholder = {
                                        Text(
                                            text = "Once upon a time inside Neo-Tokyo... Let your imagination run wild! Describe characters, magical battles, or detective stories.",
                                            style = MaterialTheme.typography.bodyMedium.copy(color = colors.panelBorder.copy(alpha = 0.4f))
                                        )
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = Color.Transparent,
                                        unfocusedBorderColor = Color.Transparent,
                                        disabledBorderColor = Color.Transparent,
                                        focusedContainerColor = Color.Transparent,
                                        unfocusedContainerColor = Color.Transparent,
                                        focusedTextColor = colors.panelBorder,
                                        unfocusedTextColor = colors.panelBorder
                                    ),
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Medium,
                                        lineHeight = 22.sp
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 180.dp)
                                        .onFocusChanged { isTextFieldFocused = it.isFocused },
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default)
                                )

                                // Quality Guidance Text Nudge
                                if (ideaText.isNotBlank() && wordCount < 10) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(top = ComicSpacing.xs)
                                    ) {
                                        Text("⚠️", fontSize = 12.sp)
                                        Spacer(modifier = Modifier.width(ComicSpacing.xs))
                                        Text(
                                            text = "Add more details (minimum 10 words) for high-quality generated panels.",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFF57F17)
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(ComicSpacing.xs))

                        // Smart Action Chips below Textfield
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(ComicSpacing.xs)
                        ) {
                            // 1. Add Character
                            ActionChip(
                                label = "Add Character",
                                icon = Icons.Default.Person,
                                isSelected = showCharacterAdd,
                                onClick = {
                                    showCharacterAdd = !showCharacterAdd
                                    if (showCharacterAdd) {
                                        val templateText = "Hero samurai named Kenzo with a bright glowing scarlet cape and cyber-goggles."
                                        ideaText = if (ideaText.isBlank()) templateText else "$ideaText, $templateText"
                                    }
                                }
                            )

                            // 2. Add Setting
                            ActionChip(
                                label = "Add Setting",
                                icon = Icons.Default.Place,
                                isSelected = showSettingAdd,
                                onClick = {
                                    showSettingAdd = !showSettingAdd
                                    if (showSettingAdd) {
                                        val templateText = "Set in an overgrown castle suspended in a cosmic thunderstorm."
                                        ideaText = if (ideaText.isBlank()) templateText else "$ideaText, $templateText"
                                    }
                                }
                            )

                            // 3. Add Conflict
                            ActionChip(
                                label = "Add Conflict",
                                icon = Icons.Default.FlashOn,
                                isSelected = showConflictAdd,
                                onClick = {
                                    showConflictAdd = !showConflictAdd
                                    if (showConflictAdd) {
                                        val templateText = "Searching for the cosmic sword to seal away the void monsters."
                                        ideaText = if (ideaText.isBlank()) templateText else "$ideaText, $templateText"
                                    }
                                }
                            )

                            // 4. More Details
                            ActionChip(
                                label = "+ More Details",
                                icon = Icons.Default.AddCircle,
                                isSelected = false,
                                onClick = {
                                    val templateText = "Art style details: high contrast deep inks, dramatic shadows, glowing neon accents."
                                    ideaText = if (ideaText.isBlank()) templateText else "$ideaText, $templateText"
                                }
                            )
                        }
                    }
                }

                // ==========================================
                // SECTION 2: AI IDEA ASSISTANT PANEL (EXPANDABLE)
                // ==========================================
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(ComicShapes.CardCorner))
                            .background(colors.surface)
                            .comicBorder(colors.panelBorder, 2.dp, RoundedCornerShape(ComicShapes.CardCorner))
                    ) {
                        // Collapse Header (48dp height)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .clickable { isAssistantExpanded = !isAssistantExpanded }
                                .padding(horizontal = ComicSpacing.md),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("🤖", fontSize = 20.sp)
                                Spacer(modifier = Modifier.width(ComicSpacing.sm))
                                Text(
                                    text = "AI Idea Assistant",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black)
                                )
                            }
                            
                            Icon(
                                imageVector = if (isAssistantExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = "Toggle Assistant",
                                tint = colors.primary
                            )
                        }

                        // Expanded Assistant Panel
                        AnimatedVisibility(
                            visible = isAssistantExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = ComicSpacing.md, vertical = ComicSpacing.sm),
                                verticalArrangement = Arrangement.spacedBy(ComicSpacing.md)
                            ) {
                                Divider(color = colors.panelBorder.copy(alpha = 0.1f))

                                // AI Prompt starters (if empty)
                                if (ideaText.isBlank()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(ComicSpacing.xs)) {
                                        Text(
                                            text = "Quick Story Starters:",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black)
                                        )

                                        val quickStarters = listOf(
                                            "A clumsy wizard accidentally teleports the kingdom's castle to the moon.",
                                            "In a futuristic Neo-Tokyo, neon billboards contain hidden spirits.",
                                            "Two detective red pandas solve micro-crimes in a busy bamboo market.",
                                            "A lost robot gets adopted by a protective ancient mountain dragon."
                                        )

                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(ComicSpacing.xs),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            items(quickStarters) { starter ->
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(ComicShapes.Small))
                                                        .background(colors.surfaceVariant)
                                                        .comicBorder(colors.panelBorder.copy(alpha = 0.2f), 1.dp, RoundedCornerShape(ComicShapes.Small))
                                                        .clickable { ideaText = starter }
                                                        .padding(horizontal = ComicSpacing.md, vertical = ComicSpacing.sm)
                                                ) {
                                                    Text(
                                                        text = starter,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                        modifier = Modifier.widthIn(max = 180.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Interactive Assistant Actions
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(ComicSpacing.sm)
                                ) {
                                    // 1. AI Expand My Idea
                                    Button(
                                        onClick = {
                                            if (ideaText.isBlank()) return@Button
                                            coroutineScope.launch {
                                                isExpandingIdeaProgress = true
                                                aiExpandedResultBefore = ideaText
                                                delay(1800L) // simulated premium AI processing delay
                                                aiExpandedResultAfter = "CHAPTER 1: The Sparks of Midnight\n\n$ideaText.\n\n" +
                                                        "A dramatic panel reveals Kenzo, a rugged samurai wrapped in a torn crimson cape, crouching over a massive cyber-power generator. " +
                                                        "His glowing blue visors lock onto a soft-purring cyber-kitten curled on a high-voltage fusebox. " +
                                                        "Behind him, massive lightning storms surge across the purple sky, crackling against floating towers. " +
                                                        "\"You shouldn't be here, little one,\" he growls as giant electric void-creatures materialize from the sparks!"
                                                isExpandingIdeaProgress = false
                                                showBeforeAfterComparison = true
                                            }
                                        },
                                        enabled = ideaText.isNotBlank(),
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                                        modifier = Modifier
                                            .weight(1f)
                                            .scaleOnPress()
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("🚀 Expand Idea", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = Color.White))
                                        }
                                    }

                                    // 2. Fill in Gaps Analyzer
                                    Button(
                                        onClick = {
                                            if (ideaText.isBlank()) return@Button
                                            // Append missing parameters automatically
                                            ideaText = "$ideaText. Set in an apocalyptic desert valley during a mysterious red solar eclipse. The main conflict is surviving mechanical vultures."
                                        },
                                        enabled = ideaText.isNotBlank(),
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.secondary),
                                        modifier = Modifier
                                            .weight(1f)
                                            .comicBorder(colors.panelBorder, 1.5.dp, RoundedCornerShape(ComicShapes.Medium))
                                            .scaleOnPress()
                                    ) {
                                        Text("🔍 Fill Gaps", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = colors.onSecondary))
                                    }
                                }

                                // Interactive loading animation
                                if (isExpandingIdeaProgress) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(colors.background, RoundedCornerShape(ComicShapes.Medium))
                                            .padding(ComicSpacing.md),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            CircularProgressIndicator(color = colors.primary, strokeWidth = 3.dp)
                                            Spacer(modifier = Modifier.height(ComicSpacing.sm))
                                            Text(
                                                text = "🤖 Analyzing prompt semantics & expanding into comic storyboard script...",
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic),
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }

                                // Slide-in Before & After comparison card
                                AnimatedVisibility(
                                    visible = showBeforeAfterComparison,
                                    enter = slideInHorizontally { -it } + fadeIn(),
                                    exit = slideOutHorizontally { -it } + fadeOut()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(colors.background, RoundedCornerShape(ComicShapes.Medium))
                                            .comicBorder(colors.panelBorder, 1.dp, RoundedCornerShape(ComicShapes.Medium))
                                            .padding(ComicSpacing.md),
                                        verticalArrangement = Arrangement.spacedBy(ComicSpacing.sm)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "✨ Expanded Storyboard Draft",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black, color = colors.primary)
                                            )
                                            
                                            Row(horizontalArrangement = Arrangement.spacedBy(ComicSpacing.xs)) {
                                                IconButton(
                                                    onClick = {
                                                        ideaText = aiExpandedResultAfter
                                                        showBeforeAfterComparison = false
                                                    },
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .background(Color(0xFFE8F5E9), CircleShape)
                                                ) {
                                                    Icon(Icons.Default.Check, contentDescription = "Accept", tint = Color(0xFF2E7D32), modifier = Modifier.size(16.dp))
                                                }

                                                IconButton(
                                                    onClick = { showBeforeAfterComparison = false },
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .background(colors.surfaceVariant, CircleShape)
                                                ) {
                                                    Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = colors.panelBorder, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }

                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ComicSpacing.sm)) {
                                            // Original Column
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("ORIGINAL:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, color = colors.panelBorder.copy(alpha = 0.4f)))
                                                Text(aiExpandedResultBefore, style = MaterialTheme.typography.bodySmall, maxLines = 4, overflow = TextOverflow.Ellipsis)
                                            }

                                            // Spacer Line
                                            Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(colors.panelBorder.copy(alpha = 0.1f)))

                                            // AI Expanded Column
                                            Column(modifier = Modifier.weight(1.5f)) {
                                                Text("AI EXPANDED (CLICK CHECK TO USE):", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, color = Color(0xFF388E3C)))
                                                Text(aiExpandedResultAfter, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), fontStyle = FontStyle.Italic)
                                            }
                                        }
                                    }
                                }

                                // Multi-angle suggestions
                                if (ideaText.isNotBlank()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(ComicSpacing.xs)) {
                                        Text(
                                            text = "Choose Your Story Angle:",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black)
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(ComicSpacing.xs)
                                        ) {
                                            val angles = listOf(
                                                "Action 💥" to "Fast speed-lines, intense closeup battle framing.",
                                                "Comedy 🎭" to "Wacky panel breaks, sweatdrop expressive reaction panels.",
                                                "Drama 🥺" to "Wide cinematic panels, heavy rain, close eye focus."
                                            )

                                            angles.forEach { (title, desc) ->
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(ComicShapes.Small))
                                                        .background(colors.surfaceVariant)
                                                        .clickable {
                                                            ideaText = "$ideaText. Under a dramatic $title angle ($desc)"
                                                        }
                                                        .padding(ComicSpacing.sm)
                                                ) {
                                                    Column {
                                                        Text(title, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, color = colors.primary))
                                                        Spacer(modifier = Modifier.height(2.dp))
                                                        Text(desc, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), maxLines = 3, overflow = TextOverflow.Ellipsis)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ==========================================
                // SECTION 3: ENHANCED GENRE SELECTOR
                // ==========================================
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(ComicSpacing.xs)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "📚",
                                fontSize = 24.sp,
                                modifier = Modifier.padding(end = ComicSpacing.xs)
                            )
                            Text(
                                text = "GENRE SELECTOR",
                                style = ComicTypography.ComicFont.copy(fontSize = 18.sp, color = colors.primary)
                            )
                            Spacer(modifier = Modifier.width(ComicSpacing.xs))
                            IconButton(
                                onClick = { showGenreTooltip = !showGenreTooltip },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = "Genre Info Tooltip",
                                    tint = colors.panelBorder.copy(alpha = 0.5f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        // Info tooltip
                        AnimatedVisibility(visible = showGenreTooltip) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(colors.infoContainer, RoundedCornerShape(ComicShapes.Small))
                                    .comicBorder(colors.info, 1.dp, RoundedCornerShape(ComicShapes.Small))
                                    .padding(ComicSpacing.sm)
                            ) {
                                Text(
                                    text = "Each genre modifies the AI's rendering style, speech-bubbles, panel arrangement density, and standard camera angles automatically.",
                                    style = MaterialTheme.typography.bodySmall.copy(color = colors.info, fontWeight = FontWeight.Medium)
                                )
                            }
                        }

                        // 3x3 Grid (Compact, showing 3 columns, scrollable if there are more)
                        // Manual row containers to ensure stable, fully controlled Jetpack Compose layouts
                        Column(
                            verticalArrangement = Arrangement.spacedBy(ComicSpacing.xs),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            for (row in 0 until 3) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(ComicSpacing.xs)
                                ) {
                                    for (col in 0 until 3) {
                                        val index = row * 3 + col
                                        if (index < genres.size) {
                                            val genre = genres[index]
                                            val isSelected = selectedGenreId == genre.id
                                            
                                            // Selected scale transition
                                            val scaleTransition by animateFloatAsState(
                                                targetValue = if (isSelected) 1.06f else 1.0f,
                                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                                label = "genreScale"
                                            )

                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(72.dp)
                                                    .scale(scaleTransition)
                                                    .clip(RoundedCornerShape(ComicShapes.Medium))
                                                    .background(
                                                        Brush.verticalGradient(
                                                            colors = if (isSelected) {
                                                                listOf(colors.primary, colors.primaryVariant)
                                                            } else {
                                                                genre.colors
                                                            }
                                                        )
                                                    )
                                                    .border(
                                                        width = if (isSelected) 3.dp else 1.5.dp,
                                                        color = if (isSelected) colors.panelBorder else colors.panelBorder.copy(alpha = 0.3f),
                                                        shape = RoundedCornerShape(ComicShapes.Medium)
                                                    )
                                                    .clickable { selectedGenreId = genre.id }
                                                    .scaleOnPress(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                // Decorative background elements for selected genre
                                                if (isSelected) {
                                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                                        drawCircle(
                                                            color = Color.White.copy(alpha = 0.15f),
                                                            radius = size.width * 0.4f,
                                                            center = Offset(size.width * 0.8f, size.height * 0.2f)
                                                        )
                                                    }
                                                }

                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center
                                                ) {
                                                    Text(genre.emoji, fontSize = 24.sp)
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    Text(
                                                        text = genre.name,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = FontWeight.Black,
                                                            color = Color.White,
                                                            fontSize = 11.sp
                                                        )
                                                    )
                                                }

                                                // Top right checkmark circle
                                                if (isSelected) {
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .offset(x = (-4).dp, y = 4.dp)
                                                            .size(16.dp)
                                                            .background(Color.White, CircleShape),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Check,
                                                            contentDescription = null,
                                                            tint = colors.primary,
                                                            modifier = Modifier.size(10.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        // Sub-genre suggestions based on chosen genre
                        val activeGenre = genres.first { it.id == selectedGenreId }
                        Spacer(modifier = Modifier.height(ComicSpacing.xs))
                        
                        Text(
                            text = "🎭 Sub-genre Style: $selectedSubGenre",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black, color = colors.primary)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(ComicSpacing.xs)
                        ) {
                            activeGenre.subGenres.forEach { subGenre ->
                                val isSubSelected = selectedSubGenre == subGenre
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(ComicShapes.Full))
                                        .background(if (isSubSelected) colors.primary else colors.surfaceVariant)
                                        .border(
                                            width = 1.5.dp,
                                            color = if (isSubSelected) colors.panelBorder else colors.panelBorder.copy(alpha = 0.15f),
                                            shape = RoundedCornerShape(ComicShapes.Full)
                                        )
                                        .clickable { selectedSubGenre = subGenre }
                                        .scaleOnPress()
                                        .padding(horizontal = ComicSpacing.md, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = subGenre,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSubSelected) Color.White else colors.panelBorder
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // ==========================================
                // SECTION 4: ART STYLE SELECTOR
                // ==========================================
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(ComicSpacing.xs)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "🎨",
                                fontSize = 24.sp,
                                modifier = Modifier.padding(end = ComicSpacing.xs)
                            )
                            Text(
                                text = "ART STYLE SELECTOR",
                                style = ComicTypography.ComicFont.copy(fontSize = 18.sp, color = colors.primary)
                            )
                        }

                        // Horizontal Scroll of Style Preview Cards (140x100dp)
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(ComicSpacing.sm),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(artStyles) { style ->
                                val isSelected = selectedStyleId == style.id
                                val borderScale by animateFloatAsState(
                                    targetValue = if (isSelected) 1.05f else 1.0f,
                                    label = "styleBorderScale"
                                )

                                Box(
                                    modifier = Modifier
                                        .size(width = 160.dp, height = 110.dp)
                                        .scale(borderScale)
                                        .clip(RoundedCornerShape(ComicShapes.CardCorner))
                                        .background(colors.surface)
                                        .border(
                                            width = if (isSelected) 3.dp else 1.5.dp,
                                            color = if (isSelected) colors.primary else colors.panelBorder.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(ComicShapes.CardCorner)
                                        )
                                        .clickable { selectedStyleId = style.id }
                                        .scaleOnPress()
                                ) {
                                    Row(modifier = Modifier.fillMaxSize()) {
                                        // Left half: beautiful artistic gradient representation
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .weight(1f)
                                                .background(
                                                    Brush.verticalGradient(style.colors)
                                                )
                                                .drawBehind {
                                                    // Comic dot grid pattern
                                                    val dotSpacing = 8.dp.toPx()
                                                    for (x in 0..size.width.toInt() step dotSpacing.toInt()) {
                                                        for (y in 0..size.height.toInt() step dotSpacing.toInt()) {
                                                            drawCircle(
                                                                color = Color.White.copy(alpha = 0.15f),
                                                                radius = 1.2.dp.toPx(),
                                                                center = Offset(x.toFloat(), y.toFloat())
                                                            )
                                                        }
                                                    }
                                                }
                                        )

                                        // Right half: metadata details
                                        Column(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .weight(1.2f)
                                                .background(colors.surface)
                                                .padding(ComicSpacing.xs),
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column {
                                                Text(
                                                    text = style.name,
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontWeight = FontWeight.Black,
                                                        lineHeight = 14.sp
                                                    ),
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = style.description,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontSize = 8.sp,
                                                        lineHeight = 10.sp,
                                                        color = colors.panelBorder.copy(alpha = 0.6f)
                                                    ),
                                                    maxLines = 3,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            // Most popular tag
                                            if (style.isPopular) {
                                                Box(
                                                    modifier = Modifier
                                                        .background(colors.secondary, RoundedCornerShape(ComicShapes.ExtraSmall))
                                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                                ) {
                                                    Text(
                                                        text = "POPULAR",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 7.sp,
                                                            fontWeight = FontWeight.Black,
                                                            color = colors.onSecondary
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Top left checkmark overlay
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .offset(x = 6.dp, y = 6.dp)
                                                .size(16.dp)
                                                .background(colors.primary, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(10.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Style Details Expandable block
                        Spacer(modifier = Modifier.height(ComicSpacing.xs))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(ComicShapes.Medium))
                                .background(colors.surface)
                                .comicBorder(colors.panelBorder.copy(alpha = 0.2f), 1.dp, RoundedCornerShape(ComicShapes.Medium))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { isStyleDetailsExpanded = !isStyleDetailsExpanded }
                                    .padding(horizontal = ComicSpacing.md, vertical = ComicSpacing.sm),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("🔍 Style Showcase: ${activeStyle.name}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black))
                                }
                                Icon(
                                    imageVector = if (isStyleDetailsExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Show Details",
                                    tint = colors.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            AnimatedVisibility(visible = isStyleDetailsExpanded) {
                                Column(
                                    modifier = Modifier.padding(horizontal = ComicSpacing.md, vertical = ComicSpacing.sm),
                                    verticalArrangement = Arrangement.spacedBy(ComicSpacing.xs)
                                ) {
                                    Text(
                                        text = activeStyle.detailedExample,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic, color = colors.panelBorder.copy(alpha = 0.7f))
                                    )

                                    // Best For Chips
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(ComicSpacing.xs),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Best for: ", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                        activeStyle.bestFor.forEach { tag ->
                                            Box(
                                                modifier = Modifier
                                                    .background(colors.primary.copy(alpha = 0.1f), CircleShape)
                                                    .padding(horizontal = ComicSpacing.sm, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = tag,
                                                    style = MaterialTheme.typography.labelSmall.copy(color = colors.primary, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                                                )
                                            }
                                        }
                                    }

                                    // Complexity Star Rating Row
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text("Detail level: ", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                        for (i in 1..5) {
                                            val isFilled = i <= activeStyle.complexityStars
                                            Icon(
                                                imageVector = if (isFilled) Icons.Default.Star else Icons.Outlined.Star,
                                                contentDescription = null,
                                                tint = if (isFilled) colors.secondary else colors.panelBorder.copy(alpha = 0.15f),
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ==========================================
                // SECTION 5: ADVANCED SETTINGS PANEL
                // ==========================================
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(ComicShapes.CardCorner))
                            .background(colors.surface)
                            .comicBorder(colors.panelBorder, 2.dp, RoundedCornerShape(ComicShapes.CardCorner))
                    ) {
                        // Collapse Header (48dp height)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .clickable { isAdvancedExpanded = !isAdvancedExpanded }
                                .padding(horizontal = ComicSpacing.md),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("⚙️", fontSize = 20.sp)
                                Spacer(modifier = Modifier.width(ComicSpacing.sm))
                                Text(
                                    text = "Advanced Specifications",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black)
                                )
                            }
                            
                            Icon(
                                imageVector = if (isAdvancedExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = "Toggle Advanced Options",
                                tint = colors.primary
                            )
                        }

                        // Expanded Advanced Specifications
                        AnimatedVisibility(
                            visible = isAdvancedExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = ComicSpacing.md, vertical = ComicSpacing.sm),
                                verticalArrangement = Arrangement.spacedBy(ComicSpacing.md)
                            ) {
                                Divider(color = colors.panelBorder.copy(alpha = 0.1f))

                                // Grid of premium steppers/toggles (manual rows)
                                // Row 1: Pages and Panels count
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(ComicSpacing.md)
                                ) {
                                    // Stepper Pages
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Page Count", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black))
                                        Spacer(modifier = Modifier.height(ComicSpacing.xs))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(colors.surfaceVariant, RoundedCornerShape(ComicShapes.Medium))
                                                .comicBorder(colors.panelBorder.copy(alpha = 0.15f), 1.dp, RoundedCornerShape(ComicShapes.Medium))
                                                .padding(horizontal = ComicSpacing.sm, vertical = 6.dp)
                                        ) {
                                            IconButton(
                                                onClick = { if (totalPagesSetting > 1) totalPagesSetting-- },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(Icons.Default.Remove, contentDescription = "Less", tint = colors.panelBorder, modifier = Modifier.size(16.dp))
                                            }
                                            Text(
                                                text = "$totalPagesSetting pages",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black)
                                            )
                                            IconButton(
                                                onClick = { if (totalPagesSetting < 12) totalPagesSetting++ },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(Icons.Default.Add, contentDescription = "More", tint = colors.panelBorder, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }

                                    // Stepper Panels per page
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Panels per Page", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black))
                                        Spacer(modifier = Modifier.height(ComicSpacing.xs))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(colors.surfaceVariant, RoundedCornerShape(ComicShapes.Medium))
                                                .comicBorder(colors.panelBorder.copy(alpha = 0.15f), 1.dp, RoundedCornerShape(ComicShapes.Medium))
                                                .padding(horizontal = ComicSpacing.sm, vertical = 6.dp)
                                        ) {
                                            IconButton(
                                                onClick = { if (panelsPerPageSetting > 2) panelsPerPageSetting-- },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(Icons.Default.Remove, contentDescription = "Less", tint = colors.panelBorder, modifier = Modifier.size(16.dp))
                                            }
                                            Text(
                                                text = "$panelsPerPageSetting panels",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black)
                                            )
                                            IconButton(
                                                onClick = { if (panelsPerPageSetting < 9) panelsPerPageSetting++ },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(Icons.Default.Add, contentDescription = "More", tint = colors.panelBorder, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }

                                // Row 2: Target Audience Segmented Tabs
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text("Target Audience", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black))
                                    Spacer(modifier = Modifier.height(ComicSpacing.xs))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(colors.surfaceVariant, RoundedCornerShape(ComicShapes.Full))
                                            .comicBorder(colors.panelBorder.copy(alpha = 0.2f), 1.dp, RoundedCornerShape(ComicShapes.Full))
                                            .padding(4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        val options = listOf("Kids", "Teen", "Adult")
                                        options.forEach { option ->
                                            val isAudSelected = targetAudienceSetting == option
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(ComicShapes.Full))
                                                    .background(if (isAudSelected) colors.primary else Color.Transparent)
                                                    .clickable { targetAudienceSetting = option }
                                                    .padding(vertical = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = option,
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontWeight = FontWeight.Black,
                                                        color = if (isAudSelected) Color.White else colors.panelBorder
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }

                                // Row 3: Comic Tone Slider (Light vs Dark)
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Narrative Tone", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black))
                                        Text(
                                            text = if (toneSliderValue < 0.35f) "Light & Funny 🤣" else if (toneSliderValue < 0.7f) "Neutral Adventure 🧭" else "Dark & Intense 💀",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Black, color = colors.primary)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(ComicSpacing.xs))
                                    Slider(
                                        value = toneSliderValue,
                                        onValueChange = { toneSliderValue = it },
                                        colors = SliderDefaults.colors(
                                            thumbColor = colors.primary,
                                            activeTrackColor = colors.primary,
                                            inactiveTrackColor = colors.panelBorder.copy(alpha = 0.1f)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                // Row 4: Art Detail selection & Include Narration toggle
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(ComicSpacing.md)
                                ) {
                                    // Dropdown or segmented picker for Detail Setting
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Rendering Resolution", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black))
                                        Spacer(modifier = Modifier.height(ComicSpacing.xs))
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(ComicSpacing.xs)
                                        ) {
                                            val details = listOf("Low", "Standard", "High", "Ultra")
                                            details.forEach { detail ->
                                                val isDetSelected = artDetailSetting == detail
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(ComicShapes.Medium))
                                                        .background(if (isDetSelected) colors.primary else colors.surfaceVariant)
                                                        .clickable { artDetailSetting = detail }
                                                        .padding(horizontal = ComicSpacing.md, vertical = 6.dp)
                                                ) {
                                                    Text(
                                                        text = detail,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = FontWeight.Black,
                                                            color = if (isDetSelected) Color.White else colors.panelBorder
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Dropdown for Language
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Narrative Language", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black))
                                        Spacer(modifier = Modifier.height(ComicSpacing.xs))
                                        Box {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(colors.surfaceVariant, RoundedCornerShape(ComicShapes.Medium))
                                                    .comicBorder(colors.panelBorder.copy(alpha = 0.15f), 1.dp, RoundedCornerShape(ComicShapes.Medium))
                                                    .clickable { showLanguageDropdown = !showLanguageDropdown }
                                                    .padding(horizontal = ComicSpacing.sm, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(selectedLanguage, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = colors.panelBorder)
                                            }

                                            DropdownMenu(
                                                expanded = showLanguageDropdown,
                                                onDismissRequest = { showLanguageDropdown = false },
                                                modifier = Modifier.background(colors.surface)
                                            ) {
                                                languages.forEach { lang ->
                                                    DropdownMenuItem(
                                                        text = { Text(lang, fontWeight = FontWeight.Bold) },
                                                        onClick = {
                                                            selectedLanguage = lang
                                                            showLanguageDropdown = false
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Row 5: Include Narration & Auto-continue Toggles
                                Column(verticalArrangement = Arrangement.spacedBy(ComicSpacing.sm)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("Include Voice-over Narration", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black))
                                            Text("Enables panel audio synthesizers.", style = MaterialTheme.typography.bodySmall.copy(color = colors.panelBorder.copy(alpha = 0.5f)))
                                        }
                                        Switch(
                                            checked = includeNarrationSetting,
                                            onCheckedChange = { includeNarrationSetting = it },
                                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = colors.primary)
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("Auto-Continue to Review", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black))
                                            Text("Skips manual step checking workspace.", style = MaterialTheme.typography.bodySmall.copy(color = colors.panelBorder.copy(alpha = 0.5f)))
                                        }
                                        Switch(
                                            checked = autoContinueSetting,
                                            onCheckedChange = { autoContinueSetting = it },
                                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = colors.primary)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ==========================================
                // SECTION 6: REFERENCE IMAGES (OPTIONAL)
                // ==========================================
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(ComicShapes.CardCorner))
                            .background(colors.surface)
                            .comicBorder(colors.panelBorder, 2.dp, RoundedCornerShape(ComicShapes.CardCorner))
                            .padding(ComicSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(ComicSpacing.xs)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("📷", fontSize = 20.sp)
                            Spacer(modifier = Modifier.width(ComicSpacing.xs))
                            Text(
                                text = "Reference Images (Optional)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black)
                            )
                        }

                        Text(
                            text = "Add character faces or specific visual patterns to guide the AI's rendering network.",
                            style = MaterialTheme.typography.bodySmall.copy(color = colors.panelBorder.copy(alpha = 0.6f))
                        )

                        Spacer(modifier = Modifier.height(ComicSpacing.xs))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(ComicSpacing.sm)
                        ) {
                            // Button 1: Character Reference
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(64.dp)
                                    .clip(RoundedCornerShape(ComicShapes.Medium))
                                    .background(colors.surfaceVariant)
                                    .comicBorder(colors.panelBorder.copy(alpha = 0.15f), 1.dp, RoundedCornerShape(ComicShapes.Medium))
                                    .clickable {
                                        // Add a random gradient reference placeholder color
                                        characterReferenceImages.add(
                                            listOf(Color(0xFFE53935), Color(0xFF1E88E5), Color(0xFF8E24AA), Color(0xFF388E3C)).random()
                                        )
                                    }
                                    .scaleOnPress(),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Add, contentDescription = null, tint = colors.panelBorder)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Add Character", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black))
                                }
                            }

                            // Button 2: Style Reference
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(64.dp)
                                    .clip(RoundedCornerShape(ComicShapes.Medium))
                                    .background(colors.surfaceVariant)
                                    .comicBorder(colors.panelBorder.copy(alpha = 0.15f), 1.dp, RoundedCornerShape(ComicShapes.Medium))
                                    .clickable {
                                        styleReferenceImages.add(
                                            listOf(Color(0xFFFFB300), Color(0xFF00E5FF), Color(0xFFF57C00), Color(0xFFFF4081)).random()
                                        )
                                    }
                                    .scaleOnPress(),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Add, contentDescription = null, tint = colors.panelBorder)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Add Style Ref", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black))
                                }
                            }
                        }

                        // Thumbnail strips showing added references
                        if (characterReferenceImages.isNotEmpty() || styleReferenceImages.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(ComicSpacing.xs))
                            Text("Added References:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black))
                            
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(ComicSpacing.xs),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                itemsIndexed(characterReferenceImages) { index, color ->
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(ComicShapes.Small))
                                            .background(color)
                                            .border(1.5.dp, colors.panelBorder, RoundedCornerShape(ComicShapes.Small))
                                    ) {
                                        Text("👤", fontSize = 16.sp, modifier = Modifier.align(Alignment.Center))
                                        
                                        // Remove Button
                                        IconButton(
                                            onClick = { characterReferenceImages.removeAt(index) },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(16.dp)
                                                .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = "Remove", tint = Color.White, modifier = Modifier.size(10.dp))
                                        }
                                    }
                                }

                                itemsIndexed(styleReferenceImages) { index, color ->
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(ComicShapes.Small))
                                            .background(color)
                                            .border(1.5.dp, colors.panelBorder, RoundedCornerShape(ComicShapes.Small))
                                    ) {
                                        Text("🎨", fontSize = 16.sp, modifier = Modifier.align(Alignment.Center))
                                        
                                        // Remove Button
                                        IconButton(
                                            onClick = { styleReferenceImages.removeAt(index) },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(16.dp)
                                                .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = "Remove", tint = Color.White, modifier = Modifier.size(10.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ==========================================
                // SECTION 7: IDEA HISTORY
                // ==========================================
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(ComicShapes.CardCorner))
                            .background(colors.surface)
                            .comicBorder(colors.panelBorder.copy(alpha = 0.2f), 1.dp, RoundedCornerShape(ComicShapes.CardCorner))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { isHistoryExpanded = !isHistoryExpanded }
                                .padding(horizontal = ComicSpacing.md, vertical = ComicSpacing.sm),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("📋", fontSize = 18.sp)
                                Spacer(modifier = Modifier.width(ComicSpacing.sm))
                                Text(
                                    text = "Recent Ideas History (${recentIdeas.size})",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black)
                                )
                            }
                            Icon(
                                imageVector = if (isHistoryExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = "History Details",
                                tint = colors.panelBorder.copy(alpha = 0.5f),
                                modifier = Modifier.size(16.dp)
                                )
                        }

                        AnimatedVisibility(visible = isHistoryExpanded) {
                            Column(
                                modifier = Modifier.padding(horizontal = ComicSpacing.md, vertical = ComicSpacing.sm),
                                verticalArrangement = Arrangement.spacedBy(ComicSpacing.xs)
                            ) {
                                Divider(color = colors.panelBorder.copy(alpha = 0.1f))

                                recentIdeas.forEach { item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = ComicSpacing.xs),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.ideaText,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            
                                            Spacer(modifier = Modifier.height(2.dp))
                                            
                                            Row(horizontalArrangement = Arrangement.spacedBy(ComicSpacing.xs)) {
                                                Text(item.dateText, style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp, color = colors.panelBorder.copy(alpha = 0.4f)))
                                                Text("•", style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp, color = colors.panelBorder.copy(alpha = 0.4f)))
                                                Text("${item.genre} (${item.style})", style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp, color = colors.primary, fontWeight = FontWeight.Bold))
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(ComicSpacing.md))

                                        // Use again button
                                        Button(
                                            onClick = {
                                                ideaText = item.ideaText
                                                // Map genre & style if possible
                                                val mGenre = genres.firstOrNull { it.name.lowercase() == item.genre.lowercase() }
                                                if (mGenre != null) selectedGenreId = mGenre.id
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = colors.primaryVariant),
                                            contentPadding = PaddingValues(horizontal = ComicSpacing.sm, vertical = 2.dp),
                                            shape = RoundedCornerShape(ComicShapes.Small),
                                            modifier = Modifier.scaleOnPress()
                                        ) {
                                            Text("Use Again", style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontWeight = FontWeight.Black))
                                        }
                                    }
                                    Divider(color = colors.panelBorder.copy(alpha = 0.05f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // ==========================================
        // FLOATING GENERATE CONTROL & VALIDATION BAR
        // ==========================================
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, colors.background.copy(alpha = 0.95f), colors.background)
                    )
                )
                .padding(ComicSpacing.md)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            val genButtonColor = when (generationState) {
                "EMPTY" -> colors.panelBorder.copy(alpha = 0.2f)
                "SHORT" -> Color(0xFFFFEE58) // Yellow
                else -> colors.primary // Red
            }

            val genButtonTextColor = when (generationState) {
                "EMPTY" -> colors.panelBorder.copy(alpha = 0.4f)
                "SHORT" -> Color.Black
                else -> Color.White
            }

            val genButtonText = when (generationState) {
                "EMPTY" -> "Write your idea first"
                "SHORT" -> "Add more details for better results"
                "READY" -> "🚀 Generate My Comic!"
                else -> "Analyzing your idea..."
            }

            Button(
                onClick = {
                    if (generationState == "READY" || generationState == "SHORT") {
                        onGenerateClick(
                            ideaText,
                            selectedGenreId,
                            selectedSubGenre,
                            selectedStyleId,
                            totalPagesSetting,
                            panelsPerPageSetting,
                            targetAudienceSetting,
                            toneSliderValue,
                            artDetailSetting,
                            includeNarrationSetting,
                            autoContinueSetting,
                            selectedLanguage
                        )
                    }
                },
                enabled = generationState != "EMPTY" && generationState != "LOADING",
                colors = ButtonDefaults.buttonColors(containerColor = genButtonColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .comicBorder(colors.panelBorder, 2.5.dp, RoundedCornerShape(ComicShapes.CardCorner))
                    .scaleOnPress()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (generationState == "LOADING") {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(ComicSpacing.sm))
                    }
                    Text(
                        text = genButtonText,
                        style = ComicTypography.ComicFont.copy(
                            fontSize = 20.sp,
                            color = genButtonTextColor,
                            shadow = if (generationState == "READY") Shadow(Color.Black, Offset(2f, 2f), 1f) else null
                        )
                    )
                }
            }
        }

        // ==========================================
        // FLOATING TEMPLATE GALLERY FAB
        // ==========================================
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 80.dp, end = ComicSpacing.md)
        ) {
            FloatingActionButton(
                onClick = { showTemplateSheet = true },
                containerColor = colors.secondary,
                contentColor = colors.onSecondary,
                shape = CircleShape,
                modifier = Modifier
                    .comicBorder(colors.panelBorder, 2.dp, CircleShape)
                    .scaleOnPress()
                    .size(56.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Assignment,
                    contentDescription = "Use Template",
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        // ==========================================
        // TEMPLATE BOTTOM SHEET DIALOG
        // ==========================================
        if (showTemplateSheet) {
            ModalBottomSheet(
                onDismissRequest = { showTemplateSheet = false },
                sheetState = sheetState,
                containerColor = colors.surface,
                shape = RoundedCornerShape(topStart = ComicShapes.BottomSheetTop, topEnd = ComicShapes.BottomSheetTop),
                dragHandle = {
                    Box(
                        modifier = Modifier
                            .padding(vertical = ComicSpacing.sm)
                            .size(width = 40.dp, height = 5.dp)
                            .background(colors.panelBorder.copy(alpha = 0.2f), CircleShape)
                    )
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ComicSpacing.md, vertical = ComicSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(ComicSpacing.md)
                ) {
                    // Header title
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "🎨 TEMPLATE GALLERY",
                                style = ComicTypography.ComicFont.copy(fontSize = 22.sp, color = colors.primary)
                            )
                            Text(
                                text = "Select a curated comic template to pre-fill all setups.",
                                style = MaterialTheme.typography.bodySmall.copy(color = colors.panelBorder.copy(alpha = 0.5f))
                            )
                        }

                        IconButton(onClick = { showTemplateSheet = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close Sheet")
                        }
                    }

                    // Tab categories row (All, Featured, Sci-Fi, Fantasy, Comedy, Superhero)
                    val categories = listOf("All", "Sci-Fi", "Fantasy", "Comedy", "Superhero", "Horror")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(ComicSpacing.xs)
                    ) {
                        categories.forEach { cat ->
                            val isCatSelected = selectedTemplateCategory == cat
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(ComicShapes.Full))
                                    .background(if (isCatSelected) colors.primary else colors.surfaceVariant)
                                    .clickable { selectedTemplateCategory = cat }
                                    .padding(horizontal = ComicSpacing.md, vertical = 6.dp)
                            ) {
                                Text(
                                    text = cat,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Black,
                                        color = if (isCatSelected) Color.White else colors.panelBorder
                                    )
                                )
                            }
                        }
                    }

                    // Filtered template cards (showing 2 columns in visual grid)
                    val filteredTemplates = remember(selectedTemplateCategory) {
                        if (selectedTemplateCategory == "All") {
                            templates
                        } else {
                            templates.filter { it.genreId.equals(selectedTemplateCategory.replace("-", "").lowercase(), ignoreCase = true) }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 350.dp)
                    ) {
                        if (filteredTemplates.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("No templates found in this category yet!", fontWeight = FontWeight.Bold, color = colors.panelBorder.copy(alpha = 0.5f))
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                horizontalArrangement = Arrangement.spacedBy(ComicSpacing.sm),
                                verticalArrangement = Arrangement.spacedBy(ComicSpacing.sm),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(filteredTemplates) { template ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(140.dp)
                                            .clip(RoundedCornerShape(ComicShapes.CardCorner))
                                            .background(Brush.verticalGradient(template.colors))
                                            .comicBorder(colors.panelBorder, 2.dp, RoundedCornerShape(ComicShapes.CardCorner))
                                            .clickable {
                                                // Autofill standard elements!
                                                ideaText = template.ideaText
                                                selectedGenreId = template.genreId
                                                selectedSubGenre = template.subGenre
                                                selectedStyleId = template.styleId
                                                showTemplateSheet = false
                                            }
                                            .scaleOnPress()
                                    ) {
                                        // Artistic background mesh
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            drawCircle(Color.White.copy(alpha = 0.1f), radius = 28.dp.toPx(), center = Offset(size.width * 0.1f, size.height * 0.9f))
                                        }

                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(ComicSpacing.md),
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                // Custom Badge duration
                                                Box(
                                                    modifier = Modifier
                                                        .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(ComicShapes.Full))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = template.durationText,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 8.sp,
                                                            fontWeight = FontWeight.Black,
                                                            color = Color.White
                                                        )
                                                    )
                                                }
                                            }

                                            Column {
                                                Text(
                                                    text = template.title,
                                                    style = ComicTypography.ComicFont.copy(
                                                        fontSize = 18.sp,
                                                        color = Color.White,
                                                        shadow = Shadow(Color.Black, Offset(1.5f, 1.5f), 1f)
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = template.ideaText,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontSize = 9.sp,
                                                        color = Color.White.copy(alpha = 0.85f),
                                                        lineHeight = 11.sp
                                                    ),
                                                    maxLines = 3,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(ComicSpacing.md))
                }
            }
        }
    }
}

// ==========================================
// CUSTOM COMPONENT HELPER UTILITIES
// ==========================================

@Composable
fun ActionChip(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalComicColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(ComicShapes.Full))
            .background(if (isSelected) colors.primary else colors.surface)
            .border(
                width = 1.5.dp,
                color = if (isSelected) colors.panelBorder else colors.panelBorder.copy(alpha = 0.15f),
                shape = RoundedCornerShape(ComicShapes.Full)
            )
            .clickable { onClick() }
            .scaleOnPress()
            .padding(horizontal = ComicSpacing.md, vertical = 6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) Color.White else colors.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(ComicSpacing.xs))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) Color.White else colors.panelBorder
                )
            )
        }
    }
}
