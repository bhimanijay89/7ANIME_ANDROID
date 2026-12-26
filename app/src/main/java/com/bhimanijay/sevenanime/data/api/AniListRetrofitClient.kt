package com.bhimanijay.sevenanime.data.api

import com.bhimanijay.sevenanime.data.network.FallbackDns
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Direct AniList GraphQL client used for multi-facet Browse filtering (matching E:\7ANIME_NEW).
 */
object AniListRetrofitClient {

    private const val BASE_URL =
        "https://graphql.anilist.co/"

    private val loggingInterceptor =
        HttpLoggingInterceptor().apply {
            level =
                HttpLoggingInterceptor.Level.BASIC
        }

    private val httpClient =
        OkHttpClient.Builder()
            .dns(FallbackDns)
            .connectTimeout(
                30,
                TimeUnit.SECONDS
            )
            .readTimeout(
                60,
                TimeUnit.SECONDS
            )
            .writeTimeout(
                60,
                TimeUnit.SECONDS
            )
            .callTimeout(
                90,
                TimeUnit.SECONDS
            )
            .addInterceptor(
                loggingInterceptor
            )
            .build()

    val api: AniListApiService =
        Retrofit.Builder()
            .baseUrl(
                BASE_URL
            )
            .client(
                httpClient
            )
            .addConverterFactory(
                GsonConverterFactory.create()
            )
            .build()
            .create(
                AniListApiService::class.java
            )
}