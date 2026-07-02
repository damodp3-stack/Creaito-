package com.example

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun DesignSystemPreview(
    isDarkTheme: Boolean,
    onThemeToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    var activeButtonLoading by remember { mutableStateOf(false) }
    var textValueOutlined by remember { mutableStateOf("Input text") }
    var textValueFilled by remember { mutableStateOf("Some value") }
    var searchValue by remember { mutableStateOf("") }
    
    var sliderProgress by remember { mutableStateOf(0.65f) }
    var activeStep by remember { mutableStateOf(2) }
    
    val selectedGenres = remember { mutableStateMapOf<String, Boolean>() }
    val genres = listOf("Superhero", "Manga", "Sci-Fi", "Fantasy", "Humor")
    
    var generatingPrompt by remember { mutableStateOf("A mighty astronaut fights cosmic dragons") }
    var generatingStyle by remember { mutableStateOf("Retro Anime") }
    var isGeneratingStateActive by remember { mutableStateOf(true) }

    val coroutineScope = rememberCoroutineScope()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = ComicSpacing.md),
        verticalArrangement = Arrangement.spacedBy(ComicSpacing.lg),
        contentPadding = PaddingValues(top = ComicSpacing.md, bottom = 120.dp)
    ) {
        // --- 1. HERO HEADER BANNER ---
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(ComicShapes.CardCorner))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(colors.primary, colors.primaryVariant)
                        )
                    )
                    .comicBorder(colors.panelBorder, 3.dp, RoundedCornerShape(ComicShapes.CardCorner))
                    .padding(ComicSpacing.lg),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "AI COMIC CREATOR PRO",
                        style = ComicTypography.ComicFont.copy(
                            fontSize = 32.sp,
                            color = Color.White
                        )
                    )
                    Spacer(modifier = Modifier.height(ComicSpacing.xs))
                    Text(
                        text = "PREMIUM DESIGN SYSTEM FOUNDATION",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Black,
                            color = colors.secondary,
                            letterSpacing = 1.5.sp
                        )
                    )
                }
            }
        }

        // --- 2. CONTROLS (Theme Toggler) ---
        item {
            ComicElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Theme Mode Switcher",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.panelBorder
                        )
                        Text(
                            text = if (isDarkTheme) "Dark Comic Theme Active" else "Light Comic Theme Active",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.panelBorder.copy(alpha = 0.6f)
                        )
                    }
                    ComicPrimaryButton(
                        text = if (isDarkTheme) "To Light" else "To Dark",
                        onClick = onThemeToggle
                    )
                }
            }
        }

        // --- 3. TYPOGRAPHY SHOWCASE ---
        item {
            SectionHeader(title = "1. Typography Scale")
            ComicFilledCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(ComicSpacing.md)) {
                    TypographyRow(label = "Display (57sp)", style = ComicTypography.Display, text = "Impact!")
                    TypographyRow(label = "Headline Large (32sp)", style = ComicTypography.HeadlineLarge, text = "Dramatic Splash")
                    TypographyRow(label = "Headline Medium (28sp)", style = ComicTypography.HeadlineMedium, text = "Action Scene")
                    TypographyRow(label = "Title Large (22sp)", style = ComicTypography.TitleLarge, text = "Comic Book Title")
                    TypographyRow(label = "Title Medium (16sp)", style = ComicTypography.TitleMedium, text = "Chapter Subtitle")
                    TypographyRow(label = "Body Large (16sp)", style = ComicTypography.BodyLarge, text = "This is standard speech text inside bubbles.")
                    TypographyRow(label = "Body Medium (14sp)", style = ComicTypography.BodyMedium, text = "Detailed scene description or narration boxes.")
                    TypographyRow(label = "Label (12sp)", style = ComicTypography.Label, text = "CHAPTER 4: GENESIS")
                    TypographyRow(label = "Caption (11sp)", style = ComicTypography.Caption, text = "Published July 2026. All rights reserved.")
                    Spacer(modifier = Modifier.height(ComicSpacing.sm))
                    Divider(color = colors.panelBorder.copy(alpha = 0.1f))
                    Spacer(modifier = Modifier.height(ComicSpacing.sm))
                    TypographyRow(
                        label = "Comic Font (Bangers Custom)",
                        style = ComicTypography.ComicFont.copy(fontSize = 28.sp, color = colors.sfxColor),
                        text = "BOOM! POW! SHAZAM!"
                    )
                }
            }
        }

        // --- 4. COLOR SYSTEM PALETTE ---
        item {
            SectionHeader(title = "2. Swatch Color Palette")
            ComicFilledCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(ComicSpacing.sm)) {
                    Text(
                        text = "Primary & Secondary Palette",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.panelBorder
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ComicSpacing.sm)
                    ) {
                        ColorBox(name = "Primary\n(Red)", color = colors.primary, textColor = colors.onPrimary, modifier = Modifier.weight(1f))
                        ColorBox(name = "Primary Var\n(Dark Red)", color = colors.primaryVariant, textColor = colors.onPrimary, modifier = Modifier.weight(1f))
                        ColorBox(name = "Secondary\n(Yellow)", color = colors.secondary, textColor = colors.onSecondary, modifier = Modifier.weight(1f))
                        ColorBox(name = "Secondary Var\n(Gold)", color = colors.secondaryVariant, textColor = colors.onSecondary, modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(ComicSpacing.xs))
                    Text(
                        text = "Semantic & Comic specific Palette",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.panelBorder
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ComicSpacing.sm)
                    ) {
                        ColorBox(name = "Tertiary\n(Deep Blue)", color = colors.tertiary, textColor = colors.onPrimary, modifier = Modifier.weight(1f))
                        ColorBox(name = "SFX orange", color = colors.sfxColor, textColor = Color.White, modifier = Modifier.weight(1f))
                        ColorBox(name = "Bubble bg", color = colors.speechBubble, textColor = colors.panelBorder, modifier = Modifier.weight(1f))
                        ColorBox(name = "Caption Box", color = colors.captionBox, textColor = Color.Black, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // --- 5. COMPONENT LIBRARY - BUTTONS ---
        item {
            SectionHeader(title = "3. ComicButton Library")
            ComicElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(ComicSpacing.md),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ComicPrimaryButton(
                        text = "Primary Action Button",
                        onClick = { },
                        modifier = Modifier.fillMaxWidth()
                    )
                    ComicSecondaryButton(
                        text = "Secondary Power Button",
                        onClick = { },
                        modifier = Modifier.fillMaxWidth()
                    )
                    ComicOutlinedButton(
                        text = "Outlined Outline",
                        onClick = { },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ComicGhostButton(
                            text = "Ghost Link",
                            onClick = { }
                        )
                        ComicIconButton(
                            icon = Icons.Default.Favorite,
                            onClick = { },
                            backgroundColor = colors.primary.copy(alpha = 0.1f),
                            contentColor = colors.primary
                        )
                        ComicIconButton(
                            icon = Icons.Default.Share,
                            onClick = { }
                        )
                        ComicIconButton(
                            icon = Icons.Default.Bookmark,
                            onClick = { }
                        )
                    }
                    Spacer(modifier = Modifier.height(ComicSpacing.xs))
                    ComicLoadingButton(
                        text = "Click to Test Loading state",
                        loading = activeButtonLoading,
                        onClick = {
                            coroutineScope.launch {
                                activeButtonLoading = true
                                delay(2000L)
                                activeButtonLoading = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // --- 6. COMPONENT LIBRARY - CARDS ---
        item {
            SectionHeader(title = "4. ComicCard Library")
            Column(verticalArrangement = Arrangement.spacedBy(ComicSpacing.md)) {
                ComicElevatedCard(modifier = Modifier.fillMaxWidth(), onClick = { }) {
                    Text(
                        text = "Elevated Interactive Card (Tap Me)",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.panelBorder
                    )
                    Spacer(modifier = Modifier.height(ComicSpacing.xs))
                    Text(
                        text = "This card scales beautifully to 0.97f when you press down on it. Configured with a dynamic ripple container.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.panelBorder.copy(alpha = 0.7f)
                    )
                }

                ComicFilledCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Filled Content Card (Flat)",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.panelBorder
                    )
                    Spacer(modifier = Modifier.height(ComicSpacing.xs))
                    Text(
                        text = "A plain, lightweight surface variant container for displaying logs, items, or sideboards.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.panelBorder.copy(alpha = 0.7f)
                    )
                }

                ComicOutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Outlined System Card",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary
                    )
                    Spacer(modifier = Modifier.height(ComicSpacing.xs))
                    Text(
                        text = "Framed with our sharp branding primary color. Perfect for highlights or specialized focal panes.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.panelBorder.copy(alpha = 0.7f)
                    )
                }

                ComicGradientCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Gradient Cosmic Card",
                        style = ComicTypography.ComicFont.copy(color = Color.White, fontSize = 22.sp)
                    )
                    Spacer(modifier = Modifier.height(ComicSpacing.xs))
                    Text(
                        text = "Utilizes a dynamic modern radial/linear transition overlay. Elevates standard layout pages.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }

        // --- 7. INPUT TEXT FIELDS ---
        item {
            SectionHeader(title = "5. Input Fields & Search")
            ComicElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(ComicSpacing.md)) {
                    ComicOutlinedTextField(
                        value = textValueOutlined,
                        onValueChange = { textValueOutlined = it },
                        label = "Outlined Text Input",
                        placeholder = "Type anything...",
                        leadingIcon = Icons.Default.Edit
                    )
                    ComicFilledTextField(
                        value = textValueFilled,
                        onValueChange = { textValueFilled = it },
                        label = "Filled Text Input",
                        placeholder = "Details..."
                    )
                    ComicSearchField(
                        value = searchValue,
                        onValueChange = { searchValue = it },
                        onClear = { searchValue = "" }
                    )
                }
            }
        }

        // --- 8. STATUS INDICATORS ---
        item {
            SectionHeader(title = "6. Badges & Progress Indicators")
            ComicFilledCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(ComicSpacing.md)) {
                    Text(
                        text = "Semantic Badges",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.panelBorder
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ComicSpacing.sm)
                    ) {
                        StatusBadge(statusText = "Completed", statusColor = colors.success)
                        StatusBadge(statusText = "Pending", statusColor = colors.warning)
                        StatusBadge(statusText = "Generating", statusColor = colors.primary)
                    }

                    Spacer(modifier = Modifier.height(ComicSpacing.xs))
                    Divider(color = colors.panelBorder.copy(alpha = 0.1f))
                    Spacer(modifier = Modifier.height(ComicSpacing.xs))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Dynamic Progress Ring",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.panelBorder
                            )
                            Text(
                                text = "Adjust slider to check animation physics:",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.panelBorder.copy(alpha = 0.5f)
                            )
                            Slider(
                                value = sliderProgress,
                                onValueChange = { sliderProgress = it },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(modifier = Modifier.width(ComicSpacing.md))
                        ProgressRing(progress = sliderProgress)
                    }

                    Spacer(modifier = Modifier.height(ComicSpacing.xs))
                    Divider(color = colors.panelBorder.copy(alpha = 0.1f))
                    Spacer(modifier = Modifier.height(ComicSpacing.xs))

                    Text(
                        text = "Workflow Step Progress Indicator",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.panelBorder
                    )
                    StepIndicator(currentStep = activeStep, totalSteps = 4)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ComicGhostButton(
                            text = "Previous Step",
                            onClick = { if (activeStep > 1) activeStep-- }
                        )
                        ComicGhostButton(
                            text = "Next Step",
                            onClick = { if (activeStep < 4) activeStep++ }
                        )
                    }
                }
            }
        }

        // --- 9. COMIC CHIPS ---
        item {
            SectionHeader(title = "7. Filters & Chip Variants")
            ComicElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(ComicSpacing.md)) {
                    Text(
                        text = "Genre Selection (Multi-select filter chips)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.panelBorder
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(ComicSpacing.sm)
                    ) {
                        genres.forEach { genre ->
                            val isSelected = selectedGenres[genre] ?: false
                            ComicFilterChip(
                                text = genre,
                                selected = isSelected,
                                onSelectedChange = { selectedGenres[genre] = it }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(ComicSpacing.xs))
                    Divider(color = colors.panelBorder.copy(alpha = 0.1f))
                    Spacer(modifier = Modifier.height(ComicSpacing.xs))

                    Text(
                        text = "AI Helper Assist & Suggestion Chips",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.panelBorder
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ComicSpacing.md)
                    ) {
                        ComicSuggestionChip(
                            text = "Retro Noir",
                            onClick = { generatingStyle = "Retro Noir" }
                        )
                        ComicAssistChip(
                            text = "Auto Prompter",
                            icon = Icons.Default.Bolt,
                            onClick = { generatingPrompt = "Detailed vintage hand-drawn pulp fiction hero posing dramatic" }
                        )
                    }
                }
            }
        }

        // --- 10. LOADING STATES ---
        item {
            SectionHeader(title = "8. Shimmers & Pulse Loaders")
            Column(verticalArrangement = Arrangement.spacedBy(ComicSpacing.md)) {
                Text(
                    text = "Shimmer Placeholders (Layout Loading)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.panelBorder
                )
                ShimmerCard()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Pulse Animation", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = colors.panelBorder)
                        Spacer(modifier = Modifier.height(ComicSpacing.xs))
                        PulseLoader()
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Bouncing Dots", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = colors.panelBorder)
                        Spacer(modifier = Modifier.height(ComicSpacing.md))
                        DotsLoader()
                    }
                }

                Spacer(modifier = Modifier.height(ComicSpacing.xs))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "AI Generating Showcase Component",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.panelBorder
                    )
                    Switch(
                        checked = isGeneratingStateActive,
                        onCheckedChange = { isGeneratingStateActive = it }
                    )
                }
                
                AnimatedVisibility(
                    visible = isGeneratingStateActive,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    GeneratingCard(
                        promptText = generatingPrompt,
                        styleText = generatingStyle
                    )
                }
            }
        }

        // --- 11. SWIPE ACTIONS PREVIEW ---
        item {
            SectionHeader(title = "9. Swipe Gestures & Row Actions")
            Column(verticalArrangement = Arrangement.spacedBy(ComicSpacing.sm)) {
                Text(
                    text = "Slide row LEFT to delete, or RIGHT to edit. Real gesture triggers!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.panelBorder.copy(alpha = 0.6f)
                )
                
                SwipeableRowContainer(
                    onEdit = {
                        textValueOutlined = "Swiped to Edit Action!"
                    },
                    onDelete = {
                        textValueOutlined = "Swiped to Delete Action!"
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(ComicSpacing.md),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(ComicShapes.Small))
                                .background(colors.primary.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Book, contentDescription = null, tint = colors.primary)
                        }
                        Spacer(modifier = Modifier.width(ComicSpacing.md))
                        Column {
                            Text(
                                text = "Action Swipeable Comic Item",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.panelBorder
                            )
                            Text(
                                text = "Swipe sideways to see backing action slots",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.panelBorder.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    Text(
        text = title.uppercase(),
        style = ComicTypography.ComicFont.copy(
            fontSize = 18.sp,
            color = colors.primary,
            shadow = null
        ),
        modifier = modifier.padding(vertical = ComicSpacing.xs)
    )
}

@Composable
fun TypographyRow(
    label: String,
    style: TextStyle,
    text: String
) {
    val colors = LocalComicColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(color = colors.panelBorder.copy(alpha = 0.4f))
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = text,
            style = style.copy(color = colors.panelBorder)
        )
    }
}

@Composable
fun ColorBox(
    name: String,
    color: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    Box(
        modifier = modifier
            .height(72.dp)
            .clip(RoundedCornerShape(ComicShapes.Small))
            .background(color)
            .comicBorder(colors.panelBorder, 1.5.dp, RoundedCornerShape(ComicShapes.Small)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 10.sp,
                color = textColor
            )
        )
    }
}
