package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.dashboard.DashboardViewModel
import com.example.ui.editor.EditorScreen
import com.example.ui.editor.EditorViewModel
import com.example.ui.generator.CharacterGeneratorScreen
import com.example.ui.generator.ElementsGeneratorScreen
import com.example.ui.generator.GeneratorViewModel
import com.example.ui.generator.StoryGeneratorScreen
import com.example.ui.navigation.Screen
import com.example.ui.brainstorm.BrainstormStudioScreen
import com.example.ui.brainstorm.GenericBrainstormScreen
import com.example.ui.analytics.ProjectAnalyticsScreen
import com.example.ui.library.LibraryScreen
import com.example.ui.library.LibraryViewModel
import com.example.ui.profile.ProfileScreen
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.navigation.toRoute
import com.example.ui.theme.ComicCraftTheme
import com.example.ui.util.ViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val app = LocalContext.current.applicationContext as ComicCraftApplication
            val container = app.container

            ComicCraftTheme {
                val navController = rememberNavController()
                NavHost(
                    navController = navController,
                    startDestination = Screen.Dashboard,
                    modifier = Modifier.fillMaxSize(),
                    enterTransition = {
                        slideIntoContainer(
                            AnimatedContentTransitionScope.SlideDirection.Left,
                            animationSpec = tween(350, easing = EaseInOutCubic)
                        ) + fadeIn(animationSpec = tween(350))
                    },
                    exitTransition = {
                        slideOutOfContainer(
                            AnimatedContentTransitionScope.SlideDirection.Left,
                            animationSpec = tween(350, easing = EaseInOutCubic)
                        ) + fadeOut(animationSpec = tween(350))
                    },
                    popEnterTransition = {
                        slideIntoContainer(
                            AnimatedContentTransitionScope.SlideDirection.Right,
                            animationSpec = tween(350, easing = EaseInOutCubic)
                        ) + fadeIn(animationSpec = tween(350))
                    },
                    popExitTransition = {
                        slideOutOfContainer(
                            AnimatedContentTransitionScope.SlideDirection.Right,
                            animationSpec = tween(350, easing = EaseInOutCubic)
                        ) + fadeOut(animationSpec = tween(350))
                    }
                ) {
                        composable<Screen.Auth> {
                            com.example.ui.auth.AuthScreen(
                                onAuthSuccess = {
                                    navController.navigate(Screen.Dashboard) {
                                        popUpTo(Screen.Auth) { inclusive = true }
                                    }
                                }
                            )
                        }
                        composable<Screen.Dashboard> {
                            val dashboardViewModel: DashboardViewModel = viewModel(
                                factory = ViewModelFactory(comicRepository = container.comicRepository)
                            )
                            DashboardScreen(
                                viewModel = dashboardViewModel,
                                onNavigateToEditor = { navController.navigate(Screen.Editor) },
                                onNavigateToAI = { navController.navigate(Screen.StoryGenerator) },
                                onNavigateToCharacterAI = { navController.navigate(Screen.CharacterGenerator) },
                                onNavigateToLibrary = { navController.navigate(Screen.Library) },
                                onNavigateToProfile = { navController.navigate(Screen.Profile) },
                                onNavigateToBrainstorm = { navController.navigate(Screen.BrainstormStudio) },
                                onNavigateToAnalytics = { navController.navigate(Screen.ProjectAnalytics) }
                            )
                        }
                        composable<Screen.Library> {
                            val libraryViewModel: LibraryViewModel = viewModel(
                                factory = ViewModelFactory(comicRepository = container.comicRepository)
                            )
                            LibraryScreen(
                                viewModel = libraryViewModel,
                                onNavigateToEditor = { navController.navigate(Screen.Editor) },
                                onNavigateToDashboard = { navController.navigate(Screen.Dashboard) { popUpTo(Screen.Dashboard) { inclusive = true } } },
                                onNavigateToAI = { navController.navigate(Screen.StoryGenerator) },
                                onNavigateToProfile = { navController.navigate(Screen.Profile) }
                            )
                        }
                        composable<Screen.Profile> {
                            ProfileScreen(
                                onNavigateToDashboard = { navController.navigate(Screen.Dashboard) { popUpTo(Screen.Dashboard) { inclusive = true } } },
                                onNavigateToLibrary = { navController.navigate(Screen.Library) },
                                onNavigateToAI = { navController.navigate(Screen.StoryGenerator) }
                            )
                        }
                        composable<Screen.Editor> {
                            val editorViewModel: EditorViewModel = viewModel(
                                factory = ViewModelFactory(
                                    aiProjectRepository = container.aiProjectRepository,
                                    comicRepository = container.comicRepository
                                )
                            )
                            EditorScreen(
                                viewModel = editorViewModel,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }
                        composable<Screen.StoryGenerator> {
                            val generatorViewModel: GeneratorViewModel = viewModel(
                                factory = ViewModelFactory(
                                    aiProjectRepository = container.aiProjectRepository,
                                    comicRepository = container.comicRepository
                                )
                            )
                            StoryGeneratorScreen(
                                viewModel = generatorViewModel,
                                onNavigateBack = { navController.popBackStack() },
                                onProjectCreated = {
                                    navController.navigate(Screen.Library) {
                                        popUpTo(Screen.Dashboard)
                                    }
                                }
                            )
                        }
                        composable<Screen.CharacterGenerator> {
                            val generatorViewModel: GeneratorViewModel = viewModel(
                                factory = ViewModelFactory(
                                    aiProjectRepository = container.aiProjectRepository,
                                    comicRepository = container.comicRepository
                                )
                            )
                            CharacterGeneratorScreen(
                                viewModel = generatorViewModel,
                                onNavigateBack = { navController.popBackStack() },
                                onProjectCreated = {
                                    navController.navigate(Screen.Library) {
                                        popUpTo(Screen.Dashboard)
                                    }
                                }
                            )
                        }
                        composable<Screen.ElementsGenerator> {
                            val generatorViewModel: GeneratorViewModel = viewModel(
                                factory = ViewModelFactory(
                                    aiProjectRepository = container.aiProjectRepository,
                                    comicRepository = container.comicRepository
                                )
                            )
                            ElementsGeneratorScreen(
                                viewModel = generatorViewModel,
                                onNavigateBack = { navController.popBackStack() },
                                onProjectCreated = {
                                    navController.navigate(Screen.Library) {
                                        popUpTo(Screen.Dashboard)
                                    }
                                }
                            )
                        }
                        composable<Screen.BrainstormStudio> {
                            BrainstormStudioScreen(
                                onNavigateBack = { navController.popBackStack() },
                                onToolClick = { type -> navController.navigate(Screen.GenericBrainstorm(type)) }
                            )
                        }
                        composable<Screen.GenericBrainstorm> { backStackEntry ->
                            val route = backStackEntry.toRoute<Screen.GenericBrainstorm>()
                            val generatorViewModel: GeneratorViewModel = viewModel(
                                factory = ViewModelFactory(
                                    aiProjectRepository = container.aiProjectRepository,
                                    comicRepository = container.comicRepository
                                )
                            )
                            GenericBrainstormScreen(
                                type = route.type,
                                viewModel = generatorViewModel,
                                onNavigateBack = { navController.popBackStack() },
                                onProjectCreated = {
                                    navController.navigate(Screen.Library) {
                                        popUpTo(Screen.Dashboard)
                                    }
                                }
                            )
                        }
                        composable<Screen.ProjectAnalytics> {
                            ProjectAnalyticsScreen(
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
