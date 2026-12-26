package com.pro.neurotune.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_songs")
data class FavoriteSongEntity(
    @PrimaryKey val songId: Long,
    val title: String,
    val artist: String,
    val data: String,
    val albumArtUri: String? = null,
    val addedAt: Long = System.currentTimeMillis()
)
