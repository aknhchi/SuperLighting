package com.example.superlighting.di

import android.content.Context
import androidx.room.Room
import com.example.superlighting.data.room.EdgeLightingDatabase
import com.example.superlighting.data.room.dao.BackgroundDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): EdgeLightingDatabase {
        return Room.databaseBuilder(
            context,
            EdgeLightingDatabase::class.java,
            "superlighting_db"
        ).fallbackToDestructiveMigration().build()
    }

    @Provides
    fun provideBackgroundDao(database: EdgeLightingDatabase): BackgroundDao = database.backgroundDao()
}
