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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

enum class LibraryViewMode {
    GRID, LIST, LARGE
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun MyComicsScreen(
    isDarkTheme: Boolean,
    onThemeToggle: () -> Unit,
    onComicClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    var viewMode by remember { mutableStateOf(LibraryViewMode.GRID) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }
    var isSearchExpanded by remember { mutableStateOf(false) }
    var selectedComics by remember { mutableStateOf(setOf<String>()) }
    var isMultiSelectMode by remember { mutableStateOf(false) }
    
    var showSortSheet by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var comicToDelete by remember { mutableStateOf<ComicLibraryItem?>(null) }

    // Mock Data
    val comics = remember {
        listOf(
            ComicLibraryItem("1", "The Shadow Tiger", "MANGA", "Ink Wash", ComicStatus.IN_PROGRESS, 12, 72, 450, System.currentTimeMillis(), 0.65f, listOf("Alex", "Tiger"), isFavorite = true),
            ComicLibraryItem("2", "Cyber Saga: Origins", "SCI-FI", "Digital Neon", ComicStatus.COMPLETED, 24, 156, 892, System.currentTimeMillis() - 86400000, 1.0f, listOf("C1", "C2", "C3"), isFavorite = true),
            ComicLibraryItem("3", "Rooftop Encounter", "DRAMA", "Watercolor", ComicStatus.DRAFT, 2, 12, 45, System.currentTimeMillis() - 172800000, 0.15f, listOf("Alex", "Maya")),
            ComicLibraryItem("4", "Forest Spirits", "FANTASY", "Ghibli Style", ComicStatus.IN_PROGRESS, 8, 48, 210, System.currentTimeMillis() - 5000000, 0.45f, listOf("Spirit", "Boy")),
            ComicLibraryItem("5", "Space Coffee", "COMEDY", "Flat Vector", ComicStatus.COMPLETED, 10, 60, 320, System.currentTimeMillis() - 10000000, 1.0f, listOf("Robot", "Alien")),
        )
    }

    val filteredComics by remember(comics, searchQuery, selectedFilter) {
        derivedStateOf {
            comics.filter {
                (selectedFilter == "All" || it.status.name.replace("_", " ").equals(selectedFilter, ignoreCase = true)) &&
                (searchQuery.isEmpty() || it.title.contains(searchQuery, ignoreCase = true))
            }
        }
    }

    Scaffold(
        topBar = {
            LibraryHeader(
                searchQuery = searchQuery,
                onSearchChange = { searchQuery = it },
                onSearchExpand = { isSearchExpanded = true },
                selectedFilter = selectedFilter,
                onFilterSelect = { selectedFilter = it }
            )
        },
        floatingActionButton = {
            LibraryFAB()
        },
        containerColor = colors.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            StatsDashboard()
            
            val favoriteComics by remember(comics) {
                derivedStateOf { comics.filter { it.isFavorite } }
            }
            if (favoriteComics.isNotEmpty()) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(
                        "⭐ FAVORITES",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        style = ComicTypography.ComicFont.copy(fontSize = 16.sp, color = colors.primary)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(favoriteComics) { comic ->
                            FavoriteComicCard(comic, onClick = { onComicClick(comic.id) })
                        }
                    }
                }
            }

            SortAndFilterBar(
                viewMode = viewMode,
                onViewModeChange = { viewMode = it },
                onSortClick = { showSortSheet = true },
                onFilterClick = { showFilterSheet = true }
            )

            if (filteredComics.isEmpty()) {
                EmptyLibraryState(hasFilter = searchQuery.isNotEmpty() || selectedFilter != "All")
            } else {
                when (viewMode) {
                    LibraryViewMode.GRID -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(filteredComics, key = { it.id }) { comic ->
                                ComicGridCard(
                                    comic = comic,
                                    onClick = { 
                                        if (isMultiSelectMode) {
                                            selectedComics = if (selectedComics.contains(comic.id)) selectedComics - comic.id else selectedComics + comic.id
                                            if (selectedComics.isEmpty()) isMultiSelectMode = false
                                        } else onComicClick(comic.id) 
                                    },
                                    onLongClick = { isMultiSelectMode = true; selectedComics = setOf(comic.id) },
                                    isSelected = selectedComics.contains(comic.id)
                                )
                            }
                        }
                    }
                    LibraryViewMode.LIST -> {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(filteredComics, key = { it.id }) { comic ->
                                ComicListCard(
                                    comic = comic, 
                                    onClick = { onComicClick(comic.id) },
                                    onDeleteClick = { comicToDelete = comic }
                                )
                            }
                        }
                    }
                    LibraryViewMode.LARGE -> {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(filteredComics, key = { it.id }) { comic ->
                                ComicLargeCard(comic, onClick = { onComicClick(comic.id) })
                            }
                        }
                    }
                }
            }
        }

        if (isSearchExpanded) {
            FullScreenSearch(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                onClose = { isSearchExpanded = false }
            )
        }
        
        if (isMultiSelectMode) {
            MultiSelectActionBar(
                count = selectedComics.size,
                onClose = { isMultiSelectMode = false; selectedComics = emptySet() }
            )
        }

        if (showSortSheet) {
            SortOptionsSheet(onDismiss = { showSortSheet = false })
        }

        if (showFilterSheet) {
            FilterSheet(onDismiss = { showFilterSheet = false })
        }

        if (comicToDelete != null) {
            DeleteConfirmationDialog(
                comic = comicToDelete!!,
                onDismiss = { comicToDelete = null },
                onConfirm = { comicToDelete = null }
            )
        }
    }
}

@Composable
fun LibraryHeader(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onSearchExpand: () -> Unit,
    selectedFilter: String,
    onFilterSelect: (String) -> Unit
) {
    val colors = LocalComicColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(colors.primary.copy(alpha = 0.1f), colors.background)
                )
            )
            .statusBarsPadding()
            .padding(top = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "📚 MY COMICS",
                style = ComicTypography.ComicFont.copy(fontSize = 24.sp, color = colors.primary)
            )
            Row {
                IconButton(onClick = {}) { Icon(Icons.Default.Sync, contentDescription = "Sync", tint = colors.primary) }
                IconButton(onClick = {}) { Icon(Icons.Default.Notifications, contentDescription = "Notifications", tint = colors.primary) }
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .clickable { onSearchExpand() },
            shape = RoundedCornerShape(12.dp),
            color = colors.surfaceVariant.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, colors.panelBorder.copy(alpha = 0.1f))
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Search, contentDescription = null, tint = colors.panelBorder.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    if (searchQuery.isEmpty()) "Search comics, characters, ideas..." else searchQuery,
                    color = colors.panelBorder.copy(alpha = 0.5f),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val filters = listOf("All", "In Progress", "Completed", "Draft")
            items(filters) { filter ->
                val isSelected = selectedFilter == filter
                FilterChip(
                    selected = isSelected,
                    onClick = { onFilterSelect(filter) },
                    label = { Text(filter) }
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
fun StatsDashboard() {
    val colors = LocalComicColors.current
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { StatCard("📚", "12", "Comics", colors.primary) }
        item { StatCard("✅", "7", "Completed", Color(0xFF4CAF50)) }
        item { StatCard("🎨", "156", "Panels", Color(0xFF2196F3)) }
        item { StatCard("💬", "892", "Dialogues", Color(0xFFFF9800)) }
        item { StatCard("⏱️", "3.2h", "Created", Color(0xFF9C27B0)) }
        item { StatCard("🔥", "5", "Streak", Color(0xFFFF5722)) }
    }
}

@Composable
fun StatCard(icon: String, value: String, label: String, color: Color) {
    val colors = LocalComicColors.current
    Surface(
        modifier = Modifier.width(90.dp),
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceVariant.copy(alpha = 0.3f),
        border = BorderStroke(1.dp, colors.panelBorder.copy(alpha = 0.1f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(icon, fontSize = 20.sp)
            Text(value, style = ComicTypography.ComicFont.copy(fontSize = 18.sp, color = color))
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.panelBorder.copy(alpha = 0.6f))
        }
    }
}

@Composable
fun SortAndFilterBar(
    viewMode: LibraryViewMode,
    onViewModeChange: (LibraryViewMode) -> Unit,
    onSortClick: () -> Unit,
    onFilterClick: () -> Unit
) {
    val colors = LocalComicColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        TextButton(onClick = onSortClick) {
            Text("Sort: Newest ▼", style = MaterialTheme.typography.labelLarge, color = colors.primary)
        }

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(colors.surfaceVariant.copy(alpha = 0.5f))
                .padding(2.dp)
        ) {
            ViewToggleIcon(Icons.Default.GridView, viewMode == LibraryViewMode.GRID) { onViewModeChange(LibraryViewMode.GRID) }
            ViewToggleIcon(Icons.Default.List, viewMode == LibraryViewMode.LIST) { onViewModeChange(LibraryViewMode.LIST) }
            ViewToggleIcon(Icons.Default.ViewAgenda, viewMode == LibraryViewMode.LARGE) { onViewModeChange(LibraryViewMode.LARGE) }
        }

        IconButton(onClick = onFilterClick) {
            Icon(Icons.Default.FilterList, contentDescription = "Filter", tint = colors.primary)
        }
    }
}

@Composable
fun ViewToggleIcon(icon: ImageVector, isSelected: Boolean, onClick: () -> Unit) {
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ComicGridCard(
    comic: ComicLibraryItem,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    isSelected: Boolean
) {
    val colors = LocalComicColors.current
    val genreColor = when(comic.genre) {
        "MANGA" -> Color(0xFFE91E63)
        "SCI-FI" -> Color(0xFF2196F3)
        "DRAMA" -> Color(0xFF9C27B0)
        "FANTASY" -> Color(0xFF4CAF50)
        else -> colors.primary
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .scale(if (isSelected) 0.95f else 1f),
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 2.dp,
        border = BorderStroke(if (isSelected) 3.dp else 1.dp, if (isSelected) Color.Red else colors.panelBorder.copy(alpha = 0.1f))
    ) {
        Box {
            Column {
                Box(
                    modifier = Modifier
                        .weight(0.7f)
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(genreColor.copy(alpha = 0.3f), genreColor.copy(alpha = 0.8f))
                            )
                        )
                ) {
                    // Genre badge
                    Surface(
                        modifier = Modifier.padding(8.dp),
                        color = Color.White.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            comic.genre,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = genreColor
                        )
                    }

                    IconButton(
                        onClick = {},
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Icon(Icons.Default.MoreVert, contentDescription = null, tint = Color.White)
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f))
                                )
                            )
                            .padding(8.dp)
                    ) {
                        Text(
                            comic.title,
                            style = ComicTypography.ComicFont.copy(fontSize = 16.sp, color = Color.White),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${comic.pageCount} Pages",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(0.3f)
                        .fillMaxWidth()
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusChip(comic.status)
                        Text(
                            "Jun 28",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.panelBorder.copy(alpha = 0.5f)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { comic.completionProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape),
                        color = genreColor,
                        trackColor = colors.panelBorder.copy(alpha = 0.1f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Row {
                            comic.characters.take(3).forEach { char ->
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(colors.primary.copy(alpha = 0.2f))
                                        .border(1.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(char.take(1), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            comic.style,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.primary.copy(alpha = 0.7f),
                            maxLines = 1
                        )
                    }
                }
            }
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Red.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.TopEnd
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color.Red,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ComicListCard(
    comic: ComicLibraryItem, 
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val colors = LocalComicColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(90.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, colors.panelBorder.copy(alpha = 0.1f))
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(60.dp)
                    .fillMaxHeight()
                    .background(colors.primary.copy(alpha = 0.2f))
            ) {
                Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.align(Alignment.Center), tint = colors.primary.copy(alpha = 0.3f))
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(12.dp)
            ) {
                Text(comic.title, style = ComicTypography.ComicFont.copy(fontSize = 14.sp), maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(comic.genre, style = MaterialTheme.typography.labelSmall, color = colors.primary)
                    Text(" • Jun 28", style = MaterialTheme.typography.labelSmall, color = colors.panelBorder.copy(alpha = 0.5f))
                }
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { comic.completionProgress },
                    modifier = Modifier.fillMaxWidth().height(2.dp).clip(CircleShape),
                    color = colors.primary
                )
            }
            StatusChip(comic.status, modifier = Modifier.padding(end = 8.dp))
            IconButton(onClick = onDeleteClick) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red.copy(alpha = 0.5f))
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = colors.panelBorder.copy(alpha = 0.3f), modifier = Modifier.padding(end = 8.dp))
        }
    }
}

@Composable
fun ComicLargeCard(comic: ComicLibraryItem, onClick: () -> Unit) {
    val colors = LocalComicColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, colors.panelBorder.copy(alpha = 0.1f))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .background(colors.primary.copy(alpha = 0.1f))
            ) {
                Text("Art Style: ${comic.style}", modifier = Modifier.align(Alignment.Center), style = ComicTypography.ComicFont)
                StatusChip(comic.status, modifier = Modifier.align(Alignment.TopEnd).padding(12.dp))
            }
            Column(modifier = Modifier.padding(16.dp)) {
                Text(comic.title, style = ComicTypography.ComicFont.copy(fontSize = 20.sp))
                Text(
                    "Synopsis: A thrilling tale set in ${comic.genre.lowercase()} world featuring ${comic.characters.joinToString(", ")}...",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.panelBorder.copy(alpha = 0.6f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Row {
                        StatBadge("${comic.pageCount}P")
                        StatBadge("${comic.panelCount} Panels")
                    }
                    LinearProgressIndicator(
                        progress = { comic.completionProgress },
                        modifier = Modifier.width(100.dp).height(4.dp).clip(CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
fun FavoriteComicCard(comic: ComicLibraryItem, onClick: () -> Unit) {
    val colors = LocalComicColors.current
    Column(
        modifier = Modifier
            .width(80.dp)
            .clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.primary.copy(alpha = 0.2f))
                .border(1.dp, colors.panelBorder.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
        ) {
            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.align(Alignment.Center), tint = colors.primary.copy(alpha = 0.3f))
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            comic.title,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
@Composable
fun StatBadge(text: String) {
    val colors = LocalComicColors.current
    Surface(
        modifier = Modifier.padding(end = 4.dp),
        color = colors.surfaceVariant.copy(alpha = 0.5f),
        shape = RoundedCornerShape(4.dp)
    ) {
        Text(text, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
fun StatusChip(status: ComicStatus, modifier: Modifier = Modifier) {
    val colors = LocalComicColors.current
    val color = when(status) {
        ComicStatus.DRAFT -> Color.Gray
        ComicStatus.IN_PROGRESS -> Color(0xFF2196F3)
        ComicStatus.COMPLETED -> Color(0xFF4CAF50)
    }
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.1f),
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.3f))
    ) {
        Text(
            status.name.replace("_", " "),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun LibraryFAB() {
    val colors = LocalComicColors.current
    FloatingActionButton(
        onClick = {},
        containerColor = colors.primary,
        contentColor = Color.White,
        shape = RoundedCornerShape(16.dp)
    ) {
        Icon(Icons.Default.Add, contentDescription = "Create New")
    }
}

@Composable
fun EmptyLibraryState(hasFilter: Boolean) {
    val colors = LocalComicColors.current
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = if (hasFilter) Icons.Default.FilterAltOff else Icons.Default.Create,
                contentDescription = null,
                modifier = Modifier.size(80.dp),
                tint = colors.primary.copy(alpha = 0.2f)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                if (hasFilter) "No comics match your filters" else "Your comic library is empty",
                style = ComicTypography.ComicFont.copy(fontSize = 18.sp, color = colors.primary)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                if (hasFilter) "Try clearing filters to see all work" else "Start creating your first AI comic!",
                color = colors.panelBorder.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(24.dp))
            if (!hasFilter) {
                Button(onClick = {}) { Text("CREATE COMIC") }
            } else {
                TextButton(onClick = {}) { Text("CLEAR ALL FILTERS") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullScreenSearch(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalComicColors.current
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colors.background
    ) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) { Icon(Icons.Default.ArrowBack, contentDescription = null) }
                TextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Search everything...") },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    ),
                    singleLine = true
                )
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) { Icon(Icons.Default.Close, contentDescription = null) }
                }
            }

            if (query.isEmpty()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("RECENT SEARCHES", style = MaterialTheme.typography.labelSmall, color = colors.panelBorder.copy(alpha = 0.6f))
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Cyber", "Manga", "Alex").forEach {
                            SuggestionChip(onClick = { onQueryChange(it) }, label = { Text(it) })
                        }
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    item { Text("SEARCH RESULTS", style = MaterialTheme.typography.labelSmall) }
                    // Real results would go here
                    items(3) {
                        ListItem(
                            headlineContent = { Text("Result matching '$query'") },
                            leadingContent = { Icon(Icons.Default.History, contentDescription = null) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SortOptionsSheet(onDismiss: () -> Unit) {
    val colors = LocalComicColors.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("SORT BY", style = ComicTypography.ComicFont, color = colors.primary)
            Spacer(modifier = Modifier.height(16.dp))
            val options = listOf("Newest First", "Oldest First", "Title A-Z", "Title Z-A", "Most Pages", "Completion %")
            options.forEach { option ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onDismiss() }.padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = option == "Newest First", onClick = { onDismiss() })
                    Text(option, modifier = Modifier.padding(start = 12.dp))
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterSheet(onDismiss: () -> Unit) {
    val colors = LocalComicColors.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text("FILTERS", style = ComicTypography.ComicFont, color = colors.primary)
            Spacer(modifier = Modifier.height(16.dp))
            
            Text("Genre", style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.padding(vertical = 8.dp)) {
                listOf("Manga", "Sci-Fi", "Drama").forEach {
                    FilterChip(selected = true, onClick = {}, label = { Text(it) }, modifier = Modifier.padding(end = 8.dp))
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            Text("Status", style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.padding(vertical = 8.dp)) {
                listOf("All", "Draft", "Done").forEach {
                    FilterChip(selected = it == "All", onClick = {}, label = { Text(it) }, modifier = Modifier.padding(end = 8.dp))
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("APPLY FILTERS") }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun DeleteConfirmationDialog(
    comic: ComicLibraryItem,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete '${comic.title}'?") },
        text = { Text("This cannot be undone. All panels and artwork will be deleted forever.") },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("DELETE", color = Color.Red) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL") }
        }
    )
}

@Composable
fun MultiSelectActionBar(count: Int, onClose: () -> Unit) {
    val colors = LocalComicColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = colors.primary,
        contentColor = Color.White
    ) {
        Row(
            modifier = Modifier.padding(16.dp).navigationBarsPadding(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) { Icon(Icons.Default.Close, contentDescription = null, tint = Color.White) }
                Text("$count selected", style = ComicTypography.ComicFont)
            }
            Row {
                IconButton(onClick = {}) { Icon(Icons.Default.IosShare, contentDescription = null, tint = Color.White) }
                IconButton(onClick = {}) { Icon(Icons.Default.Delete, contentDescription = null, tint = Color.White) }
            }
        }
    }
}
