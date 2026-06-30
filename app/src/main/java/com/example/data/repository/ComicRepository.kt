package com.example.data.repository

import com.example.data.local.ComicDao
import com.example.data.local.ComicEntity
import com.example.domain.model.Comic
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
class ComicRepository(
    private val comicDao: ComicDao
) {
    val allComics: Flow<List<Comic>> = comicDao.getAllComics().map { entities ->
        entities.map { it.toDomain() }
    }

    suspend fun saveComic(comic: Comic) {
        comicDao.insertComic(comic.toEntity())
    }

    suspend fun deleteComic(comic: Comic) {
        comicDao.deleteComic(comic.toEntity())
    }

    private fun ComicEntity.toDomain() = Comic(
        id = id,
        title = title,
        description = description,
        lastModified = lastModified,
        coverUrl = coverUrl
    )

    private fun Comic.toEntity() = ComicEntity(
        id = id,
        title = title,
        description = description,
        lastModified = lastModified,
        coverUrl = coverUrl
    )
}
