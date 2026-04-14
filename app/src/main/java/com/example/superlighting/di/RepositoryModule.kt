package com.example.superlighting.di

import com.example.superlighting.data.repository.EdgeConfigRepositoryImpl
import com.example.superlighting.data.repository.LiveWallpaperSourceRepositoryImpl
import com.example.superlighting.domain.repository.EdgeConfigRepository
import com.example.superlighting.domain.repository.LiveWallpaperSourceRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt Module — bind Repository interface với implementation.
 * QUAN TRỌNG: Quên file này → app crash "Cannot be injected" khi ViewModel init.
 * Sử dụng @Binds thay vì @Provides để tránh tạo instance mới sai cách.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindEdgeConfigRepository(
        impl: EdgeConfigRepositoryImpl
    ): EdgeConfigRepository

    @Binds
    @Singleton
    abstract fun bindLiveWallpaperSourceRepository(
        impl: LiveWallpaperSourceRepositoryImpl
    ): LiveWallpaperSourceRepository
}
