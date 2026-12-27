package com.example.a210042_nurainsyafiyah_drnorizal_project2.api

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET

data class QuoteModel(val q: String, val a: String)

interface QuoteApiService {
    @GET("api/random")
    suspend fun getRandomQuote(): QuoteModel
}

object QuoteApiClient {
    val service: QuoteApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://zenquotes.io/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(QuoteApiService::class.java)
    }
}