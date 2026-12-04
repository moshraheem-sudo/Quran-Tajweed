package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "bookmarks",
    indices = [Index(value = ["page", "surah", "ayah"], unique = true)],
)
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val page: Int,
    val surah: Int,
    val ayah: Int,
    val surahName: String,
    val label: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "favorite_ayahs")
data class FavoriteAyahEntity(
    @PrimaryKey val globalAyahId: Int,
    val surah: Int,
    val ayah: Int,
    val page: Int,
    val surahName: String,
    val excerpt: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "downloaded_audio",
    primaryKeys = ["reciterId", "surah", "ayah"],
)
data class DownloadedAudioEntity(
    val reciterId: String,
    val surah: Int,
    val ayah: Int,
    val localFilePath: String,
    val fileSizeBytes: Long,
    val downloadedAt: Long = System.currentTimeMillis(),
)
