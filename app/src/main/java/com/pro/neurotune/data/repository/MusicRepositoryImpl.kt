package com.pro.neurotune.data.repository

import com.pro.neurotune.data.datasource.MediaStoreDataSource
import com.pro.neurotune.domain.Model.Song
import com.pro.neurotune.domain.repository.MusicRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class MusicRepositoryImpl @Inject constructor(private val dataSource: MediaStoreDataSource): MusicRepository {
    override suspend fun getLocalSongs(): List<Song>  =
        withContext(Dispatchers.IO){
            dataSource.getAllSongs()
        }
}