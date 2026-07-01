package com.example

import android.os.Bundle
import android.widget.Toast
import android.app.Activity
import android.content.Context
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.ui.platform.LocalConfiguration
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.roundToInt
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import java.text.SimpleDateFormat
import java.util.*

// --- Comic App Domain Models ---
data class ComicModel(
    val id: String,
    val title: String,
    val prompt: String,
    val genre: String,
    val style: String,
    val layout: String,
    val date: String,
    val panels: List<PanelModel>,
    val status: String = "Completed",
    val progressPercent: Int = 100
)

data class PanelModel(
    val panelNumber: Int,
    val description: String,
    val actionBubble: String,
    val speechBubble: String,
    val gradientStart: Color,
    val gradientEnd: Color
)

enum class AppTab(val title: String, val icon: ImageVector) {
    Home("Home", Icons.Default.Home),
    MyComics("My Comics", Icons.Default.Book),
    Create("Create", Icons.Default.AddCircle),
    Settings("Settings", Icons.Default.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ComicCreatorTheme {
                ComicAppMainScreen()
            }
        }
    }
}

// --- Comic Theme Config ---
// Primary: #FF1744 (comic red)
// Secondary: #FFD600 (comic yellow)
// Background: #FAFAFA
val ComicRed = Color(0xFFFF1744)
val ComicYellow = Color(0xFFFFD600)
val ComicOrange = Color(0xFFFF6D00)
val ComicBlue = Color(0xFF2979FF)
val ComicPurple = Color(0xFFAA00FF)
val ComicDark = Color(0xFF1E1E1E)
val ComicBackground = Color(0xFFFAFAFA)
val BorderColor = Color(0xFF000000)

@Composable
fun ComicCreatorTheme(content: @Composable () -> Unit) {
    val colors = lightColorScheme(
        primary = ComicRed,
        secondary = ComicYellow,
        background = ComicBackground,
        surface = Color.White,
        onPrimary = Color.White,
        onSecondary = Color.Black,
        onBackground = ComicDark,
        onSurface = ComicDark
    )

    MaterialTheme(
        colorScheme = colors,
        typography = Typography(),
        content = content
    )
}

// --- Custom Comic Component Modifiers ---
@Composable
fun Modifier.comicBorder(
    width: Int = 3,
    color: Color = BorderColor,
    shape: RoundedCornerShape = RoundedCornerShape(12.dp)
): Modifier = this.border(width = width.dp, color = color, shape = shape)

@Composable
fun Modifier.comicShadow(
    offset: Int = 6,
    color: Color = BorderColor,
    shape: RoundedCornerShape = RoundedCornerShape(12.dp)
): Modifier = this
    .shadow(elevation = 0.dp, shape = shape)
    .background(color = color, shape = shape)
    .offset(x = (-offset).dp, y = (-offset).dp)

// --- Helper extension to map ComicModel to StoryboardPages for ExportScreen ---
fun ComicModel.toStoryboardPages(): Map<Int, List<StoryboardPanel>> {
    val pageSize = 4
    return panels.chunked(pageSize).mapIndexed { pageIndex, panelList ->
        pageIndex to panelList.mapIndexed { panelIndexInPage, panel ->
            StoryboardPanel(
                id = panel.panelNumber.toString() + "_" + pageIndex,
                panelNumber = panel.panelNumber,
                mood = if (panelIndexInPage == 0) "Establishing" else if (panel.actionBubble.isNotEmpty()) "Action" else "Dialog",
                description = panel.description,
                dialogue = panel.speechBubble,
                actionBubble = panel.actionBubble
            )
        }
    }.toMap()
}

// --- Main App Coordinator ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComicAppMainScreen() {
    var currentTab by rememberSaveable { mutableStateOf(AppTab.Home) }
    var selectedGenreForCreate by rememberSaveable { mutableStateOf("") }
    
    // Comic database state (In-Memory for simplicity and stability)
    val comicsList = remember {
        mutableStateListOf<ComicModel>(
            ComicModel(
                id = "1",
                title = "The Neon Titan",
                prompt = "A futuristic cyborg defender fighting giant shadow invaders under neon skyscrapers",
                genre = "Superhero",
                style = "Colorful Pop",
                layout = "4-Panel Grid",
                date = "Created Jun 29",
                panels = listOf(
                    PanelModel(1, "The skyscraper lights flicker as the sky turns dark.", "VROOM!", "Wait... what is that in the clouds?", Color(0xFF2979FF), Color(0xFFAA00FF)),
                    PanelModel(2, "A shadow beast emerges, crushing a billboard!", "CRASH!", "GRAAAWR!", Color(0xFFFF1744), Color(0xFFFF6D00)),
                    PanelModel(3, "Cyborg Jax steps out, charging his laser core.", "SHAZAM!", "This city is protected!", Color(0xFFFFD600), Color(0xFF2979FF)),
                    PanelModel(4, "Jax fires a neon blast, striking the monster!", "KABOOM!", "Mission accomplished!", Color(0xFF00E676), Color(0xFF2979FF))
                ),
                status = "Completed",
                progressPercent = 100
            ),
            ComicModel(
                id = "2",
                title = "Ronin of Old Edo",
                prompt = "A mysterious wandering samurai facing off against wind spirits on a wooden bridge",
                genre = "Manga",
                style = "Ink Sketch",
                layout = "3-Panel Strip",
                date = "Created Jun 28",
                panels = listOf(
                    PanelModel(1, "Strong winds howl as leaves fly across the screen.", "WHOOSH!", "A duel in the storm...", Color(0xFF1E1E1E), Color(0xFF757575)),
                    PanelModel(2, "The wind spirit laughs from the bridge railing.", "HIHIHI!", "You shall not pass!", Color(0xFF00E5FF), Color(0xFF1E1E1E)),
                    PanelModel(3, "With a single swift slash, the spirits disperse.", "SHING!", "My blade is swift.", Color(0xFF757575), Color(0xFFE0E0E0))
                ),
                status = "Completed",
                progressPercent = 100
            ),
            ComicModel(
                id = "3",
                title = "The Shadow Tiger's Awakening",
                prompt = "A young hero discovering their ancient spirit tiger connection in the Whispering Woods",
                genre = "Fantasy",
                style = "Watercolor",
                layout = "6 Panels",
                date = "Created Jun 30",
                panels = listOf(
                    PanelModel(1, "The golden sunlight filters through massive redwood branches.", "AHEM!", "This place is ancient...", Color(0xFFAA00FF), Color(0xFF2979FF)),
                    PanelModel(2, "Suddenly, glowing tiger marks appear on Alex's hand.", "WOAH!", "What is this light?", Color(0xFF2979FF), Color(0xFF00E5FF)),
                    PanelModel(3, "A giant translucent shadow tiger rises from the grass.", "ROAR!", "I have been waiting for you.", Color(0xFFAA00FF), Color(0xFFFF1744))
                ),
                status = "In Progress",
                progressPercent = 45
            )
        )
    }

    var activeViewComic by remember { mutableStateOf<ComicModel?>(null) }
    var activeExportComic by remember { mutableStateOf<ComicModel?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Settings States
    var isDarkTheme by rememberSaveable { mutableStateOf(false) }
    var strokeWidth by rememberSaveable { mutableStateOf(6f) }
    var authorName by rememberSaveable { mutableStateOf("Creator Prime") }
    var comicWatermark by rememberSaveable { mutableStateOf(true) }
    val snackbarHostState = remember { SnackbarHostState() }

    // --- Onboarding & Preferences Persistence ---
    val sharedPrefs = remember { context.getSharedPreferences("comic_creator_prefs", Context.MODE_PRIVATE) }
    var isOnboardingCompleted by remember {
        mutableStateOf(sharedPrefs.getBoolean("onboarding_completed", false))
    }
    var selectedPromptForCreate by rememberSaveable { mutableStateOf("") }
    var isSplashActive by rememberSaveable { mutableStateOf(true) }

    AnimatedContent(
        targetState = isSplashActive,
        transitionSpec = {
            fadeIn(animationSpec = tween(600)) togetherWith fadeOut(animationSpec = tween(600))
        },
        label = "splash_transition"
    ) { splashActive ->
        if (splashActive) {
            SplashScreen(onFinished = {
                isSplashActive = false
                ComicSoundPlayer.playSound(SoundType.WHOOSH)
            })
        } else {
            if (!isOnboardingCompleted) {
                OnboardingScreen(
                    onFinished = { ideaText ->
                        sharedPrefs.edit().putBoolean("onboarding_completed", true).apply()
                        isOnboardingCompleted = true
                        ComicSoundPlayer.playSound(SoundType.SUCCESS)
                        if (ideaText.isNotBlank()) {
                            selectedPromptForCreate = ideaText
                            currentTab = AppTab.Create
                        } else {
                            currentTab = AppTab.Home
                        }
                    },
                    onNavigateToSettings = {
                        sharedPrefs.edit().putBoolean("onboarding_completed", true).apply()
                        isOnboardingCompleted = true
                        ComicSoundPlayer.playSound(SoundType.SUCCESS)
                        currentTab = AppTab.Settings
                    }
                )
            } else {
                Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            if (currentTab == AppTab.Settings) {
                TopAppBar(
                    title = {
                        Text(
                            text = "⚙️ Settings",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp,
                            color = Color.White
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color(0xFF757575), // Grey for Settings
                        titleContentColor = Color.White
                    ),
                    actions = {
                        // Decorative comic stamp
                        Box(
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .rotate(-8f)
                                .background(ComicYellow, shape = RoundedCornerShape(4.dp))
                                .border(1.5.dp, Color.Black, RoundedCornerShape(4.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "CONFIG!",
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp,
                                color = ComicRed
                            )
                        }
                    }
                )
            } else if (currentTab != AppTab.Create && currentTab != AppTab.MyComics) {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "AI Comic Creator",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 22.sp,
                                fontFamily = FontFamily.SansSerif,
                                color = Color.White
                            )
                            Text(
                                text = "Turn ideas into comics",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = ComicYellow
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = ComicRed, // Red for Home
                        titleContentColor = Color.White
                    ),
                    actions = {
                        // Decorative comic stamp
                        Box(
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .rotate(-8f)
                                .background(ComicYellow, shape = RoundedCornerShape(4.dp))
                                .border(1.5.dp, Color.Black, RoundedCornerShape(4.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "POW!",
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp,
                                color = ComicRed
                            )
                        }
                    }
                )
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = ComicDark,
                tonalElevation = 8.dp,
                modifier = Modifier.border(width = 2.dp, color = BorderColor)
            ) {
                AppTab.values().forEach { tab ->
                    val selected = currentTab == tab
                    val iconColor = if (selected) ComicYellow else Color.White
                    val labelColor = if (selected) ComicYellow else Color.White.copy(alpha = 0.7f)

                    NavigationBarItem(
                        selected = selected,
                        onClick = { currentTab = tab },
                        icon = {
                            if (tab == AppTab.Create) {
                                // Highlighted main action button
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .background(
                                            color = if (selected) ComicYellow else ComicRed,
                                            shape = CircleShape
                                        )
                                        .border(2.dp, Color.Black, CircleShape)
                                        .padding(4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.title,
                                        tint = if (selected) ComicDark else Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.title,
                                    tint = iconColor
                                )
                            }
                        },
                        label = {
                            Text(
                                text = tab.title,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 11.sp,
                                color = labelColor
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = Color.Transparent
                        )
                    )
                }
            }
        },
        containerColor = if (isDarkTheme) Color(0xFF121212) else ComicBackground
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (activeExportComic != null) {
                ExportScreen(
                    storyboardPages = activeExportComic!!.toStoryboardPages(),
                    onBack = { activeExportComic = null }
                )
            } else {
                Crossfade(targetState = currentTab, label = "tabTransition") { tab ->
                    when (tab) {
                        AppTab.Home -> HomeScreen(
                            comicsList = comicsList,
                            onStartCreatingClick = {
                                selectedGenreForCreate = ""
                                currentTab = AppTab.Create
                            },
                            onQuickStartGenre = { genre ->
                                selectedGenreForCreate = genre
                                currentTab = AppTab.Create
                            },
                            onComicClick = { comic ->
                                activeViewComic = comic
                            }
                        )
                        AppTab.MyComics -> MyComicsScreen(
                            comicsList = comicsList,
                            onComicClick = { comic ->
                                activeViewComic = comic
                            },
                            onNavigateToCreate = {
                                selectedGenreForCreate = ""
                                currentTab = AppTab.Create
                            },
                            onExportComic = { comic ->
                                activeExportComic = comic
                            }
                        )
                        AppTab.Create -> IdeaInputScreen(
                            presetGenre = selectedGenreForCreate,
                            presetPrompt = selectedPromptForCreate,
                            onComicCreated = { newComic ->
                                comicsList.add(0, newComic)
                                selectedPromptForCreate = ""
                                currentTab = AppTab.MyComics
                                Toast.makeText(context, "Comic generated successfully!", Toast.LENGTH_SHORT).show()
                            },
                            onBackClick = {
                                selectedPromptForCreate = ""
                                currentTab = AppTab.Home
                            }
                        )
                        AppTab.Settings -> SettingsScreen(
                            isDarkTheme = isDarkTheme,
                            onDarkThemeChange = { isDarkTheme = it },
                            strokeWidth = strokeWidth,
                            onStrokeWidthChange = { strokeWidth = it },
                            authorName = authorName,
                            onAuthorNameChange = { authorName = it },
                            watermark = comicWatermark,
                            onWatermarkChange = { comicWatermark = it },
                            onShowSnackbar = { message ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(message)
                                }
                            }
                        )
                    }
                }
            }

            // --- Dialog to read/display a generated comic ---
            activeViewComic?.let { comic ->
                ComicReaderDialog(
                    comic = comic,
                    strokeWidth = strokeWidth,
                    authorName = authorName,
                    showWatermark = comicWatermark,
                    onDismiss = { activeViewComic = null }
                )
            }
        }
    }
}
}
}
}

// ==========================================
// SCREEN 1: HOME TAB
// ==========================================
@Composable
fun HomeScreen(
    comicsList: List<ComicModel>,
    onStartCreatingClick: () -> Unit,
    onQuickStartGenre: (String) -> Unit,
    onComicClick: (ComicModel) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp)
    ) {
        // Welcoming Accent / Comic Header Splash
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .comicShadow(offset = 6, shape = RoundedCornerShape(16.dp))
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(ComicRed, ComicOrange)
                        ),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .comicBorder(width = 3, shape = RoundedCornerShape(16.dp))
                    .clickable { onStartCreatingClick() }
                    .padding(20.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.Start
                ) {
                    Box(
                        modifier = Modifier
                            .rotate(-3f)
                            .background(ComicYellow, RoundedCornerShape(4.dp))
                            .border(1.5.dp, Color.Black, RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "NEW CO-PILOT",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = ComicDark
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    
                    Text(
                        text = "Create Comics with AI",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        lineHeight = 32.sp
                    )
                    Text(
                        text = "Turn your wild ideas, stories, and scripts into fully rendered comic strips in seconds.",
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.padding(top = 6.dp, bottom = 14.dp)
                    )

                    Button(
                        onClick = onStartCreatingClick,
                        colors = ButtonDefaults.buttonColors(containerColor = ComicYellow),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                        modifier = Modifier
                            .comicBorder(2, Color.Black, RoundedCornerShape(8.dp))
                            .shadow(2.dp, RoundedCornerShape(8.dp))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Start Creating",
                                color = ComicDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "Sparkles",
                                tint = ComicDark,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Quick-Start Genres Section
        item {
            Column {
                Text(
                    text = "Quick-Start Genres",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = ComicDark,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val genres = listOf(
                        Triple("Superhero", "💥", ComicYellow),
                        Triple("Manga", "🍥", Color(0xFFE1F5FE)),
                        Triple("Fantasy", "🔮", Color(0xFFF3E5F5))
                    )

                    genres.forEach { (name, emoji, color) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .comicShadow(offset = 4, shape = RoundedCornerShape(12.dp))
                                .background(color, shape = RoundedCornerShape(12.dp))
                                .comicBorder(width = 2, shape = RoundedCornerShape(12.dp))
                                .clickable { onQuickStartGenre(name) }
                                .padding(vertical = 16.dp, horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(emoji, fontSize = 28.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = ComicDark
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent Comics Section
        item {
            Text(
                text = "Recent Comics",
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = ComicDark,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }

        if (comicsList.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .comicShadow(offset = 4, shape = RoundedCornerShape(12.dp))
                        .background(Color.White, shape = RoundedCornerShape(12.dp))
                        .comicBorder(width = 2, shape = RoundedCornerShape(12.dp))
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("✏️", fontSize = 36.sp)
                        Text(
                            text = "No comics yet - tap Create to begin!",
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            color = Color.Gray
                        )
                    }
                }
            }
        } else {
            items(comicsList.take(3)) { comic ->
                ComicListItemCard(comic = comic, onClick = { onComicClick(comic) })
            }
        }
    }
}

// ==========================================
// SCREEN 2: MY COMICS TAB (LIBRARY)
// ==========================================

@Composable
fun SwipeToDeleteContainer(
    onDelete: () -> Unit,
    content: @Composable () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    val density = LocalDensity.current
    val swipeThreshold = with(density) { 150.dp.toPx() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        if (offsetX.value > swipeThreshold) {
                            coroutineScope.launch {
                                offsetX.animateTo(1000f, tween(300))
                                onDelete()
                                offsetX.snapTo(0f)
                            }
                        } else if (offsetX.value < -swipeThreshold) {
                            coroutineScope.launch {
                                offsetX.animateTo(-1000f, tween(300))
                                onDelete()
                                offsetX.snapTo(0f)
                            }
                        } else {
                            coroutineScope.launch {
                                offsetX.animateTo(0f, spring())
                            }
                        }
                    },
                    onDragCancel = {
                        coroutineScope.launch {
                            offsetX.animateTo(0f, spring())
                        }
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        coroutineScope.launch {
                            offsetX.snapTo(offsetX.value + dragAmount.x)
                        }
                    }
                )
            }
            .offset { IntOffset(offsetX.value.roundToInt(), 0) }
    ) {
        content()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryComicCard(
    comic: ComicModel,
    onClick: () -> Unit,
    onExport: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onEditTitle: () -> Unit,
    onRegenerateArt: () -> Unit
) {
    var showContextMenu by remember { mutableStateOf(false) }

    // Derive page and panel count dynamically
    val pageCount = comic.layout.filter { it.isDigit() }.toIntOrNull() ?: ((comic.panels.size + 3) / 4).coerceAtLeast(1)
    val panelCount = comic.panels.size

    // Determine genre gradient and emoji
    val gradient = when (comic.genre) {
        "Fantasy" -> Brush.verticalGradient(colors = listOf(ComicPurple, ComicBlue))
        "Superhero" -> Brush.verticalGradient(colors = listOf(ComicRed, ComicYellow))
        "Manga" -> Brush.verticalGradient(colors = listOf(ComicDark, Color.Gray))
        else -> Brush.verticalGradient(colors = listOf(ComicOrange, ComicYellow))
    }

    val genreEmoji = when (comic.genre) {
        "Fantasy" -> "✨"
        "Superhero" -> "🦸"
        "Manga" -> "⚔️"
        else -> "🐅"
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("comic_card_${comic.id}")
            .comicShadow(offset = 4, shape = RoundedCornerShape(12.dp))
            .background(Color.White, shape = RoundedCornerShape(12.dp))
            .comicBorder(width = 2, shape = RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = { showContextMenu = true }
            )
    ) {
        Column {
            // TOP: Image Thumbnail with genre gradient and overlay emoji
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .background(gradient),
                contentAlignment = Alignment.Center
            ) {
                // Large genre emoji centered
                Text(text = genreEmoji, fontSize = 48.sp)

                // Genre badge top-left overlay
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .background(Color.White, RoundedCornerShape(4.dp))
                        .border(1.dp, Color.Black, RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = comic.genre,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        color = ComicDark
                    )
                }
            }

            // Divider border between top and middle section
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(Color.Black)
            )

            // MIDDLE: Title, details, date
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = comic.title,
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp,
                    color = ComicDark,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.sp
                )

                Text(
                    text = "$pageCount pages • $panelCount panels",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Gray
                )

                Text(
                    text = comic.date,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.Gray
                )
            }

            // BOTTOM: Progress bar & Status text
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val progress = comic.progressPercent / 100f
                val statusColor = when (comic.status) {
                    "Completed" -> Color(0xFF2E7D32)
                    "In Progress" -> ComicOrange
                    else -> Color.Gray
                }

                // Thin progress bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .background(Color(0xFFEEEEEE), RoundedCornerShape(3.dp))
                        .border(0.5.dp, Color.LightGray, RoundedCornerShape(3.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress)
                            .background(statusColor, RoundedCornerShape(3.dp))
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = comic.status,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = statusColor
                    )
                    Text(
                        text = "${comic.progressPercent}%",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Gray
                    )
                }
            }
        }

        // DropdownMenu positioned at the card for Context Menu
        DropdownMenu(
            expanded = showContextMenu,
            onDismissRequest = { showContextMenu = false },
            modifier = Modifier
                .background(Color.White)
                .border(2.dp, Color.Black, RoundedCornerShape(8.dp))
        ) {
            DropdownMenuItem(
                text = { Text("👁️ Open & Read", fontWeight = FontWeight.Bold, color = ComicDark) },
                onClick = {
                    showContextMenu = false
                    onClick()
                }
            )
            DropdownMenuItem(
                text = { Text("✏️ Edit Comic", fontWeight = FontWeight.Bold, color = ComicDark) },
                onClick = {
                    showContextMenu = false
                    onEditTitle()
                }
            )
            DropdownMenuItem(
                text = { Text("🎨 Regenerate Art", fontWeight = FontWeight.Bold, color = ComicDark) },
                onClick = {
                    showContextMenu = false
                    onRegenerateArt()
                }
            )
            DropdownMenuItem(
                text = { Text("📤 Export", fontWeight = FontWeight.Bold, color = ComicDark) },
                onClick = {
                    showContextMenu = false
                    onExport()
                }
            )
            DropdownMenuItem(
                text = { Text("📋 Duplicate", fontWeight = FontWeight.Bold, color = ComicDark) },
                onClick = {
                    showContextMenu = false
                    onDuplicate()
                }
            )
            HorizontalDivider(color = Color.Black, thickness = 1.dp)
            DropdownMenuItem(
                text = { Text("🗑️ Delete", fontWeight = FontWeight.Black, color = ComicRed) },
                onClick = {
                    showContextMenu = false
                    onDelete()
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyComicsScreen(
    comicsList: MutableList<ComicModel>,
    onComicClick: (ComicModel) -> Unit,
    onNavigateToCreate: () -> Unit,
    onExportComic: (ComicModel) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // Search and filter states
    var isSearchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") } // "All", "In Progress", "Completed", "Draft"
    var selectedSortOption by remember { mutableStateOf("Newest First") } // "Newest First", "Oldest First", "Title A-Z", "Most Pages"

    // Sort Bottom Sheet state
    var showSortBottomSheet by remember { mutableStateOf(false) }

    // Dialog state for renaming (Edit Comic)
    var renamingComic by remember { mutableStateOf<ComicModel?>(null) }
    var renameNewTitle by remember { mutableStateOf("") }

    // SnackBar undo tracking
    var recentlyDeletedComic by remember { mutableStateOf<ComicModel?>(null) }
    var recentlyDeletedIndex by remember { mutableStateOf(-1) }

    // Filter and Sort application
    val processedComics = remember(comicsList, searchQuery, selectedFilter, selectedSortOption) {
        var result = comicsList.toList()

        // Apply Search
        if (searchQuery.isNotBlank()) {
            result = result.filter {
                it.title.contains(searchQuery, ignoreCase = true) ||
                it.prompt.contains(searchQuery, ignoreCase = true) ||
                it.genre.contains(searchQuery, ignoreCase = true)
            }
        }

        // Apply Status Filter
        if (selectedFilter != "All") {
            result = result.filter { it.status.equals(selectedFilter, ignoreCase = true) }
        }

        // Apply Sort
        result = when (selectedSortOption) {
            "Newest First" -> result // Default list order
            "Oldest First" -> result.reversed()
            "Title A-Z" -> result.sortedBy { it.title.lowercase() }
            "Most Pages" -> result.sortedByDescending { 
                // parse number of pages from layout string or panels size
                val pages = it.layout.filter { c -> c.isDigit() }.toIntOrNull() ?: (it.panels.size + 3) / 4
                pages
            }
            else -> result
        }

        result
    }

    // Dynamic Stats calculation
    val totalComicsCount = comicsList.size
    val completedCount = comicsList.count { it.status.equals("Completed", ignoreCase = true) }
    val inProgressCount = comicsList.count { it.status.equals("In Progress", ignoreCase = true) }

    // Trigger grid entry animation trigger
    var isAnimated by remember { mutableStateOf(false) }
    LaunchedEffect(processedComics) {
        isAnimated = false
        delay(50)
        isAnimated = true
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "📚 My Comics",
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        fontSize = 20.sp
                    )
                },
                actions = {
                    IconButton(onClick = { isSearchActive = !isSearchActive }) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = if (isSearchActive) ComicYellow else Color.White
                        )
                    }
                    IconButton(onClick = { showSortBottomSheet = true }) {
                        Icon(
                            imageVector = Icons.Default.GridView,
                            contentDescription = "Sort",
                            tint = Color.White
                        )
                    }
                    IconButton(onClick = { 
                        selectedFilter = when (selectedFilter) {
                            "All" -> "In Progress"
                            "In Progress" -> "Completed"
                            "Completed" -> "Draft"
                            else -> "All"
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = "Filter",
                            tint = if (selectedFilter != "All") ComicYellow else Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ComicRed),
                modifier = Modifier.border(1.5.dp, Color.Black)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToCreate,
                containerColor = ComicRed,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier
                    .border(2.dp, Color.Black, CircleShape)
                    .size(56.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Create Comic",
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        containerColor = Color(0xFFFAFAFA)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Collapsible Search Bar
            AnimatedVisibility(
                visible = isSearchActive,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search title, prompt, or genre...", color = Color.Gray) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search Icon") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = ComicRed,
                        unfocusedBorderColor = Color.Black,
                        focusedLabelColor = ComicRed
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .comicBorder(width = 2, shape = RoundedCornerShape(8.dp)),
                    shape = RoundedCornerShape(8.dp)
                )
            }

            // 2. Filters Row Below Search
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("All", "In Progress", "Completed", "Draft").forEach { filter ->
                    val isSelected = selectedFilter == filter
                    Box(
                        modifier = Modifier
                            .background(
                                color = if (isSelected) ComicYellow else Color.White,
                                shape = RoundedCornerShape(20.dp)
                            )
                            .border(
                                width = if (isSelected) 2.dp else 1.5.dp,
                                color = if (isSelected) ComicRed else Color.Black,
                                shape = RoundedCornerShape(20.dp)
                            )
                            .clickable { selectedFilter = filter }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = filter,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = ComicDark
                        )
                    }
                }
            }

            // 3. Stats Summary Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Total card (blue)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .comicShadow(offset = 3, shape = RoundedCornerShape(8.dp))
                        .background(ComicBlue.copy(alpha = 0.12f), shape = RoundedCornerShape(8.dp))
                        .comicBorder(width = 2, shape = RoundedCornerShape(8.dp))
                        .padding(8.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("📚", fontSize = 18.sp)
                        Column {
                            Text(
                                text = totalComicsCount.toString(),
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp,
                                color = ComicDark
                            )
                            Text(
                                text = "Total Comics",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Gray
                            )
                        }
                    }
                }

                // Completed Card (green)
                Box(
                    modifier = Modifier
                        .weight(1.1f)
                        .comicShadow(offset = 3, shape = RoundedCornerShape(8.dp))
                        .background(Color(0xFFE8F5E9), shape = RoundedCornerShape(8.dp))
                        .comicBorder(width = 2, shape = RoundedCornerShape(8.dp))
                        .padding(8.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("✅", fontSize = 18.sp)
                        Column {
                            Text(
                                text = completedCount.toString(),
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp,
                                color = Color(0xFF2E7D32)
                            )
                            Text(
                                text = "Completed",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Gray
                            )
                        }
                    }
                }

                // In Progress Card (orange)
                Box(
                    modifier = Modifier
                        .weight(1.1f)
                        .comicShadow(offset = 3, shape = RoundedCornerShape(8.dp))
                        .background(ComicOrange.copy(alpha = 0.12f), shape = RoundedCornerShape(8.dp))
                        .comicBorder(width = 2, shape = RoundedCornerShape(8.dp))
                        .padding(8.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("⚡", fontSize = 18.sp)
                        Column {
                            Text(
                                text = inProgressCount.toString(),
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp,
                                color = ComicOrange
                            )
                            Text(
                                text = "In Progress",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Gray
                            )
                        }
                    }
                }
            }

            // 4. Comics Grid Content or Empty State
            if (processedComics.isEmpty()) {
                // Empty state block
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .comicShadow(offset = 5, shape = RoundedCornerShape(12.dp))
                        .background(Color.White, shape = RoundedCornerShape(12.dp))
                        .comicBorder(width = 2, shape = RoundedCornerShape(12.dp))
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .background(ComicYellow, CircleShape)
                                .border(2.dp, Color.Black, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("🎨", fontSize = 36.sp)
                        }

                        Text(
                            text = "No comics yet!",
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            color = ComicDark
                        )

                        Text(
                            text = "Start creating your first AI-powered comic strip right now",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Gray,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        Button(
                            onClick = onNavigateToCreate,
                            colors = ButtonDefaults.buttonColors(containerColor = ComicRed),
                            border = BorderStroke(2.dp, Color.Black),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .comicShadow(offset = 3, shape = RoundedCornerShape(10.dp))
                        ) {
                            Text(
                                text = "Create First Comic",
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    itemsIndexed(processedComics) { index, comic ->
                        AnimatedVisibility(
                            visible = isAnimated,
                            enter = fadeIn(animationSpec = tween(durationMillis = 400, delayMillis = index * 60)) +
                                    slideInVertically(animationSpec = tween(durationMillis = 400, delayMillis = index * 60)) { it / 4 },
                            exit = fadeOut()
                        ) {
                            SwipeToDeleteContainer(
                                onDelete = {
                                    val originalIndex = comicsList.indexOf(comic)
                                    if (originalIndex != -1) {
                                        recentlyDeletedComic = comic
                                        recentlyDeletedIndex = originalIndex
                                        comicsList.removeAt(originalIndex)
                                        
                                        coroutineScope.launch {
                                            val result = snackbarHostState.showSnackbar(
                                                message = "Deleted \"${comic.title}\"",
                                                actionLabel = "Undo",
                                                duration = SnackbarDuration.Short
                                            )
                                            if (result == SnackbarResult.ActionPerformed) {
                                                recentlyDeletedComic?.let { restored ->
                                                    comicsList.add(recentlyDeletedIndex.coerceIn(0, comicsList.size), restored)
                                                }
                                                recentlyDeletedComic = null
                                            }
                                        }
                                    }
                                }
                            ) {
                                LibraryComicCard(
                                    comic = comic,
                                    onClick = { onComicClick(comic) },
                                    onExport = { onExportComic(comic) },
                                    onDuplicate = {
                                        val duplicate = comic.copy(
                                            id = java.util.UUID.randomUUID().toString(),
                                            title = "${comic.title} (Copy)",
                                            date = "Created " + SimpleDateFormat("MMM dd", Locale.getDefault()).format(Date())
                                        )
                                        comicsList.add(0, duplicate)
                                        Toast.makeText(context, "Duplicated comic! 📋", Toast.LENGTH_SHORT).show()
                                    },
                                    onDelete = {
                                        val originalIndex = comicsList.indexOf(comic)
                                        if (originalIndex != -1) {
                                            recentlyDeletedComic = comic
                                            recentlyDeletedIndex = originalIndex
                                            comicsList.removeAt(originalIndex)
                                            coroutineScope.launch {
                                                val result = snackbarHostState.showSnackbar(
                                                    message = "Deleted \"${comic.title}\"",
                                                    actionLabel = "Undo",
                                                    duration = SnackbarDuration.Short
                                                )
                                                if (result == SnackbarResult.ActionPerformed) {
                                                    recentlyDeletedComic?.let { restored ->
                                                        comicsList.add(recentlyDeletedIndex.coerceIn(0, comicsList.size), restored)
                                                    }
                                                    recentlyDeletedComic = null
                                                }
                                            }
                                        }
                                    },
                                    onEditTitle = {
                                        renameNewTitle = comic.title
                                        renamingComic = comic
                                    },
                                    onRegenerateArt = {
                                        val randomColors = listOf(
                                            Color(0xFFFF1744), Color(0xFFFFD600), Color(0xFFFF6D00),
                                            Color(0xFF2979FF), Color(0xFFAA00FF), Color(0xFF00E676),
                                            Color(0xFF00E5FF), Color(0xFFE0E0E0), Color(0xFF1E1E1E)
                                        )
                                        val updatedPanels = comic.panels.map { panel ->
                                            panel.copy(
                                                gradientStart = randomColors.random(),
                                                gradientEnd = randomColors.random()
                                            )
                                        }
                                        val originalIndex = comicsList.indexOf(comic)
                                        if (originalIndex != -1) {
                                            comicsList[originalIndex] = comic.copy(panels = updatedPanels)
                                            Toast.makeText(context, "AI art regenerated for \"${comic.title}\"! 🎨⚡", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Title Rename Dialog (Edit Comic)
        renamingComic?.let { comic ->
            AlertDialog(
                onDismissRequest = { renamingComic = null },
                title = { Text("✏️ Edit Comic Title", fontWeight = FontWeight.Black) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Rename the title of your comic strip:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Gray)
                        OutlinedTextField(
                            value = renameNewTitle,
                            onValueChange = { renameNewTitle = it },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ComicRed,
                                unfocusedBorderColor = Color.Black
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (renameNewTitle.isNotBlank()) {
                                val idx = comicsList.indexOf(comic)
                                if (idx != -1) {
                                    comicsList[idx] = comic.copy(title = renameNewTitle)
                                    Toast.makeText(context, "Comic renamed! ✏️", Toast.LENGTH_SHORT).show()
                                }
                            }
                            renamingComic = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ComicRed),
                        border = BorderStroke(1.5.dp, Color.Black)
                    ) {
                        Text("Save", fontWeight = FontWeight.Black, color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { renamingComic = null }) {
                        Text("Cancel", fontWeight = FontWeight.Bold, color = Color.Gray)
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.border(2.dp, Color.Black, RoundedCornerShape(12.dp))
            )
        }

        // Sort Dialog (Simulated Bottom Sheet)
        if (showSortBottomSheet) {
            Dialog(onDismissRequest = { showSortBottomSheet = false }) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .comicShadow(offset = 4, shape = RoundedCornerShape(16.dp))
                        .comicBorder(2, Color.Black, RoundedCornerShape(16.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "⊞ Sort By",
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp,
                            color = ComicDark
                        )

                        HorizontalDivider(color = Color.Black, thickness = 1.5.dp)

                        listOf("Newest First", "Oldest First", "Title A-Z", "Most Pages").forEach { option ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedSortOption = option }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                RadioButton(
                                    selected = selectedSortOption == option,
                                    onClick = { selectedSortOption = option },
                                    colors = RadioButtonDefaults.colors(selectedColor = ComicRed)
                                )
                                Text(
                                    text = option,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = ComicDark
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Button(
                            onClick = { showSortBottomSheet = false },
                            colors = ButtonDefaults.buttonColors(containerColor = ComicYellow),
                            border = BorderStroke(2.dp, Color.Black),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Text("Apply", color = ComicDark, fontWeight = FontWeight.Black, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// SCREEN 3: CREATE COMIC TAB (IDEA INPUT SCREEN)
// ==========================================
data class StyleOption(val name: String, val emoji: String)

@Composable
fun StyleCard(
    style: StyleOption,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderStroke = if (selected) {
        BorderStroke(2.5.dp, ComicRed)
    } else {
        BorderStroke(1.dp, Color.LightGray)
    }
    
    val backgroundColor = if (selected) {
        ComicRed.copy(alpha = 0.05f)
    } else {
        Color.White
    }

    Card(
        onClick = onClick,
        modifier = modifier
            .height(72.dp)
            .testTag("style_card_${style.name.lowercase().replace(" ", "_")}"),
        shape = RoundedCornerShape(12.dp),
        border = borderStroke,
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (selected) 3.dp else 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(style.emoji, fontSize = 24.sp)
            Text(
                text = style.name,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 14.sp,
                color = ComicDark
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IdeaInputScreen(
    presetGenre: String,
    presetPrompt: String = "",
    onComicCreated: (ComicModel) -> Unit,
    onBackClick: () -> Unit
) {
    var ideaText by rememberSaveable { mutableStateOf("") }
    var selectedGenre by rememberSaveable { mutableStateOf("Superhero") }
    var selectedStyle by rememberSaveable { mutableStateOf("") }
    var pageCount by rememberSaveable { mutableStateOf(4) }

    // Preset selected genre if passed from Quick Start
    LaunchedEffect(presetGenre) {
        if (presetGenre.isNotEmpty()) {
            selectedGenre = presetGenre
        }
    }

    // Preset prompt if passed from Onboarding
    LaunchedEffect(presetPrompt) {
        if (presetPrompt.isNotEmpty()) {
            ideaText = presetPrompt
        }
    }

    // AI Generation Animation overlay state
    var isGenerating by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    // Trigger AI Comic Creator Simulation
    fun triggerGeneration() {
        if (ideaText.isBlank() || selectedGenre.isEmpty() || selectedStyle.isEmpty()) return
        isGenerating = true
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "Your Comic Idea",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp,
                            color = Color.White
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("back_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color(0xFF6200EE), // Deep Purple for Create/Idea Input
                        titleContentColor = Color.White
                    )
                )
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                // Bottom sticky button
                val isReady = ideaText.isNotBlank() && selectedGenre.isNotEmpty() && selectedStyle.isNotEmpty()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .border(BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.5f)))
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = {
                            if (isReady) {
                                triggerGeneration()
                            } else {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Fill in your idea, genre and style!")
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("generate_comic_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isReady) ComicRed else Color.LightGray,
                            contentColor = if (isReady) Color.White else Color.DarkGray
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "🚀 Generate My Comic with AI",
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp
                        )
                    }
                }
            },
            containerColor = ComicBackground
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 2. Large text input card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "💡 Describe your comic idea",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = ComicDark
                        )
                        
                        OutlinedTextField(
                            value = ideaText,
                            onValueChange = {
                                if (it.length <= 500) {
                                    ideaText = it
                                }
                            },
                            placeholder = {
                                Text(
                                    text = "Example: A shy teenager discovers they can talk to animals and must save their city from a villain who wants to silence all creatures...",
                                    fontSize = 14.sp,
                                    color = Color.Gray
                                )
                            },
                            minLines = 5,
                            maxLines = 6,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White,
                                focusedBorderColor = ComicRed,
                                unfocusedBorderColor = Color.LightGray
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("idea_input_field"),
                            shape = RoundedCornerShape(12.dp)
                        )
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // AI Suggest button
                            OutlinedButton(
                                onClick = {
                                    val suggestions = listOf(
                                        "A retired superhero who opens a bakery but has to secretly use their heat vision to bake bread and fight crime.",
                                        "A tiny spider who wants to be a famous web designer, but struggles with human computer keyboards.",
                                        "An ancient wizard who accidentally gets teleported to a modern high school and has to pass chemistry without using real magic.",
                                        "A detective who can travel 10 seconds back in time, trying to solve the mystery of who stole the last slice of pizza.",
                                        "A plant on an office desk that secretly orchestrates a corporate takeover to get more sunlight.",
                                        "A time-traveling historian who gets stuck in the dinosaur era and starts a campfire cooking show.",
                                        "A shadow that decides to leave its person to pursue a solo career as a modern dancer.",
                                        "A group of street cats who form a secret jazz band to protect their alley from a developer's bulldogs."
                                    )
                                    var nextSuggestion = suggestions.random()
                                    while (nextSuggestion == ideaText && suggestions.size > 1) {
                                        nextSuggestion = suggestions.random()
                                    }
                                    ideaText = nextSuggestion
                                },
                                border = BorderStroke(1.5.dp, ComicRed),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ComicRed),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("ai_suggest_button")
                            ) {
                                Text("✨ AI Suggest Idea", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            
                            // Character Counter
                            Text(
                                text = "${ideaText.length}/500",
                                fontSize = 12.sp,
                                color = Color.Gray,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // 3. Genre Selection Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "📚 Choose Genre",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = ComicDark
                        )
                        
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val genresList = listOf("Superhero", "Manga", "Fantasy", "Sci-Fi", "Horror", "Comedy", "Romance", "Thriller")
                            genresList.forEach { genre ->
                                val selected = selectedGenre == genre
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedGenre = genre },
                                    label = { Text(genre, fontWeight = FontWeight.Bold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ComicRed,
                                        selectedLabelColor = Color.White,
                                        containerColor = Color.White,
                                        labelColor = ComicDark
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = Color.LightGray,
                                        selectedBorderColor = ComicRed,
                                        borderWidth = 1.dp,
                                        selectedBorderWidth = 1.5.dp
                                    ),
                                    modifier = Modifier.testTag("genre_chip_${genre.lowercase()}")
                                )
                            }
                        }
                    }
                }

                // 4. Art Style Selection Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "🎨 Art Style",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = ComicDark
                        )
                        
                        val stylesList = listOf(
                            StyleOption("Manga", "⚔️"),
                            StyleOption("American Comic", "🦸"),
                            StyleOption("Webtoon", "📱"),
                            StyleOption("Noir", "🎭"),
                            StyleOption("Watercolor", "🎨"),
                            StyleOption("Pixel Art", "👾")
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (i in stylesList.indices step 2) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val left = stylesList[i]
                                    val right = stylesList.getOrNull(i + 1)
                                    
                                    StyleCard(
                                        style = left,
                                        selected = selectedStyle == left.name,
                                        onClick = { selectedStyle = left.name },
                                        modifier = Modifier.weight(1f)
                                    )
                                    
                                    if (right != null) {
                                        StyleCard(
                                            style = right,
                                            selected = selectedStyle == right.name,
                                            onClick = { selectedStyle = right.name },
                                            modifier = Modifier.weight(1f)
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Pages Slider Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "📄 Pages: $pageCount",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = ComicDark
                        )
                        
                        Slider(
                            value = pageCount.toFloat(),
                            onValueChange = { pageCount = it.toInt() },
                            valueRange = 1f..12f,
                            steps = 10,
                            colors = SliderDefaults.colors(
                                thumbColor = ComicRed,
                                activeTrackColor = ComicRed,
                                inactiveTrackColor = Color.LightGray
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pages_slider")
                        )
                    }
                }
            }
        }

        // --- Workflow Progress Screen Overlay ---
        if (isGenerating) {
            WorkflowProgressScreen(
                ideaText = ideaText,
                selectedGenre = selectedGenre,
                selectedStyle = selectedStyle,
                pageCount = pageCount,
                onComicGenerated = { newComic ->
                    isGenerating = false
                    onComicCreated(newComic)
                },
                onDismiss = {
                    isGenerating = false
                }
            )
        }
    }
}

// ==========================================
// SCREEN 4: SETTINGS SCREEN
// ==========================================
@Composable
fun SettingsScreen(
    isDarkTheme: Boolean,
    onDarkThemeChange: (Boolean) -> Unit,
    strokeWidth: Float,
    onStrokeWidthChange: (Float) -> Unit,
    authorName: String,
    onAuthorNameChange: (String) -> Unit,
    watermark: Boolean,
    onWatermarkChange: (Boolean) -> Unit,
    onShowSnackbar: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // --- State declarations for newly added settings ---
    var openAiKey by rememberSaveable { mutableStateOf("") }
    var stabilityKey by rememberSaveable { mutableStateOf("") }
    var isOpenAiVisible by rememberSaveable { mutableStateOf(false) }
    var isStabilityVisible by rememberSaveable { mutableStateOf(false) }

    var qualityValue by rememberSaveable { mutableStateOf(1f) }
    var selectedSize by rememberSaveable { mutableStateOf("768x768") }
    var useGpt4 by rememberSaveable { mutableStateOf(true) }
    var maxRetries by rememberSaveable { mutableStateOf(2) }

    var selectedGenre by rememberSaveable { mutableStateOf("Fantasy") }
    var selectedStyle by rememberSaveable { mutableStateOf("Manga") }
    var defaultPages by rememberSaveable { mutableStateOf(4) }
    var autoSave by rememberSaveable { mutableStateOf(true) }
    var autoReview by rememberSaveable { mutableStateOf(true) }

    var selectedThemeOption by rememberSaveable { mutableStateOf(if (isDarkTheme) "Dark" else "Light") }
    var selectedAccentColor by rememberSaveable { mutableStateOf(0) }
    var selectedFontSize by rememberSaveable { mutableStateOf("Medium") }

    var showClearCacheDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // --- 2. API CONFIGURATION SECTION ---
        SettingsCategoryCard(title = "AI Configuration", icon = "🔑") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ComicYellow.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                    .border(1.5.dp, ComicYellow, RoundedCornerShape(8.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("⚠️", fontSize = 20.sp, modifier = Modifier.padding(end = 8.dp))
                Text(
                    text = "Add your API keys to enable AI generation",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = ComicDark
                )
            }

            // OpenAI row
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val isOpenAiConnected = openAiKey.isNotEmpty()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "OpenAI API Key (GPT-4)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = if (isOpenAiConnected) "🟢 Connected" else "🔴 Not Set",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isOpenAiConnected) Color(0xFF00C853) else Color.Red
                    )
                }

                OutlinedTextField(
                    value = openAiKey,
                    onValueChange = { openAiKey = it },
                    placeholder = { Text("sk-••••••••••••••••") },
                    singleLine = true,
                    visualTransformation = if (isOpenAiVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { isOpenAiVisible = !isOpenAiVisible }) {
                            Icon(
                                imageVector = if (isOpenAiVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle Visibility"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ComicRed,
                        unfocusedBorderColor = Color.Black,
                        focusedLabelColor = ComicRed
                    )
                )

                Text(
                    text = "Get API Key →",
                    color = ComicBlue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                    modifier = Modifier
                        .clickable {
                            Toast.makeText(context, "Redirecting to OpenAI platform...", Toast.LENGTH_SHORT).show()
                        }
                )
            }

            HorizontalDivider(color = Color.LightGray, thickness = 1.dp)

            // Stability row
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val isStabilityConnected = stabilityKey.isNotEmpty()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Stability AI Key (Image Generation)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = if (isStabilityConnected) "🟢 Connected" else "🔴 Not Set",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isStabilityConnected) Color(0xFF00C853) else Color.Red
                    )
                }

                OutlinedTextField(
                    value = stabilityKey,
                    onValueChange = { stabilityKey = it },
                    placeholder = { Text("sk-••••••••••••••••") },
                    singleLine = true,
                    visualTransformation = if (isStabilityVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { isStabilityVisible = !isStabilityVisible }) {
                            Icon(
                                imageVector = if (isStabilityVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle Visibility"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ComicRed,
                        unfocusedBorderColor = Color.Black,
                        focusedLabelColor = ComicRed
                    )
                )

                Text(
                    text = "Get API Key →",
                    color = ComicBlue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                    modifier = Modifier
                        .clickable {
                            Toast.makeText(context, "Redirecting to Stability AI platform...", Toast.LENGTH_SHORT).show()
                        }
                )
            }

            HorizontalDivider(color = Color.LightGray, thickness = 1.dp)

            var isTestingConnections by remember { mutableStateOf(false) }
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = {
                        isTestingConnections = true
                        scope.launch {
                            kotlinx.coroutines.delay(1000)
                            isTestingConnections = false
                            val openAiStatus = if (openAiKey.isNotEmpty()) "OpenAI: 🟢 Connected" else "OpenAI: 🔴 Not Set"
                            val stabilityStatus = if (stabilityKey.isNotEmpty()) "Stability AI: 🟢 Connected" else "Stability AI: 🔴 Not Set"
                            onShowSnackbar("Connection Test Result: $openAiStatus | $stabilityStatus")
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    border = BorderStroke(2.dp, Color.Black),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Black),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    if (isTestingConnections) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = ComicRed, strokeWidth = 2.5.dp)
                    } else {
                        Text("⚡ Test Connections", fontWeight = FontWeight.Bold)
                    }
                }

                Button(
                    onClick = {
                        onShowSnackbar("Saved!")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .comicShadow(offset = 3, shape = RoundedCornerShape(8.dp))
                        .comicBorder(2, Color.Black, RoundedCornerShape(8.dp)),
                    colors = ButtonDefaults.buttonColors(containerColor = ComicRed),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("💾 Save API Keys", fontWeight = FontWeight.Black, color = Color.White)
                }
            }
        }

        // --- 3. GENERATION QUALITY SECTION ---
        SettingsCategoryCard(title = "AI Generation Settings", icon = "🎨") {
            // Quality slider
            val qualityLabel = when (qualityValue.toInt()) {
                0 -> "Draft"
                1 -> "Standard"
                2 -> "High"
                else -> "Ultra"
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Image Quality", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(qualityLabel, fontWeight = FontWeight.ExtraBold, color = ComicRed, fontSize = 14.sp)
                }
                Slider(
                    value = qualityValue,
                    onValueChange = { qualityValue = it },
                    valueRange = 0f..3f,
                    steps = 2,
                    colors = SliderDefaults.colors(
                        thumbColor = ComicRed,
                        activeTrackColor = ComicRed,
                        inactiveTrackColor = Color.LightGray
                    )
                )
            }

            HorizontalDivider(color = Color.LightGray, thickness = 1.dp)

            // Line Thickness (from original preferences)
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Comic Line Thickness",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "${strokeWidth.toInt()} dp",
                        fontWeight = FontWeight.Bold,
                        color = ComicRed
                    )
                }
                Text(
                    text = "Customize the width of panel borders and outlines",
                    fontSize = 11.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Slider(
                    value = strokeWidth,
                    onValueChange = onStrokeWidthChange,
                    valueRange = 2f..12f,
                    colors = SliderDefaults.colors(
                        thumbColor = ComicRed,
                        activeTrackColor = ComicRed
                    )
                )
            }

            HorizontalDivider(color = Color.LightGray, thickness = 1.dp)

            // Image size options
            val sizes = listOf("512x512", "768x768", "1024x1024")
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Image Size", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    sizes.forEach { size ->
                        val isSelected = selectedSize == size
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(
                                    if (isSelected) ComicRed else Color.White,
                                    RoundedCornerShape(8.dp)
                                )
                                .border(
                                    2.dp,
                                    Color.Black,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { selectedSize = size }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = size,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (isSelected) Color.White else Color.Black
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = Color.LightGray, thickness = 1.dp)

            // GPT-4 vs GPT-3.5 Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Model Engine", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(
                        text = if (useGpt4) "GPT-4: Better, slower, costs more" else "GPT-3.5: Faster, lightweight",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }
                Switch(
                    checked = useGpt4,
                    onCheckedChange = { useGpt4 = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = ComicRed
                    )
                )
            }

            HorizontalDivider(color = Color.LightGray, thickness = 1.dp)

            // Max Retries Stepper
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Max Retries", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Failed generation attempts", fontSize = 11.sp, color = Color.Gray)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { if (maxRetries > 1) maxRetries-- },
                        modifier = Modifier
                            .size(36.dp)
                            .background(Color.White, CircleShape)
                            .border(1.5.dp, Color.Black, CircleShape)
                    ) {
                        Text("-", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.Black)
                    }
                    Text(
                        text = maxRetries.toString(),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        modifier = Modifier.width(16.dp),
                        textAlign = TextAlign.Center
                    )
                    IconButton(
                        onClick = { if (maxRetries < 5) maxRetries++ },
                        modifier = Modifier
                            .size(36.dp)
                            .background(Color.White, CircleShape)
                            .border(1.5.dp, Color.Black, CircleShape)
                    ) {
                        Text("+", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.Black)
                    }
                }
            }
        }

        // --- 4. DEFAULT PREFERENCES SECTION ---
        SettingsCategoryCard(title = "Default Settings", icon = "🎭") {
            // Pen name input (from original profile)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Comic Artist Profile (Pen Name)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                OutlinedTextField(
                    value = authorName,
                    onValueChange = onAuthorNameChange,
                    singleLine = true,
                    placeholder = { Text("Enter Pen Name") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ComicRed,
                        unfocusedBorderColor = Color.Black,
                        focusedLabelColor = ComicRed
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            HorizontalDivider(color = Color.LightGray, thickness = 1.dp)

            // Default Genre dropdown
            var genreExpanded by remember { mutableStateOf(false) }
            val genres = listOf("Fantasy", "Sci-Fi", "Superhero", "Manga", "Noir", "Comedy")
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Default Genre", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Box {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White, RoundedCornerShape(8.dp))
                            .border(2.dp, Color.Black, RoundedCornerShape(8.dp))
                            .clickable { genreExpanded = true }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(selectedGenre, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Icon(Icons.Default.ArrowDropDown, contentDescription = "Dropdown", tint = Color.Black)
                    }
                    DropdownMenu(
                        expanded = genreExpanded,
                        onDismissRequest = { genreExpanded = false },
                        modifier = Modifier
                            .background(Color.White)
                            .border(2.dp, Color.Black, RoundedCornerShape(8.dp))
                    ) {
                        genres.forEach { genre ->
                            DropdownMenuItem(
                                text = { Text(genre, fontWeight = FontWeight.Bold) },
                                onClick = {
                                    selectedGenre = genre
                                    genreExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = Color.LightGray, thickness = 1.dp)

            // Default Style dropdown
            var styleExpanded by remember { mutableStateOf(false) }
            val styles = listOf("Manga", "American Comic", "Cartoon", "Watercolor", "Ink Sketch", "Anime")
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Default Style", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Box {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White, RoundedCornerShape(8.dp))
                            .border(2.dp, Color.Black, RoundedCornerShape(8.dp))
                            .clickable { styleExpanded = true }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(selectedStyle, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Icon(Icons.Default.ArrowDropDown, contentDescription = "Dropdown", tint = Color.Black)
                    }
                    DropdownMenu(
                        expanded = styleExpanded,
                        onDismissRequest = { styleExpanded = false },
                        modifier = Modifier
                            .background(Color.White)
                            .border(2.dp, Color.Black, RoundedCornerShape(8.dp))
                    ) {
                        styles.forEach { style ->
                            DropdownMenuItem(
                                text = { Text(style, fontWeight = FontWeight.Bold) },
                                onClick = {
                                    selectedStyle = style
                                    styleExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = Color.LightGray, thickness = 1.dp)

            // Default Pages
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Default Pages", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Standard comic page count", fontSize = 11.sp, color = Color.Gray)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { if (defaultPages > 1) defaultPages-- },
                        modifier = Modifier
                            .size(36.dp)
                            .background(Color.White, CircleShape)
                            .border(1.5.dp, Color.Black, CircleShape)
                    ) {
                        Text("-", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.Black)
                    }
                    Text(
                        text = defaultPages.toString(),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        modifier = Modifier.width(16.dp),
                        textAlign = TextAlign.Center
                    )
                    IconButton(
                        onClick = { if (defaultPages < 12) defaultPages++ },
                        modifier = Modifier
                            .size(36.dp)
                            .background(Color.White, CircleShape)
                            .border(1.5.dp, Color.Black, CircleShape)
                    ) {
                        Text("+", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.Black)
                    }
                }
            }

            HorizontalDivider(color = Color.LightGray, thickness = 1.dp)

            // Auto-Save Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Auto-Save", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Automatically save progress while creating", fontSize = 11.sp, color = Color.Gray)
                }
                Switch(
                    checked = autoSave,
                    onCheckedChange = { autoSave = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = ComicRed
                    )
                )
            }

            HorizontalDivider(color = Color.LightGray, thickness = 1.dp)

            // Auto-Review Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Auto-Review", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Pause for human review at each step", fontSize = 11.sp, color = Color.Gray)
                }
                Switch(
                    checked = autoReview,
                    onCheckedChange = { autoReview = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = ComicRed
                    )
                )
            }

            HorizontalDivider(color = Color.LightGray, thickness = 1.dp)

            // Comic Watermark (from original preferences)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Creator Watermark",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Stamp 'Made with AI Comic Creator' on pages",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }
                Switch(
                    checked = watermark,
                    onCheckedChange = onWatermarkChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = ComicRed
                    )
                )
            }
        }

        // --- 5. APP APPEARANCE SECTION ---
        SettingsCategoryCard(title = "Appearance", icon = "🌈") {
            // Dark Mode
            val themeOptions = listOf("System", "Light", "Dark")
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Dark Mode", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    themeOptions.forEach { option ->
                        val isSelected = selectedThemeOption == option
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(
                                    if (isSelected) ComicRed else Color.White,
                                    RoundedCornerShape(8.dp)
                                )
                                .border(
                                    2.dp,
                                    Color.Black,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    selectedThemeOption = option
                                    if (option == "Dark") onDarkThemeChange(true)
                                    else if (option == "Light") onDarkThemeChange(false)
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = option,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (isSelected) Color.White else Color.Black
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = Color.LightGray, thickness = 1.dp)

            // Accent Colors
            val accentColors = listOf(
                ComicRed,
                ComicYellow,
                ComicBlue,
                ComicOrange,
                ComicPurple,
                Color(0xFF00E676)
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Accent Color", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    accentColors.forEachIndexed { index, color ->
                        val isSelected = selectedAccentColor == index
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(color, CircleShape)
                                .border(
                                    if (isSelected) 3.dp else 1.5.dp,
                                    if (isSelected) Color.Black else Color.Gray,
                                    CircleShape
                                )
                                .clickable { selectedAccentColor = index },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = if (color == ComicYellow) Color.Black else Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = Color.LightGray, thickness = 1.dp)

            // Font size
            val fontSizes = listOf("Small", "Medium", "Large")
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Font Size", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    fontSizes.forEach { size ->
                        val isSelected = selectedFontSize == size
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(
                                    if (isSelected) ComicRed else Color.White,
                                    RoundedCornerShape(8.dp)
                                )
                                .border(
                                    2.dp,
                                    Color.Black,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { selectedFontSize = size }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = size,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (isSelected) Color.White else Color.Black
                            )
                        }
                    }
                }
            }
        }

        // --- 6. STORAGE SECTION ---
        SettingsCategoryCard(title = "Storage", icon = "💾") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ComicBlue.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                    .border(1.5.dp, ComicBlue, RoundedCornerShape(8.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Comics stored", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = ComicDark)
                    Text("3 comics", fontSize = 12.sp, color = Color.Gray)
                }
                Text("45 MB", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = ComicBlue)
            }

            HorizontalDivider(color = Color.LightGray, thickness = 1.dp)

            StorageRowItem(
                title = "Clear Cache",
                subtitle = "Deletes cached images and temp generation files",
                onClick = { showClearCacheDialog = true }
            )

            HorizontalDivider(color = Color.LightGray, thickness = 1.dp)

            StorageRowItem(
                title = "Export All Comics",
                subtitle = "Backup all saved comics as a single package",
                onClick = {
                    Toast.makeText(context, "Exporting all comics as backup...", Toast.LENGTH_SHORT).show()
                }
            )

            HorizontalDivider(color = Color.LightGray, thickness = 1.dp)

            StorageRowItem(
                title = "Import Comics",
                subtitle = "Restore comics from a backup package",
                onClick = {
                    Toast.makeText(context, "Select backup file to import...", Toast.LENGTH_SHORT).show()
                }
            )
        }

        // --- 7. ABOUT SECTION ---
        SettingsCategoryCard(title = "About", icon = "ℹ️") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("App Version", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = ComicDark)
                Text("v1.0.0", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = Color.Gray)
            }

            HorizontalDivider(color = Color.LightGray, thickness = 1.dp)

            AboutRowItem("Rate the App ⭐") {
                Toast.makeText(context, "Thank you for supporting us! ⭐⭐⭐⭐⭐", Toast.LENGTH_SHORT).show()
            }

            HorizontalDivider(color = Color.LightGray, thickness = 1.dp)

            AboutRowItem("Report a Bug 🐛") {
                Toast.makeText(context, "Opening bug report form...", Toast.LENGTH_SHORT).show()
            }

            HorizontalDivider(color = Color.LightGray, thickness = 1.dp)

            AboutRowItem("Privacy Policy") {
                Toast.makeText(context, "Displaying Privacy Policy...", Toast.LENGTH_SHORT).show()
            }

            HorizontalDivider(color = Color.LightGray, thickness = 1.dp)

            AboutRowItem("Terms of Service") {
                Toast.makeText(context, "Displaying Terms of Service...", Toast.LENGTH_SHORT).show()
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Made with ❤️ and AI",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Gray,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
    }

    // --- Cache Dialog ---
    if (showClearCacheDialog) {
        AlertDialog(
            onDismissRequest = { showClearCacheDialog = false },
            title = { Text("⚠️ Clear Cache?", fontWeight = FontWeight.ExtraBold, color = ComicDark) },
            text = { Text("Are you sure you want to clear the comic cache? This action cannot be undone.", fontWeight = FontWeight.Medium, color = ComicDark) },
            confirmButton = {
                Button(
                    onClick = {
                        showClearCacheDialog = false
                        onShowSnackbar("Cache cleared successfully!")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ComicRed)
                ) {
                    Text("Clear", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showClearCacheDialog = false }) {
                    Text("Cancel", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            containerColor = Color.White,
            modifier = Modifier.border(2.dp, Color.Black, RoundedCornerShape(28.dp))
        )
    }
}

// --- Custom Composable for Settings Cards ---
@Composable
fun SettingsCategoryCard(
    title: String,
    icon: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            Text(text = icon, fontSize = 20.sp, modifier = Modifier.padding(end = 8.dp))
            Text(
                text = title,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                color = ComicDark
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .comicShadow(offset = 4, shape = RoundedCornerShape(12.dp))
                .background(Color.White, shape = RoundedCornerShape(12.dp))
                .comicBorder(2, Color.Black, RoundedCornerShape(12.dp))
                .padding(16.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth(),
                content = content
            )
        }
    }
}

// --- Storage Item Row ---
@Composable
fun StorageRowItem(
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = ComicDark)
            if (subtitle != null) {
                Text(subtitle, fontSize = 11.sp, color = Color.Gray)
            }
        }
        Icon(
            imageVector = Icons.Default.KeyboardArrowRight,
            contentDescription = "Arrow",
            tint = Color.Black
        )
    }
}

// --- About Item Row ---
@Composable
fun AboutRowItem(
    title: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = ComicDark)
        Icon(
            imageVector = Icons.Default.KeyboardArrowRight,
            contentDescription = "Arrow",
            tint = Color.Black
        )
    }
}

// ==========================================
// SHARED UI: COMIC LIST ITEM CARD
// ==========================================
@Composable
fun ComicListItemCard(comic: ComicModel, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .comicShadow(offset = 6, shape = RoundedCornerShape(12.dp))
            .background(Color.White, shape = RoundedCornerShape(12.dp))
            .comicBorder(width = 2, shape = RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Header Row: Genre & Date
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Genre Accent Badge
                Box(
                    modifier = Modifier
                        .background(
                            color = when (comic.genre) {
                                "Superhero" -> ComicYellow
                                "Manga" -> Color(0xFFE3F2FD)
                                "Fantasy" -> Color(0xFFF3E5F5)
                                else -> ComicBlue.copy(alpha = 0.15f)
                            },
                            shape = RoundedCornerShape(4.dp)
                        )
                        .border(1.dp, Color.Black, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = comic.genre.uppercase(),
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp,
                        color = ComicDark
                    )
                }

                Text(
                    text = comic.date,
                    fontSize = 12.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.Medium
                )
            }

            // Comic Title
            Text(
                text = comic.title,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                color = ComicDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Comic Prompt
            Text(
                text = comic.prompt,
                fontSize = 13.sp,
                color = Color.DarkGray,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Footer info strip: Panels Count & Style
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ViewCarousel,
                        contentDescription = "PanelsCount",
                        tint = ComicRed,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${comic.panels.size} Comic Panels",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = ComicRed
                    )
                }

                Text(
                    text = "Style: ${comic.style}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = ComicBlue
                )
            }
        }
    }
}

// ==========================================
// DETAIL OVERLAY: COMIC READER DIALOG
// ==========================================
@Composable
fun ComicReaderDialog(
    comic: ComicModel,
    strokeWidth: Float,
    authorName: String,
    showWatermark: Boolean,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .background(ComicBackground, RoundedCornerShape(16.dp))
                .comicBorder(3, Color.Black, RoundedCornerShape(16.dp))
                .padding(12.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Dialog Header bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = comic.title,
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            color = ComicDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Drafted by $authorName • ${comic.style}",
                            fontSize = 11.sp,
                            color = Color.Gray,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .background(Color.White, CircleShape)
                            .border(1.5.dp, Color.Black, CircleShape)
                            .size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.Black,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Render panels in scrolling column
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .background(Color.White, RoundedCornerShape(8.dp))
                        .comicBorder(2, Color.Black, RoundedCornerShape(8.dp))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    // Comic Metadata/Prompt Header block
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ComicYellow.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                                .border(1.dp, ComicYellow, RoundedCornerShape(6.dp))
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "💡 \"${comic.prompt}\"",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = ComicDark
                            )
                        }
                    }

                    // Loop render individual panels
                    items(comic.panels) { panel ->
                        ComicPanelWidget(panel = panel, strokeWidth = strokeWidth)
                    }

                    // Watermark block
                    if (showWatermark) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "⚡ Made with AI Comic Creator ⚡",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.LightGray,
                                    letterSpacing = 1.sp
                                )
                            }
                        }
                    }
                }

                // Bottom strip: Close action
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = ComicDark),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .comicBorder(2, Color.Black, RoundedCornerShape(8.dp))
                ) {
                    Text(
                        "FINISH READING",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

// ==========================================
// HELPER COMPOSABLE: COMIC PANEL RENDERER
// ==========================================
@Composable
fun ComicPanelWidget(panel: PanelModel, strokeWidth: Float) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .border(width = strokeWidth.dp, color = BorderColor, shape = RoundedCornerShape(10.dp))
            .padding(strokeWidth.dp)
    ) {
        // Comic Artwork Box (Simulated with colorful dynamic canvas gradients & structures)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(panel.gradientStart, panel.gradientEnd)
                    )
                )
        ) {
            // Draw decorative action elements/lines onto the canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                val path = Path().apply {
                    moveTo(0f, size.height)
                    lineTo(size.width * 0.35f, size.height * 0.6f)
                    lineTo(size.width * 0.55f, size.height * 0.8f)
                    lineTo(size.width, size.height * 0.4f)
                }
                drawPath(
                    path = path,
                    color = Color.Black.copy(alpha = 0.25f),
                    style = Stroke(width = strokeWidth * 2)
                )
            }

            // Panel Number Badge
            Box(
                modifier = Modifier
                    .padding(8.dp)
                    .size(24.dp)
                    .background(Color.Black, CircleShape)
                    .border(1.5.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${panel.panelNumber}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }

            // Dynamic Action Sound Bubble (POW, ZAP, etc) styled Pop-Art Badge
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .rotate((-12..12).random().toFloat())
                    .comicShadow(offset = 4, shape = RoundedCornerShape(4.dp))
                    .background(ComicYellow, RoundedCornerShape(4.dp))
                    .border(2.dp, Color.Black, RoundedCornerShape(4.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = panel.actionBubble,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    color = ComicRed,
                    letterSpacing = 1.sp
                )
            }

            // Speech Dialogue Balloon at the top-right
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .widthIn(max = 160.dp)
                    .background(Color.White, RoundedCornerShape(8.dp))
                    .border(1.5.dp, Color.Black, RoundedCornerShape(8.dp))
                    .padding(8.dp)
            ) {
                Text(
                    text = panel.speechBubble,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = ComicDark,
                    lineHeight = 14.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Dialogue / Description under the artwork panel
        Text(
            text = panel.description,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = ComicDark,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        )
    }
}

// ==========================================
// WORKFLOW PROGRESS SCREEN COMPOSABLE
// ==========================================
data class StepInfo(
    val name: String,
    val description: String,
    val emoji: String,
    val iconColor: Color
)

@Composable
fun shimmerBrush(targetValue: Float = 1000f): Brush {
    val shimmerColors = listOf(
        Color(0xFFE3F2FD),
        Color(0xFFBBDEFB),
        Color(0xFFE3F2FD)
    )
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = targetValue,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerTranslate"
    )
    return Brush.linearGradient(
        colors = shimmerColors,
        start = Offset.Zero,
        end = Offset(x = translateAnim, y = translateAnim)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkflowProgressScreen(
    ideaText: String,
    selectedGenre: String,
    selectedStyle: String,
    pageCount: Int,
    onComicGenerated: (ComicModel) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    // states
    var currentStepIndex by rememberSaveable { mutableStateOf(0) }
    var step1Approved by rememberSaveable { mutableStateOf(false) }
    var step2Approved by rememberSaveable { mutableStateOf(false) }
    var step3Approved by rememberSaveable { mutableStateOf(false) }
    var showReviewPopup by rememberSaveable { mutableStateOf(false) }
    var showStoryReviewScreen by rememberSaveable { mutableStateOf(false) }
    var showCharacterDesignScreen by rememberSaveable { mutableStateOf(false) }
    var showStoryboardScreen by rememberSaveable { mutableStateOf(false) }
    var isEditingStory by rememberSaveable { mutableStateOf(false) }
    var storyText by rememberSaveable { mutableStateOf(
        "Title: The $selectedGenre Odyssey\n\n" +
        "Act I: A character matching your description ($ideaText) discovers a hidden legacy of $selectedGenre origin.\n" +
        "Act II: Guided by the chosen $selectedStyle style, they embark on a quest, facing obstacles that challenge their resolve.\n" +
        "Act III: In a stunning climax, they unleash their full potential to restore balance!"
    ) }

    // Step progress for the currently active step (for the inside progress bar)
    var stepProgressTarget by remember { mutableStateOf(0f) }
    val animatedStepProgress by animateFloatAsState(
        targetValue = stepProgressTarget,
        animationSpec = tween(durationMillis = 1900, easing = LinearEasing),
        label = "stepProgress"
    )

    // Reset stepProgress whenever active step changes or becomes approved
    LaunchedEffect(currentStepIndex, step1Approved, step2Approved, step3Approved) {
        stepProgressTarget = 0f
        delay(50)
        stepProgressTarget = 1f
    }

    // Workflow simulator
    LaunchedEffect(currentStepIndex, step1Approved, step2Approved, step3Approved) {
        if (currentStepIndex == 0 && !step1Approved) {
            // Step 1 Story Generation (takes 2 seconds)
            delay(2000)
            showReviewPopup = true
        } else if (currentStepIndex == 1 && !step2Approved) {
            // Wait for user to review character designs
            showCharacterDesignScreen = true
        } else if (currentStepIndex == 2 && !step3Approved) {
            // Wait for user to review storyboard (panels)
            showStoryboardScreen = true
        } else if (currentStepIndex in 0..5) {
            // Steps 3 to 6 (each takes 2 seconds)
            delay(2000)
            if (currentStepIndex < 5) {
                currentStepIndex++
            } else {
                // Step 6 completed! Generate ComicModel
                val actionBubbles = listOf("BAM!", "POW!", "ZAP!", "KABOOM!", "WHOOSH!", "CRASH!")
                val generatedPanels = List(pageCount) { index ->
                    val stepNum = index + 1
                    val colorStart = when (selectedGenre) {
                        "Superhero" -> ComicRed
                        "Manga" -> Color.DarkGray
                        "Fantasy" -> ComicPurple
                        "Sci-Fi" -> ComicBlue
                        "Horror" -> Color(0xFF3E2723)
                        "Comedy" -> ComicYellow
                        "Romance" -> Color(0xFFEC407A)
                        else -> ComicOrange
                    }
                    val colorEnd = when (selectedStyle) {
                        "Manga" -> Color.LightGray
                        "American Comic" -> ComicYellow
                        "Webtoon" -> ComicBlue
                        "Noir" -> Color.Black
                        "Watercolor" -> ComicOrange
                        else -> ComicPurple
                    }
                    
                    PanelModel(
                        panelNumber = stepNum,
                        description = "Page $stepNum: The $selectedStyle style beautifully renders: $ideaText",
                        actionBubble = actionBubbles.random(),
                        speechBubble = "Behold Page $stepNum of this $selectedGenre adventure!",
                        gradientStart = colorStart,
                        gradientEnd = colorEnd
                    )
                }

                val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                val date = dateFormat.format(Date())

                val newComic = ComicModel(
                    id = java.util.UUID.randomUUID().toString(),
                    title = "The Legend of $selectedGenre",
                    prompt = ideaText,
                    genre = selectedGenre,
                    style = selectedStyle,
                    layout = "$pageCount Pages",
                    date = date,
                    panels = generatedPanels
                )
                // Short extra delay for visual polish
                delay(500)
                onComicGenerated(newComic)
            }
        }
    }

    // Overall Progress calculation
    val targetProgress = when {
        currentStepIndex == 0 && !step1Approved && !showReviewPopup -> 10f
        currentStepIndex == 0 && showReviewPopup -> 16f
        currentStepIndex == 0 && step1Approved -> 16f
        currentStepIndex == 1 -> 33f
        currentStepIndex == 2 -> 50f
        currentStepIndex == 3 -> 66f
        currentStepIndex == 4 -> 83f
        currentStepIndex == 5 -> 100f
        else -> 100f
    }
    
    val animatedOverallProgress by animateFloatAsState(
        targetValue = targetProgress / 100f,
        animationSpec = tween(durationMillis = 800, easing = LinearOutSlowInEasing),
        label = "overallProgressBar"
    )
    val progressPercentage = (animatedOverallProgress * 100).toInt()

    val stepsData = listOf(
        StepInfo("Story Generation", "Crafting your story from your idea", "📝", Color(0xFF4CAF50)),
        StepInfo("Character Design", "Creating unique character designs", "👤", Color(0xFF2196F3)),
        StepInfo("Panel Planning", "Planning the visual layout", "🎬", Color(0xFFFF9800)),
        StepInfo("Art Generation", "Generating artwork for each panel", "🎨", Color(0xFF9C27B0)),
        StepInfo("Dialogue Writing", "Writing character dialogue", "💬", Color(0xFF00BCD4)),
        StepInfo("Final Polish", "Adding bubbles, effects and styling", "✨", Color(0xFFE91E63))
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f)) // dark overlay feel
            .clickable(enabled = false) {} // absorb clicks
    ) {
        // Main sheet content
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 40.dp) // Offset slightly from top to give overlay feel
                .background(
                    color = Color(0xFFF5F5F5), // Background: very light grey
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                )
                .border(
                    BorderStroke(2.dp, ComicDark),
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                )
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = if (showReviewPopup) 260.dp else 0.dp) // Make room for review popup
            ) {
                // Header section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .border(BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.5f)))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "✨ Creating Your Comic...",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp,
                            color = ComicDark
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(32.dp)
                                .background(Color.White, CircleShape)
                                .border(1.5.dp, Color.Black, CircleShape)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Cancel", tint = Color.Black, modifier = Modifier.size(16.dp))
                        }
                    }

                    Text(
                        text = "AI is working on your masterpiece",
                        fontSize = 14.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )

                    // Overall Progress Bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(16.dp)
                            .background(Color(0xFFE0E0E0), RoundedCornerShape(8.dp))
                            .border(1.5.dp, ComicDark, RoundedCornerShape(8.dp))
                            .padding(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animatedOverallProgress)
                                .background(ComicRed, RoundedCornerShape(6.dp))
                        )
                    }

                    // Percentage Text
                    Text(
                        text = "$progressPercentage% Complete",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = ComicDark
                    )
                }

                // Steps list
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(stepsData.size) { index ->
                        val step = stepsData[index]
                        
                        // Status determination
                        val stepStatus = when {
                            index < currentStepIndex -> "DONE"
                            index == currentStepIndex -> {
                                if (index == 0 && showReviewPopup) "DONE" // Completed but pending review
                                else "IN_PROGRESS"
                            }
                            else -> "WAITING"
                        }

                        WorkflowStepCard(
                            step = step,
                            status = stepStatus,
                            progress = animatedStepProgress,
                            index = index,
                            currentStepIndex = currentStepIndex
                        )
                    }
                }
            }

            // Human Review Popup Card at bottom
            AnimatedVisibility(
                visible = showReviewPopup,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .comicShadow(offset = 6, shape = RoundedCornerShape(16.dp))
                        .comicBorder(3, ComicDark, RoundedCornerShape(16.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF9C4)), // Yellow/amber card
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "👀 Review Needed!",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = ComicDark
                            )
                            Box(
                                modifier = Modifier
                                    .background(ComicRed, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    "STEP 1",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            }
                        }

                        Text(
                            text = "AI finished Story Generation. Review the result below.",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.DarkGray
                        )

                        // Preview text box showing generated story snippet
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp)
                                .background(Color.White, RoundedCornerShape(8.dp))
                                .border(1.5.dp, Color.Gray, RoundedCornerShape(8.dp))
                                .padding(8.dp)
                        ) {
                            if (isEditingStory) {
                                OutlinedTextField(
                                    value = storyText,
                                    onValueChange = { storyText = it },
                                    modifier = Modifier.fillMaxSize(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = Color.Transparent,
                                        unfocusedBorderColor = Color.Transparent,
                                        focusedContainerColor = Color.Transparent,
                                        unfocusedContainerColor = Color.Transparent
                                    ),
                                    textStyle = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, color = ComicDark)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    Text(
                                        text = storyText,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = ComicDark
                                    )
                                }
                            }
                        }

                        // 3 buttons in a row: Redo, Edit, Approve
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Redo
                            OutlinedButton(
                                onClick = {
                                    // Trigger Redo simulation
                                    showReviewPopup = false
                                    isEditingStory = false
                                    stepProgressTarget = 0f
                                    currentStepIndex = 0
                                    step1Approved = false
                                },
                                border = BorderStroke(1.5.dp, ComicRed),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ComicRed),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("🔄 Redo", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }

                            // Edit
                            OutlinedButton(
                                onClick = {
                                    isEditingStory = !isEditingStory
                                },
                                border = BorderStroke(1.5.dp, ComicDark),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = ComicDark,
                                    containerColor = if (isEditingStory) Color.LightGray.copy(alpha = 0.3f) else Color.Transparent
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (isEditingStory) "💾 Done" else "✏️ Edit",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }

                            // Approve
                            Button(
                                onClick = {
                                    showReviewPopup = false
                                    isEditingStory = false
                                    showStoryReviewScreen = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(44.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("✅ Approve", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        if (showStoryReviewScreen) {
            StoryReviewScreen(
                selectedGenre = selectedGenre,
                selectedStyle = selectedStyle,
                onBackToEdit = {
                    showStoryReviewScreen = false
                    showReviewPopup = true
                },
                onContinue = {
                    showStoryReviewScreen = false
                    showCharacterDesignScreen = true
                    step1Approved = true
                    currentStepIndex = 1
                }
            )
        }

        if (showCharacterDesignScreen) {
            CharacterDesignScreen(
                selectedGenre = selectedGenre,
                selectedStyle = selectedStyle,
                onBack = {
                    showCharacterDesignScreen = false
                    showStoryReviewScreen = true
                },
                onContinue = {
                    showCharacterDesignScreen = false
                    step2Approved = true
                    currentStepIndex = 2
                    showStoryboardScreen = true
                }
            )
        }

        if (showStoryboardScreen) {
            StoryboardScreen(
                selectedGenre = selectedGenre,
                selectedStyle = selectedStyle,
                onBack = {
                    showStoryboardScreen = false
                    showCharacterDesignScreen = true
                },
                onContinue = {
                    showStoryboardScreen = false
                    step3Approved = true
                    currentStepIndex = 3
                }
            )
        }
    }
}

@Composable
fun WorkflowStepCard(
    step: StepInfo,
    status: String,
    progress: Float,
    index: Int,
    currentStepIndex: Int
) {
    val isDone = status == "DONE"
    val isInProgress = status == "IN_PROGRESS"
    val isWaiting = status == "WAITING"

    val cardOffset by animateDpAsState(
        targetValue = if (index > currentStepIndex) 16.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "cardOffset"
    )

    val cardScale by animateFloatAsState(
        targetValue = if (index > currentStepIndex) 0.98f else 1.0f,
        animationSpec = tween(300),
        label = "cardScale"
    )

    val cardBg = when {
        isDone -> CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)) // light green
        isInProgress -> CardDefaults.cardColors(containerColor = Color.Transparent)
        else -> CardDefaults.cardColors(containerColor = Color.White)
    }

    val cardModifier = Modifier
        .fillMaxWidth()
        .offset(y = cardOffset)
        .graphicsLayer(scaleX = cardScale, scaleY = cardScale)
        .comicShadow(
            offset = if (isWaiting) 2 else 4,
            shape = RoundedCornerShape(12.dp)
        )
        .then(
            if (isInProgress) {
                Modifier.background(shimmerBrush(), RoundedCornerShape(12.dp))
            } else {
                Modifier
            }
        )
        .comicBorder(
            width = if (isInProgress) 2 else 1,
            color = when {
                isDone -> Color(0xFF81C784)
                isInProgress -> ComicRed
                else -> Color.LightGray
            },
            shape = RoundedCornerShape(12.dp)
        )

    Card(
        modifier = cardModifier,
        colors = cardBg,
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = if (isWaiting) Color.LightGray.copy(alpha = 0.2f) else step.iconColor.copy(alpha = 0.15f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = step.emoji,
                    fontSize = 20.sp,
                    modifier = Modifier.then(
                        if (isWaiting) Modifier.graphicsLayer(alpha = 0.5f) else Modifier
                    )
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = step.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = if (isWaiting) ComicDark.copy(alpha = 0.5f) else ComicDark
                )
                Text(
                    text = step.description,
                    fontSize = 12.sp,
                    color = if (isWaiting) Color.Gray.copy(alpha = 0.5f) else Color.Gray
                )

                if (isInProgress) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .background(Color.White.copy(alpha = 0.6f), RoundedCornerShape(3.dp))
                            .border(1.dp, ComicRed.copy(alpha = 0.5f), RoundedCornerShape(3.dp))
                            .padding(1.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progress)
                                .background(ComicRed, RoundedCornerShape(2.dp))
                        )
                    }
                }
            }

            Box(
                modifier = Modifier.size(24.dp),
                contentAlignment = Alignment.Center
            ) {
                when {
                    isDone -> {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Completed",
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    isInProgress -> {
                        CircularProgressIndicator(
                            color = ComicRed,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    else -> {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(Color.LightGray, CircleShape)
                        )
                    }
                }
            }
        }
    }
}

// ==========================================
// STORY REVIEW SCREEN COMPOSABLES
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryReviewScreen(
    selectedGenre: String,
    selectedStyle: String,
    onBackToEdit: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    
    var storyIndex by rememberSaveable { mutableStateOf(0) }
    
    var storyTitle by rememberSaveable { mutableStateOf("The Shadow Tiger's Awakening") }
    var storySynopsis by rememberSaveable { mutableStateOf(
        "In a realm where shadows possess their own will, a young outcast named Alex discovers a legendary bond with the ancient Shadow Tiger. Haunted by the disappearance of their family, Alex must learn to master this dark, formidable energy before it consumes them.\n\n" +
        "Meanwhile, Dr. Shadow, a power-hungry sorcerer, seeks to harvest the Shadow Tiger's essence to fuel a mechanism that will plunge the entire empire into eternal darkness. With only a sassy mechanic sidekick named Maya, Alex must venture deep into the Whispering Chasm.\n\n" +
        "Can they reconcile their fears, unlock the true form of the Shadow Tiger, and save their home from the impending darkness?"
    ) }
    var act1Text by rememberSaveable { mutableStateOf("Our hero Alex Chen discovers their unique shadow-bonding power in a small village...") }
    var act2Text by rememberSaveable { mutableStateOf("The villain Dr. Shadow threatens the city, sending clockwork constructs to capture Alex...") }
    var act3Text by rememberSaveable { mutableStateOf("Final battle at the Eclipse Spire where Alex defeats Dr. Shadow and wins victory...") }
    var wordCount by rememberSaveable { mutableStateOf("312 words") }
    
    val titleOptions = listOf(
        "The Shadow Tiger's Awakening",
        "Iron Destiny: The Aegis Protocol",
        "The Chronicles of Whispering Woods"
    )
    val synopsisOptions = listOf(
        "In a realm where shadows possess their own will, a young outcast named Alex discovers a legendary bond with the ancient Shadow Tiger. Haunted by the disappearance of their family, Alex must learn to master this dark, formidable energy before it consumes them.\n\n" +
        "Meanwhile, Dr. Shadow, a power-hungry sorcerer, seeks to harvest the Shadow Tiger's essence to fuel a mechanism that will plunge the entire empire into eternal darkness. With only a sassy mechanic sidekick named Maya, Alex must venture deep into the Whispering Chasm.\n\n" +
        "Can they reconcile their fears, unlock the true form of the Shadow Tiger, and save their home from the impending darkness?",
        
        "Deep in the neon-lit depths of Neo-Seoul, a low-level scavenger named Alex Chen unearths a dormant, highly advanced military exosuit. As the suit binds to Alex's neural path, they inadvertently activate the Aegis Protocol—a catastrophic safety override system.\n\n" +
        "The ruthlessly precise Dr. Shadow, CEO of Aegis Industries, immediately launches a global manhunt to retrieve the armor. Allying with Maya, a tech-renegade with a personal vendetta against Dr. Shadow, Alex must navigate an underworld of mercenaries.\n\n" +
        "To survive, Alex must embrace their robotic armor, solve the mystery of the suit's creator, and expose the corrupt conglomerate's darkest secrets.",
        
        "Beneath the canopy of the Whispering Woods, Alex Chen, an apprentice apothecary, accidentally drinks an ancient elixir that allows them to hear the silent languages of flora and fauna. This mystical gift reveals that the heart of the forest is slowly dying from a spreading rot.\n\n" +
        "This magical rot is engineered by the rogue druid Dr. Shadow, who hopes to build a lifeless metropolis over the sacred grove. Supported by Maya, a spirited forest scout with a knack for beast-taming, Alex journeys to find the Primordial Seed.\n\n" +
        "Facing treacherous nature spirits and clockwork beetles, Alex must summon their courage to rejuvenate the ancient grove and preserve the natural balance."
    )
    val act1Options = listOf(
        "Our hero Alex Chen discovers their unique shadow-bonding power in a small village...",
        "Alex uncovers the high-tech Aegis suit and initiates neural synchronization...",
        "Alex drinks the elixir, discovering they can speak to and understand the forest..."
    )
    val act2Options = listOf(
        "The villain Dr. Shadow threatens the city, sending clockwork constructs to capture Alex...",
        "Dr. Shadow hunts down Alex, destroying their sanctuary and forcing them on the run...",
        "Dr. Shadow spreads the rot, poisoning the ancient trees and capturing the woodland guardians..."
    )
    val act3Options = listOf(
        "Final battle at the Eclipse Spire where Alex defeats Dr. Shadow and wins victory...",
        "Alex and Maya infiltrate Aegis HQ to execute a override sequence, saving Neo-Seoul...",
        "At the heart of the grove, Alex sows the Primordial Seed, banishing Dr. Shadow's rot forever..."
    )
    val wordCountOptions = listOf(
        "312 words",
        "345 words",
        "298 words"
    )
    
    // Expandable states
    var act1Expanded by rememberSaveable { mutableStateOf(false) }
    var act2Expanded by rememberSaveable { mutableStateOf(false) }
    var act3Expanded by rememberSaveable { mutableStateOf(false) }
    var isEditingSynopsis by rememberSaveable { mutableStateOf(false) }
    
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Top App Bar
            TopAppBar(
                title = {
                    Text(
                        text = "📝 Your Story",
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        fontSize = 20.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackToEdit) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            storyIndex = (storyIndex + 1) % 3
                            storyTitle = titleOptions[storyIndex]
                            storySynopsis = synopsisOptions[storyIndex]
                            act1Text = act1Options[storyIndex]
                            act2Text = act2Options[storyIndex]
                            act3Text = act3Options[storyIndex]
                            wordCount = wordCountOptions[storyIndex]
                            Toast.makeText(context, "Story regenerated with AI! ⚡", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Regenerate",
                            tint = ComicYellow
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF00796B), // Teal for Story Review
                    titleContentColor = Color.White
                ),
                modifier = Modifier.border(0.5.dp, Color.LightGray.copy(alpha = 0.5f))
            )
            
            // Scrollable Content area with spacing between cards
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 2. Story Title Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .comicShadow(offset = 4, shape = RoundedCornerShape(12.dp))
                        .comicBorder(2, Color.Black, RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        OutlinedTextField(
                            value = storyTitle,
                            onValueChange = { storyTitle = it },
                            label = { Text("Story Title", fontWeight = FontWeight.Bold) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, color = ComicDark),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ComicRed,
                                unfocusedBorderColor = Color.LightGray,
                                focusedLabelColor = ComicRed
                            )
                        )
                        
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 8.dp)
                        ) {
                            AssistChip(
                                onClick = {},
                                label = { Text(selectedGenre.ifEmpty { "Fantasy" }, fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = ComicPurple.copy(alpha = 0.15f),
                                    labelColor = ComicPurple
                                ),
                                border = BorderStroke(1.dp, ComicPurple.copy(alpha = 0.3f))
                            )
                            
                            AssistChip(
                                onClick = {},
                                label = { Text(selectedStyle.ifEmpty { "Manga" }, fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = ComicBlue.copy(alpha = 0.15f),
                                    labelColor = ComicBlue
                                ),
                                border = BorderStroke(1.dp, ComicBlue.copy(alpha = 0.3f))
                            )
                            
                            Spacer(modifier = Modifier.weight(1f))
                            
                            Text(
                                text = wordCount,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color.Gray
                            )
                        }
                    }
                }
                
                // 3. Synopsis Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .comicShadow(offset = 4, shape = RoundedCornerShape(12.dp))
                        .comicBorder(2, Color.Black, RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Synopsis",
                                fontWeight = FontWeight.Black,
                                fontSize = 18.sp,
                                color = ComicDark
                            )
                            TextButton(
                                onClick = { isEditingSynopsis = !isEditingSynopsis },
                                colors = ButtonDefaults.textButtonColors(contentColor = ComicRed)
                            ) {
                                Text(
                                    text = if (isEditingSynopsis) "💾 Done" else "✏️ Edit",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        if (isEditingSynopsis) {
                            OutlinedTextField(
                                value = storySynopsis,
                                onValueChange = { storySynopsis = it },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 4,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, color = ComicDark),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ComicRed,
                                    unfocusedBorderColor = Color.LightGray
                                )
                            )
                        } else {
                            Text(
                                text = storySynopsis,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Normal,
                                color = ComicDark,
                                lineHeight = 20.sp
                            )
                        }
                    }
                }
                
                // 4. Story Structure Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .comicShadow(offset = 4, shape = RoundedCornerShape(12.dp))
                        .comicBorder(2, Color.Black, RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "📖 Story Structure",
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp,
                            color = ComicDark
                        )
                        
                        ActCard(
                            actNumber = "ACT 1",
                            actTitle = "Setup",
                            content = act1Text,
                            isExpanded = act1Expanded,
                            onToggleExpand = { act1Expanded = !act1Expanded },
                            badgeColor = ComicRed
                        )
                        
                        ActCard(
                            actNumber = "ACT 2",
                            actTitle = "Conflict",
                            content = act2Text,
                            isExpanded = act2Expanded,
                            onToggleExpand = { act2Expanded = !act2Expanded },
                            badgeColor = ComicBlue
                        )
                        
                        ActCard(
                            actNumber = "ACT 3",
                            actTitle = "Resolution",
                            content = act3Text,
                            isExpanded = act3Expanded,
                            onToggleExpand = { act3Expanded = !act3Expanded },
                            badgeColor = Color(0xFF4CAF50)
                        )
                    }
                }
                
                // 5. Characters Preview Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .comicShadow(offset = 4, shape = RoundedCornerShape(12.dp))
                        .comicBorder(2, Color.Black, RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "👥 Characters (3)",
                                fontWeight = FontWeight.Black,
                                fontSize = 18.sp,
                                color = ComicDark
                            )
                            TextButton(
                                onClick = {
                                    Toast.makeText(context, "Character Editor loaded! Alex, Dr. Shadow, and Maya are ready. ✍️", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.textButtonColors(contentColor = ComicRed)
                            ) {
                                Text(
                                    text = "Edit Characters →",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(10.dp))
                        
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CharacterChip(name = "Alex Chen", role = "Hero", avatarColor = ComicRed)
                            CharacterChip(name = "Dr. Shadow", role = "Villain", avatarColor = ComicBlue)
                            CharacterChip(name = "Maya", role = "Sidekick", avatarColor = Color(0xFF4CAF50))
                        }
                    }
                }
                
                // 6. Themes Tags Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .comicShadow(offset = 4, shape = RoundedCornerShape(12.dp))
                        .comicBorder(2, Color.Black, RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "🏷️ Themes",
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp,
                            color = ComicDark
                        )
                        
                        Spacer(modifier = Modifier.height(10.dp))
                        
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Friendship", "Courage", "Justice", "Identity").forEach { theme ->
                                SuggestionChip(
                                    onClick = {},
                                    label = { Text(theme, fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                                    colors = SuggestionChipDefaults.suggestionChipColors(
                                        containerColor = ComicYellow.copy(alpha = 0.15f),
                                        labelColor = ComicDark
                                    ),
                                    border = BorderStroke(1.5.dp, ComicYellow)
                                )
                            }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(8.dp))
            }
            
            // 7. Bottom Action Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .border(BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.5f)))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onBackToEdit,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    border = BorderStroke(2.dp, ComicDark),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ComicDark)
                ) {
                    Text("← Back to Edit", fontWeight = FontWeight.Black, fontSize = 14.sp)
                }
                
                Button(
                    onClick = onContinue,
                    modifier = Modifier
                        .weight(1.2f)
                        .height(50.dp)
                        .comicShadow(offset = 3, color = Color.Black, shape = RoundedCornerShape(8.dp))
                        .comicBorder(2, Color.Black, RoundedCornerShape(8.dp)),
                    colors = ButtonDefaults.buttonColors(containerColor = ComicRed),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Continue to Characters →", fontWeight = FontWeight.Black, color = Color.White, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun ActCard(
    actNumber: String,
    actTitle: String,
    content: String,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    badgeColor: Color
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggleExpand() }
            .border(1.dp, Color.LightGray.copy(alpha = 0.5f), RoundedCornerShape(8.dp)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F9F9)),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .background(badgeColor, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = actNumber,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                    Text(
                        text = actTitle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = ComicDark
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = "Expand",
                    tint = Color.Gray
                )
            }
            
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = content,
                        fontSize = 13.sp,
                        color = Color.DarkGray,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}

@Composable
fun CharacterChip(name: String, role: String, avatarColor: Color) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5)),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .background(avatarColor, CircleShape)
            )
            Column {
                Text(name, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = ComicDark)
                Text(role, fontSize = 10.sp, color = Color.Gray)
            }
        }
    }
}

// ==========================================
// CHARACTER DESIGN SCREEN COMPOSABLES & MODELS
// ==========================================
data class CharacterItem(
    val name: String,
    val role: String, // Hero, Villain, Sidekick
    val emoji: String,
    val gradientStart: Color,
    val gradientEnd: Color,
    val shortDesc: String,
    val visualPrompt: String,
    val traits: List<String>,
    val colors: List<Color>
)

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CharacterSheetScreen(
    character: CharacterItem,
    onBack: () -> Unit,
    onEditCharacter: (CharacterItem) -> Unit = {},
    onRedesignCharacter: (CharacterItem) -> Unit = {},
    onRegenerateArt: (CharacterItem) -> Unit = {}
) {
    val context = LocalContext.current
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
    val scrollState = androidx.compose.foundation.lazy.rememberLazyListState()
    val density = LocalDensity.current

    // Dialog state
    var showEditDialog by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf(character.name) }
    var editRole by remember { mutableStateOf(character.role) }
    var editPrompt by remember { mutableStateOf(character.visualPrompt) }

    // Redesign state
    var showRedesignDialog by remember { mutableStateOf(false) }
    var aiInstruction by remember { mutableStateOf("Stylize as futuristic cyberpunk mech commander") }

    // Keep values in sync with current character
    LaunchedEffect(character) {
        editName = character.name
        editRole = character.role
        editPrompt = character.visualPrompt
    }

    // Scroll heights / Collapse values
    val headerHeightPx = with(density) { 200.dp.toPx() }
    val collapsedHeightPx = with(density) { 56.dp.toPx() }

    val scrollOffset = remember {
        derivedStateOf {
            if (scrollState.firstVisibleItemIndex == 0) {
                scrollState.firstVisibleItemScrollOffset.toFloat()
            } else {
                headerHeightPx
            }
        }
    }

    val collapseFraction = remember {
        derivedStateOf {
            (scrollOffset.value / (headerHeightPx - collapsedHeightPx)).coerceIn(0f, 1f)
        }
    }

    val currentHeaderHeight = remember {
        derivedStateOf {
            (200.dp - with(density) { scrollOffset.value.toDp() }).coerceAtLeast(56.dp)
        }
    }

    val emojiAlpha = remember {
        derivedStateOf {
            (1f - collapseFraction.value * 1.5f).coerceIn(0f, 1f)
        }
    }

    val emojiScale = remember {
        derivedStateOf {
            (1f - collapseFraction.value).coerceIn(0.5f, 1f)
        }
    }

    val expandedNameAlpha = remember {
        derivedStateOf {
            (1f - collapseFraction.value * 2f).coerceIn(0f, 1f)
        }
    }

    val collapsedNameAlpha = remember {
        derivedStateOf {
            if (collapseFraction.value > 0.8f) (collapseFraction.value - 0.8f) * 5f else 0f
        }
    }

    val circleAlpha = remember {
        derivedStateOf {
            (1f - collapseFraction.value) * 0.4f
        }
    }

    // Dialog: Edit Profile
    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("✏️ Edit Character Profile", fontWeight = FontWeight.Black) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Character Name", fontWeight = FontWeight.Bold) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ComicRed)
                    )

                    OutlinedTextField(
                        value = editRole,
                        onValueChange = { editRole = it },
                        label = { Text("Character Role (Hero, Villain, etc.)", fontWeight = FontWeight.Bold) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ComicRed)
                    )

                    OutlinedTextField(
                        value = editPrompt,
                        onValueChange = { editPrompt = it },
                        label = { Text("Visual Appearance Details", fontWeight = FontWeight.Bold) },
                        minLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ComicRed)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEditCharacter(
                            character.copy(
                                name = editName,
                                role = editRole,
                                visualPrompt = editPrompt
                            )
                        )
                        showEditDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ComicRed),
                    border = BorderStroke(1.5.dp, Color.Black)
                ) {
                    Text("Save Changes", fontWeight = FontWeight.Black, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text("Cancel", fontWeight = FontWeight.Bold, color = Color.Gray)
                }
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.border(2.dp, Color.Black, RoundedCornerShape(12.dp))
        )
    }

    // Dialog: Redesign with AI
    if (showRedesignDialog) {
        AlertDialog(
            onDismissRequest = { showRedesignDialog = false },
            title = { Text("🎨 Redesign with AI", fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Input creative styling instructions:",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                    OutlinedTextField(
                        value = aiInstruction,
                        onValueChange = { aiInstruction = it },
                        minLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ComicRed),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRedesignCharacter(
                            character.copy(
                                visualPrompt = "A beautiful AI-redesigned version of ${character.name}: $aiInstruction."
                            )
                        )
                        showRedesignDialog = false
                        Toast.makeText(context, "AI styled ${character.name} with: $aiInstruction! ⚡🎨", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ComicRed),
                    border = BorderStroke(1.5.dp, Color.Black)
                ) {
                    Text("Redesign", fontWeight = FontWeight.Black, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRedesignDialog = false }) {
                    Text("Cancel", fontWeight = FontWeight.Bold, color = Color.Gray)
                }
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.border(2.dp, Color.Black, RoundedCornerShape(12.dp))
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF9F9F9))
    ) {
        // SCROLLABLE LIST OF PROFILE CARDS
        LazyColumn(
            state = scrollState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 200.dp, bottom = 100.dp)
        ) {
            // STICKY PROFILE HEADER
            stickyHeader {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ComicYellow)
                ) {
                    HorizontalDivider(color = Color.Black, thickness = 1.5.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "👤 CHARACTER PROFILE & DETAILS",
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            color = ComicDark,
                            letterSpacing = 1.sp
                        )
                    }
                    HorizontalDivider(color = Color.Black, thickness = 1.5.dp)
                }
            }

            // 2. Character Info Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .comicShadow(offset = 4, shape = RoundedCornerShape(12.dp))
                        .comicBorder(2, Color.Black, RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            Text(
                                text = character.name,
                                fontWeight = FontWeight.Black,
                                fontSize = 24.sp,
                                color = ComicDark
                            )
                            
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Role Chip
                                val roleColor = when (character.role) {
                                    "Hero" -> ComicRed
                                    "Villain" -> ComicBlue
                                    "Sidekick" -> Color(0xFF4CAF50)
                                    else -> ComicPurple
                                }
                                Box(
                                    modifier = Modifier
                                        .background(roleColor.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
                                        .border(1.5.dp, roleColor, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = if (character.name == "Alex Chen") "Main Hero" else character.role,
                                        color = roleColor,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 10.sp
                                    )
                                }

                                // Story Chip
                                Box(
                                    modifier = Modifier
                                        .background(ComicDark.copy(alpha = 0.05f), RoundedCornerShape(6.dp))
                                        .border(1.5.dp, ComicDark, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "📖 The Shadow Tiger's Awakening",
                                        color = ComicDark,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                        
                        IconButton(
                            onClick = { showEditDialog = true },
                            modifier = Modifier
                                .size(40.dp)
                                .background(ComicYellow, CircleShape)
                                .border(1.5.dp, Color.Black, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Character Info",
                                tint = ComicDark,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // 3. Visual Description Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .comicShadow(offset = 4, shape = RoundedCornerShape(12.dp))
                        .comicBorder(2, Color.Black, RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "🎨 Visual Appearance",
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp,
                            color = ComicDark
                        )

                        val appearanceText = when (character.name) {
                            "Alex Chen" -> "Tall teenage boy, 17 years old, athletic build. Short black hair with a white streak. Wears a red and black hoodie with a tiger symbol. Dark eyes that glow amber when powers activate..."
                            else -> character.visualPrompt
                        }

                        Text(
                            text = appearanceText,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = Color.DarkGray,
                            fontWeight = FontWeight.Medium
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showEditDialog = true },
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(1.5.dp, Color.Black),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ComicDark)
                            ) {
                                Text("Edit Appearance", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }

                            Button(
                                onClick = { onRegenerateArt(character) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = ComicYellow),
                                border = BorderStroke(1.5.dp, Color.Black)
                            ) {
                                Text("🔄 Regenerate Art", fontWeight = FontWeight.Black, color = ComicDark, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            // STICKY TRAITS HEADER
            stickyHeader {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ComicYellow)
                ) {
                    HorizontalDivider(color = Color.Black, thickness = 1.5.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "⚡ CHARACTER TRAITS & PERSONALITY",
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            color = ComicDark,
                            letterSpacing = 1.sp
                        )
                    }
                    HorizontalDivider(color = Color.Black, thickness = 1.5.dp)
                }
            }

            // 4. Character Stats / Traits Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .comicShadow(offset = 4, shape = RoundedCornerShape(12.dp))
                        .comicBorder(2, Color.Black, RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "⚡ Character Traits",
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp,
                            color = ComicDark
                        )

                        val allTraits = when (character.name) {
                            "Alex Chen" -> listOf(
                                Pair("🟢", "Brave"),
                                Pair("🟡", "Impulsive"),
                                Pair("🔵", "Loyal"),
                                Pair("🟠", "Creative"),
                                Pair("🔴", "Stubborn")
                            )
                            "Dr. Shadow" -> listOf(
                                Pair("🔴", "Cunning"),
                                Pair("🔴", "Ruthless"),
                                Pair("🔴", "Ambitious"),
                                Pair("🟡", "Obsessive"),
                                Pair("🔵", "Analytical")
                            )
                            else -> listOf(
                                Pair("🔵", "Loyal"),
                                Pair("🟠", "Witty"),
                                Pair("🟢", "Resourceful"),
                                Pair("🟡", "Curious"),
                                Pair("🟢", "Energetic")
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val rows = allTraits.chunked(3)
                            rows.forEach { rowTraits ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    rowTraits.forEach { (indicator, traitName) ->
                                        Box(
                                            modifier = Modifier
                                                .background(Color.White, RoundedCornerShape(8.dp))
                                                .border(1.5.dp, Color.Black, RoundedCornerShape(8.dp))
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(indicator, fontSize = 12.sp)
                                                Text(
                                                    text = traitName,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = ComicDark
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Personality Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .comicShadow(offset = 4, shape = RoundedCornerShape(12.dp))
                        .comicBorder(2, Color.Black, RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "🧠 Personality",
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp,
                            color = ComicDark
                        )

                        val (description, motivation, fear, goal) = when (character.name) {
                            "Alex Chen" -> listOf(
                                "Alex is passionate and deeply caring, though his impulsive nature often leads him into dangerous situations. He carries the weight of a legendary mantle but strives to remain a normal teen.",
                                "To protect his friends and honor his grandfather's legacy.",
                                "Losing control of his shadow abilities and hurting loved ones.",
                                "To defeat Dr. Shadow and master his spirit tiger form."
                            )
                            "Dr. Shadow" -> listOf(
                                "Dr. Shadow is a cold-hearted pragmatist who believes that power is the ultimate truth. He is intensely focused on acquiring ancient magical relics and fusing them with cutting-edge tech.",
                                "To achieve ultimate power and ascend beyond mortality.",
                                "Obscurity and being forgotten by history.",
                                "To harness the Shadow Tiger's core essence for his machines."
                            )
                            else -> listOf(
                                "Maya is a brilliant self-taught mechanic with boundless optimistic energy. She speaks incredibly fast, loves tinkering with broken things, and never backs down from a challenge.",
                                "To prove her worth and help her friends survive.",
                                "Being useless or left behind in times of danger.",
                                "To build the ultimate auxiliary suit to assist Alex."
                            )
                        }

                        Text(
                            text = description,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = Color.DarkGray,
                            fontWeight = FontWeight.Medium
                        )

                        Spacer(modifier = Modifier.height(4.dp))
                        HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f), thickness = 1.dp)
                        Spacer(modifier = Modifier.height(4.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row {
                                Text("Motivation: ", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = ComicDark)
                                Text(motivation, fontSize = 12.sp, color = Color.DarkGray)
                            }
                            Row {
                                Text("Fear: ", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = ComicDark)
                                Text(fear, fontSize = 12.sp, color = Color.DarkGray)
                            }
                            Row {
                                Text("Goal: ", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = ComicDark)
                                Text(goal, fontSize = 12.sp, color = Color.DarkGray)
                            }
                        }
                    }
                }
            }

            // STICKY DESIGN PALETTE & SCENES HEADER
            stickyHeader {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ComicYellow)
                ) {
                    HorizontalDivider(color = Color.Black, thickness = 1.5.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "🎨 COLOR PALETTE & SCENE LOG",
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            color = ComicDark,
                            letterSpacing = 1.sp
                        )
                    }
                    HorizontalDivider(color = Color.Black, thickness = 1.5.dp)
                }
            }

            // 6. Color Palette Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .comicShadow(offset = 4, shape = RoundedCornerShape(12.dp))
                        .comicBorder(2, Color.Black, RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "🎨 Color Palette",
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp,
                            color = ComicDark
                        )

                        val paletteColors = when (character.name) {
                            "Alex Chen" -> listOf(
                                Pair(Color(0xFFFF1744), "#FF1744"),
                                Pair(Color(0xFF1E1E1E), "#1E1E1E"),
                                Pair(Color(0xFFFFFFFF), "#FFFFFF"),
                                Pair(Color(0xFFFFB74D), "#FFB74D"),
                                Pair(Color(0xFF37474F), "#37474F")
                            )
                            "Dr. Shadow" -> listOf(
                                Pair(Color(0xFF4A148C), "#4A148C"),
                                Pair(Color(0xFF1A237E), "#1A237E"),
                                Pair(Color(0xFF0D47A1), "#0D47A1"),
                                Pair(Color(0xFF78909C), "#78909C"),
                                Pair(Color(0xFF000000), "#000000")
                            )
                            else -> listOf(
                                Pair(Color(0xFF00796B), "#00796B"),
                                Pair(Color(0xFF81C784), "#81C784"),
                                Pair(Color(0xFFFFD54F), "#FFD54F"),
                                Pair(Color(0xFF455A64), "#455A64"),
                                Pair(Color(0xFFECEFF1), "#ECEFF1")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            paletteColors.forEach { (colorValue, hexStr) ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.clickable {
                                        clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(hexStr))
                                        Toast.makeText(context, "Copied $hexStr to clipboard! 📋", Toast.LENGTH_SHORT).show()
                                    }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(60.dp)
                                            .background(colorValue, CircleShape)
                                            .border(2.dp, Color.Black, CircleShape)
                                    )
                                    Text(
                                        text = hexStr,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Gray
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 7. Scenes Appearance Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .comicShadow(offset = 4, shape = RoundedCornerShape(12.dp))
                        .comicBorder(2, Color.Black, RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val totalPanelsCount = if (character.name == "Alex Chen") 8 else if (character.name == "Dr. Shadow") 5 else 6
                        Text(
                            text = "📖 Appears In ($totalPanelsCount panels)",
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp,
                            color = ComicDark
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            (1..totalPanelsCount).forEach { panelIndex ->
                                Box(
                                    modifier = Modifier
                                        .size(width = 80.dp, height = 100.dp)
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(character.gradientStart.copy(alpha = 0.85f), character.gradientEnd.copy(alpha = 0.85f))
                                            ),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .border(1.5.dp, Color.Black, RoundedCornerShape(8.dp))
                                        .clickable {
                                            Toast.makeText(context, "Navigating to Panel $panelIndex in Editor! 📖", Toast.LENGTH_SHORT).show()
                                        }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(6.dp)
                                            .background(ComicYellow, RoundedCornerShape(4.dp))
                                            .border(1.dp, Color.Black, RoundedCornerShape(4.dp))
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "P$panelIndex",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black,
                                            color = ComicDark
                                        )
                                    }

                                    Text(
                                        text = "⚡",
                                        fontSize = 24.sp,
                                        modifier = Modifier.align(Alignment.Center)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // STICKY RELATIONSHIPS HEADER
            stickyHeader {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ComicYellow)
                ) {
                    HorizontalDivider(color = Color.Black, thickness = 1.5.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "👥 CHARACTER RELATIONSHIPS & ALLIANCES",
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            color = ComicDark,
                            letterSpacing = 1.sp
                        )
                    }
                    HorizontalDivider(color = Color.Black, thickness = 1.5.dp)
                }
            }

            // 8. Relationships Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .comicShadow(offset = 4, shape = RoundedCornerShape(12.dp))
                        .comicBorder(2, Color.Black, RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "👥 Relationships",
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp,
                            color = ComicDark
                        )

                        val relationships = when (character.name) {
                            "Alex Chen" -> listOf(
                                Triple("🟢", "Maya", "Best Friend"),
                                Triple("🔴", "Dr. Shadow", "Rival/Enemy"),
                                Triple("🟡", "Master Chen", "Mentor")
                            )
                            "Dr. Shadow" -> listOf(
                                Triple("🔴", "Alex Chen", "Arch-Nemesis"),
                                Triple("🟡", "Master Chen", "Former Ally"),
                                Triple("🔵", "Sector 7", "Shadow Corporation")
                            )
                            else -> listOf(
                                Triple("🟢", "Alex Chen", "Best Friend"),
                                Triple("🔴", "Dr. Shadow", "Dangerous Threat"),
                                Triple("🟡", "Master Chen", "Quirky Elder")
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            relationships.forEach { (emoji, relatedName, relationDesc) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFFFAFAFA), RoundedCornerShape(8.dp))
                                        .border(1.dp, Color.LightGray.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(emoji, fontSize = 14.sp)
                                        Text(
                                            text = relatedName,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 13.sp,
                                            color = ComicDark
                                        )
                                    }
                                    Text(
                                        text = relationDesc,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = Color.Gray
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 1. COLLAPSING TOOLBAR HEADER OVERLAY (Drawn over LazyColumn content)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(currentHeaderHeight.value)
                .background(
                    Brush.linearGradient(
                        colors = listOf(character.gradientStart, character.gradientEnd)
                    )
                )
                .drawBehind {
                    drawLine(
                        color = Color.Black,
                        start = androidx.compose.ui.geometry.Offset(0f, size.height),
                        end = androidx.compose.ui.geometry.Offset(size.width, size.height),
                        strokeWidth = 2.dp.toPx()
                    )
                }
        ) {
            // Large Centered Emoji (Fades/scales based on scroll)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = emojiAlpha.value
                        scaleX = emojiScale.value
                        scaleY = emojiScale.value
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(text = character.emoji, fontSize = 60.sp)
            }

            // Name at bottom of header (Fades out when collapsed)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 16.dp, bottom = 16.dp)
                    .graphicsLayer {
                        alpha = expandedNameAlpha.value
                    }
            ) {
                Text(
                    text = character.name,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 28.sp,
                    color = Color.White,
                    style = androidx.compose.ui.text.TextStyle(
                        shadow = androidx.compose.ui.graphics.Shadow(
                            color = Color.Black.copy(alpha = 0.5f),
                            offset = androidx.compose.ui.geometry.Offset(2f, 2f),
                            blurRadius = 4f
                        )
                    )
                )
            }

            // Collapsed standard top app bar title (Fades in when collapsed)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 56.dp)
                    .graphicsLayer {
                        alpha = collapsedNameAlpha.value
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = character.name,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = Color.White
                )
            }

            // Back button
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .padding(start = 8.dp, top = 8.dp)
                    .align(Alignment.TopStart)
                    .background(
                        color = Color.Black.copy(alpha = circleAlpha.value),
                        shape = CircleShape
                    )
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
        }

        // 9. BOTTOM ACTION BAR (Stays fixed at the bottom)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.White)
                .drawBehind {
                    drawLine(
                        color = Color.Black,
                        start = androidx.compose.ui.geometry.Offset(0f, 0f),
                        end = androidx.compose.ui.geometry.Offset(size.width, 0f),
                        strokeWidth = 2.dp.toPx()
                    )
                }
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { showEditDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    border = BorderStroke(2.dp, ComicDark),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ComicDark)
                ) {
                    Text("✏️ Edit Character", fontWeight = FontWeight.Black, fontSize = 13.sp)
                }

                Button(
                    onClick = { showRedesignDialog = true },
                    modifier = Modifier
                        .weight(1.2f)
                        .height(48.dp)
                        .comicShadow(offset = 3, shape = RoundedCornerShape(8.dp)),
                    colors = ButtonDefaults.buttonColors(containerColor = ComicRed),
                    border = BorderStroke(2.dp, Color.Black),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("🎨 Redesign with AI", fontWeight = FontWeight.Black, color = Color.White, fontSize = 13.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterDesignScreen(
    selectedGenre: String,
    selectedStyle: String,
    onBack: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Initialize list of 3 characters with realistic details
    var charactersList by remember { mutableStateOf(listOf(
        CharacterItem(
            name = "Alex Chen",
            role = "Hero",
            emoji = "🦸",
            gradientStart = Color(0xFFFF5722),
            gradientEnd = Color(0xFFFF9800),
            shortDesc = "A young outcast chosen by ancient spirits to wield the formidable power of the Shadow Tiger.",
            visualPrompt = "A teenage hero with messy black hair, wearing a dark leather jacket with orange flame accents, a glowing Tiger amulet on his chest, and eyes shimmering with orange fire.",
            traits = listOf("Brave", "Determined", "Impulsive"),
            colors = listOf(Color(0xFFD84315), Color(0xFFFFB74D), Color(0xFF37474F), Color(0xFF263238), Color(0xFFFFFFFF))
        ),
        CharacterItem(
            name = "Dr. Shadow",
            role = "Villain",
            emoji = "😈",
            gradientStart = Color(0xFF3F51B5),
            gradientEnd = Color(0xFF9C27B0),
            shortDesc = "A brilliant, power-hungry sorcerer-scientist seeking to harvest the Shadow Tiger's soul to fuel his machines.",
            visualPrompt = "A tall, gaunt villain in a dark purple high-collared trench coat, wearing high-tech glowing blue goggles, holding a brass cane capped with a shadowy energy matrix.",
            traits = listOf("Cunning", "Ruthless", "Ambitious"),
            colors = listOf(Color(0xFF4A148C), Color(0xFF0D47A1), Color(0xFF1A237E), Color(0xFF78909C), Color(0xFF000000))
        ),
        CharacterItem(
            name = "Maya",
            role = "Sidekick",
            emoji = "⭐",
            gradientStart = Color(0xFF4CAF50),
            gradientEnd = Color(0xFF009688),
            shortDesc = "A brilliant tech-scavenger and mechanic who aids Alex with gadgetry, sharp wit, and loyalty.",
            visualPrompt = "A cheerful girl with teal-dyed hair in pigtails, wearing oil-stained denim overalls, yellow work goggles pushed up on her forehead, carrying a wrench.",
            traits = listOf("Loyal", "Witty", "Resourceful"),
            colors = listOf(Color(0xFF00796B), Color(0xFF81C784), Color(0xFFFFD54F), Color(0xFF455A64), Color(0xFFECEFF1))
        )
    )) }

    // States
    var expandedIndexes by remember { mutableStateOf(setOf<Int>()) }
    var isRedesignSheetOpen by remember { mutableStateOf(false) }
    var redesignCharacterIndex by remember { mutableStateOf<Int?>(null) } // null means adding a new character
    var redesignPromptText by remember { mutableStateOf("") }
    var selectedStyleChip by remember { mutableStateOf("Keep Style") }
    
    // States for creating a new character
    var newCharName by remember { mutableStateOf("") }
    var newCharRole by remember { mutableStateOf("Hero") }

    var activeCharacterSheetItem by remember { mutableStateOf<CharacterItem?>(null) }

    if (activeCharacterSheetItem != null) {
        CharacterSheetScreen(
            character = activeCharacterSheetItem!!,
            onBack = { activeCharacterSheetItem = null },
            onEditCharacter = { updatedChar ->
                charactersList = charactersList.map {
                    if (it.name == updatedChar.name) updatedChar else it
                }
                activeCharacterSheetItem = updatedChar
            },
            onRedesignCharacter = { updatedChar ->
                charactersList = charactersList.map {
                    if (it.name == updatedChar.name) updatedChar else it
                }
                activeCharacterSheetItem = updatedChar
            },
            onRegenerateArt = { updatedChar ->
                val randomColors = listOf(
                    Color(0xFFFF1744), Color(0xFFFFD600), Color(0xFFFF6D00),
                    Color(0xFF2979FF), Color(0xFFAA00FF), Color(0xFF00E676),
                    Color(0xFF00E5FF), Color(0xFFE0E0E0), Color(0xFF1E1E1E)
                )
                val newChar = updatedChar.copy(
                    gradientStart = randomColors.random(),
                    gradientEnd = randomColors.random()
                )
                charactersList = charactersList.map {
                    if (it.name == newChar.name) newChar else it
                }
                activeCharacterSheetItem = newChar
                Toast.makeText(context, "Regenerated AI art for ${newChar.name}! 🎨✨", Toast.LENGTH_SHORT).show()
            }
        )
    } else {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFFF5F5F5))
        ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Top App Bar
            TopAppBar(
                title = {
                    Text(
                        text = "👤 Characters",
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        fontSize = 20.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            redesignCharacterIndex = null
                            redesignPromptText = ""
                            newCharName = ""
                            newCharRole = "Hero"
                            selectedStyleChip = "Keep Style"
                            isRedesignSheetOpen = true
                        }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                "Add Character +",
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFFFB300), // Amber for Character Design
                    titleContentColor = Color.White
                ),
                modifier = Modifier.border(0.5.dp, Color.LightGray.copy(alpha = 0.5f))
            )

            // 2. Character List / Scrollable Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                charactersList.forEachIndexed { index, character ->
                    val isExpanded = expandedIndexes.contains(index)
                    
                    // 3. Premium Character Trading Card
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .comicShadow(offset = 4, shape = RoundedCornerShape(16.dp))
                            .comicBorder(2, Color.Black, RoundedCornerShape(16.dp))
                            .clickable {
                                expandedIndexes = if (isExpanded) expandedIndexes - index else expandedIndexes + index
                            },
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column {
                            // Layout inside Card
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                // LEFT: 100x100dp Gradient Box with emoji
                                Box(
                                    modifier = Modifier
                                        .size(100.dp)
                                        .background(
                                            brush = Brush.linearGradient(
                                                colors = listOf(character.gradientStart, character.gradientEnd)
                                            ),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .border(1.5.dp, Color.Black, RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = character.emoji, fontSize = 44.sp)
                                }

                                // RIGHT COLUMN
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = character.name,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 18.sp,
                                        color = ComicDark
                                    )

                                    // Role chip
                                    val roleColor = when (character.role) {
                                        "Hero" -> ComicRed
                                        "Villain" -> ComicBlue
                                        "Sidekick" -> Color(0xFF4CAF50)
                                        else -> ComicPurple
                                    }
                                    Box(
                                        modifier = Modifier
                                            .background(roleColor.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                                            .border(1.dp, roleColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = character.role,
                                            color = roleColor,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                    }

                                    Text(
                                        text = character.shortDesc,
                                        fontSize = 13.sp,
                                        color = Color.Gray,
                                        maxLines = 2,
                                        lineHeight = 18.sp
                                    )
                                }
                            }

                            // Action buttons row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        redesignCharacterIndex = index
                                        redesignPromptText = ""
                                        selectedStyleChip = "Keep Style"
                                        isRedesignSheetOpen = true
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp),
                                    border = BorderStroke(1.5.dp, ComicDark),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ComicDark),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text("🎨 Redesign", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }

                                OutlinedButton(
                                    onClick = {
                                        expandedIndexes = if (isExpanded) expandedIndexes - index else expandedIndexes + index
                                    },
                                    modifier = Modifier
                                        .weight(1.1f)
                                        .height(36.dp),
                                    border = BorderStroke(1.5.dp, ComicDark),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ComicDark),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text("✏️ Edit Details", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }

                                OutlinedButton(
                                    onClick = {
                                        activeCharacterSheetItem = character
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp),
                                    border = BorderStroke(1.5.dp, ComicDark),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ComicDark),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text("📜 Sheet", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }

                            // Expanding character details section
                            AnimatedVisibility(
                                visible = isExpanded,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Spacer(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(Color.LightGray.copy(alpha = 0.5f))
                                    )

                                    // Visual description Section
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "Visual Description",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = ComicDark
                                        )
                                        Text(
                                            text = character.visualPrompt,
                                            fontSize = 13.sp,
                                            color = Color.DarkGray,
                                            lineHeight = 18.sp
                                        )
                                    }

                                    // Personality tags
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "Personality",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = ComicDark
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState())
                                        ) {
                                            character.traits.forEach { trait ->
                                                Box(
                                                    modifier = Modifier
                                                        .background(ComicYellow.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                                                        .border(1.dp, ComicYellow, RoundedCornerShape(12.dp))
                                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                                ) {
                                                    Text(
                                                        text = trait,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 11.sp,
                                                        color = ComicDark
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Color palette row
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "Color Palette",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = ComicDark
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            character.colors.forEach { color ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .background(color, CircleShape)
                                                        .border(1.5.dp, Color.Black, CircleShape)
                                                )
                                            }
                                        }
                                    }

                                    // Edit visual prompt multiline text field
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "Edit Visual Description",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = ComicDark
                                        )
                                        OutlinedTextField(
                                            value = character.visualPrompt,
                                            onValueChange = { newPrompt ->
                                                charactersList = charactersList.mapIndexed { idx, item ->
                                                    if (idx == index) item.copy(visualPrompt = newPrompt) else item
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            minLines = 2,
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, color = ComicDark),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = ComicRed,
                                                unfocusedBorderColor = Color.LightGray
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(100.dp)) // Avoid overlaps with bottom navigation bar and FAB
            }

            // 7. Bottom Navigation Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .border(BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.5f)))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    border = BorderStroke(2.dp, ComicDark),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ComicDark)
                ) {
                    Text("← Back", fontWeight = FontWeight.Black, fontSize = 14.sp)
                }

                Button(
                    onClick = onContinue,
                    modifier = Modifier
                        .weight(1.2f)
                        .height(50.dp)
                        .comicShadow(offset = 3, color = Color.Black, shape = RoundedCornerShape(8.dp))
                        .comicBorder(2, Color.Black, RoundedCornerShape(8.dp)),
                    colors = ButtonDefaults.buttonColors(containerColor = ComicRed),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Continue to Panels →", fontWeight = FontWeight.Black, color = Color.White, fontSize = 12.sp)
                }
            }
        }

        // 5. Custom FAB: Add Character
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 90.dp, end = 16.dp)
                .comicShadow(offset = 4, shape = RoundedCornerShape(16.dp))
                .comicBorder(2, Color.Black, RoundedCornerShape(16.dp))
                .background(ComicYellow, RoundedCornerShape(16.dp))
                .clickable {
                    redesignCharacterIndex = null
                    redesignPromptText = ""
                    newCharName = ""
                    newCharRole = "Hero"
                    selectedStyleChip = "Keep Style"
                    isRedesignSheetOpen = true
                }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add",
                    tint = ComicDark,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Add Character",
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                    color = ComicDark
                )
            }
        }

        // 4. Custom Slide-Up Bottom Sheet Overlay for AI Redesign or Creation
        AnimatedVisibility(
            visible = isRedesignSheetOpen,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.4f))
                    .clickable { isRedesignSheetOpen = false }
            ) {
                Card(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .clickable(enabled = false) {}
                        .comicShadow(offset = 6, shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                        .comicBorder(3, ComicDark, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Header block
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (redesignCharacterIndex != null) "Redesign Character" else "Create New Character",
                                fontWeight = FontWeight.Black,
                                fontSize = 20.sp,
                                color = ComicDark
                            )
                            IconButton(
                                onClick = { isRedesignSheetOpen = false },
                                modifier = Modifier
                                    .size(30.dp)
                                    .background(Color(0xFFEEEEEE), CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = Color.DarkGray,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        if (redesignCharacterIndex != null) {
                            // Existing Character Redesign Mode
                            val targetChar = charactersList[redesignCharacterIndex!!]
                            
                            Text(
                                text = "Adjusting features for ${targetChar.name} (${targetChar.role})",
                                fontSize = 14.sp,
                                color = Color.Gray,
                                fontWeight = FontWeight.Bold
                            )

                            OutlinedTextField(
                                value = redesignPromptText,
                                onValueChange = { redesignPromptText = it },
                                label = { Text("Describe changes...", fontWeight = FontWeight.Bold) },
                                placeholder = { Text("e.g. Make them taller, add a blue cape, change expression...") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 3,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ComicRed,
                                    unfocusedBorderColor = Color.LightGray,
                                    focusedLabelColor = ComicRed
                                )
                            )

                            // Style choices chips
                            Text(
                                text = "Artistic Direction",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = ComicDark
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("Keep Style", "More Realistic", "More Anime", "More Cartoony").forEach { style ->
                                    val isSelected = selectedStyleChip == style
                                    val chipBg = if (isSelected) ComicRed.copy(alpha = 0.15f) else Color.White
                                    val chipText = if (isSelected) ComicRed else ComicDark
                                    val chipBorder = if (isSelected) ComicRed else Color.LightGray
                                    
                                    Box(
                                        modifier = Modifier
                                            .background(chipBg, RoundedCornerShape(12.dp))
                                            .border(1.5.dp, chipBorder, RoundedCornerShape(12.dp))
                                            .clickable { selectedStyleChip = style }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = style,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = chipText
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    // Update visual prompt with edits
                                    val styleSuffix = if (selectedStyleChip != "Keep Style") " in a $selectedStyleChip art style" else ""
                                    val currentPrompt = targetChar.visualPrompt
                                    val editInstructions = redesignPromptText.trim()
                                    
                                    val updatedPrompt = if (editInstructions.isNotEmpty()) {
                                        "Updated: $currentPrompt. Changes requested: $editInstructions.$styleSuffix"
                                    } else {
                                        "$currentPrompt.$styleSuffix"
                                    }

                                    charactersList = charactersList.mapIndexed { idx, item ->
                                        if (idx == redesignCharacterIndex) item.copy(visualPrompt = updatedPrompt) else item
                                    }

                                    isRedesignSheetOpen = false
                                    Toast.makeText(context, "🔄 Character art regenerated successfully! ✨", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .comicShadow(offset = 3, color = Color.Black, shape = RoundedCornerShape(10.dp))
                                    .comicBorder(2, Color.Black, RoundedCornerShape(10.dp)),
                                colors = ButtonDefaults.buttonColors(containerColor = ComicRed),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    "🔄 Regenerate Character Art",
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    fontSize = 14.sp
                                )
                            }
                        } else {
                            // New Character Creation Mode
                            OutlinedTextField(
                                value = newCharName,
                                onValueChange = { newCharName = it },
                                label = { Text("Character Name", fontWeight = FontWeight.Bold) },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ComicRed,
                                    unfocusedBorderColor = Color.LightGray,
                                    focusedLabelColor = ComicRed
                                )
                            )

                            Text(
                                text = "Select Role",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = ComicDark
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                listOf("Hero", "Villain", "Sidekick").forEach { role ->
                                    val isSelected = newCharRole == role
                                    val roleColor = when (role) {
                                        "Hero" -> ComicRed
                                        "Villain" -> ComicBlue
                                        "Sidekick" -> Color(0xFF4CAF50)
                                        else -> ComicDark
                                    }
                                    val bg = if (isSelected) roleColor.copy(alpha = 0.15f) else Color.White
                                    val border = if (isSelected) roleColor else Color.LightGray
                                    
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .background(bg, RoundedCornerShape(10.dp))
                                            .border(2.dp, border, RoundedCornerShape(10.dp))
                                            .clickable { newCharRole = role }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(role, fontWeight = FontWeight.Black, fontSize = 13.sp, color = if (isSelected) roleColor else ComicDark)
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = redesignPromptText,
                                onValueChange = { redesignPromptText = it },
                                label = { Text("Visual Prompt / Describe appearance", fontWeight = FontWeight.Bold) },
                                placeholder = { Text("e.g. A seasoned veteran pilot with silver sideburns, a rugged flight suit, carrying a futuristic toolkit.") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 3,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ComicRed,
                                    unfocusedBorderColor = Color.LightGray,
                                    focusedLabelColor = ComicRed
                                )
                            )

                            Button(
                                onClick = {
                                    if (newCharName.trim().isEmpty()) {
                                        Toast.makeText(context, "Please enter a character name! 👤", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }

                                    val finalName = newCharName.trim()
                                    val isHero = newCharRole == "Hero"
                                    val isVillain = newCharRole == "Villain"
                                    val isSidekick = newCharRole == "Sidekick"

                                    val newChar = CharacterItem(
                                        name = finalName,
                                        role = newCharRole,
                                        emoji = if (isHero) "🦸" else if (isVillain) "😈" else "⭐",
                                        gradientStart = if (isHero) Color(0xFFFF5722) else if (isVillain) Color(0xFF3F51B5) else Color(0xFF4CAF50),
                                        gradientEnd = if (isHero) Color(0xFFFF9800) else if (isVillain) Color(0xFF9C27B0) else Color(0xFF009688),
                                        shortDesc = "A newly created $newCharRole who plays a central part in the comic story.",
                                        visualPrompt = redesignPromptText.trim().ifEmpty { "A custom character styled in $selectedStyle visual layout." },
                                        traits = if (isHero) listOf("Brave", "Daring", "Loyal") else if (isVillain) listOf("Ruthless", "Ambitious", "Mysterious") else listOf("Clever", "Loyal", "Supportive"),
                                        colors = if (isHero) listOf(ComicRed, ComicYellow, Color.White, Color.Black) else listOf(ComicBlue, ComicPurple, Color.DarkGray, Color.Black)
                                    )

                                    charactersList = charactersList + newChar
                                    isRedesignSheetOpen = false
                                    Toast.makeText(context, "✨ Character '$finalName' added successfully! 👤", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .comicShadow(offset = 3, color = Color.Black, shape = RoundedCornerShape(10.dp))
                                    .comicBorder(2, Color.Black, RoundedCornerShape(10.dp)),
                                colors = ButtonDefaults.buttonColors(containerColor = ComicRed),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    "✨ Create Character",
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    fontSize = 14.sp
                                )
                            }
                        }

                        TextButton(
                            onClick = { isRedesignSheetOpen = false },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Cancel",
                                color = Color.Gray,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
}

// ==========================================
// STORYBOARD SCREEN COMPOSABLES & MODELS
// ==========================================

data class StoryboardPanel(
    val id: String = java.util.UUID.randomUUID().toString(),
    val panelNumber: Int,
    val mood: String, // "Action", "Dialog", "Establishing"
    val description: String,
    val dialogue: String = "",
    val actionBubble: String = ""
)

fun Modifier.dashedBorder(
    width: androidx.compose.ui.unit.Dp,
    color: Color,
    cornerRadius: androidx.compose.ui.unit.Dp = 8.dp,
    dashLength: androidx.compose.ui.unit.Dp = 10.dp,
    gapLength: androidx.compose.ui.unit.Dp = 6.dp
) = this.drawWithContent {
    drawContent()
    val stroke = Stroke(
        width = width.toPx(),
        pathEffect = PathEffect.dashPathEffect(
            floatArrayOf(dashLength.toPx(), gapLength.toPx()),
            0f
        )
    )
    drawRoundRect(
        color = color,
        style = stroke,
        cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalAnimationApi::class)
@Composable
fun StoryboardScreen(
    selectedGenre: String,
    selectedStyle: String,
    onBack: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Initialize 4 pages with 6 panels each
    var storyboardPages by remember { mutableStateOf(mapOf(
        0 to listOf(
            StoryboardPanel(panelNumber = 1, mood = "Establishing", description = "Wide shot of the ancient Eclipse Spire surrounded by misty dark mountains under a crescent moon."),
            StoryboardPanel(panelNumber = 2, mood = "Action", description = "Alex leaps across the broken stone bridge, eyes flashing orange with Shadow Tiger sparks."),
            StoryboardPanel(panelNumber = 3, mood = "Dialog", description = "Maya waves her heavy wrench frantically, shouting a warning from the safe side."),
            StoryboardPanel(panelNumber = 4, mood = "Dialog", description = "Close-up of Alex looking determined, a blazing orange tiger shadow looming behind him."),
            StoryboardPanel(panelNumber = 5, mood = "Action", description = "A mechanical claw bursts out of the fog, striking the ground right where Alex stood."),
            StoryboardPanel(panelNumber = 6, mood = "Dialog", description = "Dr. Shadow watches from a control console, chuckling as his dark machines activate.")
        ),
        1 to listOf(
            StoryboardPanel(panelNumber = 1, mood = "Establishing", description = "Interior of Dr. Shadow's laboratory with towering electric tubes and copper pipes."),
            StoryboardPanel(panelNumber = 2, mood = "Dialog", description = "Alex and Maya slip behind a steam vent, looking at the glowing machine core."),
            StoryboardPanel(panelNumber = 3, mood = "Action", description = "Alex attempts to bypass the security console but sparks fly out, sounding an alarm."),
            StoryboardPanel(panelNumber = 4, mood = "Dialog", description = "Security constructs roll in, their optical sensors glowing crimson."),
            StoryboardPanel(panelNumber = 5, mood = "Action", description = "Maya hurls a sonic disruptor grenade, blowing up the lead droid in a brilliant blast."),
            StoryboardPanel(panelNumber = 6, mood = "Action", description = "The duo runs through a heavy blast door as it starts to slide shut.")
        ),
        2 to listOf(
            StoryboardPanel(panelNumber = 1, mood = "Establishing", description = "Top of the Eclipse Spire where stormy dark clouds gather around a massive energy transmitter."),
            StoryboardPanel(panelNumber = 2, mood = "Dialog", description = "Dr. Shadow raises his cane, welcoming Alex to his ultimate defeat."),
            StoryboardPanel(panelNumber = 3, mood = "Action", description = "Alex summons the Shadow Tiger's claws, charging forward with primal power."),
            StoryboardPanel(panelNumber = 4, mood = "Action", description = "Dr. Shadow deflects the attack with a dark forcefield, blasting Alex back."),
            StoryboardPanel(panelNumber = 5, mood = "Dialog", description = "Maya sneaks up behind the core, using her wrench to rewrite the overdrive sequence."),
            StoryboardPanel(panelNumber = 6, mood = "Action", description = "The transmitter overloads, casting blinding white light across the battlefield.")
        ),
        3 to listOf(
            StoryboardPanel(panelNumber = 1, mood = "Establishing", description = "The sun breaks through the clouds, illuminating a peaceful and saved Neo-Seoul."),
            StoryboardPanel(panelNumber = 2, mood = "Dialog", description = "Alex and Maya stand on the edge of the spire, looking out at the dawn."),
            StoryboardPanel(panelNumber = 3, mood = "Dialog", description = "Alex looks down at his tiger amulet, which now glows with a calm, warm orange light."),
            StoryboardPanel(panelNumber = 4, mood = "Dialog", description = "Maya gives Alex a friendly punch on the shoulder, smiling widely."),
            StoryboardPanel(panelNumber = 5, mood = "Establishing", description = "Close-up of the ancient grove blooming with new life as the shadow rot retreats."),
            StoryboardPanel(panelNumber = 6, mood = "Dialog", description = "The team walks off into the sunrise, ready for whatever adventure awaits next.")
        )
    )) }

    // Dynamic pages count
    var pageCountState by remember { mutableStateOf(4) }
    var selectedPageIndex by remember { mutableStateOf(0) }

    // Active page metadata
    var pageGenre by remember { mutableStateOf(selectedGenre) }
    var pageStyle by remember { mutableStateOf(selectedStyle) }

    // Dialog state for panel editor
    var isPanelEditorOpen by remember { mutableStateOf(false) }
    var editingPanelIndex by remember { mutableStateOf<Int?>(null) }
    var editingPanelDescription by remember { mutableStateOf("") }
    var editingPanelMood by remember { mutableStateOf("Action") }
    var editingPanelDialogue by remember { mutableStateOf("") }
    var editingPanelActionBubble by remember { mutableStateOf("") }

    // Tooltip popup trigger
    var activeTooltipIndex by remember { mutableStateOf<Int?>(null) }

    // Dialog state for changing page settings
    var isSettingsDialogOpen by remember { mutableStateOf(false) }
    var tempGenre by remember { mutableStateOf(pageGenre) }
    var tempStyle by remember { mutableStateOf(pageStyle) }
    var pageLayoutType by remember { mutableStateOf("GRID_2X3") }
    var tempLayoutType by remember { mutableStateOf("GRID_2X3") }

    var showPanelEditorScreen by remember { mutableStateOf(false) }
    var showDialogueEditorScreen by remember { mutableStateOf(false) }
    var showComicPreviewScreen by remember { mutableStateOf(false) }
    var showExportScreen by remember { mutableStateOf(false) }

    // Get panels for current page safely (fallback if empty)
    val currentPagePanels = storyboardPages[selectedPageIndex] ?: emptyList()

    if (showExportScreen) {
        ExportScreen(
            storyboardPages = storyboardPages,
            onBack = { showExportScreen = false }
        )
    } else if (showComicPreviewScreen) {
        ComicPreviewScreen(
            storyboardPages = storyboardPages,
            onBack = { showComicPreviewScreen = false },
            onEditPanel = { pageIndex, panelIndex ->
                selectedPageIndex = pageIndex
                editingPanelIndex = panelIndex
                showComicPreviewScreen = false
                showPanelEditorScreen = true
            },
            onEditDialogue = { pageIndex, panelIndex ->
                selectedPageIndex = pageIndex
                editingPanelIndex = panelIndex
                showComicPreviewScreen = false
                showDialogueEditorScreen = true
            },
            onSaveAll = { updatedPages ->
                storyboardPages = updatedPages
            },
            onExport = {
                showExportScreen = true
            }
        )
    } else if (showPanelEditorScreen && editingPanelIndex != null) {
        PanelEditorScreen(
            panels = currentPagePanels,
            selectedPanelIndex = editingPanelIndex!!,
            onBack = { showPanelEditorScreen = false },
            onSave = { updatedPanels ->
                storyboardPages = storyboardPages.toMutableMap().apply {
                    put(selectedPageIndex, updatedPanels)
                }
                showPanelEditorScreen = false
            },
            onOpenDialogueEditor = { activeIdx ->
                editingPanelIndex = activeIdx
                showPanelEditorScreen = false
                showDialogueEditorScreen = true
            }
        )
    } else if (showDialogueEditorScreen && editingPanelIndex != null) {
        DialogueEditorScreen(
            panels = currentPagePanels,
            selectedPanelIndex = editingPanelIndex!!,
            onBack = { showDialogueEditorScreen = false },
            onSave = { updatedPanels ->
                storyboardPages = storyboardPages.toMutableMap().apply {
                    put(selectedPageIndex, updatedPanels)
                }
                showDialogueEditorScreen = false
            }
        )
    } else {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFFF5F5F5))
        ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Top App Bar
            TopAppBar(
                title = {
                    Text(
                        text = "🎬 Storyboard",
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        fontSize = 20.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        Toast.makeText(context, "Regenerated all panel storyboards with AI! 🚀✨", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Regenerate All",
                            tint = Color.White
                        )
                    }
                    IconButton(onClick = {
                        showComicPreviewScreen = true
                    }) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = "Preview Flow",
                            tint = Color.White
                        )
                    }
                    IconButton(onClick = {
                        Toast.makeText(context, "Storyboard production options loaded!", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Menu",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF607D8B), // Blue Grey for Storyboard
                    titleContentColor = Color.White
                ),
                modifier = Modifier.border(0.5.dp, Color.LightGray.copy(alpha = 0.5f))
            )

            // 2. Page Tab Row
            ScrollableTabRow(
                selectedTabIndex = selectedPageIndex.coerceAtMost(pageCountState - 1),
                edgePadding = 16.dp,
                indicator = { tabPositions ->
                    val index = selectedPageIndex.coerceAtMost(pageCountState - 1)
                    if (index < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[index]),
                            color = ComicRed
                        )
                    }
                },
                containerColor = Color.White,
                contentColor = ComicDark
            ) {
                for (p in 0 until pageCountState) {
                    val pagePanelsCount = storyboardPages[p]?.size ?: 0
                    Tab(
                        selected = selectedPageIndex == p,
                        onClick = { selectedPageIndex = p },
                        text = {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "Page ${p + 1}",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 14.sp,
                                    color = if (selectedPageIndex == p) ComicRed else ComicDark
                                )
                                Text(
                                    text = "($pagePanelsCount panels)",
                                    fontSize = 10.sp,
                                    color = Color.Gray,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    )
                }
            }

            // Scrollable Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                // 7. Top Summary Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .comicShadow(offset = 3, shape = RoundedCornerShape(12.dp))
                        .comicBorder(2, ComicDark, RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Page ${selectedPageIndex + 1} Production Board",
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp,
                                color = ComicDark
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Page ${selectedPageIndex + 1} • ${currentPagePanels.size} panels • $pageGenre • $pageStyle style",
                                fontSize = 12.sp,
                                color = Color.Gray,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(
                            onClick = {
                                tempGenre = pageGenre
                                tempStyle = pageStyle
                                tempLayoutType = pageLayoutType
                                isSettingsDialogOpen = true
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .background(ComicYellow, CircleShape)
                                .border(1.5.dp, ComicDark, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Settings",
                                tint = ComicDark,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Header message for tooltip info
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "💡 Tap panel to edit details • Hold ≡ to inspect flow",
                        fontSize = 11.sp,
                        color = ComicDark.copy(alpha = 0.7f),
                        fontWeight = FontWeight.Bold
                    )
                }

                // 3. Panel Grid for current page with smooth AnimatedContent transition
                AnimatedContent(
                    targetState = selectedPageIndex,
                    transitionSpec = {
                        if (targetState > initialState) {
                            slideInHorizontally { width -> width } + fadeIn() togetherWith
                                    slideOutHorizontally { width -> -width } + fadeOut()
                        } else {
                            slideInHorizontally { width -> -width } + fadeIn() togetherWith
                                    slideOutHorizontally { width -> width } + fadeOut()
                        }.using(SizeTransform(clip = false))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { targetPage ->
                    val targetPagePanels = storyboardPages[targetPage] ?: emptyList()

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(if (pageLayoutType == "STRIP") 1 else 2),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(
                            items = targetPagePanels,
                            span = { index, _ ->
                                val isWide = (pageLayoutType == "FEATURE_TOP" && index == 0) ||
                                             (pageLayoutType == "FEATURE_BOTTOM" && index == targetPagePanels.size - 1)
                                GridItemSpan(if (isWide && pageLayoutType != "STRIP") 2 else 1)
                            }
                        ) { index, panel ->
                            Box(modifier = Modifier.fillMaxWidth()) {
                                // PANEL CARD
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(3f / 4f)
                                        .comicShadow(offset = 3, shape = RoundedCornerShape(8.dp))
                                        .comicBorder(2, Color.Black, RoundedCornerShape(8.dp))
                                        .clickable {
                                            editingPanelIndex = index
                                            editingPanelDescription = panel.description
                                            editingPanelMood = panel.mood
                                            editingPanelDialogue = panel.dialogue
                                            editingPanelActionBubble = panel.actionBubble
                                            showPanelEditorScreen = true
                                        },
                                    colors = CardDefaults.cardColors(containerColor = Color.White),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    val gradient = when (panel.mood) {
                                        "Action" -> Brush.linearGradient(listOf(Color(0xFFFF5722), Color(0xFFFF9800)))
                                        "Dialog" -> Brush.linearGradient(listOf(Color(0xFF2196F3), Color(0xFF00BCD4)))
                                        "Establishing" -> Brush.linearGradient(listOf(Color(0xFF4CAF50), Color(0xFF8BC34A)))
                                        else -> Brush.linearGradient(listOf(Color.LightGray, Color.DarkGray))
                                    }

                                    Box(modifier = Modifier.fillMaxSize()) {
                                        // Gradient Background
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(gradient)
                                        )

                                        // Central visual overlay representer
                                        Box(
                                            modifier = Modifier
                                                .size(50.dp)
                                                .background(Color.White.copy(alpha = 0.25f), CircleShape)
                                                .align(Alignment.Center),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = when (panel.mood) {
                                                    "Action" -> "💥"
                                                    "Dialog" -> "💬"
                                                    "Establishing" -> "🌄"
                                                    else -> "🖼️"
                                                },
                                                fontSize = 24.sp
                                            )
                                        }

                                        // Top row items
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            // Red panel badge
                                            Box(
                                                modifier = Modifier
                                                    .background(ComicRed, RoundedCornerShape(4.dp))
                                                    .border(1.dp, Color.Black, RoundedCornerShape(4.dp))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "#${panel.panelNumber}",
                                                    color = Color.White,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Black
                                                )
                                            }

                                            // Reorder handle icon (tap triggers tooltip)
                                            Box(
                                                modifier = Modifier
                                                    .background(Color.White, CircleShape)
                                                    .border(1.dp, Color.Black, CircleShape)
                                                    .size(24.dp)
                                                    .clickable {
                                                        activeTooltipIndex = if (activeTooltipIndex == index) null else index
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "≡",
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 14.sp,
                                                    color = ComicDark
                                                )
                                            }
                                        }

                                        // Bottom description overlay
                                        Column(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth()
                                                .background(Color.Black.copy(alpha = 0.65f))
                                                .padding(6.dp)
                                        ) {
                                            Text(
                                                text = panel.description,
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                maxLines = 2,
                                                lineHeight = 13.sp,
                                                overflow = TextOverflow.Ellipsis,
                                                fontWeight = FontWeight.Bold
                                            )

                                            Spacer(modifier = Modifier.height(4.dp))

                                            // Row containing edit dialogues / bottom right action buttons
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                // Small label indicating bubble exists
                                                if (panel.dialogue.isNotEmpty() || panel.actionBubble.isNotEmpty()) {
                                                    Text(
                                                        text = "💬 dialogue active",
                                                        color = ComicYellow,
                                                        fontSize = 8.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                } else {
                                                    Spacer(modifier = Modifier.width(1.dp))
                                                }

                                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    // Refresh button (Regenerate)
                                                    Box(
                                                        modifier = Modifier
                                                            .size(22.dp)
                                                            .background(Color.White, CircleShape)
                                                            .border(1.dp, Color.Black, CircleShape)
                                                            .clickable {
                                                                Toast.makeText(context, "Regenerating panel #${panel.panelNumber} art... 🤖✨", Toast.LENGTH_SHORT).show()
                                                            },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Refresh,
                                                            contentDescription = "Regenerate",
                                                            tint = ComicDark,
                                                            modifier = Modifier.size(11.dp)
                                                        )
                                                    }

                                                    // Chat button (Edit Dialog)
                                                    Box(
                                                        modifier = Modifier
                                                            .size(22.dp)
                                                            .background(Color.White, CircleShape)
                                                            .border(1.dp, Color.Black, CircleShape)
                                                            .clickable {
                                                                editingPanelIndex = index
                                                                editingPanelDescription = panel.description
                                                                editingPanelMood = panel.mood
                                                                editingPanelDialogue = panel.dialogue
                                                                editingPanelActionBubble = panel.actionBubble
                                                                showDialogueEditorScreen = true
                                                            },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Chat,
                                                            contentDescription = "Edit Dialogue",
                                                            tint = ComicDark,
                                                            modifier = Modifier.size(11.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Interactive Tooltip Overlay when handle clicked
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = activeTooltipIndex == index,
                                    enter = fadeIn() + scaleIn(),
                                    exit = fadeOut() + scaleOut(),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 32.dp, end = 6.dp)
                                ) {
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = ComicYellow),
                                        modifier = Modifier
                                            .width(150.dp)
                                            .border(1.5.dp, Color.Black, RoundedCornerShape(8.dp)),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Text(
                                                text = "Hold panel to reorder",
                                                fontWeight = FontWeight.Black,
                                                fontSize = 11.sp,
                                                color = ComicDark
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Drag or swap panels to build your page story.",
                                                fontSize = 9.sp,
                                                color = Color.DarkGray,
                                                lineHeight = 11.sp
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                // Quick Move Up button to demonstrate ordering
                                                TextButton(
                                                    onClick = {
                                                        if (index > 0) {
                                                            val updatedList = targetPagePanels.toMutableList()
                                                            val item = updatedList.removeAt(index)
                                                            updatedList.add(index - 1, item)
                                                            // Correct panelNumbers
                                                            val finalSorted = updatedList.mapIndexed { idx, p ->
                                                                p.copy(panelNumber = idx + 1)
                                                            }
                                                            storyboardPages = storyboardPages.toMutableMap().apply {
                                                                put(targetPage, finalSorted)
                                                            }
                                                            Toast.makeText(context, "Moved panel #${panel.panelNumber} up! 🔼", Toast.LENGTH_SHORT).show()
                                                        }
                                                        activeTooltipIndex = null
                                                    },
                                                    contentPadding = PaddingValues(0.dp),
                                                    modifier = Modifier.height(24.dp).weight(1f)
                                                ) {
                                                    Text("▲ Move Up", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = ComicDark)
                                                }

                                                // Quick Move Down button
                                                TextButton(
                                                    onClick = {
                                                        if (index < targetPagePanels.size - 1) {
                                                            val updatedList = targetPagePanels.toMutableList()
                                                            val item = updatedList.removeAt(index)
                                                            updatedList.add(index + 1, item)
                                                            // Correct panelNumbers
                                                            val finalSorted = updatedList.mapIndexed { idx, p ->
                                                                p.copy(panelNumber = idx + 1)
                                                            }
                                                            storyboardPages = storyboardPages.toMutableMap().apply {
                                                                put(targetPage, finalSorted)
                                                            }
                                                            Toast.makeText(context, "Moved panel #${panel.panelNumber} down! 🔽", Toast.LENGTH_SHORT).show()
                                                        }
                                                        activeTooltipIndex = null
                                                    },
                                                    contentPadding = PaddingValues(0.dp),
                                                    modifier = Modifier.height(24.dp).weight(1.1f)
                                                ) {
                                                    Text("▼ Move Down", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = ComicDark)
                                                }
                                            }
                                        }
                                    }
                                }
                             }
                        }

                        // ADD PANEL CARD
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(3f / 4f)
                                    .dashedBorder(width = 2.dp, color = Color.Gray, cornerRadius = 8.dp)
                                    .clickable {
                                        val newIndex = targetPagePanels.size + 1
                                        val newPanel = StoryboardPanel(
                                            panelNumber = newIndex,
                                            mood = listOf("Action", "Dialog", "Establishing").random(),
                                            description = "A dynamic new panel detail describing action matching your genre: $pageGenre."
                                        )
                                        storyboardPages = storyboardPages.toMutableMap().apply {
                                            put(targetPage, targetPagePanels + newPanel)
                                        }
                                        Toast.makeText(context, "Adding panel #$newIndex to Page ${targetPage + 1}... 🎨➕", Toast.LENGTH_SHORT).show()
                                    },
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFEEEEEE)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Add Panel",
                                        tint = Color.Gray,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        "Add Panel",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = Color.Gray
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Page Actions Row below grid
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .border(BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.3f)))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        val newPageIdx = pageCountState
                        storyboardPages = storyboardPages.toMutableMap().apply {
                            put(newPageIdx, listOf(
                                StoryboardPanel(panelNumber = 1, mood = "Establishing", description = "Opening scene establishing the location of the new act on Page ${newPageIdx + 1}."),
                                StoryboardPanel(panelNumber = 2, mood = "Dialog", description = "Characters meet and converse about the mystery of their quest on Page ${newPageIdx + 1}."),
                                StoryboardPanel(panelNumber = 3, mood = "Action", description = "A dramatic conflict unfolds to keep the pages tense on Page ${newPageIdx + 1}.")
                            ))
                        }
                        pageCountState++
                        selectedPageIndex = newPageIdx
                        Toast.makeText(context, "Page ${newPageIdx + 1} added! 🎬✨", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.height(36.dp),
                    border = BorderStroke(1.5.dp, ComicDark),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ComicDark),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Text("Add Page +", fontWeight = FontWeight.Black, fontSize = 11.sp)
                }

                Text(
                    text = "Page ${selectedPageIndex + 1} of $pageCountState",
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp,
                    color = ComicDark
                )

                OutlinedButton(
                    onClick = {
                        if (pageCountState > 1) {
                            val targetToDelete = selectedPageIndex
                            val updatedPages = storyboardPages.toMutableMap()
                            updatedPages.remove(targetToDelete)
                            
                            // Collapse and re-index remaining pages
                            val collapsedPages = mutableMapOf<Int, List<StoryboardPanel>>()
                            var newIdx = 0
                            for (p in 0 until pageCountState) {
                                if (p != targetToDelete) {
                                    val panels = updatedPages[p] ?: emptyList()
                                    collapsedPages[newIdx] = panels
                                    newIdx++
                                }
                            }
                            storyboardPages = collapsedPages
                            pageCountState--
                            selectedPageIndex = (selectedPageIndex - 1).coerceAtLeast(0)
                            Toast.makeText(context, "Deleted page! 🗑️", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "You need at least 1 page in your storyboard! ⚠️", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.height(36.dp),
                    border = BorderStroke(1.5.dp, ComicRed),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ComicRed),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Text("Delete Page", fontWeight = FontWeight.Black, fontSize = 11.sp)
                }
            }

            // 6. Bottom Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .border(BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.5f)))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    border = BorderStroke(2.dp, ComicDark),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ComicDark)
                ) {
                    Text("← Characters", fontWeight = FontWeight.Black, fontSize = 14.sp)
                }

                Button(
                    onClick = onContinue,
                    modifier = Modifier
                        .weight(1.2f)
                        .height(50.dp)
                        .comicShadow(offset = 3, color = Color.Black, shape = RoundedCornerShape(8.dp))
                        .comicBorder(2, Color.Black, RoundedCornerShape(8.dp)),
                    colors = ButtonDefaults.buttonColors(containerColor = ComicRed),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Preview Comic →", fontWeight = FontWeight.Black, color = Color.White, fontSize = 13.sp)
                }
            }
        }

        // --- 4. PANEL EDITOR DIALOG (ON TAP PANEL) ---
        if (isPanelEditorOpen && editingPanelIndex != null) {
            val panelIndex = editingPanelIndex!!
            val targetPanel = currentPagePanels[panelIndex]

            Dialog(onDismissRequest = { isPanelEditorOpen = false }) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .comicShadow(offset = 6, shape = RoundedCornerShape(16.dp))
                        .comicBorder(3, ComicDark, RoundedCornerShape(16.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Panel #${targetPanel.panelNumber} Editor",
                                fontWeight = FontWeight.Black,
                                fontSize = 18.sp,
                                color = ComicDark
                            )
                            IconButton(
                                onClick = { isPanelEditorOpen = false },
                                modifier = Modifier
                                    .size(30.dp)
                                    .background(Color(0xFFEEEEEE), CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = Color.DarkGray,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        // Description Field
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Scene Description / Prompt",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = ComicDark
                            )
                            OutlinedTextField(
                                value = editingPanelDescription,
                                onValueChange = { editingPanelDescription = it },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ComicRed,
                                    unfocusedBorderColor = Color.LightGray,
                                    focusedLabelColor = ComicRed
                                )
                            )
                        }

                        // Dialogue Speech Bubble Field
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Character Dialogue (Speech Bubble)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = ComicDark
                            )
                            OutlinedTextField(
                                value = editingPanelDialogue,
                                onValueChange = { editingPanelDialogue = it },
                                placeholder = { Text("What are the characters saying?") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 1,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ComicBlue,
                                    unfocusedBorderColor = Color.LightGray
                                )
                            )
                        }

                        // Action Bubble Field
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Action Bubble / Sound Effect",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = ComicDark
                            )
                            OutlinedTextField(
                                value = editingPanelActionBubble,
                                onValueChange = { editingPanelActionBubble = it },
                                placeholder = { Text("e.g. WHAM! KABOOM! CRASH!") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ComicOrange,
                                    unfocusedBorderColor = Color.LightGray
                                )
                            )
                        }

                        // Mood selector (Segmented chips)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Scene Mood (Changes Gradient)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = ComicDark
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("Action", "Dialog", "Establishing").forEach { mood ->
                                    val isSelected = editingPanelMood == mood
                                    val moodColor = when (mood) {
                                        "Action" -> ComicRed
                                        "Dialog" -> ComicBlue
                                        "Establishing" -> Color(0xFF4CAF50)
                                        else -> ComicDark
                                    }
                                    val bg = if (isSelected) moodColor.copy(alpha = 0.15f) else Color.White
                                    val border = if (isSelected) moodColor else Color.LightGray
                                    
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .background(bg, RoundedCornerShape(8.dp))
                                            .border(1.5.dp, border, RoundedCornerShape(8.dp))
                                            .clickable { editingPanelMood = mood }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = mood,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 11.sp,
                                            color = if (isSelected) moodColor else ComicDark
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { isPanelEditorOpen = false },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Cancel", color = Color.Gray, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = {
                                    val updatedPanels = currentPagePanels.toMutableList()
                                    updatedPanels[panelIndex] = targetPanel.copy(
                                        description = editingPanelDescription,
                                        mood = editingPanelMood,
                                        dialogue = editingPanelDialogue,
                                        actionBubble = editingPanelActionBubble
                                    )
                                    storyboardPages = storyboardPages.toMutableMap().apply {
                                        put(selectedPageIndex, updatedPanels)
                                    }
                                    isPanelEditorOpen = false
                                    Toast.makeText(context, "Saved panel details! 💾✨", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .weight(1.3f)
                                    .comicShadow(offset = 2, color = Color.Black, shape = RoundedCornerShape(8.dp))
                                    .comicBorder(2, Color.Black, RoundedCornerShape(8.dp)),
                                colors = ButtonDefaults.buttonColors(containerColor = ComicRed)
                            ) {
                                Text("Save Panel", fontWeight = FontWeight.Black, color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // --- PAGE SETTINGS EDIT DIALOG ---
        if (isSettingsDialogOpen) {
            Dialog(onDismissRequest = { isSettingsDialogOpen = false }) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .comicShadow(offset = 6, shape = RoundedCornerShape(16.dp))
                        .comicBorder(3, ComicDark, RoundedCornerShape(16.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Page Settings ⚙️",
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp,
                            color = ComicDark
                        )

                        OutlinedTextField(
                            value = tempGenre,
                            onValueChange = { tempGenre = it },
                            label = { Text("Page Genre", fontWeight = FontWeight.Bold) },
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = tempStyle,
                            onValueChange = { tempStyle = it },
                            label = { Text("Page Art Style", fontWeight = FontWeight.Bold) },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("Select Page Layout", fontWeight = FontWeight.Black, color = ComicDark, fontSize = 13.sp)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val layouts = listOf(
                                Pair("GRID_2X3", "Grid 2x3 🗓️"),
                                Pair("FEATURE_TOP", "Feature Top 🔝"),
                                Pair("FEATURE_BOTTOM", "Feature Bottom 🔚"),
                                Pair("STRIP", "Strip 🎞️")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                layouts.take(2).forEach { (type, label) ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .background(
                                                if (tempLayoutType == type) ComicYellow else Color(0xFFF5F5F5),
                                                RoundedCornerShape(8.dp)
                                            )
                                            .border(
                                                width = 1.5.dp,
                                                color = if (tempLayoutType == type) Color.Black else Color.Transparent,
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .clickable { tempLayoutType = type }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Black,
                                            textAlign = TextAlign.Center,
                                            color = ComicDark
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                layouts.drop(2).forEach { (type, label) ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .background(
                                                if (tempLayoutType == type) ComicYellow else Color(0xFFF5F5F5),
                                                RoundedCornerShape(8.dp)
                                            )
                                            .border(
                                                width = 1.5.dp,
                                                color = if (tempLayoutType == type) Color.Black else Color.Transparent,
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .clickable { tempLayoutType = type }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Black,
                                            textAlign = TextAlign.Center,
                                            color = ComicDark
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { isSettingsDialogOpen = false },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Cancel", color = Color.Gray, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = {
                                    pageGenre = tempGenre
                                    pageStyle = tempStyle
                                    pageLayoutType = tempLayoutType
                                    isSettingsDialogOpen = false
                                    Toast.makeText(context, "Page settings updated!", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .weight(1.2f)
                                    .comicShadow(offset = 2, color = Color.Black, shape = RoundedCornerShape(8.dp))
                                    .comicBorder(2, Color.Black, RoundedCornerShape(8.dp)),
                                colors = ButtonDefaults.buttonColors(containerColor = ComicRed)
                            ) {
                                Text("Save Settings", fontWeight = FontWeight.Black, color = Color.White)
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
// PANEL EDITOR SCREEN & COMPOSABLES
// ==========================================

data class ComicBubble(
    val id: String = java.util.UUID.randomUUID().toString(),
    val text: String,
    val type: String, // "Speech", "Thought", "Shout", "Caption", "SFX"
    val x: Float,
    val y: Float
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PanelEditorScreen(
    panels: List<StoryboardPanel>,
    selectedPanelIndex: Int,
    onBack: () -> Unit,
    onSave: (List<StoryboardPanel>) -> Unit,
    onOpenDialogueEditor: ((Int) -> Unit)? = null
) {
    val context = LocalContext.current
    var activeIndex by remember { mutableStateOf(selectedPanelIndex) }
    val editedPanelsList = remember { mutableStateListOf<StoryboardPanel>().apply { addAll(panels) } }

    val activePanel = editedPanelsList.getOrNull(activeIndex) ?: panels[0]

    var sceneDescription by remember { mutableStateOf("") }
    var selectedCameraAngle by remember { mutableStateOf("Medium") }
    var selectedMood by remember { mutableStateOf("Action") }

    // Dialogues list
    val dialoguesList = remember { mutableStateListOf<String>() }

    // Bubbles Map (stores bubbles list per panel index)
    val panelBubblesMap = remember {
        mutableStateMapOf<Int, List<ComicBubble>>().apply {
            put(
                selectedPanelIndex,
                listOf(
                    ComicBubble(
                        text = "I won't let you win, Shadow!",
                        type = "Speech",
                        x = 100f,
                        y = 120f
                    )
                )
            )
        }
    }

    // Active bubbles list
    val bubbles = remember { mutableStateListOf<ComicBubble>() }

    // Undo / Redo stacks
    val undoStack = remember { mutableStateListOf<List<ComicBubble>>() }
    val redoStack = remember { mutableStateListOf<List<ComicBubble>>() }

    val pushToUndo = {
        undoStack.add(bubbles.toList())
        redoStack.clear()
    }

    // Save active state to map
    val saveCurrentStateToActivePanel = {
        val currentPanel = editedPanelsList.getOrNull(activeIndex)
        if (currentPanel != null) {
            editedPanelsList[activeIndex] = currentPanel.copy(
                description = sceneDescription,
                mood = selectedMood,
                dialogue = dialoguesList.firstOrNull()?.substringAfter(": ") ?: ""
            )
        }
        panelBubblesMap[activeIndex] = bubbles.toList()
    }

    LaunchedEffect(activeIndex) {
        val panel = editedPanelsList.getOrNull(activeIndex)
        if (panel != null) {
            sceneDescription = panel.description
            selectedMood = panel.mood
            selectedCameraAngle = when (panel.panelNumber % 4) {
                0 -> "Bird's Eye"
                1 -> "Close-up"
                2 -> "Medium"
                else -> "Wide"
            }

            dialoguesList.clear()
            if (panel.dialogue.isNotEmpty()) {
                val lines = panel.dialogue.split("\n")
                lines.forEach { line ->
                    if (line.contains(":")) {
                        dialoguesList.add(line)
                    } else {
                        dialoguesList.add("Alex: $line")
                    }
                }
            } else {
                dialoguesList.add("Alex: I won't let you win, Shadow!")
                dialoguesList.add("Dr. Shadow: You cannot stop the inevitable!")
            }

            // Load bubbles
            val savedBubbles = panelBubblesMap[activeIndex]
            bubbles.clear()
            if (savedBubbles != null) {
                bubbles.addAll(savedBubbles)
            } else {
                bubbles.add(
                    ComicBubble(
                        text = "I won't let you win, Shadow!",
                        type = "Speech",
                        x = 100f,
                        y = 120f
                    )
                )
            }
            undoStack.clear()
            redoStack.clear()
        }
    }

    var selectedTool by remember { mutableStateOf("Select") }
    var selectedBubbleId by remember { mutableStateOf<String?>(null) }
    var showAiEditDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Panel #${activePanel.panelNumber} Editor",
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        saveCurrentStateToActivePanel()
                        onBack()
                    }) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (undoStack.isNotEmpty()) {
                                val prev = undoStack.removeLast()
                                redoStack.add(bubbles.toList())
                                bubbles.clear()
                                bubbles.addAll(prev)
                                Toast.makeText(context, "Undo successful ↺", Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = undoStack.isNotEmpty()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Undo,
                            contentDescription = "Undo",
                            tint = if (undoStack.isNotEmpty()) Color.White else Color.Gray
                        )
                    }
                    IconButton(
                        onClick = {
                            if (redoStack.isNotEmpty()) {
                                val next = redoStack.removeLast()
                                undoStack.add(bubbles.toList())
                                bubbles.clear()
                                bubbles.addAll(next)
                                Toast.makeText(context, "Redo successful ↻", Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = redoStack.isNotEmpty()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Redo,
                            contentDescription = "Redo",
                            tint = if (redoStack.isNotEmpty()) Color.White else Color.Gray
                        )
                    }
                    IconButton(onClick = {
                        saveCurrentStateToActivePanel()
                        onSave(editedPanelsList.toList())
                        Toast.makeText(context, "Changes saved successfully! 💾", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(imageVector = Icons.Default.Save, contentDescription = "Save", tint = ComicYellow)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ComicDark)
            )
        },
        containerColor = ComicBackground
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 2. Main panel canvas area (top 60% of screen)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .comicShadow(offset = 4, shape = RoundedCornerShape(12.dp))
                    .comicBorder(3, Color.Black, RoundedCornerShape(12.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF1A237E), Color(0xFF4A148C))
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .pointerInput(selectedTool) {
                        detectTapGestures { offset ->
                            if (selectedTool != "Select") {
                                pushToUndo()
                                val newBubble = ComicBubble(
                                    text = when (selectedTool) {
                                        "Speech" -> "I won't let you win, Shadow!"
                                        "Thought" -> "What if he is right?"
                                        "Shout" -> "BOOM!"
                                        "Caption" -> "Meanwhile..."
                                        "SFX" -> "WHOOSH!"
                                        else -> "New bubble"
                                    },
                                    type = selectedTool,
                                    x = offset.x,
                                    y = offset.y
                                )
                                bubbles.add(newBubble)
                                selectedBubbleId = newBubble.id
                                saveCurrentStateToActivePanel()
                            } else {
                                selectedBubbleId = null
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                // Background simulated art text
                Text(
                    text = "🎨 Panel Art",
                    color = Color.White.copy(alpha = 0.4f),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black
                )

                // Overlaid draggable bubbles
                bubbles.forEach { bubble ->
                    val isSelected = selectedBubbleId == bubble.id
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(bubble.x.roundToInt(), bubble.y.roundToInt()) }
                            .pointerInput(bubble.id, selectedTool) {
                                detectDragGestures(
                                    onDragStart = {
                                        if (selectedTool == "Select") {
                                            pushToUndo()
                                            selectedBubbleId = bubble.id
                                        }
                                    },
                                    onDrag = { change, dragAmount ->
                                        if (selectedTool == "Select" && selectedBubbleId == bubble.id) {
                                            change.consume()
                                            val index = bubbles.indexOfFirst { it.id == bubble.id }
                                            if (index != -1) {
                                                val b = bubbles[index]
                                                bubbles[index] = b.copy(
                                                    x = (b.x + dragAmount.x).coerceIn(0f, constraints.maxWidth.toFloat() - 100f),
                                                    y = (b.y + dragAmount.y).coerceIn(0f, constraints.maxHeight.toFloat() - 100f)
                                                )
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        saveCurrentStateToActivePanel()
                                    }
                                )
                            }
                    ) {
                        BubbleWidget(
                            bubble = bubble,
                            isSelected = isSelected,
                            onSelect = {
                                if (selectedTool == "Select") {
                                    selectedBubbleId = bubble.id
                                }
                            },
                            onDelete = {
                                pushToUndo()
                                bubbles.remove(bubble)
                                saveCurrentStateToActivePanel()
                            },
                            selectedTool = selectedTool
                        )
                    }
                }
            }

            // 4. Tool Palette
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .comicShadow(offset = 3, shape = RoundedCornerShape(12.dp))
                    .comicBorder(2, Color.Black, RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Tool Palette",
                        fontWeight = FontWeight.Black,
                        color = ComicDark,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        val tools = listOf(
                            Triple("Select", "👆", "Select"),
                            Triple("Speech Bubble", "💬", "Speech"),
                            Triple("Thought Bubble", "💭", "Thought"),
                            Triple("Shout", "📢", "Shout"),
                            Triple("Caption", "📝", "Caption"),
                            Triple("SFX", "⚡", "SFX"),
                            Triple("AI Edit", "🎨", "AI_Edit")
                        )

                        items(tools) { (name, emoji, type) ->
                            val isSelected = selectedTool == type
                            ToolButton(
                                name = name,
                                icon = emoji,
                                isSelected = isSelected,
                                onClick = {
                                    if (type == "AI_Edit") {
                                        showAiEditDialog = true
                                    } else {
                                        selectedTool = type
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // 5. Scene Details card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .comicShadow(offset = 3, shape = RoundedCornerShape(12.dp))
                    .comicBorder(2, Color.Black, RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "🎬 Scene Details",
                        fontWeight = FontWeight.Black,
                        color = ComicDark,
                        fontSize = 14.sp
                    )

                    Text(
                        text = "Scene Description",
                        fontWeight = FontWeight.Bold,
                        color = Color.Gray,
                        fontSize = 12.sp
                    )

                    OutlinedTextField(
                        value = sceneDescription,
                        onValueChange = { sceneDescription = it },
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = TextStyle(fontWeight = FontWeight.Medium),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ComicRed,
                            unfocusedBorderColor = Color.LightGray
                        )
                    )

                    // Camera Angle dropdown
                    var isDropdownExpanded by remember { mutableStateOf(false) }
                    val cameraAngles = listOf("Close-up", "Medium", "Wide", "Bird's Eye")

                    Text(
                        text = "Camera Angle",
                        fontWeight = FontWeight.Bold,
                        color = Color.Gray,
                        fontSize = 12.sp
                    )

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { isDropdownExpanded = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            border = BorderStroke(2.dp, Color.Black),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ComicDark)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedCameraAngle,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 13.sp
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Dropdown"
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = isDropdownExpanded,
                            onDismissRequest = { isDropdownExpanded = false },
                            modifier = Modifier
                                .fillMaxWidth(0.9f)
                                .background(Color.White)
                                .border(2.dp, Color.Black)
                        ) {
                            cameraAngles.forEach { angle ->
                                DropdownMenuItem(
                                    text = { Text(angle, fontWeight = FontWeight.Bold, color = ComicDark) },
                                    onClick = {
                                        selectedCameraAngle = angle
                                        isDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Mood Chips
                    Text(
                        text = "Mood",
                        fontWeight = FontWeight.Bold,
                        color = Color.Gray,
                        fontSize = 12.sp
                    )

                    val moodsList = listOf("Action", "Tense", "Dramatic", "Peaceful")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        moodsList.forEach { mood ->
                            val isMoodSelected = selectedMood == mood
                            val chipBg = if (isMoodSelected) ComicRed else Color.White
                            val chipText = if (isMoodSelected) Color.White else Color.Black
                            Box(
                                modifier = Modifier
                                    .background(chipBg, RoundedCornerShape(16.dp))
                                    .border(2.dp, Color.Black, RoundedCornerShape(16.dp))
                                    .clickable { selectedMood = mood }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = mood,
                                    color = chipText,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }

            // 7. Dialogue List card
            var isDialogueExpanded by remember { mutableStateOf(false) }
            var editingDialogueIndex by remember { mutableStateOf<Int?>(null) }
            var editingDialogueValue by remember { mutableStateOf("") }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .comicShadow(offset = 3, shape = RoundedCornerShape(12.dp))
                    .comicBorder(2, Color.Black, RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isDialogueExpanded = !isDialogueExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("💬", fontSize = 18.sp)
                            Text(
                                text = "Dialogues (${dialoguesList.size})",
                                fontWeight = FontWeight.Black,
                                color = ComicDark,
                                fontSize = 14.sp
                            )
                            if (onOpenDialogueEditor != null) {
                                Box(
                                    modifier = Modifier
                                        .background(ComicRed, RoundedCornerShape(4.dp))
                                        .border(1.dp, Color.Black, RoundedCornerShape(4.dp))
                                        .clickable { onOpenDialogueEditor.invoke(activeIndex) }
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "✏️ FULL EDITOR",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                        }
                        Icon(
                            imageVector = if (isDialogueExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = "Expand Dialogues",
                            tint = ComicDark
                        )
                    }

                    if (isDialogueExpanded) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            dialoguesList.forEachIndexed { idx, line ->
                                if (editingDialogueIndex == idx) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = editingDialogueValue,
                                            onValueChange = { editingDialogueValue = it },
                                            modifier = Modifier.weight(1f),
                                            singleLine = true,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = ComicBlue,
                                                unfocusedBorderColor = Color.LightGray
                                            )
                                        )
                                        IconButton(
                                            onClick = {
                                                if (editingDialogueValue.isNotBlank()) {
                                                    dialoguesList[idx] = editingDialogueValue
                                                }
                                                editingDialogueIndex = null
                                            }
                                        ) {
                                            Icon(imageVector = Icons.Default.Done, contentDescription = "Done", tint = Color.Green)
                                        }
                                        IconButton(onClick = { editingDialogueIndex = null }) {
                                            Icon(imageVector = Icons.Default.Close, contentDescription = "Cancel", tint = ComicRed)
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color(0xFFF9F9F9), RoundedCornerShape(8.dp))
                                            .border(1.dp, Color.LightGray, RoundedCornerShape(8.dp))
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val parts = line.split(":", limit = 2)
                                        val speaker = parts.getOrNull(0) ?: "Alex"
                                        val txt = parts.getOrNull(1)?.trim() ?: ""

                                        Row(
                                            modifier = Modifier.weight(1f),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "[$speaker]:",
                                                fontWeight = FontWeight.Black,
                                                color = ComicRed,
                                                fontSize = 12.sp
                                            )
                                            Text(
                                                text = txt,
                                                color = ComicDark,
                                                fontSize = 12.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            IconButton(
                                                onClick = {
                                                    editingDialogueIndex = idx
                                                    editingDialogueValue = line
                                                },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Edit,
                                                    contentDescription = "Edit",
                                                    tint = ComicBlue,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    dialoguesList.removeAt(idx)
                                                },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete",
                                                    tint = ComicRed,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    dialoguesList.add("Character: dialogue text")
                                    editingDialogueIndex = dialoguesList.lastIndex
                                    editingDialogueValue = "Character: dialogue text"
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(40.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ComicDark),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add Dialogue",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "+ Add Dialogue",
                                    color = Color.White,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }

            // 8. Bottom navigation
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        if (activeIndex > 0) {
                            saveCurrentStateToActivePanel()
                            activeIndex--
                        }
                    },
                    enabled = activeIndex > 0
                ) {
                    Text(
                        text = "← Previous Panel",
                        color = if (activeIndex > 0) ComicRed else Color.Gray,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp
                    )
                }

                Text(
                    text = "← Back to Storyboard",
                    color = ComicBlue,
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .clickable {
                            saveCurrentStateToActivePanel()
                            onBack()
                        }
                        .padding(8.dp)
                )

                TextButton(
                    onClick = {
                        if (activeIndex < editedPanelsList.lastIndex) {
                            saveCurrentStateToActivePanel()
                            activeIndex++
                        }
                    },
                    enabled = activeIndex < editedPanelsList.lastIndex
                ) {
                    Text(
                        text = "Next Panel →",
                        color = if (activeIndex < editedPanelsList.lastIndex) ComicRed else Color.Gray,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }

    // 6. AI Edit dialog
    var aiEditPrompt by remember { mutableStateOf("") }
    val aiHints = listOf("Add rain", "Make darker", "More dramatic")

    if (showAiEditDialog) {
        AlertDialog(
            onDismissRequest = { showAiEditDialog = false },
            title = {
                Text("🤖 AI Edit This Panel", fontWeight = FontWeight.Black, color = ComicDark)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = aiEditPrompt,
                        onValueChange = { aiEditPrompt = it },
                        label = { Text("Describe what to change...") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ComicRed,
                            unfocusedBorderColor = Color.LightGray
                        )
                    )
                    Text(
                        text = "Suggested prompts:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Gray
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        aiHints.forEach { hint ->
                            Box(
                                modifier = Modifier
                                    .background(Color.White, RoundedCornerShape(12.dp))
                                    .border(1.dp, Color.LightGray, RoundedCornerShape(12.dp))
                                    .clickable { aiEditPrompt = hint }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = hint,
                                    fontSize = 11.sp,
                                    color = ComicDark,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        Toast.makeText(context, "AI is regenerating panel art with: '$aiEditPrompt'... 🎨✨", Toast.LENGTH_LONG).show()
                        showAiEditDialog = false
                        aiEditPrompt = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ComicRed)
                ) {
                    Text("Regenerate", fontWeight = FontWeight.Black, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAiEditDialog = false }) {
                    Text("Cancel", color = Color.Gray, fontWeight = FontWeight.Bold)
                }
            },
            containerColor = Color.White,
            modifier = Modifier.border(3.dp, Color.Black, RoundedCornerShape(16.dp))
        )
    }
}

@Composable
fun ToolButton(
    name: String,
    icon: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val animatedBgColor by animateColorAsState(
        targetValue = if (isSelected) ComicRed else Color.White,
        label = "toolBg"
    )
    val contentColor = if (isSelected) Color.White else ComicDark

    Box(
        modifier = Modifier
            .background(animatedBgColor, RoundedCornerShape(12.dp))
            .comicBorder(2, Color.Black, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(text = icon, fontSize = 16.sp)
            Text(
                text = name,
                color = contentColor,
                fontWeight = FontWeight.Black,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
fun BubbleWidget(
    bubble: ComicBubble,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
    selectedTool: String
) {
    Box(
        modifier = Modifier
            .padding(12.dp)
            .clickable { onSelect() }
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            when (bubble.type) {
                "Speech" -> {
                    Column(horizontalAlignment = Alignment.Start) {
                        Box(
                            modifier = Modifier
                                .background(Color.White, RoundedCornerShape(12.dp))
                                .border(
                                    width = if (isSelected) 3.dp else 2.dp,
                                    color = if (isSelected) ComicBlue else Color.Black,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = bubble.text,
                                color = Color.Black,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                        // Tail pointing down-left
                        Canvas(
                            modifier = Modifier
                                .size(16.dp)
                                .offset(x = 12.dp, y = (-2).dp)
                        ) {
                            val path = Path().apply {
                                moveTo(0f, 0f)
                                lineTo(size.width, 0f)
                                lineTo(0f, size.height)
                                close()
                            }
                            drawPath(path, color = Color.White)
                            drawLine(
                                color = Color.Black,
                                start = Offset(0f, 0f),
                                end = Offset(0f, size.height),
                                strokeWidth = 2.dp.toPx()
                            )
                            drawLine(
                                color = Color.Black,
                                start = Offset(size.width, 0f),
                                end = Offset(0f, size.height),
                                strokeWidth = 2.dp.toPx()
                            )
                        }
                    }
                }
                "Thought" -> {
                    Column(horizontalAlignment = Alignment.Start) {
                        Box(
                            modifier = Modifier
                                .background(Color.White, RoundedCornerShape(16.dp))
                                .border(
                                    width = if (isSelected) 3.dp else 2.dp,
                                    color = if (isSelected) ComicBlue else Color.Black,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = bubble.text,
                                color = Color.Black,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                        // 3 small dots for thought trail
                        Row(
                            modifier = Modifier.padding(start = 16.dp, top = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(modifier = Modifier.size(8.dp).background(Color.White, CircleShape).border(1.5.dp, Color.Black, CircleShape))
                            Box(modifier = Modifier.size(6.dp).background(Color.White, CircleShape).border(1.5.dp, Color.Black, CircleShape))
                            Box(modifier = Modifier.size(4.dp).background(Color.White, CircleShape).border(1.5.dp, Color.Black, CircleShape))
                        }
                    }
                }
                "Shout" -> {
                    Box(
                        modifier = Modifier
                            .background(ComicYellow, RoundedCornerShape(4.dp))
                            .border(
                                width = if (isSelected) 3.dp else 2.dp,
                                color = if (isSelected) ComicBlue else ComicRed,
                                shape = RoundedCornerShape(4.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = bubble.text.uppercase(),
                            color = ComicRed,
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            fontStyle = FontStyle.Italic
                        )
                    }
                }
                "Caption" -> {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFFFFF9C4), RoundedCornerShape(0.dp))
                            .border(
                                width = if (isSelected) 3.dp else 2.dp,
                                color = if (isSelected) ComicBlue else Color.Black,
                                shape = RoundedCornerShape(0.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = bubble.text,
                            color = Color.Black,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
                "SFX" -> {
                    Box(
                        modifier = Modifier
                            .graphicsLayer(rotationZ = -8f)
                            .padding(4.dp)
                    ) {
                        Text(
                            text = bubble.text.uppercase(),
                            color = ComicRed,
                            fontWeight = FontWeight.Black,
                            fontSize = 22.sp,
                            style = TextStyle(
                                shadow = Shadow(
                                    color = Color.Black,
                                    offset = Offset(3f, 3f),
                                    blurRadius = 1f
                                )
                            )
                        )
                    }
                }
            }
        }

        if (isSelected) {
            // Delete button top-right
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 8.dp, y = (-8).dp)
                    .size(20.dp)
                    .background(ComicRed, CircleShape)
                    .border(1.5.dp, Color.Black, CircleShape)
                    .clickable { onDelete() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Delete Bubble",
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }

            // Drag handle bottom-right
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 8.dp, y = 8.dp)
                    .size(20.dp)
                    .background(ComicYellow, CircleShape)
                    .border(1.5.dp, Color.Black, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "⊹",
                    color = Color.Black,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }
    }
}

// ==========================================
// DIALOGUE EDITOR SCREEN & COMPOSABLES
// ==========================================

data class DialogueEntry(
    val id: String = java.util.UUID.randomUUID().toString(),
    val character: String,
    val type: String, // "Speech", "Thought", "Shout", "Whisper", "Caption", "Sound FX"
    val text: String,
    val emotion: String = "Neutral"
)

// Helper to parse dialogues from string
fun parseDialogues(dialogueStr: String): List<DialogueEntry> {
    if (dialogueStr.isEmpty()) return emptyList()
    return dialogueStr.split("\n").mapNotNull { line ->
        if (line.isBlank()) return@mapNotNull null
        // Format can be: "Character (Type) [Emotion]: Text" or "Character: Text"
        val regex = Regex("""^([^:()\[\]]+)(?:\s*\(([^)]+)\))?(?:\s*\[([^\]]+)\])?\s*:\s*(.*)$""")
        val match = regex.find(line)
        if (match != null) {
            val char = match.groupValues[1].trim()
            val type = match.groupValues[2].trim().ifEmpty { "Speech" }
            val emotion = match.groupValues[3].trim().ifEmpty { "Neutral" }
            val txt = match.groupValues[4].trim()
            DialogueEntry(character = char, type = type, text = txt, emotion = emotion)
        } else {
            // Fallback
            if (line.contains(":")) {
                val parts = line.split(":", limit = 2)
                DialogueEntry(character = parts[0].trim(), type = "Speech", text = parts[1].trim(), emotion = "Neutral")
            } else {
                DialogueEntry(character = "Alex", type = "Speech", text = line.trim(), emotion = "Neutral")
            }
        }
    }
}

// Helper to format dialogues to string
fun formatDialogues(entries: List<DialogueEntry>): String {
    return entries.joinToString("\n") { entry ->
        "${entry.character} (${entry.type}) [${entry.emotion}]: ${entry.text}"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogueEditorScreen(
    panels: List<StoryboardPanel>,
    selectedPanelIndex: Int,
    onBack: () -> Unit,
    onSave: (List<StoryboardPanel>) -> Unit
) {
    val context = LocalContext.current
    val panel = panels.getOrNull(selectedPanelIndex) ?: return

    // Load initial dialogues
    val dialogues = remember {
        mutableStateListOf<DialogueEntry>().apply {
            addAll(parseDialogues(panel.dialogue))
        }
    }

    // Active editing state
    var selectedCharacter by remember { mutableStateOf("Alex") }
    var selectedBubbleType by remember { mutableStateOf("Speech") }
    var dialogueText by remember { mutableStateOf("") }
    var selectedEmotion by remember { mutableStateOf("Neutral") }
    var editingId by remember { mutableStateOf<String?>(null) }

    // AI suggestions state
    var aiContextText by remember { mutableStateOf(panel.description) }
    val suggestions = remember { mutableStateListOf<String>() }
    var isSuggestionsGenerated by remember { mutableStateOf(false) }

    // Character list with colors & emojis
    val characters = listOf(
        Triple("Alex", ComicRed, "🔴"),
        Triple("Dr. Shadow", ComicBlue, "🔵"),
        Triple("Maya", Color(0xFF4CAF50), "🟢"),
        Triple("Narrator", ComicPurple, "📖")
    )

    // Bubble types with icons
    val bubbleTypes = listOf(
        Pair("Speech", "💬"),
        Pair("Thought", "💭"),
        Pair("Shout", "📢"),
        Pair("Whisper", "🤫"),
        Pair("Caption", "📝"),
        Pair("Sound FX", "⚡")
    )

    // Emotions list
    val emotions = listOf("Neutral", "Happy", "Angry", "Surprised", "Sad", "Scared")

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "💬 Edit Dialogue - Panel #${panel.panelNumber}",
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = {
                        // AI Generate All dialogues in the panel
                        dialogues.clear()
                        dialogues.addAll(
                            listOf(
                                DialogueEntry(character = "Alex", type = "Speech", text = "This ends now, Shadow. For everyone you've hurt.", emotion = "Angry"),
                                DialogueEntry(character = "Dr. Shadow", type = "Shout", text = "You cannot stop the inevitable! Feel the dark sparks!", emotion = "Angry"),
                                DialogueEntry(character = "Maya", type = "Whisper", text = "Alex, watch out! He's targeting the transmitter!", emotion = "Scared")
                            )
                        )
                        Toast.makeText(context, "AI generated all dialogues! ✨🤖", Toast.LENGTH_LONG).show()
                    }) {
                        Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = "AI Generate All", tint = ComicYellow)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ComicDark)
            )
        },
        containerColor = ComicBackground
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 2. Panel Thumbnail Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .comicShadow(offset = 3, shape = RoundedCornerShape(12.dp))
                    .comicBorder(2, Color.Black, RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Thumbnail placeholder (gradient matching panel mood)
                    val gradient = when (panel.mood) {
                        "Action" -> Brush.linearGradient(listOf(Color(0xFFFF5722), Color(0xFFFF9800)))
                        "Dialog" -> Brush.linearGradient(listOf(Color(0xFF2196F3), Color(0xFF00BCD4)))
                        "Establishing" -> Brush.linearGradient(listOf(Color(0xFF4CAF50), Color(0xFF8BC34A)))
                        else -> Brush.linearGradient(listOf(Color.LightGray, Color.DarkGray))
                    }

                    Box(
                        modifier = Modifier
                            .size(width = 120.dp, height = 90.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(gradient)
                            .comicBorder(2, Color.Black, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "#${panel.panelNumber}",
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 24.sp,
                            style = TextStyle(
                                shadow = Shadow(color = Color.Black, offset = Offset(2f, 2f), blurRadius = 4f)
                            )
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Panel #${panel.panelNumber}",
                            fontWeight = FontWeight.Black,
                            color = ComicDark,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = panel.description,
                            color = Color.Gray,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // 3. Character Selector Row
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Speaking Character",
                    fontWeight = FontWeight.Black,
                    color = ComicDark,
                    fontSize = 14.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    characters.forEach { (name, color, emoji) ->
                        val isSelected = selectedCharacter == name
                        val borderStroke = if (isSelected) BorderStroke(3.dp, ComicRed) else BorderStroke(2.dp, Color.Black)
                        Row(
                            modifier = Modifier
                                .background(if (isSelected) Color.White else Color(0xFFF5F5F5), RoundedCornerShape(24.dp))
                                .border(borderStroke, RoundedCornerShape(24.dp))
                                .clickable { selectedCharacter = name }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .background(color, CircleShape)
                                    .border(1.dp, Color.Black, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = emoji, fontSize = 12.sp)
                            }
                            Text(
                                text = name,
                                fontWeight = FontWeight.Black,
                                color = ComicDark,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            // 4. Dialogue Type Selector Row
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Bubble Type",
                    fontWeight = FontWeight.Black,
                    color = ComicDark,
                    fontSize = 14.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    bubbleTypes.forEach { (type, icon) ->
                        val isSelected = selectedBubbleType == type
                        val borderStroke = if (isSelected) BorderStroke(3.dp, ComicRed) else BorderStroke(2.dp, Color.Black)
                        Card(
                            modifier = Modifier
                                .width(110.dp)
                                .height(65.dp)
                                .clickable { selectedBubbleType = type },
                            border = borderStroke,
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = if (isSelected) Color(0xFFFFF3F3) else Color.White)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(6.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(text = icon, fontSize = 20.sp)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = type,
                                    fontWeight = FontWeight.Black,
                                    color = ComicDark,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }

            // 5. Text Composition Area
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .comicShadow(offset = 3, shape = RoundedCornerShape(12.dp))
                    .comicBorder(2, Color.Black, RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "📝 Dialogue Composition",
                        fontWeight = FontWeight.Black,
                        color = ComicDark,
                        fontSize = 14.sp
                    )

                    OutlinedTextField(
                        value = dialogueText,
                        onValueChange = { if (it.length <= 150) dialogueText = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 4,
                        maxLines = 4,
                        placeholder = { Text("Type dialogue here...") },
                        label = { Text("Dialogue Text") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ComicRed,
                            unfocusedBorderColor = Color.LightGray
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = "${dialogueText.length}/150 characters",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (dialogueText.length >= 140) ComicRed else Color.Gray
                        )
                    }

                    Text(
                        text = "Character Emotion",
                        fontWeight = FontWeight.Black,
                        color = ComicDark,
                        fontSize = 12.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        emotions.forEach { emo ->
                            val isSelected = selectedEmotion == emo
                            val chipBg = if (isSelected) ComicRed else Color.White
                            val chipText = if (isSelected) Color.White else ComicDark
                            Box(
                                modifier = Modifier
                                    .background(chipBg, RoundedCornerShape(16.dp))
                                    .border(2.dp, Color.Black, RoundedCornerShape(16.dp))
                                    .clickable { selectedEmotion = emo }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = emo,
                                    color = chipText,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }

            // 6. AI Dialogue Generation Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .comicShadow(offset = 3, shape = RoundedCornerShape(12.dp))
                    .comicBorder(2, Color.Black, RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "✨ AI Suggestions",
                        fontWeight = FontWeight.Black,
                        color = ComicDark,
                        fontSize = 14.sp
                    )

                    OutlinedTextField(
                        value = aiContextText,
                        onValueChange = { aiContextText = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Context:") },
                        placeholder = { Text("What's happening in this panel...") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ComicBlue,
                            unfocusedBorderColor = Color.LightGray
                        )
                    )

                    Button(
                        onClick = {
                            suggestions.clear()
                            suggestions.addAll(
                                listOf(
                                    "You'll never defeat me, not while I still breathe!",
                                    "This ends now, Shadow. For everyone you've hurt.",
                                    "I trained my whole life for this moment!"
                                )
                            )
                            isSuggestionsGenerated = true
                            Toast.makeText(context, "AI suggestions ready! ✨🤖", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = ComicBlue),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Generate Suggestions", fontWeight = FontWeight.Black, color = Color.White)
                    }

                    // Slide-up + fade animation for suggestion cards
                    AnimatedVisibility(
                        visible = isSuggestionsGenerated && suggestions.isNotEmpty(),
                        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            suggestions.forEach { sugText ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, Color.LightGray, RoundedCornerShape(8.dp)),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F9F9)),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = sugText,
                                            modifier = Modifier.weight(1f),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ComicDark
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Button(
                                            onClick = {
                                                dialogueText = sugText
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = ComicRed),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text("Use This", fontSize = 10.sp, fontWeight = FontWeight.Black, color = Color.White)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7. Existing Dialogues List
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "All Dialogues in Panel (${dialogues.size})",
                    fontWeight = FontWeight.Black,
                    color = ComicDark,
                    fontSize = 14.sp
                )

                if (dialogues.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .dashedBorder(2.dp, Color.LightGray)
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No dialogue entries yet. Click Add Dialogue below!",
                            fontSize = 12.sp,
                            color = Color.Gray,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        dialogues.forEachIndexed { idx, item ->
                            val characterInfo = characters.firstOrNull { it.first == item.character }
                            val charColor = characterInfo?.second ?: ComicDark
                            val charEmoji = characterInfo?.third ?: "👤"

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .comicBorder(2, if (editingId == item.id) ComicRed else Color.Black, RoundedCornerShape(8.dp)),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .background(charColor, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(text = charEmoji, fontSize = 12.sp)
                                            }
                                            Text(
                                                text = item.character,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 13.sp,
                                                color = ComicDark
                                            )
                                            // Bubble type badge
                                            Box(
                                                modifier = Modifier
                                                    .background(ComicYellow, RoundedCornerShape(4.dp))
                                                    .border(1.dp, Color.Black, RoundedCornerShape(4.dp))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = item.type,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = ComicDark
                                                )
                                            }
                                            // Emotion badge if not Neutral
                                            if (item.emotion != "Neutral") {
                                                Box(
                                                    modifier = Modifier
                                                        .background(Color(0xFFE0F7FA), RoundedCornerShape(4.dp))
                                                        .border(1.dp, ComicBlue, RoundedCornerShape(4.dp))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = item.emotion,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Black,
                                                        color = ComicBlue
                                                    )
                                                }
                                            }
                                        }

                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            IconButton(
                                                onClick = {
                                                    // Load to edit fields
                                                    selectedCharacter = item.character
                                                    selectedBubbleType = item.type
                                                    dialogueText = item.text
                                                    selectedEmotion = item.emotion
                                                    editingId = item.id
                                                },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit", tint = ComicBlue, modifier = Modifier.size(16.dp))
                                            }
                                            IconButton(
                                                onClick = {
                                                    dialogues.removeAt(idx)
                                                    if (editingId == item.id) {
                                                        editingId = null
                                                        dialogueText = ""
                                                    }
                                                },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete", tint = ComicRed, modifier = Modifier.size(16.dp))
                                            }
                                            IconButton(
                                                onClick = {
                                                    if (idx > 0) {
                                                        val temp = dialogues[idx]
                                                        dialogues[idx] = dialogues[idx - 1]
                                                        dialogues[idx - 1] = temp
                                                    }
                                                },
                                                enabled = idx > 0,
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ArrowUpward,
                                                    contentDescription = "Move Up",
                                                    tint = if (idx > 0) ComicDark else Color.LightGray,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    if (idx < dialogues.lastIndex) {
                                                        val temp = dialogues[idx]
                                                        dialogues[idx] = dialogues[idx + 1]
                                                        dialogues[idx + 1] = temp
                                                    }
                                                },
                                                enabled = idx < dialogues.lastIndex,
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ArrowDownward,
                                                    contentDescription = "Move Down",
                                                    tint = if (idx < dialogues.lastIndex) ComicDark else Color.LightGray,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = item.text,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ComicDark,
                                        modifier = Modifier.padding(start = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 8. Bottom Action Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        if (dialogueText.isNotBlank()) {
                            val existingIdx = dialogues.indexOfFirst { it.id == editingId }
                            if (existingIdx != -1) {
                                // Update
                                dialogues[existingIdx] = DialogueEntry(
                                    id = editingId!!,
                                    character = selectedCharacter,
                                    type = selectedBubbleType,
                                    text = dialogueText,
                                    emotion = selectedEmotion
                                )
                                editingId = null
                            } else {
                                // Insert
                                dialogues.add(
                                    DialogueEntry(
                                        character = selectedCharacter,
                                        type = selectedBubbleType,
                                        text = dialogueText,
                                        emotion = selectedEmotion
                                    )
                                )
                            }
                            dialogueText = ""
                            Toast.makeText(context, "Dialogue added! 💬", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Please type dialogue text first!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    border = BorderStroke(2.dp, Color.Black),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ComicDark)
                ) {
                    Text(
                        text = if (editingId != null) "Update Dialogue" else "Add Dialogue",
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp
                    )
                }

                Button(
                    onClick = {
                        val formatted = formatDialogues(dialogues)
                        val updatedPanels = panels.toMutableList().apply {
                            this[selectedPanelIndex] = panel.copy(dialogue = formatted)
                        }
                        onSave(updatedPanels)
                        Toast.makeText(context, "Dialogue changes saved! 💾", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .comicBorder(2, Color.Black, RoundedCornerShape(8.dp)),
                    colors = ButtonDefaults.buttonColors(containerColor = ComicRed),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Save All",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

// ==========================================
// COMIC PREVIEW SCREEN & COMPOSABLES
// ==========================================

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ComicPreviewScreen(
    storyboardPages: Map<Int, List<StoryboardPanel>>,
    onBack: () -> Unit,
    onEditPanel: (Int, Int) -> Unit, // (pageIndex, panelIndex)
    onEditDialogue: (Int, Int) -> Unit, // (pageIndex, panelIndex)
    onSaveAll: (Map<Int, List<StoryboardPanel>>) -> Unit,
    onExport: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current

    // Immersive Mode visibility - initially full screen with NO top/bottom bars (immersive mode)
    var isUiVisible by remember { mutableStateOf(false) }

    // Page count
    val pageCount = storyboardPages.size.coerceAtLeast(1)
    val pagerState = rememberPagerState(pageCount = { pageCount })

    // Zoom Dialog State
    var zoomedPanelAndIndex by remember { mutableStateOf<Pair<StoryboardPanel, Int>?>(null) }

    // Context Menu State (panel, pageIndex, panelIndex)
    var selectedPanelForMenu by remember { mutableStateOf<Triple<StoryboardPanel, Int, Int>?>(null) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color(0xFF121212) // Immersive dark background behind the page
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center
        ) {
            // Immersive Background Detector (Tap anywhere to toggle UI visibility)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { isUiVisible = !isUiVisible }
                        )
                    }
            )

            // Horizontal Pager with slide and scale animations
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { pageIndex ->
                // Calculate scale and alpha for transition
                val pageOffset = (pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction
                val absOffset = if (pageOffset < 0) -pageOffset else pageOffset
                val scale = 1f - (absOffset.coerceIn(0f, 1f) * 0.12f) // slightly shrink when swiping
                val alpha = 1f - (absOffset.coerceIn(0f, 1f) * 0.4f)   // fade slightly

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            this.alpha = alpha
                        },
                    contentAlignment = Alignment.Center
                ) {
                    ComicPageContent(
                        pageIndex = pageIndex,
                        pageCount = pageCount,
                        panels = storyboardPages[pageIndex] ?: emptyList(),
                        onDoubleTapPanel = { panel, panelIdx ->
                            zoomedPanelAndIndex = Pair(panel, panelIdx)
                        },
                        onLongPressPanel = { panel, panelIdx, offset ->
                            selectedPanelForMenu = Triple(panel, pageIndex, panelIdx)
                        },
                        onTapBg = {
                            isUiVisible = !isUiVisible
                        }
                    )
                }
            }

            // Top App Bar overlay
            AnimatedVisibility(
                visible = isUiVisible,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                TopAppBar(
                    title = {
                        Text(
                            text = "📖 Comic Reader",
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            fontSize = 18.sp
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            Toast.makeText(context, "Immersive full screen mode toggled! ⛶", Toast.LENGTH_SHORT).show()
                            isUiVisible = false
                        }) {
                            Icon(imageVector = Icons.Default.Fullscreen, contentDescription = "Fullscreen", tint = Color.White)
                        }
                        IconButton(onClick = {
                            onExport()
                        }) {
                            Icon(imageVector = Icons.Default.Share, contentDescription = "Share", tint = Color.White)
                        }
                        IconButton(onClick = {
                            onExport()
                        }) {
                            Icon(imageVector = Icons.Default.Download, contentDescription = "Download", tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black),
                    modifier = Modifier.border(1.dp, Color.Black)
                )
            }

            // Bottom Bar overlay
            AnimatedVisibility(
                visible = isUiVisible,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .border(2.dp, Color.Black)
                        .padding(vertical = 12.dp, horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            if (pagerState.currentPage > 0) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            }
                        },
                        enabled = pagerState.currentPage > 0,
                        colors = ButtonDefaults.textButtonColors(contentColor = ComicRed)
                    ) {
                        Text(text = "← Prev", fontWeight = FontWeight.Black, fontSize = 14.sp)
                    }

                    // Dots indicator
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (i in 0 until pageCount) {
                            val isSelected = i == pagerState.currentPage
                            val size = if (isSelected) 10.dp else 6.dp
                            val color = if (isSelected) ComicRed else Color.LightGray
                            Box(
                                modifier = Modifier
                                    .size(size)
                                    .background(color, CircleShape)
                                    .border(if (isSelected) 1.dp else 0.dp, Color.Black, CircleShape)
                            )
                        }
                    }

                    TextButton(
                        onClick = {
                            if (pagerState.currentPage < pageCount - 1) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            }
                        },
                        enabled = pagerState.currentPage < pageCount - 1,
                        colors = ButtonDefaults.textButtonColors(contentColor = ComicRed)
                    ) {
                        Text(text = "Next →", fontWeight = FontWeight.Black, fontSize = 14.sp)
                    }
                }
            }
        }
    }

    // Zoom Dialog Overlay
    if (zoomedPanelAndIndex != null) {
        val (panel, panelIdx) = zoomedPanelAndIndex!!
        ComicZoomDialog(
            panel = panel,
            panelIdx = panelIdx,
            onDismiss = { zoomedPanelAndIndex = null }
        )
    }

    // Context Menu Dialog Overlay
    if (selectedPanelForMenu != null) {
        val (panel, pageIdx, panelIdx) = selectedPanelForMenu!!
        ComicContextMenu(
            panel = panel,
            onDismiss = { selectedPanelForMenu = null },
            onRegenerate = {
                Toast.makeText(context, "Regenerating panel art... 🎨✨", Toast.LENGTH_SHORT).show()
                selectedPanelForMenu = null
            },
            onEditPanel = {
                selectedPanelForMenu = null
                onEditPanel(pageIdx, panelIdx)
            },
            onEditDialogue = {
                selectedPanelForMenu = null
                onEditDialogue(pageIdx, panelIdx)
            },
            onCopyDescription = {
                val annotatedString = androidx.compose.ui.text.AnnotatedString(panel.description)
                clipboardManager.setText(annotatedString)
                Toast.makeText(context, "Scene description copied! 📋", Toast.LENGTH_SHORT).show()
                selectedPanelForMenu = null
            }
        )
    }
}

@Composable
fun ComicPageContent(
    pageIndex: Int,
    pageCount: Int,
    panels: List<StoryboardPanel>,
    onDoubleTapPanel: (StoryboardPanel, Int) -> Unit,
    onLongPressPanel: (StoryboardPanel, Int, Offset) -> Unit,
    onTapBg: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxHeight(0.85f)
            .aspectRatio(3f / 4.2f)
            .padding(horizontal = 16.dp)
            .shadow(12.dp, RoundedCornerShape(8.dp))
            .border(2.dp, Color.Black, RoundedCornerShape(8.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { onTapBg() })
                }
                .padding(12.dp)
        ) {
            // Subtle page number text top center
            Text(
                text = "Page ${pageIndex + 1} / $pageCount",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Gray,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
            )

            // Panel Grid (2x3)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (rowIndex in 0 until 3) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (colIndex in 0 until 2) {
                            val panelIdx = rowIndex * 2 + colIndex
                            val panel = panels.getOrNull(panelIdx)
                            if (panel != null) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) {
                                    ComicPanelItem(
                                        panel = panel,
                                        panelIdx = panelIdx,
                                        onDoubleTap = { onDoubleTapPanel(panel, panelIdx) },
                                        onLongPress = { offset -> onLongPressPanel(panel, panelIdx, offset) },
                                        onTap = onTapBg
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ComicPanelItem(
    panel: StoryboardPanel,
    panelIdx: Int,
    onDoubleTap: () -> Unit,
    onLongPress: (Offset) -> Unit,
    onTap: () -> Unit
) {
    // Elegant custom gradients matching panel sequential theme/moods:
    // Panel 1 (establishing): sky blue gradient
    // Panel 2 (action): orange-red gradient
    // Panel 3 (dialogue): purple gradient
    // Panel 4 (close-up): warm gold gradient
    // Panel 5 (tense): dark blue gradient
    // Panel 6 (resolution): green gradient
    val gradient = when (panelIdx) {
        0 -> Brush.verticalGradient(listOf(Color(0xFFE0F7FA), Color(0xFF0288D1))) // Sky blue
        1 -> Brush.verticalGradient(listOf(Color(0xFFFFE082), Color(0xFFD84315))) // Orange-red
        2 -> Brush.verticalGradient(listOf(Color(0xFFE1BEE7), Color(0xFF6A1B9A))) // Purple
        3 -> Brush.verticalGradient(listOf(Color(0xFFFFF9C4), Color(0xFFFBC02D))) // Warm gold
        4 -> Brush.verticalGradient(listOf(Color(0xFFCFD8DC), Color(0xFF37474F))) // Dark blue/grey
        5 -> Brush.verticalGradient(listOf(Color(0xFFC8E6C9), Color(0xFF2E7D32))) // Green
        else -> Brush.verticalGradient(listOf(Color.White, Color.LightGray))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(4.dp))
            .background(gradient)
            .border(2.dp, Color.Black, RoundedCornerShape(4.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = { onDoubleTap() },
                    onLongPress = { offset -> onLongPress(offset) }
                )
            }
    ) {
        // Classic retro comic panel number label
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .background(Color.Black, RoundedCornerShape(bottomEnd = 4.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = "${panelIdx + 1}",
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 10.sp
            )
        }

        // Overlay Speech Bubbles
        val dialogueEntries = remember(panel.dialogue) { parseDialogues(panel.dialogue) }
        
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Row for Top-aligned bubbles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val topDialogues = dialogueEntries.take(2)
                topDialogues.forEachIndexed { i, entry ->
                    val alignment = if (i == 0) Alignment.Start else Alignment.End
                    Box(modifier = Modifier.weight(1f, fill = false)) {
                        ComicSpeechBubble(entry = entry, alignment = alignment)
                    }
                    if (i == 0 && topDialogues.size > 1) {
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                }
            }

            // Row for Bottom-aligned bubbles (if more dialogue entries)
            if (dialogueEntries.size > 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val bottomDialogues = dialogueEntries.drop(2).take(2)
                    bottomDialogues.forEachIndexed { i, entry ->
                        val alignment = if (i == 0) Alignment.Start else Alignment.End
                        Box(modifier = Modifier.weight(1f, fill = false)) {
                            ComicSpeechBubble(entry = entry, alignment = alignment)
                        }
                        if (i == 0 && bottomDialogues.size > 1) {
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ComicSpeechBubble(entry: DialogueEntry, alignment: Alignment.Horizontal) {
    val bubbleColor = when (entry.type) {
        "Shout" -> Color(0xFFFFF3F3)
        "Thought" -> Color.White
        "Whisper" -> Color(0xFFF9F9F9)
        "Caption" -> Color(0xFFFFFDE7) // Light yellow
        else -> Color.White
    }

    val borderStroke = when (entry.type) {
        "Shout" -> BorderStroke(1.5.dp, ComicRed)
        "Whisper" -> BorderStroke(1.dp, Color.Gray)
        "Caption" -> BorderStroke(1.5.dp, Color.Black)
        else -> BorderStroke(1.5.dp, Color.Black)
    }

    val bubbleShape = when (entry.type) {
        "Caption" -> RoundedCornerShape(0.dp) // Square for captions
        "Thought" -> RoundedCornerShape(12.dp) // Soft cloud shapes
        else -> RoundedCornerShape(8.dp)
    }

    Card(
        modifier = Modifier
            .padding(2.dp)
            .shadow(2.dp, bubbleShape),
        border = borderStroke,
        shape = bubbleShape,
        colors = CardDefaults.cardColors(containerColor = bubbleColor)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.Center
        ) {
            if (entry.type != "Caption") {
                Text(
                    text = entry.character,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 8.sp,
                    color = when (entry.character) {
                        "Alex" -> ComicRed
                        "Dr. Shadow" -> ComicBlue
                        "Maya" -> Color(0xFF2E7D32)
                        else -> ComicPurple
                    }
                )
            }
            Text(
                text = entry.text,
                fontSize = 8.sp,
                fontWeight = if (entry.type == "Shout") FontWeight.Black else FontWeight.Bold,
                fontStyle = if (entry.type == "Thought" || entry.type == "Whisper") FontStyle.Italic else FontStyle.Normal,
                color = ComicDark,
                lineHeight = 10.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ComicZoomDialog(
    panel: StoryboardPanel,
    panelIdx: Int,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        val gradient = when (panelIdx) {
            0 -> Brush.verticalGradient(listOf(Color(0xFFE0F7FA), Color(0xFF0288D1))) // Sky blue
            1 -> Brush.verticalGradient(listOf(Color(0xFFFFE082), Color(0xFFD84315))) // Orange-red
            2 -> Brush.verticalGradient(listOf(Color(0xFFE1BEE7), Color(0xFF6A1B9A))) // Purple
            3 -> Brush.verticalGradient(listOf(Color(0xFFFFF9C4), Color(0xFFFBC02D))) // Warm gold
            4 -> Brush.verticalGradient(listOf(Color(0xFFCFD8DC), Color(0xFF37474F))) // Dark blue/grey
            5 -> Brush.verticalGradient(listOf(Color(0xFFC8E6C9), Color(0xFF2E7D32))) // Green
            else -> Brush.verticalGradient(listOf(Color.White, Color.LightGray))
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp)
                .comicShadow(offset = 6, shape = RoundedCornerShape(16.dp))
                .comicBorder(3, Color.Black, RoundedCornerShape(16.dp))
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { onDismiss() }
                    )
                },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Header of dialog
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ComicYellow)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🔍 PANEL #${panelIdx + 1} DETAILED ZOOM",
                        fontWeight = FontWeight.Black,
                        color = ComicDark,
                        fontSize = 12.sp
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = ComicDark, modifier = Modifier.size(16.dp))
                    }
                }

                // 2dp black separator below header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(Color.Black)
                )

                // Full detail art placeholder container
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(gradient)
                        .padding(16.dp)
                ) {
                    // Big comic bubbles overlaying zoomed panel
                    val dialogueEntries = remember(panel.dialogue) { parseDialogues(panel.dialogue) }
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val topDialogues = dialogueEntries.take(2)
                            topDialogues.forEachIndexed { i, entry ->
                                Box(modifier = Modifier.weight(1f, fill = false)) {
                                    ComicSpeechBubbleLarge(entry = entry)
                                }
                                if (i == 0 && topDialogues.size > 1) {
                                    Spacer(modifier = Modifier.width(10.dp))
                                }
                            }
                        }

                        if (dialogueEntries.size > 2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                val bottomDialogues = dialogueEntries.drop(2).take(2)
                                bottomDialogues.forEachIndexed { i, entry ->
                                    Box(modifier = Modifier.weight(1f, fill = false)) {
                                        ComicSpeechBubbleLarge(entry = entry)
                                    }
                                    if (i == 0 && bottomDialogues.size > 1) {
                                        Spacer(modifier = Modifier.width(10.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // 2dp black separator above description panel
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(Color.Black)
                )

                // Scene Description Detail Panel
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "🎨 SCENE DESCRIPTION:",
                        fontWeight = FontWeight.Black,
                        color = ComicRed,
                        fontSize = 11.sp
                    )
                    Text(
                        text = panel.description,
                        color = ComicDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "💡 Tip: Double tap anywhere inside this dialog to zoom out",
                        color = Color.Gray,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun ComicSpeechBubbleLarge(entry: DialogueEntry) {
    val bubbleColor = when (entry.type) {
        "Shout" -> Color(0xFFFFF3F3)
        "Thought" -> Color.White
        "Whisper" -> Color(0xFFF9F9F9)
        "Caption" -> Color(0xFFFFFDE7)
        else -> Color.White
    }

    val borderStroke = when (entry.type) {
        "Shout" -> BorderStroke(2.dp, ComicRed)
        "Whisper" -> BorderStroke(1.dp, Color.Gray)
        "Caption" -> BorderStroke(2.dp, Color.Black)
        else -> BorderStroke(2.dp, Color.Black)
    }

    val bubbleShape = when (entry.type) {
        "Caption" -> RoundedCornerShape(0.dp)
        "Thought" -> RoundedCornerShape(16.dp)
        else -> RoundedCornerShape(12.dp)
    }

    Card(
        modifier = Modifier
            .padding(4.dp)
            .shadow(4.dp, bubbleShape),
        border = borderStroke,
        shape = bubbleShape,
        colors = CardDefaults.cardColors(containerColor = bubbleColor)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.Center
        ) {
            if (entry.type != "Caption") {
                Text(
                    text = entry.character,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.sp,
                    color = when (entry.character) {
                        "Alex" -> ComicRed
                        "Dr. Shadow" -> ComicBlue
                        "Maya" -> Color(0xFF2E7D32)
                        else -> ComicPurple
                    }
                )
            }
            Text(
                text = entry.text,
                fontSize = 11.sp,
                fontWeight = if (entry.type == "Shout") FontWeight.Black else FontWeight.Bold,
                fontStyle = if (entry.type == "Thought" || entry.type == "Whisper") FontStyle.Italic else FontStyle.Normal,
                color = ComicDark,
                lineHeight = 14.sp
            )
        }
    }
}

@Composable
fun ComicContextMenu(
    panel: StoryboardPanel,
    onDismiss: () -> Unit,
    onRegenerate: () -> Unit,
    onEditPanel: () -> Unit,
    onEditDialogue: () -> Unit,
    onCopyDescription: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .comicShadow(offset = 4, shape = RoundedCornerShape(12.dp))
                .comicBorder(3, Color.Black, RoundedCornerShape(12.dp)),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "⚙️ PANEL OPTIONS",
                    fontWeight = FontWeight.Black,
                    color = ComicDark,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color.Black)
                )

                // Regenerate button
                OutlinedButton(
                    onClick = onRegenerate,
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(2.dp, Color.Black),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ComicDark)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "🎨", fontSize = 16.sp)
                        Text(text = "Regenerate Art", fontWeight = FontWeight.Black, fontSize = 13.sp)
                    }
                }

                // Edit Panel button
                OutlinedButton(
                    onClick = onEditPanel,
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(2.dp, Color.Black),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ComicDark)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "✏️", fontSize = 16.sp)
                        Text(text = "Edit Panel", fontWeight = FontWeight.Black, fontSize = 13.sp)
                    }
                }

                // Edit Dialogue button
                OutlinedButton(
                    onClick = onEditDialogue,
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(2.dp, Color.Black),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ComicDark)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "💬", fontSize = 16.sp)
                        Text(text = "Edit Dialogue", fontWeight = FontWeight.Black, fontSize = 13.sp)
                    }
                }

                // Copy description button
                OutlinedButton(
                    onClick = onCopyDescription,
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(2.dp, Color.Black),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ComicDark)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "📋", fontSize = 16.sp)
                        Text(text = "Copy Scene Description", fontWeight = FontWeight.Black, fontSize = 13.sp)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = ComicRed),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(2.dp, Color.Black)
                ) {
                    Text(text = "Cancel", color = Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp)
                }
            }
        }
    }
}

// ==========================================
// EXPORT SCREEN & COMPOSABLES
// ==========================================

enum class ExportFormat(
    val title: String,
    val shortName: String,
    val emoji: String,
    val emojiBgColor: Color,
    val description: String,
    val badge: String,
    val badgeBgColor: Color,
    val badgeTextColor: Color,
    val filename: String
) {
    PDF(
        title = "PDF Document",
        shortName = "PDF",
        emoji = "📄",
        emojiBgColor = Color(0xFFFFEBEE),
        description = "Perfect for printing or sharing. High quality, all pages",
        badge = "Best Quality",
        badgeBgColor = Color(0xFFFFEBEE),
        badgeTextColor = Color(0xFFFF1744),
        filename = "shadow_tiger_awakening.pdf"
    ),
    PNG(
        title = "PNG Images",
        shortName = "PNG",
        emoji = "🖼️",
        emojiBgColor = Color(0xFFE3F2FD),
        description = "Individual page images. Perfect for social media",
        badge = "Most Compatible",
        badgeBgColor = Color(0xFFE3F2FD),
        badgeTextColor = Color(0xFF2979FF),
        filename = "shadow_tiger_awakening_pages.zip"
    ),
    CBZ(
        title = "CBZ Comic Archive",
        shortName = "CBZ",
        emoji = "📚",
        emojiBgColor = Color(0xFFE8F5E9),
        description = "For comic reader apps. Open with any comic reader",
        badge = "Comic Format",
        badgeBgColor = Color(0xFFE8F5E9),
        badgeTextColor = Color(0xFF2E7D32),
        filename = "shadow_tiger_awakening.cbz"
    ),
    WEBTOON(
        title = "Vertical Webtoon Strip",
        shortName = "Webtoon",
        emoji = "📱",
        emojiBgColor = Color(0xFFF3E5F5),
        description = "All panels as one long vertical image for webtoon platforms",
        badge = "Mobile Ready",
        badgeBgColor = Color(0xFFF3E5F5),
        badgeTextColor = Color(0xFFAA00FF),
        filename = "shadow_tiger_awakening_webtoon.png"
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportScreen(
    storyboardPages: Map<Int, List<StoryboardPanel>>,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var selectedFormat by remember { mutableStateOf(ExportFormat.PDF) }
    var resolution by remember { mutableStateOf(150f) }
    var includeWatermark by remember { mutableStateOf(false) }
    var addPageNumbers by remember { mutableStateOf(true) }
    var compressFileSize by remember { mutableStateOf(false) }

    // Export States
    var isExporting by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableStateOf(0.0f) }
    var exportStepText by remember { mutableStateOf("") }
    var exportSuccess by remember { mutableStateOf(false) }
    var exportJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "📤 Export Comic",
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF2E7D32)), // Green for Export
                modifier = Modifier.border(1.dp, Color.Black)
            )
        },
        containerColor = Color(0xFFFAFAFA)
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
            // 2. Comic summary card at top
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .comicShadow(offset = 4, shape = RoundedCornerShape(12.dp))
                    .comicBorder(2, Color.Black, RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Thumbnail placeholder
                    Box(
                        modifier = Modifier
                            .size(80.dp, 110.dp)
                            .comicShadow(offset = 3, shape = RoundedCornerShape(8.dp))
                            .comicBorder(2, Color.Black, RoundedCornerShape(8.dp))
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(ComicOrange, ComicYellow, ComicRed)
                                ),
                                shape = RoundedCornerShape(8.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "🐅", fontSize = 36.sp)
                    }

                    // Title & details
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "The Shadow Tiger's Awakening",
                            fontWeight = FontWeight.Black,
                            color = ComicDark,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "${storyboardPages.size} pages • ${storyboardPages.values.flatten().size} panels • Manga style",
                            color = Color.Gray,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row {
                            Box(
                                modifier = Modifier
                                    .background(Color(0xFFE8F5E9), RoundedCornerShape(4.dp))
                                    .border(1.5.dp, Color(0xFF2E7D32), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "✅ Ready to Export",
                                    color = Color(0xFF2E7D32),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }

            // 3. Export Format Section
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "📁 CHOOSE EXPORT FORMAT",
                    fontWeight = FontWeight.Black,
                    color = ComicRed,
                    fontSize = 13.sp
                )

                ExportFormat.values().forEach { format ->
                    val isSelected = selectedFormat == format
                    val borderColor by animateColorAsState(
                        targetValue = if (isSelected) ComicRed else Color.Black,
                        animationSpec = tween(durationMillis = 300),
                        label = "borderColor"
                    )
                    val borderWidth = if (isSelected) 3.dp else 2.dp

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .comicShadow(
                                offset = if (isSelected) 5 else 3,
                                color = if (isSelected) ComicRed.copy(alpha = 0.3f) else Color.Black,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .border(borderWidth, borderColor, RoundedCornerShape(12.dp))
                            .background(Color.White, shape = RoundedCornerShape(12.dp))
                            .clickable {
                                if (!isExporting && !exportSuccess) {
                                    selectedFormat = format
                                }
                            }
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Left Emoji Circle
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(format.emojiBgColor, CircleShape)
                                    .border(2.dp, Color.Black, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = format.emoji, fontSize = 22.sp)
                            }

                            // Title & Description
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = format.title,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 14.sp,
                                    color = ComicDark
                                )
                                Text(
                                    text = format.description,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Gray,
                                    lineHeight = 14.sp
                                )
                            }

                            // Right Badge Chip
                            Box(
                                modifier = Modifier
                                    .background(format.badgeBgColor, RoundedCornerShape(16.dp))
                                    .border(1.5.dp, format.badgeTextColor, RoundedCornerShape(16.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = format.badge,
                                    color = format.badgeTextColor,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.sp
                                )
                            }
                        }
                    }
                }
            }

            // 4. Quality Settings card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .comicShadow(offset = 4, shape = RoundedCornerShape(12.dp))
                    .comicBorder(2, Color.Black, RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "⚙️ Quality Settings",
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp,
                        color = ComicDark
                    )

                    HorizontalDivider(color = Color.Black, thickness = 1.5.dp)

                    // Resolution Slider
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Resolution",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = ComicDark
                            )
                            Text(
                                text = "${resolution.toInt()} DPI",
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp,
                                color = ComicRed
                            )
                        }

                        Slider(
                            value = resolution,
                            onValueChange = {
                                if (!isExporting && !exportSuccess) {
                                    resolution = it
                                }
                            },
                            valueRange = 72f..300f,
                            colors = SliderDefaults.colors(
                                thumbColor = ComicRed,
                                activeTrackColor = ComicYellow,
                                inactiveTrackColor = Color(0xFFE0E0E0),
                                activeTickColor = Color.Transparent,
                                inactiveTickColor = Color.Transparent
                            )
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "72 DPI\n(Draft)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray, textAlign = TextAlign.Start)
                            Text(text = "150 DPI\n(Standard)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray, textAlign = TextAlign.Center)
                            Text(text = "300 DPI\n(Print)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray, textAlign = TextAlign.End)
                        }
                    }

                    HorizontalDivider(color = Color(0xFFEEEEEE), thickness = 1.dp)

                    // Toggles
                    ComicToggleRow(
                        label = "Include watermark",
                        checked = includeWatermark,
                        onCheckedChange = { if (!isExporting && !exportSuccess) includeWatermark = it }
                    )
                    ComicToggleRow(
                        label = "Add page numbers",
                        checked = addPageNumbers,
                        onCheckedChange = { if (!isExporting && !exportSuccess) addPageNumbers = it }
                    )
                    ComicToggleRow(
                        label = "Compress file size",
                        checked = compressFileSize,
                        onCheckedChange = { if (!isExporting && !exportSuccess) compressFileSize = it }
                    )
                }
            }

            // 5. Share Section
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "📤 SHARE DIRECTLY",
                    fontWeight = FontWeight.Black,
                    color = ComicRed,
                    fontSize = 13.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ShareOptionButton(label = "WhatsApp", emoji = "💬", bgColor = Color(0xFFD4F5D4)) {
                        Toast.makeText(context, "Opening WhatsApp sharing... 💬", Toast.LENGTH_SHORT).show()
                    }
                    ShareOptionButton(label = "Instagram", emoji = "📸", bgColor = Color(0xFFFFE4E1)) {
                        Toast.makeText(context, "Opening Instagram Stories... 📸", Toast.LENGTH_SHORT).show()
                    }
                    ShareOptionButton(label = "Twitter/X", emoji = "🐦", bgColor = Color(0xFFE1F5FE)) {
                        Toast.makeText(context, "Posting to Twitter/X... 🐦", Toast.LENGTH_SHORT).show()
                    }
                    ShareOptionButton(label = "Email", emoji = "✉️", bgColor = Color(0xFFFFF9C4)) {
                        Toast.makeText(context, "Preparing email attachment... ✉️", Toast.LENGTH_SHORT).show()
                    }
                    ShareOptionButton(label = "More", emoji = "🔗", bgColor = Color(0xFFF3E5F5)) {
                        Toast.makeText(context, "Opening system share sheet... 🔗", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 6 & 7. Action Button or Progress Panel or Success Card
            if (exportSuccess) {
                // Success Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .comicShadow(offset = 4, shape = RoundedCornerShape(12.dp))
                        .comicBorder(2, Color.Black, RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "🎉 EXPORT COMPLETE!",
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp,
                            color = Color(0xFF2E7D32)
                        )

                        Text(
                            text = "✅ Saved to Downloads/Comics/${selectedFormat.filename}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = ComicDark,
                            textAlign = TextAlign.Center
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = {
                                    Toast.makeText(context, "Opening generated file... 📖", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                                border = BorderStroke(2.dp, Color.Black),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(text = "📖 Open File", color = Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp)
                            }

                            Button(
                                onClick = {
                                    Toast.makeText(context, "Sharing file link... ↗️", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = ComicYellow),
                                border = BorderStroke(2.dp, Color.Black),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(text = "↗️ Share", color = ComicDark, fontWeight = FontWeight.Black, fontSize = 13.sp)
                            }
                        }

                        TextButton(
                            onClick = {
                                exportSuccess = false
                                exportProgress = 0f
                            }
                        ) {
                            Text(
                                text = "Export another format",
                                color = Color.Gray,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            } else if (isExporting) {
                // Progress card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .comicShadow(offset = 4, shape = RoundedCornerShape(12.dp))
                        .comicBorder(2, Color.Black, RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "⚡ Generating Comic File",
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp,
                                color = ComicDark
                            )
                            Text(
                                text = "${(exportProgress * 100).toInt()}%",
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp,
                                color = ComicRed
                            )
                        }

                        // Custom animated progress bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(20.dp)
                                .background(Color(0xFFF5F5F5), RoundedCornerShape(10.dp))
                                .border(2.dp, Color.Black, RoundedCornerShape(10.dp))
                                .padding(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(exportProgress)
                                    .background(ComicYellow, RoundedCornerShape(8.dp))
                                    .border(1.dp, Color.Black, RoundedCornerShape(8.dp))
                            )
                        }

                        Text(
                            text = exportStepText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color.Gray
                        )

                        // Cancel button
                        OutlinedButton(
                            onClick = {
                                exportJob?.cancel()
                                isExporting = false
                                exportProgress = 0f
                            },
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(2.dp, Color.Black),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ComicDark)
                        ) {
                            Text(text = "❌ Cancel Export", fontWeight = FontWeight.Black, fontSize = 13.sp)
                        }
                    }
                }
            } else {
                // Export Button
                Button(
                    onClick = {
                        isExporting = true
                        exportProgress = 0.0f
                        exportStepText = "Preparing pages... 1/4"
                        ComicSoundPlayer.playSwipeSound()
                        exportJob = coroutineScope.launch {
                            try {
                                delay(800)
                                exportProgress = 0.25f
                                exportStepText = "Preparing pages... 2/4"
                                delay(800)
                                exportProgress = 0.50f
                                exportStepText = "Preparing pages... 3/4"
                                delay(800)
                                exportProgress = 0.75f
                                exportStepText = "Preparing pages... 4/4"
                                delay(800)
                                exportProgress = 0.90f
                                exportStepText = "Compiling final ${selectedFormat.shortName} file..."
                                delay(600)
                                exportProgress = 1.0f
                                delay(300)
                                isExporting = false
                                exportSuccess = true
                                ComicSoundPlayer.playClickSound()
                            } catch (e: Exception) {
                                // Cancelled
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .comicShadow(offset = 4, shape = RoundedCornerShape(12.dp))
                        .comicBorder(2, Color.Black, RoundedCornerShape(12.dp)),
                    colors = ButtonDefaults.buttonColors(containerColor = ComicRed),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "⬇️ Export as ${selectedFormat.shortName}",
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp,
                        color = Color.White
                    )
                }
            }
        }
    }

    // Overlay success & celebration animations
    ExportSuccessAnimation(visible = exportSuccess, onFinished = {
        exportSuccess = false
        onBack()
    })
    
    ConfettiAnimation(trigger = exportSuccess)
}
}

@Composable
fun ComicToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = ComicDark
        )

        // Custom Comic Styled Switch
        val trackColor = if (checked) ComicYellow else Color(0xFFE0E0E0)
        val thumbColor = if (checked) ComicRed else Color.White
        val thumbAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart

        Box(
            modifier = Modifier
                .width(48.dp)
                .height(26.dp)
                .background(trackColor, RoundedCornerShape(13.dp))
                .border(2.dp, Color.Black, RoundedCornerShape(13.dp))
                .padding(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .align(thumbAlignment)
                    .background(thumbColor, CircleShape)
                    .border(1.5.dp, Color.Black, CircleShape)
            )
        }
    }
}

@Composable
fun ShareOptionButton(
    label: String,
    emoji: String,
    bgColor: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .comicShadow(offset = 3, shape = CircleShape)
                .border(2.dp, Color.Black, CircleShape)
                .background(bgColor, CircleShape)
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Text(text = emoji, fontSize = 24.sp)
        }
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            color = ComicDark
        )
    }
}

// ==========================================
// ONBOARDING FLOW
// ==========================================
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(
    onFinished: (String) -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { 5 })

    // Hide system bars for full screen
    DisposableEffect(Unit) {
        val activity = context as? Activity
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        onDispose {
            activity?.window?.let { w ->
                val controller = WindowCompat.getInsetsController(w, w.decorView)
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp

    // Page state variable for text field in page 5
    var comicIdeaText by rememberSaveable { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { pageIndex ->
            // Compute parallax offset (background moves at 50% speed)
            val pageOffset = ((pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction)
            val parallaxOffset = (screenWidth.value * -pageOffset * 0.5f).dp

            Box(modifier = Modifier.fillMaxSize()) {
                // Background Gradient with Parallax
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = parallaxOffset)
                        .background(getOnboardingGradient(pageIndex))
                )

                // Page Content (slides at normal 100% speed relative to container)
                OnboardingPageContent(
                    pageIndex = pageIndex,
                    pagerState = pagerState,
                    comicIdeaText = comicIdeaText,
                    onComicIdeaTextChange = { comicIdeaText = it },
                    onFinished = { onFinished(comicIdeaText) },
                    onNavigateToSettings = onNavigateToSettings
                )
            }
        }

        // --- Bottom Navigation & UI Overlays ---
        // Skip Button (Top Right)
        if (pagerState.currentPage < 4) {
            TextButton(
                onClick = {
                    scope.launch {
                        pagerState.animateScrollToPage(4)
                    }
                },
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(top = 16.dp, end = 16.dp)
                    .align(Alignment.TopEnd)
                    .testTag("onboarding_skip_button")
            ) {
                Text(
                    text = "Skip",
                    color = Color.White.copy(alpha = 0.9f),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }

        // Bottom Navigation Bar
        Box(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(bottom = 24.dp, start = 24.dp, end = 24.dp)
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
        ) {
            // Left/Center Page Dots Indicator
            Row(
                modifier = Modifier.align(Alignment.CenterStart),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(5) { index ->
                    val isSelected = index == pagerState.currentPage
                    val width by animateDpAsState(
                        targetValue = if (isSelected) 24.dp else 8.dp,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "dotWidth"
                    )
                    val color = if (isSelected) Color.White else Color.White.copy(alpha = 0.4f)
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(color)
                    )
                }
            }

            // Right Button (Next or Start Creating is inside page 5 itself)
            if (pagerState.currentPage < 4) {
                Button(
                    onClick = {
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .comicShadow(offset = 3, shape = RoundedCornerShape(8.dp))
                        .border(1.5.dp, Color.Black, RoundedCornerShape(8.dp))
                        .testTag("onboarding_next_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = ComicYellow),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Next ➔",
                        fontWeight = FontWeight.Black,
                        color = ComicDark,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

fun getOnboardingGradient(pageIndex: Int): Brush {
    return when (pageIndex) {
        0 -> Brush.verticalGradient(listOf(ComicRed, ComicOrange))
        1 -> Brush.verticalGradient(listOf(ComicPurple, ComicBlue))
        2 -> Brush.verticalGradient(listOf(ComicBlue, Color(0xFF00BFA5)))
        3 -> Brush.verticalGradient(listOf(Color(0xFF00E676), Color(0xFF00897B)))
        else -> Brush.verticalGradient(listOf(Color(0xFF8B0000), ComicRed))
    }
}

@Composable
fun OnboardingPageContent(
    pageIndex: Int,
    pagerState: androidx.compose.foundation.pager.PagerState,
    comicIdeaText: String,
    onComicIdeaTextChange: (String) -> Unit,
    onFinished: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(top = 64.dp, bottom = 96.dp), // Safe margin for skip button and bottom dots
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        when (pageIndex) {
            0 -> Page1Welcome()
            1 -> Page2HowItWorks(pagerState.currentPage == 1)
            2 -> Page3AIFeatures(pagerState.currentPage == 2)
            3 -> Page4HumanAndAI()
            4 -> Page5GetStarted(
                comicIdeaText = comicIdeaText,
                onComicIdeaTextChange = onComicIdeaTextChange,
                onFinished = onFinished,
                onNavigateToSettings = onNavigateToSettings
            )
        }
    }
}

@Composable
fun Page1Welcome() {
    val infiniteTransition = rememberInfiniteTransition(label = "welcome_bounce")
    val bounceTranslationY by infiniteTransition.animateFloat(
        initialValue = -15f,
        targetValue = 15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "welcome_emoji_bounce"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        // Large bouncing emoji
        Text(
            text = "🎨",
            fontSize = 80.sp,
            modifier = Modifier
                .graphicsLayer { translationY = bounceTranslationY }
                .padding(bottom = 12.dp)
        )

        // Title
        Text(
            text = "Create Comics with AI",
            fontWeight = FontWeight.Black,
            fontSize = 32.sp,
            color = Color.White,
            textAlign = TextAlign.Center,
            style = TextStyle(
                shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.5f),
                    offset = Offset(3f, 3f),
                    blurRadius = 4f
                )
            )
        )

        // Subtitle
        Text(
            text = "Turn any idea into a full comic book in minutes using the power of artificial intelligence",
            fontSize = 16.sp,
            color = Color.White.copy(alpha = 0.9f),
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 12.dp),
            lineHeight = 22.sp
        )
    }
}

@Composable
fun Page2HowItWorks(isActive: Boolean) {
    var showItem1 by remember { mutableStateOf(false) }
    var showItem2 by remember { mutableStateOf(false) }
    var showItem3 by remember { mutableStateOf(false) }

    LaunchedEffect(isActive) {
        if (isActive) {
            showItem1 = false
            showItem2 = false
            showItem3 = false
            delay(150)
            showItem1 = true
            delay(250)
            showItem2 = true
            delay(250)
            showItem3 = true
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "How It Works",
            fontWeight = FontWeight.Black,
            fontSize = 28.sp,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // Step 1
        AnimatedVisibility(
            visible = showItem1,
            enter = slideInHorizontally(animationSpec = spring(stiffness = Spring.StiffnessLow)) { -it } + fadeIn()
        ) {
            StepItem(
                emoji = "💡",
                title = "Your Idea",
                description = "Type in any concept, plot, or character scenario that comes to mind."
            )
        }

        // Arrow 1
        AnimatedVisibility(
            visible = showItem1 && showItem2,
            enter = scaleIn() + fadeIn()
        ) {
            Text("👇", fontSize = 24.sp, color = ComicYellow)
        }

        // Step 2
        AnimatedVisibility(
            visible = showItem2,
            enter = slideInHorizontally(animationSpec = spring(stiffness = Spring.StiffnessLow)) { -it } + fadeIn()
        ) {
            StepItem(
                emoji = "🤖",
                title = "AI Magic",
                description = "Our server-side AI automatically generates custom panels, dialogs, and scenes."
            )
        }

        // Arrow 2
        AnimatedVisibility(
            visible = showItem2 && showItem3,
            enter = scaleIn() + fadeIn()
        ) {
            Text("👇", fontSize = 24.sp, color = ComicYellow)
        }

        // Step 3
        AnimatedVisibility(
            visible = showItem3,
            enter = slideInHorizontally(animationSpec = spring(stiffness = Spring.StiffnessLow)) { -it } + fadeIn()
        ) {
            StepItem(
                emoji = "🎨",
                title = "Your Comic",
                description = "Voila! Review pages, edit bubble speech, redraw panels, and export."
            )
        }
    }
}

@Composable
fun StepItem(emoji: String, title: String, description: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
            .border(1.5.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(Color.White, CircleShape)
                .align(Alignment.CenterVertically),
            contentAlignment = Alignment.Center
        ) {
            Text(emoji, fontSize = 24.sp)
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontWeight = FontWeight.Black,
                fontSize = 16.sp,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.9f),
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
fun Page3AIFeatures(isActive: Boolean) {
    val features = listOf(
        "Writes the full story from your idea",
        "Designs unique characters",
        "Plans panel layouts",
        "Generates artwork for every panel",
        "Writes dialogue and captions",
        "Adds speech bubbles and effects"
    )
    val featureVisibility = remember { mutableStateListOf(false, false, false, false, false, false) }

    LaunchedEffect(isActive) {
        if (isActive) {
            for (i in features.indices) {
                featureVisibility[i] = false
            }
            delay(150)
            for (i in features.indices) {
                featureVisibility[i] = true
                delay(150)
            }
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "AI Does the Heavy Lifting",
            fontWeight = FontWeight.Black,
            fontSize = 26.sp,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        features.forEachIndexed { index, feature ->
            AnimatedVisibility(
                visible = featureVisibility[index],
                enter = slideInHorizontally(animationSpec = spring(stiffness = Spring.StiffnessMedium)) { -100 } + fadeIn(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                        .border(1.1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "✅",
                        fontSize = 16.sp,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                    Text(
                        text = feature,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun Page4HumanAndAI() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "You Stay in Control",
            fontWeight = FontWeight.Black,
            fontSize = 28.sp,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // AI Column
            Column(
                modifier = Modifier
                    .weight(1f)
                    .background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                    .border(1.5.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("🤖 AI Creates", fontWeight = FontWeight.Black, fontSize = 16.sp, color = ComicYellow)
                HorizontalDivider(color = Color.White.copy(alpha = 0.3f), thickness = 1.dp)
                val aiItems = listOf("Story 📝", "Art 🎨", "Dialogue 💬", "Layout 📐")
                aiItems.forEach { item ->
                    Text(
                        text = item,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // You Column
            Column(
                modifier = Modifier
                    .weight(1f)
                    .background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                    .border(1.5.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("👤 You Decide", fontWeight = FontWeight.Black, fontSize = 16.sp, color = Color.White)
                HorizontalDivider(color = Color.White.copy(alpha = 0.3f), thickness = 1.dp)
                val youItems = listOf("Edit anything ✏️", "Regenerate art 🔄", "Change dialogue 🗣️", "Rearrange panels 🔀")
                youItems.forEach { item ->
                    Text(
                        text = item,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Collaboration diagram
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Collaboration Flow",
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = Color.White.copy(alpha = 0.7f)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                .border(1.5.dp, ComicYellow, RoundedCornerShape(16.dp))
                .padding(12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("👤 You", fontWeight = FontWeight.Black, color = Color.White, fontSize = 14.sp)
            Text("  ──(Idea)──➔  ", fontWeight = FontWeight.Bold, color = ComicYellow, fontSize = 11.sp)
            Text("🤖 AI", fontWeight = FontWeight.Black, color = ComicYellow, fontSize = 14.sp)
            Text("  ──(Draft)──➔  ", fontWeight = FontWeight.Bold, color = ComicYellow, fontSize = 11.sp)
            Text("👤 You (Edit)", fontWeight = FontWeight.Black, color = Color.White, fontSize = 14.sp)
        }
    }
}

@Composable
fun Page5GetStarted(
    comicIdeaText: String,
    onComicIdeaTextChange: (String) -> Unit,
    onFinished: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        // Large rocket emoji
        Text(text = "🚀", fontSize = 72.sp, modifier = Modifier.padding(bottom = 4.dp))

        // Title
        Text(
            text = "Ready to Create?",
            fontWeight = FontWeight.Black,
            fontSize = 30.sp,
            color = Color.White,
            textAlign = TextAlign.Center
        )

        // Subtitle
        Text(
            text = "Start with a simple idea - the AI will do the rest!",
            fontSize = 14.sp,
            color = Color.White.copy(alpha = 0.9f),
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 12.dp)
        )

        // Custom stylized Text Field
        OutlinedTextField(
            value = comicIdeaText,
            onValueChange = onComicIdeaTextChange,
            placeholder = { Text("My comic is about...", color = Color.Gray) },
            singleLine = false,
            maxLines = 3,
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
                .testTag("onboarding_idea_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = ComicYellow,
                unfocusedBorderColor = Color.Black,
                focusedTextColor = Color.Black,
                unfocusedTextColor = Color.Black,
                cursorColor = ComicRed
            ),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Start button
        Button(
            onClick = onFinished,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .comicShadow(offset = 4, shape = RoundedCornerShape(12.dp))
                .border(2.dp, Color.Black, RoundedCornerShape(12.dp))
                .testTag("onboarding_start_button"),
            colors = ButtonDefaults.buttonColors(containerColor = Color.White),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = "Start Creating!",
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                color = ComicRed
            )
        }

        // Small Link to Settings for API Setup
        Text(
            text = "Set up API Keys first ➔",
            color = ComicYellow,
            fontSize = 14.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .clickable { onNavigateToSettings() }
                .padding(8.dp)
                .testTag("onboarding_settings_link")
        )
    }
}

// ==========================================
// CUSTOM COMPOSABLES FOR POLISH & INTERACTION
// ==========================================

@Composable
fun ComicPanelPlaceholder(
    mood: String,
    sceneDescription: String,
    panelNumber: Int,
    isGenerating: Boolean = false,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse_border")
    val borderAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "border_pulse"
    )

    val moodGradient = when (mood.uppercase(Locale.getDefault())) {
        "ACTION" -> Brush.verticalGradient(listOf(Color(0xFFFF3D00), Color(0xFFFF9100)))
        "DIALOGUE", "DIALOG" -> Brush.verticalGradient(listOf(Color(0xFF2979FF), Color(0xFFAA00FF)))
        "ESTABLISHING" -> Brush.verticalGradient(listOf(Color(0xFF00E5FF), Color(0xFF00E676)))
        "DRAMATIC" -> Brush.verticalGradient(listOf(Color(0xFF1E1E1E), Color(0xFF424242)))
        "COMEDIC" -> Brush.verticalGradient(listOf(Color(0xFFFFD600), Color(0xFFFF4081)))
        else -> Brush.verticalGradient(listOf(Color(0xFF757575), Color(0xFFBDBDBD)))
    }

    val moodIcon = when (mood.uppercase(Locale.getDefault())) {
        "ACTION" -> "⚡"
        "DIALOGUE", "DIALOG" -> "💬"
        "ESTABLISHING" -> "🌅"
        "DRAMATIC" -> "🎭"
        "COMEDIC" -> "⭐"
        else -> "🎨"
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(moodGradient)
            .then(
                if (isGenerating) {
                    Modifier.border(
                        width = 4.dp,
                        color = ComicYellow.copy(alpha = borderAlpha),
                        shape = RoundedCornerShape(8.dp)
                    )
                } else {
                    Modifier.border(2.dp, Color.Black, RoundedCornerShape(8.dp))
                }
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            when (mood.uppercase(Locale.getDefault())) {
                "ACTION" -> {
                    val path = Path().apply {
                        moveTo(size.width * 0.7f, size.height * 0.2f)
                        lineTo(size.width * 0.55f, size.height * 0.55f)
                        lineTo(size.width * 0.65f, size.height * 0.55f)
                        lineTo(size.width * 0.5f, size.height * 0.85f)
                        lineTo(size.width * 0.65f, size.height * 0.5f)
                        lineTo(size.width * 0.58f, size.height * 0.5f)
                        close()
                    }
                    drawPath(path, Color.White.copy(alpha = 0.35f))
                }
                "COMEDIC" -> {
                    val center = Offset(size.width * 0.5f, size.height * 0.5f)
                    val points = 12
                    val outerRadius = size.height * 0.4f
                    val innerRadius = size.height * 0.2f
                    val starPath = Path()
                    for (i in 0 until points * 2) {
                        val angle = i * Math.PI / points
                        val radius = if (i % 2 == 0) outerRadius else innerRadius
                        val x = center.x + radius * Math.cos(angle).toFloat()
                        val y = center.y + radius * Math.sin(angle).toFloat()
                        if (i == 0) starPath.moveTo(x, y) else starPath.lineTo(x, y)
                    }
                    starPath.close()
                    drawPath(starPath, Color.White.copy(alpha = 0.25f))
                }
                "ESTABLISHING" -> {
                    drawLine(
                        color = Color.White.copy(alpha = 0.5f),
                        start = Offset(0f, size.height * 0.65f),
                        end = Offset(size.width, size.height * 0.65f),
                        strokeWidth = 3f
                    )
                }
                "DRAMATIC" -> {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f)),
                            center = Offset(size.width * 0.5f, size.height * 0.5f),
                            radius = size.width * 0.6f
                        )
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(56.dp)
                .background(Color.White.copy(alpha = 0.2f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(text = moodIcon, fontSize = 28.sp)
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .size(24.dp)
                .background(Color.Black, CircleShape)
                .border(1.5.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$panelNumber",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.6f))
                .padding(8.dp)
        ) {
            Text(
                text = sceneDescription,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SpeechBubble(
    type: String, // SPEECH, THOUGHT, SHOUT, WHISPER, CAPTION, SFX
    text: String,
    modifier: Modifier = Modifier
) {
    val bubbleType = type.uppercase(Locale.getDefault())

    if (bubbleType == "SFX") {
        Box(
            modifier = modifier.padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = ComicYellow,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic,
                style = TextStyle(
                    shadow = Shadow(
                        color = Color.Black,
                        offset = Offset(3f, 3f),
                        blurRadius = 0f
                    )
                ),
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val bubbleBgColor = if (bubbleType == "CAPTION") Color(0xFFFFE082) else Color.White

    Box(
        modifier = modifier
            .padding(8.dp)
            .widthIn(min = 80.dp, max = 200.dp)
            .heightIn(min = 40.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 5f
            val rectWidth = size.width
            val rectHeight = size.height

            when (bubbleType) {
                "CAPTION" -> {
                    drawRect(color = bubbleBgColor)
                    drawRect(color = Color.Black, style = Stroke(width = strokeWidth))
                }
                "WHISPER" -> {
                    val path = Path().apply {
                        addRoundRect(
                            androidx.compose.ui.geometry.RoundRect(
                                rect = androidx.compose.ui.geometry.Rect(0f, 0f, rectWidth, rectHeight),
                                cornerRadius = CornerRadius(15.dp.toPx(), 15.dp.toPx())
                            )
                        )
                    }
                    drawPath(path, color = bubbleBgColor)
                    drawPath(
                        path = path,
                        color = Color.Black,
                        style = Stroke(
                            width = strokeWidth,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 10f), 0f)
                        )
                    )
                }
                "SPEECH" -> {
                    val path = Path().apply {
                        addRoundRect(
                            androidx.compose.ui.geometry.RoundRect(
                                rect = androidx.compose.ui.geometry.Rect(0f, 0f, rectWidth, rectHeight - 15f),
                                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                            )
                        )
                        moveTo(rectWidth * 0.45f, rectHeight - 15f)
                        lineTo(rectWidth * 0.5f, rectHeight)
                        lineTo(rectWidth * 0.55f, rectHeight - 15f)
                    }
                    drawPath(path, color = bubbleBgColor)
                    drawPath(path, color = Color.Black, style = Stroke(width = strokeWidth))
                }
                "THOUGHT" -> {
                    val path = Path().apply {
                        val radiusX = rectWidth / 5f
                        val radiusY = rectHeight / 4f
                        addOval(androidx.compose.ui.geometry.Rect(radiusX, 0f, rectWidth - radiusX, rectHeight - 20f))
                        addOval(androidx.compose.ui.geometry.Rect(0f, 10f, radiusX * 2.5f, rectHeight - 20f))
                        addOval(androidx.compose.ui.geometry.Rect(rectWidth - radiusX * 2.5f, 10f, rectWidth, rectHeight - 20f))
                    }
                    drawPath(path, color = bubbleBgColor)
                    drawPath(path, color = Color.Black, style = Stroke(width = strokeWidth))

                    drawCircle(color = bubbleBgColor, radius = 8f, center = Offset(rectWidth * 0.45f, rectHeight - 12f))
                    drawCircle(color = Color.Black, radius = 8f, center = Offset(rectWidth * 0.45f, rectHeight - 12f), style = Stroke(width = strokeWidth - 2))

                    drawCircle(color = bubbleBgColor, radius = 5f, center = Offset(rectWidth * 0.42f, rectHeight - 4f))
                    drawCircle(color = Color.Black, radius = 5f, center = Offset(rectWidth * 0.42f, rectHeight - 4f), style = Stroke(width = strokeWidth - 2))
                }
                "SHOUT" -> {
                    val path = Path().apply {
                        val numPoints = 12
                        val centerX = rectWidth / 2f
                        val centerY = rectHeight / 2f
                        val outerRx = rectWidth / 2f
                        val innerRx = rectWidth / 3f
                        val outerRy = rectHeight / 2f
                        val innerRy = rectHeight / 3f

                        for (i in 0 until numPoints * 2) {
                            val angle = i * Math.PI / numPoints
                            val rx = if (i % 2 == 0) outerRx else innerRx
                            val ry = if (i % 2 == 0) outerRy else innerRy
                            val px = centerX + rx * Math.cos(angle).toFloat()
                            val py = centerY + ry * Math.sin(angle).toFloat()
                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                    drawPath(path, color = bubbleBgColor)
                    drawPath(path, color = Color.Black, style = Stroke(width = strokeWidth + 1f))
                }
            }
        }

        Text(
            text = text,
            fontSize = if (bubbleType == "SHOUT") 13.sp else 11.sp,
            fontWeight = if (bubbleType == "SHOUT") FontWeight.ExtraBold else FontWeight.Bold,
            color = ComicDark,
            fontFamily = FontFamily.SansSerif,
            textAlign = TextAlign.Center,
            lineHeight = 14.sp,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}

@Composable
fun ComicPageLayout(
    layout: String, // GRID_2X3, FEATURE_TOP, FEATURE_BOTTOM, STRIP
    panels: List<PanelModel>,
    onPanelClick: (index: Int, panel: PanelModel) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        when (layout) {
            "FEATURE_TOP" -> {
                if (panels.isNotEmpty()) {
                    PanelLayoutCard(
                        panel = panels[0],
                        index = 0,
                        onPanelClick = onPanelClick,
                        modifier = Modifier.fillMaxWidth().height(180.dp)
                    )
                    
                    val remaining = panels.drop(1)
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        for (i in remaining.indices step 2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    PanelLayoutCard(
                                        panel = remaining[i],
                                        index = i + 1,
                                        onPanelClick = onPanelClick,
                                        modifier = Modifier.fillMaxWidth().aspectRatio(1.2f)
                                    )
                                }
                                if (i + 1 < remaining.size) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        PanelLayoutCard(
                                            panel = remaining[i + 1],
                                            index = i + 2,
                                            onPanelClick = onPanelClick,
                                            modifier = Modifier.fillMaxWidth().aspectRatio(1.2f)
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
            "FEATURE_BOTTOM" -> {
                if (panels.isNotEmpty()) {
                    val topCount = (panels.size - 1).coerceAtLeast(0)
                    val topPanels = panels.take(topCount)
                    val bottomPanel = panels.lastOrNull()

                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        for (i in topPanels.indices step 2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    PanelLayoutCard(
                                        panel = topPanels[i],
                                        index = i,
                                        onPanelClick = onPanelClick,
                                        modifier = Modifier.fillMaxWidth().aspectRatio(1.2f)
                                    )
                                }
                                if (i + 1 < topPanels.size) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        PanelLayoutCard(
                                            panel = topPanels[i + 1],
                                            index = i + 1,
                                            onPanelClick = onPanelClick,
                                            modifier = Modifier.fillMaxWidth().aspectRatio(1.2f)
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    if (bottomPanel != null) {
                        PanelLayoutCard(
                            panel = bottomPanel,
                            index = panels.size - 1,
                            onPanelClick = onPanelClick,
                            modifier = Modifier.fillMaxWidth().height(180.dp)
                        )
                    }
                }
            }
            "STRIP" -> {
                panels.forEachIndexed { idx, p ->
                    PanelLayoutCard(
                        panel = p,
                        index = idx,
                        onPanelClick = onPanelClick,
                        modifier = Modifier.fillMaxWidth().height(120.dp)
                    )
                }
            }
            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    for (i in panels.indices step 2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                PanelLayoutCard(
                                    panel = panels[i],
                                    index = i,
                                    onPanelClick = onPanelClick,
                                    modifier = Modifier.fillMaxWidth().aspectRatio(3f/4f)
                                )
                            }
                            if (i + 1 < panels.size) {
                                Box(modifier = Modifier.weight(1f)) {
                                    PanelLayoutCard(
                                        panel = panels[i + 1],
                                        index = i + 1,
                                        onPanelClick = onPanelClick,
                                        modifier = Modifier.fillMaxWidth().aspectRatio(3f/4f)
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PanelLayoutCard(
    panel: PanelModel,
    index: Int,
    onPanelClick: (index: Int, panel: PanelModel) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .comicShadow(offset = 3, shape = RoundedCornerShape(8.dp))
            .comicBorder(2, Color.Black, RoundedCornerShape(8.dp))
            .clickable { onPanelClick(index, panel) },
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(panel.gradientStart, panel.gradientEnd)
                        )
                    )
            ) {
                val moodEmoji = when (panel.actionBubble) {
                    "POW!" -> "🤜"
                    "ZAP!" -> "⚡"
                    "CRASH!" -> "💥"
                    "ROAR!" -> "🦁"
                    else -> "🎭"
                }
                Box(
                    modifier = Modifier.align(Alignment.Center),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = moodEmoji, fontSize = 32.sp)
                }

                Box(
                    modifier = Modifier
                        .padding(6.dp)
                        .size(20.dp)
                        .background(Color.Black, CircleShape)
                        .border(1.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${panel.panelNumber}",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
            
            Text(
                text = panel.description,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = ComicDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(6.dp)
            )
        }
    }
}

@Composable
fun ErrorCard(
    title: String,
    message: String,
    onTryAgain: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
            .comicShadow(offset = 4, shape = RoundedCornerShape(12.dp))
            .comicBorder(2, Color.Black, RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "😕", fontSize = 48.sp)
            Text(text = title, fontWeight = FontWeight.Black, fontSize = 18.sp, color = ComicRed)
            Text(text = message, fontSize = 14.sp, color = ComicDark, textAlign = TextAlign.Center)
            Button(
                onClick = onTryAgain,
                colors = ButtonDefaults.buttonColors(containerColor = ComicRed),
                modifier = Modifier
                    .fillMaxWidth()
                    .comicShadow(offset = 2, shape = RoundedCornerShape(8.dp))
                    .border(2.dp, Color.Black, RoundedCornerShape(8.dp))
            ) {
                Text(text = "Try Again", color = Color.White, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
fun NetworkErrorCard(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
            .comicShadow(offset = 4, shape = RoundedCornerShape(12.dp))
            .comicBorder(2, Color.Black, RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "📡", fontSize = 48.sp)
            Text(text = "No Internet Connection", fontWeight = FontWeight.Black, fontSize = 18.sp, color = ComicRed)
            Text(text = "Check connection and try again", fontSize = 14.sp, color = ComicDark, textAlign = TextAlign.Center)
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = ComicRed),
                modifier = Modifier
                    .fillMaxWidth()
                    .comicShadow(offset = 2, shape = RoundedCornerShape(8.dp))
                    .border(2.dp, Color.Black, RoundedCornerShape(8.dp))
            ) {
                Text(text = "Retry", color = Color.White, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
fun ConfettiAnimation(trigger: Boolean) {
    if (!trigger) return
    var startAnim by remember { mutableStateOf(false) }
    LaunchedEffect(trigger) {
        startAnim = true
    }

    val progress by animateFloatAsState(
        targetValue = if (startAnim) 1f else 0f,
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "confetti_progress"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        val colors = listOf(Color.Red, Color.Yellow, Color.Green, Color.Blue, Color.Magenta, Color.Cyan)
        repeat(20) { index ->
            val angle = index * (2 * Math.PI / 20)
            val distance = progress * 200.dp.value
            val offset = Offset(
                x = (distance * Math.cos(angle)).toFloat(),
                y = (distance * Math.sin(angle)).toFloat()
            )
            val alphaAnim = 1f - progress

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(offset.x.dp, offset.y.dp)
                    .size((6..12).random().dp)
                    .clip(CircleShape)
                    .background(colors[index % colors.size].copy(alpha = alphaAnim))
            )
        }
    }
}

@Composable
fun ExportSuccessAnimation(visible: Boolean, onFinished: () -> Unit) {
    if (!visible) return
    var startAnim by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        startAnim = true
        delay(1500)
        onFinished()
    }

    val scale by animateFloatAsState(
        targetValue = if (startAnim) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMedium),
        label = "scale_checkmark"
    )

    val floodAlpha by animateFloatAsState(
        targetValue = if (startAnim) 0.9f else 0f,
        animationSpec = tween(durationMillis = 600),
        label = "flood_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF2E7D32).copy(alpha = floodAlpha)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .background(Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "✅", fontSize = 56.sp)
            }
            Text(
                text = "Export Successful!",
                fontWeight = FontWeight.Black,
                fontSize = 24.sp,
                color = Color.White
            )
        }
    }
}

@Composable
fun TrophyBounceAnimation(visible: Boolean) {
    if (!visible) return
    val infiniteTransition = rememberInfiniteTransition(label = "trophy_bounce")
    val bounceY by infiniteTransition.animateFloat(
        initialValue = -15f,
        targetValue = 15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "trophy_y"
    )

    val rotation by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "trophy_rot"
    )

    Box(
        modifier = Modifier
            .fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .offset(y = bounceY.dp)
                    .graphicsLayer {
                        rotationZ = rotation
                    }
                    .size(120.dp)
                    .background(Color.White.copy(alpha = 0.2f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "🏆", fontSize = 64.sp)
            }
            Text(
                text = "Comic Completed!",
                fontWeight = FontWeight.Black,
                fontSize = 22.sp,
                color = ComicYellow,
                style = TextStyle(
                    shadow = Shadow(
                        color = Color.Black,
                        offset = Offset(2f, 2f),
                        blurRadius = 4f
                    )
                )
            )
        }
    }
}

// Sound Synthesis Helper using standard Android AudioTrack
enum class SoundType {
    WHOOSH, SUCCESS, POP, CLICK
}

object ComicSoundPlayer {
    fun playSound(type: SoundType) {
        when (type) {
            SoundType.WHOOSH -> playSwipeSound()
            SoundType.SUCCESS -> playClickSound()
            SoundType.POP -> playClickSound()
            SoundType.CLICK -> playClickSound()
        }
    }

    fun playClickSound() {
        Thread {
            try {
                val sampleRate = 44100
                val durationMs = 80
                val numSamples = (durationMs * sampleRate) / 1000
                val buffer = ShortArray(numSamples)
                
                for (i in 0 until numSamples) {
                    val progress = i.toDouble() / numSamples
                    val frequency = 400.0 + 800.0 * (1.0 - progress)
                    val value = Math.sin(2.0 * Math.PI * i * frequency / sampleRate)
                    val envelope = Math.exp(-6.0 * progress)
                    buffer[i] = (value * 32767.0 * envelope * 0.7).toInt().toShort()
                }

                val audioTrack = android.media.AudioTrack.Builder()
                    .setAudioAttributes(
                        android.media.AudioAttributes.Builder()
                            .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        android.media.AudioFormat.Builder()
                            .setChannelMask(android.media.AudioFormat.CHANNEL_OUT_MONO)
                            .setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .build()
                    )
                    .setBufferSizeInBytes(numSamples * 2)
                    .setTransferMode(android.media.AudioTrack.MODE_STATIC)
                    .build()
                audioTrack.write(buffer, 0, numSamples)
                audioTrack.play()
                Thread.sleep(durationMs.toLong())
                audioTrack.release()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }.start()
    }
    
    fun playSwipeSound() {
        Thread {
            try {
                val sampleRate = 44100
                val durationMs = 150
                val numSamples = (durationMs * sampleRate) / 1000
                val buffer = ShortArray(numSamples)
                
                for (i in 0 until numSamples) {
                    val progress = i.toDouble() / numSamples
                    val frequency = 120.0 + 250.0 * Math.sin(Math.PI * progress)
                    val value = Math.sin(2.0 * Math.PI * i * frequency / sampleRate)
                    val envelope = Math.sin(Math.PI * progress)
                    buffer[i] = (value * 32767.0 * envelope * 0.5).toInt().toShort()
                }

                val audioTrack = android.media.AudioTrack.Builder()
                    .setAudioAttributes(
                        android.media.AudioAttributes.Builder()
                            .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        android.media.AudioFormat.Builder()
                            .setChannelMask(android.media.AudioFormat.CHANNEL_OUT_MONO)
                            .setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .build()
                    )
                    .setBufferSizeInBytes(numSamples * 2)
                    .setTransferMode(android.media.AudioTrack.MODE_STATIC)
                    .build()
                audioTrack.write(buffer, 0, numSamples)
                audioTrack.play()
                Thread.sleep(durationMs.toLong())
                audioTrack.release()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }.start()
    }
}

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(2000)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ComicRed),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            // App logo (large 🎨 emoji + ink splash design)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(140.dp)
                    .background(Color.White.copy(alpha = 0.15f), CircleShape)
                    .border(3.dp, Color.White, CircleShape)
            ) {
                Text(text = "🎨", fontSize = 80.sp)
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // "AI Comic Creator" title
            Text(
                text = "AI Comic Creator",
                fontWeight = FontWeight.Black,
                fontSize = 32.sp,
                color = Color.White,
                textAlign = TextAlign.Center,
                style = TextStyle(
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.3f),
                        offset = Offset(3f, 3f),
                        blurRadius = 6f
                    )
                )
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Animated loading dots ●●●
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val infiniteTransition = rememberInfiniteTransition(label = "loading_dots")
                repeat(3) { index ->
                    val delayMillis = index * 150
                    val scale by infiniteTransition.animateFloat(
                        initialValue = 0.6f,
                        targetValue = 1.3f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 600, easing = FastOutSlowInEasing, delayMillis = delayMillis),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "dot_scale_$index"
                    )
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .background(Color.White, CircleShape)
                    )
                }
            }
        }
        
        // Version number small at bottom
        Text(
            text = "v1.0.0",
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp)
        )
    }
}
