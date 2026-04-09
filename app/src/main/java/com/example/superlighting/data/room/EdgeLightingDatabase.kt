package com.example.superlighting.data.room

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.superlighting.data.room.dao.BackgroundDao
import com.example.superlighting.data.room.entity.BackgroundEntity

@Database(
    entities = [BackgroundEntity::class],
    version = 1,
    exportSchema = false
)
abstract class EdgeLightingDatabase : RoomDatabase() {
    abstract fun backgroundDao(): BackgroundDao
}
