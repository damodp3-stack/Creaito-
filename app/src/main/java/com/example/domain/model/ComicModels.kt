package com.example.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Comic(
    val id: String,
    val title: String,
    val description: String,
    val lastModified: Long,
    val coverUrl: String? = null,
    val panels: List<Panel> = emptyList()
)

@Serializable
data class Panel(
    val id: String,
    val contentUrl: String? = null,
    val text: String? = null
)

@Serializable
data class StoryIdea(
    val title: String,
    val genre: String,
    val plot: String,
    val characters: List<String>
)
