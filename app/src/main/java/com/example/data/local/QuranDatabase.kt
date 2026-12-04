package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Database(
    entities = [
        BookmarkEntity::class,
        FavoriteAyahEntity::class,
        DownloadedAudioEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class QuranDatabase : RoomDatabase() {
    abstract fun userDataDao(): UserDataDao

    companion object {
        @Volatile
        private var INSTANCE: QuranDatabase? = null

        fun getInstance(context: Context): QuranDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    QuranDatabase::class.java,
                    "tajweed_quran_local.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}

class UserDataRepository(private val dao: UserDataDao) {
    val bookmarks: Flow<List<BookmarkEntity>> = dao.observeBookmarks()
    val favorites: Flow<List<FavoriteAyahEntity>> = dao.observeFavorites()
    val downloadedAudio: Flow<List<DownloadedAudioEntity>> = dao.observeAllDownloadedAudio()

    suspend fun saveBookmark(
        page: Int,
        surah: Int,
        ayah: Int,
        surahName: String,
        label: String,
    ) {
        dao.upsertBookmark(
            BookmarkEntity(
                page = page,
                surah = surah,
                ayah = ayah,
                surahName = surahName,
                label = label,
            )
        )
    }

    suspend fun deleteBookmark(id: Long) = dao.deleteBookmarkById(id)

    suspend fun toggleFavorite(
        globalAyahId: Int,
        surah: Int,
        ayah: Int,
        page: Int,
        surahName: String,
        excerpt: String,
        currentlyFavorite: Boolean,
    ) {
        if (currentlyFavorite) {
            dao.deleteFavorite(globalAyahId)
        } else {
            dao.upsertFavorite(
                FavoriteAyahEntity(
                    globalAyahId = globalAyahId,
                    surah = surah,
                    ayah = ayah,
                    page = page,
                    surahName = surahName,
                    excerpt = excerpt,
                )
            )
        }
    }

    suspend fun getDownloadedAudio(reciterId: String, surah: Int, ayah: Int): DownloadedAudioEntity? =
        dao.getDownloadedAudio(reciterId, surah, ayah)

    suspend fun recordDownloadedAudio(entity: DownloadedAudioEntity) =
        dao.upsertDownloadedAudio(entity)

    suspend fun getDownloadedSurahAudio(reciterId: String, surah: Int): List<DownloadedAudioEntity> =
        dao.getDownloadedSurahAudio(reciterId, surah)

    suspend fun deleteDownloadedSurah(reciterId: String, surah: Int) =
        dao.deleteDownloadedSurah(reciterId, surah)

    suspend fun deleteDownloadedReciter(reciterId: String) =
        dao.deleteDownloadedReciter(reciterId)
}
