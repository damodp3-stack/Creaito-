package com.example

import androidx.compose.runtime.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * ComicAppState
 * Global state for generation queues, project status, etc.
 */
object ComicAppState {
    private val _generationQueue = MutableStateFlow<List<GenerationTask>>(emptyList())
    val generationQueue: StateFlow<List<GenerationTask>> = _generationQueue.asStateFlow()

    private val _aiStatus = MutableStateFlow<AIStatus>(AIStatus.READY)
    val aiStatus: StateFlow<AIStatus> = _aiStatus.asStateFlow()

    fun addTask(task: GenerationTask) {
        _generationQueue.value += task
    }

    fun removeTask(taskId: String) {
        _generationQueue.value = _generationQueue.value.filter { it.id != taskId }
    }
    
    fun setAIStatus(status: AIStatus) {
        _aiStatus.value = status
    }
}

enum class AIStatus {
    READY, THINKING, ERROR, OFFLINE
}

data class GenerationTask(
    val id: String,
    val type: String,
    val prompt: String,
    val progress: Float = 0f
)
