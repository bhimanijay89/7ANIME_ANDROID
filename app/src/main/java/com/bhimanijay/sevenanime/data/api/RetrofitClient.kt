package com.bhimanijay.sevenanime.data.api

import android.content.Context
import com.bhimanijay.sevenanime.BuildConfig
import com.bhimanijay.sevenanime.data.local.SecureAuthStorage
import com.bhimanijay.sevenanime.data.network.FallbackDns
import okhttp3.Cache
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit

object RetrofitClient {

    val BACKEND_BASE_URL: String = BuildConfig.BACKEND_BASE_URL
    private const val BACKEND_HOST = "7anime-backend.bhimanijay89.workers.dev"
    private const val HTTP_CACHE_SIZE_BYTES = 25L * 1024L * 1024L // 25 MB disk HTTP cache

    @Volatile
    private var appContext: Context? = null

    fun initialize(context: Context) {
        appContext = context.applicationContext
    }

    fun getAppContext(): Context? = appContext

    private fun buildDiskCache(folderName: String): Cache? {
        val ctx = appContext ?: return null
        return runCatching {
            Cache(File(ctx.cacheDir, folderName), HTTP_CACHE_SIZE_BYTES)
        }.getOrNull()
    }

    private val loggingInterceptor =
        HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }

    val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(FallbackDns)
            .apply { buildDiskCache("okhttp_backend_cache")?.let { cache(it) } }
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(45, TimeUnit.SECONDS)
            .callTimeout(60, TimeUnit.SECONDS)
            .addInterceptor(loggingInterceptor)
            .addInterceptor { chain ->
                val request = chain.request()
                val host = request.url.host
                if (host.equals(BACKEND_HOST, ignoreCase = true) &&
                    request.header("Authorization").isNullOrBlank()
                ) {
                    val context = appContext
                    if (context != null) {
                        val token = SecureAuthStorage.getInstance(context).getToken()
                        if (!token.isNullOrBlank()) {
                            val authenticatedRequest = request.newBuilder()
                                .header("Authorization", "Bearer $token")
                                .build()
                            return@addInterceptor chain.proceed(authenticatedRequest)
                        }
                    }
                }
                chain.proceed(request)
            }
            .build()
    }

    val externalHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(FallbackDns)
            .apply { buildDiskCache("okhttp_external_cache")?.let { cache(it) } }
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .callTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    val api: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BACKEND_BASE_URL)
            .client(httpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}
