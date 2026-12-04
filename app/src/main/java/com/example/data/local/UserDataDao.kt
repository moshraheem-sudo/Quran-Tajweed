package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDataDao {
    // Bookmarks
    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun observeBookmarks(): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmarkById(id: Long)

    @Query("DELETE FROM bookmarks WHERE page = :page AND surah = :surah AND ayah = :ayah")
    suspend fun deleteBookmarkByLocation(page: Int, surah: Int, ayah: Int)

    // Favorites
    @Query("SELECT * FROM favorite_ayahs ORDER BY createdAt DESC")
    fun observeFavorites(): Flow<List<FavoriteAyahEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFavorite(favorite: FavoriteAyahEntity)

    @Query("DELETE FROM favorite_ayahs WHERE globalAyahId = :globalAyahId")
    suspend fun deleteFavorite(globalAyahId: Int)

    // Downloaded Audio
    @Query("SELECT * FROM downloaded_audio ORDER BY downloadedAt DESC")
    fun observeAllDownloadedAudio(): Flow<List<DownloadedAudioEntity>>

    @Query("SELECT * FROM downloaded_audio WHERE reciterId = :reciterId AND surah = :surah AND ayah = :ayah LIMIT 1")
    suspend fun getDownloadedAudio(reciterId: String, surah: Int, ayah: Int): DownloadedAudioEntity?

    @Query("SELECT * FROM downloaded_audio WHERE reciterId = :reciterId AND surah = :surah")
    suspend fun getDownloadedSurahAudio(reciterId: String, surah: Int): List<DownloadedAudioEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownloadedAudio(audio: DownloadedAudioEntity)

    @Query("DELETE FROM downloaded_audio WHERE reciterId = :reciterId AND surah = :surah")
    suspend fun deleteDownloadedSurah(reciterId: String, surah: Int)

    @Query("DELETE FROM downloaded_audio WHERE reciterId = :reciterId")
    suspend fun deleteDownloadedReciter(reciterId: String)
}
