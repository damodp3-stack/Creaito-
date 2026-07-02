package com.example

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable

@Serializable
object HomeDestination

@Serializable
object CreateDestination

@Serializable
object StudioDestination

@Serializable
object LibraryDestination

@Serializable
object AIHubDestination

@Serializable
object AILabDestination

@Serializable
object SplashDestination

@Serializable
object CharactersDestination

@Serializable
data class WorkflowProgressDestination(
    val ideaText: String = "",
    val genreId: String = "manga",
    val subGenre: String = "",
    val styleId: String = "",
    val totalPages: Int = 4,
    val panelsPerPage: Int = 6,
    val targetAudience: String = "",
    val tone: Float = 0.5f,
    val artDetail: String = "",
    val includeNarration: Boolean = true,
    val autoContinue: Boolean = false,
    val language: String = "English"
)

@Serializable
data class StoryboardDestination(
    val comicTitle: String = "Untitled Comic"
)

@Serializable
data class PanelEditorDestination(
    val panelId: String,
    val pageNumber: Int
)

@Serializable
data class DialogueEditorDestination(
    val panelId: String
)

@Serializable
data class ComicPreviewDestination(
    val comicId: String
)

@Serializable
data class ScriptWriterDestination(
    val comicTitle: String = "Untitled Comic"
)

@Serializable
data class StoryboardIntelligenceDestination(
    val comicId: String
)

@Serializable
data class ComicReaderStudioDestination(
    val comicId: String
)

@Serializable
data class ExportPublishingDestination(
    val comicId: String
)

@Composable
fun ComicNavGraph(
    navController: NavHostController,
    isDarkTheme: Boolean,
    onThemeToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    NavHost(
        navController = navController,
        startDestination = SplashDestination,
        modifier = modifier,
        enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn(tween(300)) },
        exitTransition = { slideOutHorizontally(targetOffsetX = { -it / 3 }) + fadeOut(tween(150)) },
        popEnterTransition = { slideInHorizontally(initialOffsetX = { -it / 3 }) + fadeIn(tween(200)) },
        popExitTransition = { slideOutHorizontally(targetOffsetX = { it }) + fadeOut(tween(300)) }
    ) {
        composable<SplashDestination> {
            SplashScreen(
                onAnimationComplete = {
                    navController.navigate(HomeDestination) {
                        popUpTo(SplashDestination) { inclusive = true }
                    }
                }
            )
        }

        composable<AILabDestination> {
            AILabScreen(
                onBackClick = {
                    navController.popBackStack()
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        composable<HomeDestination> {
            HomeScreen(
                isDarkTheme = isDarkTheme,
                onThemeToggle = onThemeToggle,
                onCreateComicClick = {
                    navController.navigate(CreateDestination)
                },
                modifier = Modifier.fillMaxSize()
            )
        }
        
        composable<CreateDestination> {
            IdeaEngineScreen(
                isDarkTheme = isDarkTheme,
                onThemeToggle = onThemeToggle,
                onBackClick = {
                    navController.popBackStack()
                },
                onLaunchClick = {
                    navController.navigate(
                        WorkflowProgressDestination(
                            ideaText = "Custom Idea from Engine",
                            genreId = "scifi",
                            subGenre = "Cyberpunk",
                            styleId = "cyber_noir",
                            totalPages = 4,
                            panelsPerPage = 6,
                            targetAudience = "Teen",
                            tone = 0.5f,
                            artDetail = "Professional",
                            includeNarration = true,
                            autoContinue = false,
                            language = "English"
                        )
                    )
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        composable<WorkflowProgressDestination> { backStackEntry ->
            AIGenerationStudioScreen(
                isDarkTheme = isDarkTheme,
                onThemeToggle = onThemeToggle,
                onFinish = {
                    navController.navigate(StoryboardDestination(comicTitle = "New Comic"))
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        composable<StoryboardDestination> { backStackEntry ->
            val args = backStackEntry.toRoute<StoryboardDestination>()
            StoryboardScreen(
                comicTitle = args.comicTitle,
                isDarkTheme = isDarkTheme,
                onThemeToggle = onThemeToggle,
                onBackClick = {
                    navController.popBackStack()
                },
                onPanelClick = { panelId, pageNum ->
                    navController.navigate(PanelEditorDestination(panelId, pageNum))
                },
                onPreviewClick = { comicId ->
                    navController.navigate(ComicPreviewDestination(comicId))
                },
                onOpenScriptClick = { title ->
                    navController.navigate(ScriptWriterDestination(title))
                },
                onOpenIntelligenceClick = { comicId ->
                    navController.navigate(StoryboardIntelligenceDestination(comicId))
                },
                onExportClick = { comicId ->
                    navController.navigate(ExportPublishingDestination(comicId))
                },
                onOpenLabClick = {
                    navController.navigate(AILabDestination)
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        composable<ScriptWriterDestination> { backStackEntry ->
            val args = backStackEntry.toRoute<ScriptWriterDestination>()
            ScriptWriterScreen(
                onBackClick = {
                    navController.popBackStack()
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        composable<StoryboardIntelligenceDestination> { backStackEntry ->
            val args = backStackEntry.toRoute<StoryboardIntelligenceDestination>()
            StoryboardIntelligenceScreen(
                comicId = args.comicId,
                onBackClick = {
                    navController.popBackStack()
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        composable<ComicReaderStudioDestination> { backStackEntry ->
            val args = backStackEntry.toRoute<ComicReaderStudioDestination>()
            ComicReaderStudioScreen(
                comicId = args.comicId,
                onBackClick = {
                    navController.popBackStack()
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        composable<ExportPublishingDestination> { backStackEntry ->
            val args = backStackEntry.toRoute<ExportPublishingDestination>()
            ExportPublishingScreen(
                comicId = args.comicId,
                onBackClick = {
                    navController.popBackStack()
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        composable<PanelEditorDestination> { backStackEntry ->
            val args = backStackEntry.toRoute<PanelEditorDestination>()
            PanelArtStudioScreen(
                panelId = args.panelId,
                pageNumber = args.pageNumber,
                isDarkTheme = isDarkTheme,
                onThemeToggle = onThemeToggle,
                onBackClick = {
                    navController.popBackStack()
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        composable<DialogueEditorDestination> { backStackEntry ->
            val args = backStackEntry.toRoute<DialogueEditorDestination>()
            DialogueEditorScreen(
                panelId = args.panelId,
                isDarkTheme = isDarkTheme,
                onThemeToggle = onThemeToggle,
                onBackClick = {
                    navController.popBackStack()
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        composable<ComicPreviewDestination> { backStackEntry ->
            val args = backStackEntry.toRoute<ComicPreviewDestination>()
            ComicPreviewScreen(
                comicId = args.comicId,
                isDarkTheme = isDarkTheme,
                onThemeToggle = onThemeToggle,
                onBackClick = {
                    navController.popBackStack()
                },
                modifier = Modifier.fillMaxSize()
            )
        }
        
        composable<LibraryDestination> {
            MyComicsScreen(
                isDarkTheme = isDarkTheme,
                onThemeToggle = onThemeToggle,
                onComicClick = { comicId ->
                    navController.navigate(StoryboardDestination(comicTitle = comicId))
                },
                modifier = Modifier.fillMaxSize()
            )
        }
        
        composable<CharactersDestination> {
            CharacterUniverseScreen(
                isDarkTheme = isDarkTheme,
                onThemeToggle = onThemeToggle,
                modifier = Modifier.fillMaxSize()
            )
        }
        
        composable<StudioDestination> {
            StudioHomeScreen(
                isDarkTheme = isDarkTheme,
                onThemeToggle = onThemeToggle,
                onCreateComicClick = {
                    navController.navigate(CreateDestination)
                },
                onOpenScriptClick = { title ->
                    navController.navigate(ScriptWriterDestination(title))
                },
                onOpenIntelligenceClick = { comicId ->
                    navController.navigate(StoryboardIntelligenceDestination(comicId))
                },
                onOpenReaderClick = { comicId ->
                    navController.navigate(ComicReaderStudioDestination(comicId))
                },
                onOpenExportClick = { comicId ->
                    navController.navigate(ExportPublishingDestination(comicId))
                },
                onOpenLabClick = {
                    navController.navigate(AILabDestination)
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        composable<AIHubDestination> {
            PlaceholderScreen(
                title = "AI Neural Hub",
                description = "Manage AI models, compute credits, and neural pathways.",
                isDarkTheme = isDarkTheme,
                onThemeToggle = onThemeToggle
            )
        }
    }
}

@Composable
fun PlaceholderScreen(
    title: String,
    description: String,
    isDarkTheme: Boolean,
    onThemeToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(ComicSpacing.lg),
        contentAlignment = Alignment.Center
    ) {
        ComicElevatedCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(ComicSpacing.md)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(colors.primary.copy(alpha = 0.1f), CircleShape)
                        .comicBorder(colors.panelBorder, 2.dp, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(36.dp)
                    )
                }
                
                Spacer(modifier = Modifier.height(ComicSpacing.md))
                
                Text(
                    text = title.uppercase(),
                    style = ComicTypography.ComicFont.copy(fontSize = 26.sp, color = colors.primary)
                )
                
                Spacer(modifier = Modifier.height(ComicSpacing.xs))
                
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = colors.panelBorder.copy(alpha = 0.7f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                
                Spacer(modifier = Modifier.height(ComicSpacing.lg))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    ComicSecondaryButton(
                        text = "Toggle Theme",
                        onClick = onThemeToggle
                    )
                }
            }
        }
    }
}
