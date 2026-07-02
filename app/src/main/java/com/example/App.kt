package com.example

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController

@Composable
fun ComicApp(
    isDarkTheme: Boolean,
    onThemeToggle: () -> Unit
) {
    val navController = rememberNavController()
    var currentScreen by remember { mutableStateOf(ComicScreen.Home) }

    // Sync state back to currentScreen enum when backstack changes
    LaunchedEffect(navController) {
        navController.currentBackStackEntryFlow.collect { entry ->
            val route = entry.destination.route ?: ""
            val screen = ComicScreen.values().firstOrNull { route.contains(it.name, ignoreCase = true) }
            if (screen != null) {
                currentScreen = screen
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            ComicBottomNavigationBar(
                currentScreen = currentScreen,
                onScreenSelected = { screen ->
                    currentScreen = screen
                    val destination: Any = when (screen) {
                        ComicScreen.Home -> HomeDestination
                        ComicScreen.Create -> CreateDestination
                        ComicScreen.Studio -> StudioDestination
                        ComicScreen.Library -> LibraryDestination
                        ComicScreen.AIHub -> AIHubDestination
                    }
                    navController.navigate(destination) {
                        popUpTo(navController.graph.startDestinationId) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
    ) { innerPadding ->
        ComicNavGraph(
            navController = navController,
            isDarkTheme = isDarkTheme,
            onThemeToggle = onThemeToggle,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        )
    }
}
