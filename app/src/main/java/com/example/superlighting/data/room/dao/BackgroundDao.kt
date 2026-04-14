package com.example.superlighting.data.room.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.superlighting.data.room.entity.BackgroundEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BackgroundDao {

    @Query("SELECT * FROM background ORDER BY priority DESC, id DESC")
    fun getAll(): Flow<List<BackgroundEntity>>

    @Query("SELECT * FROM background ORDER BY RANDOM()")
    fun getPagingRandom(): PagingSource<Int, BackgroundEntity>

    @Query("SELECT * FROM background WHERE type IN (:types) ORDER BY RANDOM()")
    fun getPagingRandomByTypes(types: List<Int>): PagingSource<Int, BackgroundEntity>

    @Query("SELECT * FROM background ORDER BY RANDOM() LIMIT :limit")
    suspend fun getRandom(limit: Int): List<BackgroundEntity>

    @Query("SELECT * FROM background WHERE type IN (:types) ORDER BY RANDOM() LIMIT :limit")
    suspend fun getRandomByTypes(types: List<Int>, limit: Int): List<BackgroundEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<BackgroundEntity>)
}
