package com.example

import android.app.Application
import android.content.Context
import androidx.room.Room
import com.example.data.local.ComicDatabase
import com.example.data.repository.AIProjectRepository
import com.example.data.repository.ComicRepository

class ComicCraftApplication : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

class AppContainer(context: Context) {
    private val database: ComicDatabase by lazy {
        Room.databaseBuilder(
            context,
            ComicDatabase::class.java,
            "comic_db"
        ).build()
    }

    val comicRepository: ComicRepository by lazy {
        ComicRepository(database.comicDao())
    }

    val aiProjectRepository: AIProjectRepository by lazy {
        AIProjectRepository()
    }
}
