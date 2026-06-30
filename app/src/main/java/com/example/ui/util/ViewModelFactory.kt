package com.example.ui.util

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.repository.AIProjectRepository
import com.example.data.repository.ComicRepository
import com.example.ui.dashboard.DashboardViewModel
import com.example.ui.generator.GeneratorViewModel
import com.example.ui.library.LibraryViewModel
import com.example.ui.editor.EditorViewModel

class ViewModelFactory(
    private val comicRepository: ComicRepository? = null,
    private val aiProjectRepository: AIProjectRepository? = null
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(DashboardViewModel::class.java) -> {
                DashboardViewModel(comicRepository!!) as T
            }
            modelClass.isAssignableFrom(LibraryViewModel::class.java) -> {
                LibraryViewModel(comicRepository!!) as T
            }
            modelClass.isAssignableFrom(GeneratorViewModel::class.java) -> {
                GeneratorViewModel(aiProjectRepository!!, comicRepository) as T
            }
            modelClass.isAssignableFrom(EditorViewModel::class.java) -> {
                EditorViewModel(aiProjectRepository) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
