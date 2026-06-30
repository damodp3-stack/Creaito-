package com.example.ui.navigation

import kotlinx.serialization.Serializable

sealed interface Screen {
    @Serializable
    data object Auth : Screen
    
    @Serializable
    data object Dashboard : Screen
    
    @Serializable
    data object Editor : Screen
    
    @Serializable
    data object StoryGenerator : Screen
    
    @Serializable
    data object CharacterGenerator : Screen
    
    @Serializable
    data object ElementsGenerator : Screen
    
    @Serializable
    data object Library : Screen
    
    @Serializable
    data object Profile : Screen

    @Serializable
    data object BrainstormStudio : Screen

    @Serializable
    data object ProjectAnalytics : Screen

    @Serializable
    data class GenericBrainstorm(val type: String) : Screen
}
