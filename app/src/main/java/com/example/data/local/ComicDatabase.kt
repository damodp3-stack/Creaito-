package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "comics")
data class ComicEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val lastModified: Long,
    val coverUrl: String? = null
)

@Dao
interface ComicDao {
    @Query("SELECT * FROM comics ORDER BY lastModified DESC")
    fun getAllComics(): Flow<List<ComicEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComic(comic: ComicEntity)

    @Delete
    suspend fun deleteComic(comic: ComicEntity)

    @Query("SELECT * FROM comics WHERE id = :id")
    suspend fun getComicById(id: String): ComicEntity?
}

@Database(entities = [ComicEntity::class], version = 1, exportSchema = false)
abstract class ComicDatabase : RoomDatabase() {
    abstract fun comicDao(): ComicDao
}
