package com.example.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.interaction.collectIsPressedAsState

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onNavigateToEditor: () -> Unit,
    onNavigateToAI: () -> Unit,
    onNavigateToCharacterAI: () -> Unit,
    onNavigateToLibrary: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToBrainstorm: () -> Unit,
    onNavigateToAnalytics: () -> Unit
) {
    val recentComics by viewModel.recentComics.collectAsState()

    Scaffold(
        topBar = {
            DashboardHeader(onNavigateToProfile)
        },
        bottomBar = {
            NavigationBar(
                containerColor = SurfaceLight,
                tonalElevation = 0.dp
            ) {
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                    label = { Text("Home") },
                    selected = true,
                    onClick = { }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.LibraryBooks, contentDescription = "Library") },
                    label = { Text("Library") },
                    selected = false,
                    onClick = onNavigateToLibrary
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.AutoAwesome, contentDescription = "AI Lab") },
                    label = { Text("AI Lab") },
                    selected = false,
                    onClick = onNavigateToAI
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
                    label = { Text("Profile") },
                    selected = false,
                    onClick = onNavigateToProfile
                )
            }
        },
        containerColor = ImmersiveBackground
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            
            // Hero Card
            ImmersiveHeroCard(onNavigateToEditor)
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Action Grid
            val isDark = androidx.compose.foundation.isSystemInDarkTheme()
            val card1Container = MaterialTheme.colorScheme.primaryContainer
            val card1IconContainer = MaterialTheme.colorScheme.primary
            val card1Text = MaterialTheme.colorScheme.onPrimaryContainer

            val card2Container = MaterialTheme.colorScheme.surfaceVariant
            val card2IconContainer = MaterialTheme.colorScheme.onSurfaceVariant
            val card2Text = MaterialTheme.colorScheme.onSurface

            val card3Container = MaterialTheme.colorScheme.secondaryContainer
            val card3IconContainer = MaterialTheme.colorScheme.secondary
            val card3Text = MaterialTheme.colorScheme.onSecondaryContainer

            val card4Container = MaterialTheme.colorScheme.surfaceVariant
            val card4IconContainer = MaterialTheme.colorScheme.onSurfaceVariant
            val card4Text = MaterialTheme.colorScheme.onSurface

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ImmersiveActionCard(
                    title = "AI Generator",
                    icon = Icons.Default.Bolt,
                    containerColor = card1Container,
                    iconContainerColor = card1IconContainer,
                    textColor = card1Text,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToAI
                )
                ImmersiveActionCard(
                    title = "New Blank",
                    icon = Icons.Default.Add,
                    containerColor = card2Container,
                    iconContainerColor = card2IconContainer,
                    textColor = card2Text,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToEditor,
                    showBorder = !isDark
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ImmersiveActionCard(
                    title = "Brainstorm",
                    icon = Icons.Default.Lightbulb,
                    containerColor = card3Container,
                    iconContainerColor = card3IconContainer,
                    textColor = card3Text,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToBrainstorm
                )
                ImmersiveActionCard(
                    title = "Analytics",
                    icon = Icons.Default.BarChart,
                    containerColor = card4Container,
                    iconContainerColor = card4IconContainer,
                    textColor = card4Text,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToAnalytics,
                    showBorder = !isDark
                )
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Recent Assets Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "RECENT PROJECTS",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "View All",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onNavigateToLibrary() }
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            if (recentComics.isEmpty()) {
                EmptyStateCard()
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 0.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(recentComics) { comic ->
                        RecentProjectCard(comic, onNavigateToEditor)
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Storage Bar
            StorageInfoCard()
            
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun RecentProjectCard(comic: com.example.domain.model.Comic, onClick: () -> Unit) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessLow
        ),
        label = "scale"
    )

    Surface(
        onClick = onClick,
        modifier = Modifier
            .width(160.dp)
            .height(180.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(24.dp),
        color = SurfaceLight,
        border = BorderStroke(1.dp, OutlineVariant),
        interactionSource = interactionSource
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.LightGray.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = "https://api.dicebear.com/7.x/bottts/svg?seed=${comic.title}",
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize().alpha(0.5f),
                    contentScale = ContentScale.Crop
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = comic.title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = "Last edited ${android.text.format.DateUtils.getRelativeTimeSpanString(comic.lastModified)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun DashboardHeader(onProfileClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(LightPurple),
                contentAlignment = Alignment.Center
            ) {
                Text("C", color = DeepPurple, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
            Column {
                Text(
                    text = "ComicCraft AI",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color.Green))
                    Text(
                        text = "CLOUD SYNCED",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        ),
                        modifier = Modifier.alpha(0.7f)
                    )
                }
            }
        }
        
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(
                onClick = { },
                modifier = Modifier.clip(CircleShape).background(SurfaceLight)
            ) {
                Icon(Icons.Default.Notifications, contentDescription = "Notifications")
            }
            Surface(
                modifier = Modifier
                    .size(40.dp)
                    .border(2.dp, Color.White, CircleShape)
                    .clip(CircleShape)
                    .clickable { onProfileClick() },
                color = Color.LightGray
            ) {
                AsyncImage(
                    model = "https://api.dicebear.com/7.x/avataaars/svg?seed=Felix",
                    contentDescription = "Avatar",
                    contentScale = ContentScale.Crop
                )
            }
        }
    }
}

@Composable
fun ImmersiveHeroCard(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.primary,
        shadowElevation = 8.dp
    ) {
        Box {
            // Gradient Overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
                            start = androidx.compose.ui.geometry.Offset.Zero,
                            end = androidx.compose.ui.geometry.Offset.Infinite
                        )
                    )
            )
            
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Surface(
                        color = Color.White.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Text(
                            text = "CONTINUE PROJECT",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Shadow Chronicles",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Episode 4: The Void Awakens",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Avatar stack placeholder
                    Row(modifier = Modifier.padding(start = 4.dp)) {
                        Box(modifier = Modifier.size(28.dp).clip(CircleShape).border(2.dp, MaterialTheme.colorScheme.primary, CircleShape).background(Color.Cyan))
                        Box(modifier = Modifier.offset(x = (-12).dp).size(28.dp).clip(CircleShape).border(2.dp, MaterialTheme.colorScheme.primary, CircleShape).background(Color.Magenta))
                    }
                    
                    Button(
                        onClick = onClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.onPrimary,
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)
                    ) {
                        Text("Open Editor", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ImmersiveActionCard(
    title: String,
    icon: ImageVector,
    containerColor: Color,
    iconContainerColor: Color,
    textColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showBorder: Boolean = false
) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessLow
        ),
        label = "scale"
    )

    Surface(
        onClick = onClick,
        modifier = modifier
            .height(110.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(28.dp),
        color = containerColor,
        border = if (showBorder) BorderStroke(1.dp, OutlineVariant) else null,
        interactionSource = interactionSource
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconContainerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = Color.White)
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        }
    }
}

@Composable
fun EmptyStateCard() {
    Surface(
        modifier = Modifier.fillMaxWidth().height(140.dp),
        shape = RoundedCornerShape(24.dp),
        color = SurfaceLight,
        border = BorderStroke(1.dp, OutlineVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.Gray)
            Spacer(modifier = Modifier.height(8.dp))
            Text("No recent projects yet", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun StorageInfoCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = SurfaceLight,
        border = BorderStroke(1.dp, OutlineVariant)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CLOUD STORAGE",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "1.2 GB / 5 GB",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = 0.24f,
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = ProgressTrack
            )
        }
    }
}
