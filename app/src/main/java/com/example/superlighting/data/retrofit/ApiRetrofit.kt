package com.example.superlighting.data.retrofit

import com.example.superlighting.data.retrofit.dto.BackgroundDto
import retrofit2.http.GET

interface ApiRetrofit {

    @GET("/themes")
    suspend fun getBackgrounds(): List<BackgroundDto>
}
