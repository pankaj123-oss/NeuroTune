package com.pro.neurotune.domain.repository

import com.pro.neurotune.domain.Model.Song

interface MusicRepository {
    suspend fun getLocalSongs(): List<Song>
}
