package com.example.superlighting.data.retrofit.dto

import com.google.gson.annotations.Expose
import com.google.gson.annotations.SerializedName

data class BackgroundDto(
    @Expose @SerializedName("id") val id: Int,
    @Expose @SerializedName("url") val url: String,
    @Expose @SerializedName("thumb") val thumb: String,
    @Expose @SerializedName("categoryId") val categoryId: Int,
    @Expose @SerializedName("type") val type: Int,
    @Expose @SerializedName("total") val views: Int,
    @Expose @SerializedName("priority") val priority: Int = 0
)
