package com.example

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.runtime.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * ComicRenderEngine
 * Handles panel rendering priority, caching, and background processing.
 */
object ComicRenderEngine {
    private val bitmapCache = object : LruCache<String, Bitmap>(100) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return value.byteCount / 1024
        }
    }

    private val renderQueue = mutableListOf<RenderTask>()

    suspend fun getOrRenderPanel(
        panelId: String,
        prompt: String,
        onRender: suspend (String) -> Bitmap
    ): Bitmap? = withContext(Dispatchers.Default) {
        val cached = bitmapCache.get(panelId)
        if (cached != null) return@withContext cached

        // In a real app, we'd add to queue and manage priority
        val rendered = onRender(prompt)
        bitmapCache.put(panelId, rendered)
        rendered
    }

    fun clearCache() {
        bitmapCache.evictAll()
    }
}

data class RenderTask(
    val id: String,
    val priority: Int,
    val action: suspend () -> Unit
)

/**
 * Immutable State for Panels to prevent unnecessary recompositions
 */
@Immutable
data class PanelState(
    val id: String,
    val imageUrl: String? = null,
    val text: String = "",
    val mood: String = "Neutral",
    val isLoading: Boolean = false,
    val isSelected: Boolean = false
)
