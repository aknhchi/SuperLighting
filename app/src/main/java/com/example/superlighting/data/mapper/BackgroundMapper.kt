package com.example.superlighting.data.mapper

import com.example.superlighting.data.retrofit.dto.BackgroundDto
import com.example.superlighting.data.room.entity.BackgroundEntity
import com.example.superlighting.domain.model.BackgroundItem
import com.example.superlighting.domain.model.BackgroundItemType

fun BackgroundDto.toEntity() = BackgroundEntity(
    id = id,
    url = url,
    thumb = thumb,
    categoryId = categoryId,
    type = type,
    views = views,
    priority = priority
)

fun BackgroundEntity.toDomain() = BackgroundItem(
    id = id,
    name = "Background $id",
    thumbnailUrl = thumb,
    imageUrl = url,
    categoryId = categoryId,
    remoteType = type,
    views = views,
    priority = priority,
    itemType = BackgroundItemType.REMOTE
)
