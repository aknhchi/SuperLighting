package com.example.superlighting.data.room.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "background")
data class BackgroundEntity(
    @PrimaryKey val id: Int,
    @ColumnInfo(name = "url") val url: String,
    @ColumnInfo(name = "thumb") val thumb: String,
    @ColumnInfo(name = "category_id") val categoryId: Int,
    @ColumnInfo(name = "type") val type: Int,
    @ColumnInfo(name = "views") val views: Int,
    @ColumnInfo(name = "priority") val priority: Int = 0
)
