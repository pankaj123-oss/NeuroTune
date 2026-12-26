package com.pro.neurotune.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.pro.neurotune.data.local.dao.SongDao
import com.pro.neurotune.data.local.entity.FavoriteSongEntity
import com.pro.neurotune.data.local.entity.PlaylistEntity
import com.pro.neurotune.data.local.entity.PlaylistSongCrossRef

@Database(
    entities = [
        FavoriteSongEntity::class,
        PlaylistEntity::class,
        PlaylistSongCrossRef::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun songDao(): SongDao
}
