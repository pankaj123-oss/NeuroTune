package com.pro.neurotune.hilt

import com.pro.neurotune.data.repository.MusicRepositoryImpl
import com.pro.neurotune.domain.repository.MusicRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class MusicRepositoryModule {

    @Binds
    abstract fun bindMusicRepository(
        impl: MusicRepositoryImpl
    ): MusicRepository
}
