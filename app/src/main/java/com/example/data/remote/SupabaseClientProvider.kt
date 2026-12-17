package com.example.data.remote

import com.example.BuildConfig
import com.example.data.model.SupabaseErrorDto
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

object SupabaseClientProvider {

    val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val errorAdapter by lazy {
        moshi.adapter(SupabaseErrorDto::class.java)
    }

    private val apiKeyInterceptor = Interceptor { chain ->
        val original = chain.request()
        val builder = original.newBuilder()
            .header("apikey", SupabaseConfig.anonKey)
        if (original.header("Authorization") == null && SupabaseConfig.anonKey.isNotBlank()) {
            builder.header("Authorization", "Bearer ${SupabaseConfig.anonKey}")
        }
        chain.proceed(builder.build())
    }

    private val loggingInterceptor by lazy {
        HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
    }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(apiKeyInterceptor)
            .addInterceptor(loggingInterceptor)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    val api: SupabaseApi by lazy {
        Retrofit.Builder()
            .baseUrl(SupabaseConfig.retrofitBaseUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(SupabaseApi::class.java)
    }

    fun parseError(response: Response<*>): String {
        val raw = try {
            response.errorBody()?.string().orEmpty()
        } catch (_: Exception) {
            ""
        }
        if (raw.isBlank()) {
            return "Request failed (HTTP ${response.code()})."
        }
        return try {
            val dto = errorAdapter.fromJson(raw)
            dto?.errorDescription
                ?: dto?.msg
                ?: dto?.message
                ?: dto?.details
                ?: dto?.error
                ?: "Request failed (HTTP ${response.code()})."
        } catch (_: Exception) {
            "Request failed (HTTP ${response.code()})."
        }
    }
}
