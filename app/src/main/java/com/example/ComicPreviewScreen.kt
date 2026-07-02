package com.example

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class ReadingMode {
    PAGE, PANEL, SCROLL
}

data class ComicPage(
    val id: Int,
    val panels: List<BubblePanel> // Reusing model logic or similar
)

data class BubblePanel(
    val id: String,
    val imageRes: Int? = null, // In real app, URI or Bitmap
    val bubbles: List<Bubble>
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ComicPreviewScreen(
    comicId: String,
    isDarkTheme: Boolean,
    onThemeToggle: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    val scope = rememberCoroutineScope()
    
    // --- State ---
    var readingMode by remember { mutableStateOf(ReadingMode.PAGE) }
    var isChromeVisible by remember { mutableStateOf(true) }
    var currentNightMode by remember { mutableStateOf(false) } // Independent for reading
    var showStats by remember { mutableStateOf(false) }
    var isTheaterModeActive by remember { mutableStateOf(false) }
    
    // Mock Data
    val pages = remember {
        List(4) { pageIdx ->
            ComicPage(
                id = pageIdx + 1,
                panels = List(6) { panelIdx ->
                    BubblePanel(
                        id = "p${pageIdx}_$panelIdx",
                        bubbles = if (panelIdx == 0) listOf(
                            Bubble(
                                id = "b1",
                                type = BubbleType.SPEECH,
                                text = "This is page ${pageIdx + 1}!",
                                position = Offset(50f, 50f),
                                size = Size(100f, 60f)
                            )
                        ) else emptyList()
                    )
                }
            )
        }
    }
    
    val pagerState = rememberPagerState(pageCount = { pages.size })
    var currentPanelIndex by remember { mutableIntStateOf(0) }
    val allPanels = remember(pages) { pages.flatMap { it.panels } }

    // Entry Animation
    var entryScale by remember { mutableStateOf(0.1f) }
    var entryAlpha by remember { mutableStateOf(0f) }
    val animatedScale by animateFloatAsState(targetValue = entryScale, animationSpec = tween(400, easing = EaseInOutQuart), label = "scale")
    val animatedAlpha by animateFloatAsState(targetValue = entryAlpha, animationSpec = tween(400), label = "alpha")

    LaunchedEffect(Unit) {
        delay(100)
        entryScale = 1f
        entryAlpha = 1f
    }

    // Theater Mode Logic
    LaunchedEffect(isTheaterModeActive) {
        if (isTheaterModeActive) {
            while (isTheaterModeActive) {
                delay(3000)
                if (readingMode == ReadingMode.PAGE) {
                    if (pagerState.currentPage < pages.size - 1) {
                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                    } else {
                        isTheaterModeActive = false
                    }
                } else if (readingMode == ReadingMode.PANEL) {
                    if (currentPanelIndex < allPanels.size - 1) {
                        currentPanelIndex++
                    } else {
                        isTheaterModeActive = false
                    }
                }
            }
        }
    }

    val backgroundColor = if (currentNightMode) Color(0xFF1A1A1A) else Color(0xFF1A1A1A) // Both dark background as per requirement

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .scale(animatedScale)
            .alpha(animatedAlpha)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { isChromeVisible = !isChromeVisible })
            }
    ) {
        // Reading Content
        when (readingMode) {
            ReadingMode.PAGE -> {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 32.dp),
                    pageSpacing = 16.dp
                ) { pageIdx ->
                    val pageOffset = (pagerState.currentPage - pageIdx) + pagerState.currentPageOffsetFraction
                    ComicPageView(
                        page = pages[pageIdx],
                        isNightMode = currentNightMode,
                        modifier = Modifier.graphicsLayer {
                            // 3D rotation effect
                            val rotation = pageOffset * 30f
                            rotationY = rotation
                            cameraDistance = 8 * density
                            
                            // Scale down when turning
                            val scale = 1f - (Math.abs(pageOffset) * 0.1f)
                            scaleX = scale
                            scaleY = scale
                        }
                    )
                }
            }
            ReadingMode.PANEL -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    val panel = allPanels[currentPanelIndex]
                    PanelImmersiveView(panel, currentNightMode)
                    
                    // Swipe detection for panels
                    Box(modifier = Modifier.fillMaxSize().pointerInput(Unit) {
                        detectDragGestures(onDragEnd = {
                           // Logic for swipe handled by HorizontalPager usually, 
                           // but here we might use a separate pager or custom logic
                        }) { change, dragAmount ->
                            change.consume()
                            if (dragAmount.x > 50 && currentPanelIndex > 0) currentPanelIndex--
                            if (dragAmount.x < -50 && currentPanelIndex < allPanels.size - 1) currentPanelIndex++
                        }
                    })
                }
            }
            ReadingMode.SCROLL -> {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    itemsIndexed(allPanels) { _, panel ->
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            PanelImmersiveView(panel, currentNightMode, Modifier.fillMaxWidth().aspectRatio(1f))
                        }
                    }
                }
            }
        }

        // UI Chrome
        AnimatedVisibility(
            visible = isChromeVisible,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut()
        ) {
            ComicPreviewTopBar(
                title = "Cyber Saga: Origins",
                onBackClick = onBackClick,
                readingMode = readingMode,
                onModeChange = { readingMode = it },
                nightMode = currentNightMode,
                onNightModeToggle = { currentNightMode = !currentNightMode }
            )
        }

        AnimatedVisibility(
            visible = isChromeVisible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut()
        ) {
            ComicPreviewBottomBar(
                currentPage = if (readingMode == ReadingMode.PAGE) pagerState.currentPage + 1 else currentPanelIndex + 1,
                totalPages = if (readingMode == ReadingMode.PAGE) pages.size else allPanels.size,
                isTheaterMode = isTheaterModeActive,
                onTheaterToggle = { isTheaterModeActive = !isTheaterModeActive },
                onStatsClick = { showStats = true },
                onPrev = {
                    scope.launch {
                        if (readingMode == ReadingMode.PAGE) pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                        else currentPanelIndex = (currentPanelIndex - 1).coerceAtLeast(0)
                    }
                },
                onNext = {
                    scope.launch {
                        if (readingMode == ReadingMode.PAGE) pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(pages.size - 1))
                        else currentPanelIndex = (currentPanelIndex + 1).coerceAtMost(allPanels.size - 1)
                    }
                }
            )
        }

        if (showStats) {
            ComicReadingStatsSheet(onDismiss = { showStats = false })
        }
    }
}

@Composable
fun ComicPageView(page: ComicPage, isNightMode: Boolean, modifier: Modifier = Modifier) {
    val paperColor = if (isNightMode) Color(0xFF2C2C2C) else Color.White
    val borderColor = if (isNightMode) Color.DarkGray else Color.Black

    Surface(
        modifier = modifier
            .fillMaxHeight(0.85f)
            .aspectRatio(3f / 4f)
            .shadow(12.dp, RoundedCornerShape(2.dp))
            .drawBehind {
                // Subtle paper texture noise
                val paint = Paint().apply {
                    color = Color.Black.copy(alpha = 0.03f)
                }
                // Mock texture with dots
                for (i in 0..100) {
                    drawCircle(Color.Black.copy(alpha = 0.02f), radius = 1f, center = Offset(Math.random().toFloat() * size.width, Math.random().toFloat() * size.height))
                }
            },
        color = paperColor,
        shape = RoundedCornerShape(2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Panel Grid (Mocked for layout)
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Box(modifier = Modifier.weight(1f).fillMaxHeight().padding(4.dp).border(2.dp, borderColor))
                Box(modifier = Modifier.weight(1f).fillMaxHeight().padding(4.dp).border(2.dp, borderColor))
            }
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxSize().padding(4.dp).border(2.dp, borderColor))
            }
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Box(modifier = Modifier.weight(1f).fillMaxHeight().padding(4.dp).border(2.dp, borderColor))
                Box(modifier = Modifier.weight(1f).fillMaxHeight().padding(4.dp).border(2.dp, borderColor))
            }
        }
    }
}

@Composable
fun PanelImmersiveView(
    panel: BubblePanel, 
    isNightMode: Boolean, 
    modifier: Modifier = Modifier.fillMaxSize()
) {
    var showPanelActions by remember { mutableStateOf(false) }
    
    Box(
        modifier = modifier
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { /* Chrome toggle handled by parent */ },
                    onLongPress = { showPanelActions = true }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // Mock Panel Content
        Box(
            modifier = Modifier
                .fillMaxSize(0.9f)
                .background(Brush.linearGradient(listOf(Color(0xFF1B263B), Color(0xFF0D1B2A))))
                .border(2.dp, Color.White.copy(alpha = 0.2f))
        ) {
            // Bubbles
            panel.bubbles.forEach { bubble ->
                Box(
                    modifier = Modifier
                        .offset(bubble.position.x.dp, bubble.position.y.dp)
                        .background(if (isNightMode) Color.DarkGray else Color.White, RoundedCornerShape(8.dp))
                        .border(1.dp, Color.Black, RoundedCornerShape(8.dp))
                        .padding(8.dp)
                ) {
                    Text(bubble.text, fontSize = 12.sp, color = if (isNightMode) Color.White else Color.Black)
                }
            }
        }
    }
    
    if (showPanelActions) {
        Dialog(onDismissRequest = { showPanelActions = false }) {
            Surface(
                modifier = Modifier.width(300.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("PANEL ACTIONS", style = ComicTypography.ComicFont, color = Color.Red)
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    QuickActionItem("🎨 Regenerate Art", Icons.Default.Refresh)
                    QuickActionItem("✏️ Edit Panel", Icons.Default.Edit)
                    QuickActionItem("💬 Edit Dialogue", Icons.Default.ChatBubbleOutline)
                    QuickActionItem("🔍 Full Screen View", Icons.Default.Fullscreen)
                    QuickActionItem("📋 Copy Description", Icons.Default.ContentCopy)
                    QuickActionItem("⭐ Favorite", Icons.Default.StarBorder)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComicPreviewTopBar(
    title: String,
    onBackClick: () -> Unit,
    readingMode: ReadingMode,
    onModeChange: (ReadingMode) -> Unit,
    nightMode: Boolean,
    onNightModeToggle: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().statusBarsPadding(),
        color = Color.Black.copy(alpha = 0.6f),
        contentColor = Color.White
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            
            Text(
                title.uppercase(),
                style = ComicTypography.ComicFont.copy(fontSize = 16.sp),
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                maxLines = 1
            )

            // Mode Toggle
            Surface(
                color = Color.White.copy(alpha = 0.1f),
                shape = CircleShape,
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                Row(modifier = Modifier.padding(2.dp)) {
                    ReadingMode.values().forEach { mode ->
                        val isSelected = readingMode == mode
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) Color.Red else Color.Transparent)
                                .clickable { onModeChange(mode) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when(mode) {
                                    ReadingMode.PAGE -> Icons.Default.MenuBook
                                    ReadingMode.PANEL -> Icons.Default.CropPortrait
                                    ReadingMode.SCROLL -> Icons.Default.VerticalAlignBottom
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            
            IconButton(onClick = onNightModeToggle) {
                Icon(if (nightMode) Icons.Default.LightMode else Icons.Default.DarkMode, contentDescription = "Night Mode")
            }
            IconButton(onClick = {}) { Icon(Icons.Default.MoreVert, contentDescription = null) }
        }
    }
}

@Composable
fun ComicPreviewBottomBar(
    currentPage: Int,
    totalPages: Int,
    isTheaterMode: Boolean,
    onTheaterToggle: () -> Unit,
    onStatsClick: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
        color = Color.Black.copy(alpha = 0.6f),
        contentColor = Color.White
    ) {
        Column {
            // Progress Bar
            LinearProgressIndicator(
                progress = { currentPage.toFloat() / totalPages.toFloat() },
                modifier = Modifier.fillMaxWidth().height(4.dp),
                color = Color.Red,
                trackColor = Color.White.copy(alpha = 0.2f),
            )
            
            Row(
                modifier = Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onPrev) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Prev") }
                
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onStatsClick() }) {
                    Text(
                        "${if (totalPages > 10) "PANEL" else "PAGE"} $currentPage / $totalPages",
                        style = ComicTypography.ComicFont.copy(fontSize = 14.sp)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(4.dp).background(Color.Red, CircleShape))
                        Spacer(modifier = Modifier.width(4.dp))
                        Box(modifier = Modifier.size(4.dp).background(Color.White.copy(alpha = 0.5f), CircleShape))
                        Spacer(modifier = Modifier.width(4.dp))
                        Box(modifier = Modifier.size(4.dp).background(Color.White.copy(alpha = 0.5f), CircleShape))
                    }
                }
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onTheaterToggle) {
                        Icon(if (isTheaterMode) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = "Theater Mode")
                    }
                    IconButton(onClick = onNext) { Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next") }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComicReadingStatsSheet(onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().padding(24.dp)) {
            Text("📊 READING STATISTICS", style = ComicTypography.ComicFont.copy(fontSize = 20.sp))
            Spacer(modifier = Modifier.height(24.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatItem("Total Panels", "24")
                StatItem("Total Words", "312")
                StatItem("Read Time", "4m")
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Text("Character Spotlight", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(32.dp).background(Color.Red, CircleShape))
                Spacer(modifier = Modifier.width(12.dp))
                Text("Alex (Hero)", modifier = Modifier.weight(1f))
                Text("12 Panels", fontWeight = FontWeight.Bold)
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Surface(
                color = Color.Black.copy(alpha = 0.05f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.Red)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("This comic would take 2 pages of a standard comic book", style = MaterialTheme.typography.bodyMedium)
                }
            }
            
            Spacer(modifier = Modifier.height(48.dp))
        }
    }
}

@Composable
fun StatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall)
        Text(value, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, color = Color.Red))
    }
}
