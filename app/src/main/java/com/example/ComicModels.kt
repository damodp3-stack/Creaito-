package com.example

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color

@Stable
enum class BubbleType {
    SPEECH, THOUGHT, SHOUT, WHISPER, CAPTION, NARRATION, SOUND_FX
}

@Stable
enum class CharacterRole {
    HERO, VILLAIN, SUPPORT, NEUTRAL
}

@Immutable
data class CharacterRelationship(
    val otherCharacterId: String,
    val type: String // Friend, Enemy, Mentor, Rival, Family, Love Interest
)

@Immutable
data class Character(
    val id: String,
    val name: String,
    val avatar: String, // Emoji or icon key
    val role: CharacterRole,
    val personality: List<String>,
    val backstory: String = "",
    val motivation: String = "",
    val visualDescription: String = "",
    val colorPalette: List<Color> = emptyList(),
    val speechPatterns: String = "",
    val commonPhrases: List<String> = emptyList(),
    val appearances: List<String> = emptyList(), // Comic IDs
    val relationships: List<CharacterRelationship> = emptyList(),
    val panelCount: Int = 0
)

@Stable
enum class ComicStatus {
    DRAFT, IN_PROGRESS, COMPLETED
}

@Immutable
data class ComicLibraryItem(
    val id: String,
    val title: String,
    val genre: String,
    val style: String,
    val status: ComicStatus,
    val pageCount: Int,
    val panelCount: Int,
    val dialogueCount: Int,
    val lastEdited: Long,
    val completionProgress: Float, // 0.0 to 1.0
    val characters: List<String>, // Avatar IDs or similar
    val isFavorite: Boolean = false
)

@Immutable
data class Bubble(
    val id: String,
    val type: BubbleType,
    val text: String,
    val position: Offset,
    val size: Size,
    val rotation: Float = 0f,
    val characterId: String? = null,
    val fontSize: Float = 14f,
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val bubbleColor: Color = Color.White,
    val textColor: Color = Color.Black,
    val tailDirection: Float = 0f, // 0-360 degrees
    val tailLength: Float = 30f
)
